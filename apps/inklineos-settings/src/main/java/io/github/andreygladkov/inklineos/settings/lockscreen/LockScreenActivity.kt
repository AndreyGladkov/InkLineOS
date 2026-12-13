package io.github.andreygladkov.inklineos.settings.lockscreen

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.ImageDecoder
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import io.github.andreygladkov.ink.eink.InkStyle
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.ink.ui.InkChoiceRow
import io.github.andreygladkov.ink.ui.InkHeader
import io.github.andreygladkov.ink.ui.InkTextView
import io.github.andreygladkov.ink.ui.InkWindow
import io.github.andreygladkov.inklineos.settings.R
import io.github.andreygladkov.inklineos.settings.ui.SwitchRow
import io.github.andreygladkov.inklineos.settings.ui.flushRowParams
import io.github.andreygladkov.inklineos.settings.ui.headedLines
import java.util.concurrent.Executors
import kotlin.math.roundToInt

class LockScreenActivity : Activity() {
    private val picture by lazy { LockScreenPicture(this) }
    private val summary by lazy { LockScreenSummary(this) }
    private val worker = Executors.newSingleThreadExecutor()
    private var importing = false
    private var importFailed = false
    private lateinit var pictureRow: InkButton
    private lateinit var clockRow: SwitchRow
    private lateinit var summaryRow: SwitchRow
    private lateinit var fadeRow: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pictureRow = InkButton(this).apply {
            isBordered = false
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setOnClickListener { choose() }
        }
        clockRow = SwitchRow(this).apply {
            setOnClickListener {
                picture.isClockShown = !picture.isClockShown
                show()
            }
        }
        fadeRow = InkChoiceRow(
            this,
            getString(R.string.lock_screen_fade),
            LockScreenPicture.FADE_CHOICES.map { it to fadeLabel(it) },
            picture.fadePercent,
        ) { picture.fadePercent = it }
        summaryRow = SwitchRow(this).apply {
            setOnClickListener {
                summary.isEnabled = !summary.isEnabled
                show()
            }
        }
        InkWindow.setContent(this, LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(InkHeader.of(this@LockScreenActivity, getString(R.string.lock_screen), ::finish))
            addView(LinearLayout(this@LockScreenActivity).apply {
                orientation = LinearLayout.VERTICAL
                val padding = dp(PADDING_DP)
                setPadding(padding, padding, padding, padding)
                addView(InkTextView(this@LockScreenActivity).apply {
                    setText(R.string.lock_screen_explanation)
                    textScale = InkStyle.SECONDARY_SCALE
                }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
                addView(pictureRow, flushRowParams(this@LockScreenActivity))
                addView(clockRow, flushRowParams(this@LockScreenActivity))
                addView(fadeRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
                addView(summaryRow, flushRowParams(this@LockScreenActivity))
            })
        })
    }

    override fun onResume() {
        super.onResume()
        show()
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data == null) return
        when (requestCode) {
            REQUEST_CHOICE -> when (val preset = data.getIntExtra(PictureChoiceActivity.EXTRA_PRESET, PictureChoiceActivity.GALLERY)) {
                PictureChoiceActivity.GALLERY -> pickFromGallery()
                else -> LockScreenPresets.all.getOrNull(preset)?.let { id ->
                    import("preset $preset", crisp = true) { ImageDecoder.createSource(resources, id) }
                }
            }
            REQUEST_PICTURE -> data.data?.let { uri -> import(uri.toString(), crisp = false) { ImageDecoder.createSource(contentResolver, uri) } }
        }
    }

    private fun choose() {
        if (importing) return
        @Suppress("DEPRECATION")
        startActivityForResult(Intent(this, PictureChoiceActivity::class.java), REQUEST_CHOICE)
    }

    private fun pickFromGallery() {
        @Suppress("DEPRECATION")
        try {
            startActivityForResult(Intent(MediaStore.ACTION_PICK_IMAGES), REQUEST_PICTURE)
        } catch (_: ActivityNotFoundException) {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), REQUEST_PICTURE)
        }
    }

    private fun import(name: String, crisp: Boolean, source: () -> ImageDecoder.Source) {
        importing = true
        importFailed = false
        show()
        // The picker grants the read only while this activity lives, so the picture is copied at once.
        worker.execute {
            val failed = try {
                picture.import(source(), crisp)
                false
            } catch (e: Exception) {
                Log.w(TAG, "Could not import $name", e)
                true
            }
            runOnUiThread {
                importing = false
                importFailed = failed
                if (!isDestroyed) show()
            }
        }
    }

    private fun show() {
        val state = when {
            importing -> R.string.lock_screen_picture_importing
            importFailed -> R.string.lock_screen_picture_failed
            picture.isSet -> R.string.lock_screen_picture_set
            picture.isStored -> R.string.lock_screen_picture_off
            else -> R.string.lock_screen_picture_none
        }
        pictureRow.text = pictureRow.headedLines(getString(R.string.lock_screen_picture), getString(state))
        clockRow.text = clockRow.headedLines(getString(R.string.lock_screen_clock), getString(R.string.lock_screen_clock_summary))
        clockRow.isChecked = picture.isClockShown
        fadeRow.visibility = if (picture.isSet && picture.isClockShown) View.VISIBLE else View.GONE
        summaryRow.text = summaryRow.headedLines(getString(R.string.lock_screen_day), getString(R.string.lock_screen_summary_on))
        summaryRow.isChecked = summary.isEnabled
    }

    private fun fadeLabel(percent: Int) =
        if (percent == 0) getString(R.string.lock_screen_fade_none) else getString(R.string.lock_screen_fade_percent, percent)

    private fun dp(value: Float) = (value * resources.displayMetrics.density).roundToInt()

    private companion object {
        const val TAG = "LockScreenPicture"
        const val REQUEST_PICTURE = 1
        const val REQUEST_CHOICE = 2
        const val PADDING_DP = 16f
    }
}
