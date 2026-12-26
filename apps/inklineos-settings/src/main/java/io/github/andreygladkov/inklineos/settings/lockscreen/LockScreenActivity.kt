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
import android.widget.ScrollView
import io.github.andreygladkov.ink.eink.InkStyle
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.ink.ui.InkChoiceRow
import io.github.andreygladkov.ink.ui.DatePatterns
import io.github.andreygladkov.ink.ui.InkHeader
import io.github.andreygladkov.ink.ui.InkTextView
import io.github.andreygladkov.ink.ui.InkWindow
import io.github.andreygladkov.ink.ui.InlinePickers
import io.github.andreygladkov.ink.ui.iconButton
import io.github.andreygladkov.ink.ui.valueRow
import io.github.andreygladkov.inklineos.settings.R
import io.github.andreygladkov.inklineos.settings.ui.SwitchRow
import io.github.andreygladkov.inklineos.settings.ui.flushRowParams
import io.github.andreygladkov.inklineos.settings.ui.headed
import io.github.andreygladkov.inklineos.settings.ui.headedLines
import java.util.concurrent.Executors
import kotlin.math.roundToInt

class LockScreenActivity : Activity() {
    private val picture by lazy { LockScreenPicture(this) }
    private val summary by lazy { LockScreenSummary(this) }
    private val night by lazy { AodNight(this) }
    private val worker = Executors.newSingleThreadExecutor()
    private var working = false
    private var workFailed = false
    private lateinit var pictureRow: InkButton
    private lateinit var clockRow: SwitchRow
    private lateinit var summaryRow: SwitchRow
    private lateinit var fitRow: View
    private lateinit var fadeRow: View
    private lateinit var nightRow: SwitchRow
    private lateinit var nightTimes: View
    private lateinit var nightStartLabel: InkTextView
    private lateinit var nightEndLabel: InkTextView
    private lateinit var nightStartTime: InkButton
    private lateinit var nightEndTime: InkButton
    private lateinit var pickers: InlinePickers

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
                relayUnderTheClock()
            }
        }
        fitRow = InkChoiceRow(
            this,
            getString(R.string.lock_screen_fit),
            listOf(
                PictureFit.FILL to getString(R.string.lock_screen_fit_fill),
                PictureFit.CENTER to getString(R.string.lock_screen_fit_center),
                PictureFit.UNDER_CLOCK to getString(R.string.lock_screen_fit_under_clock),
            ),
            picture.fit,
        ) { fit -> work("the picture laid as $fit") { picture.refit(fit) } }
        fadeRow = InkChoiceRow(
            this,
            getString(R.string.lock_screen_fade),
            LockScreenPicture.FADE_CHOICES.map { it to fadeLabel(it) },
            picture.fadePercent,
        ) { picture.fadePercent = it }
        summaryRow = SwitchRow(this).apply {
            setOnClickListener {
                summary.isEnabled = !summary.isEnabled
                relayUnderTheClock()
            }
        }
        nightRow = SwitchRow(this).apply {
            setOnClickListener {
                night.isEnabled = !night.isEnabled
                show()
            }
        }
        pickers = InlinePickers(this, dp(GAP_DP))
        nightStartLabel = InkTextView(this)
        nightEndLabel = InkTextView(this)
        nightStartTime = nightTimeText()
        nightEndTime = nightTimeText()
        val editNightStart = nightTimeEdit(R.string.lock_screen_night_start, nightStartTime)
        val editNightEnd = nightTimeEdit(R.string.lock_screen_night_end, nightEndTime)
        nightTimes = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(valueRow(this@LockScreenActivity, nightStartLabel, nightStartTime, editNightStart), wide())
            addView(pickers.time(NIGHT_START, editNightStart, { night.start }) { night.start = it; show() }, wide())
            addView(valueRow(this@LockScreenActivity, nightEndLabel, nightEndTime, editNightEnd), wide())
            addView(pickers.time(NIGHT_END, editNightEnd, { night.end }) { night.end = it; show() }, wide())
        }
        InkWindow.setContent(this, LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(InkHeader.of(this@LockScreenActivity, getString(R.string.lock_screen), ::finish))
            addView(ScrollView(this@LockScreenActivity).apply {
                isVerticalScrollBarEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER
                addView(body())
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        })
    }

    private fun body() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        val padding = dp(PADDING_DP)
        setPadding(padding, padding, padding, padding)
        addView(InkTextView(this@LockScreenActivity).apply {
            setText(R.string.lock_screen_explanation)
            textScale = InkStyle.SECONDARY_SCALE
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        addView(pictureRow, flushRowParams(this@LockScreenActivity))
        addView(fitRow, wide())
        addView(clockRow, flushRowParams(this@LockScreenActivity))
        addView(fadeRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        addView(summaryRow, flushRowParams(this@LockScreenActivity))
        addView(nightRow, flushRowParams(this@LockScreenActivity))
        addView(nightTimes, wide())
    }

    override fun onResume() {
        super.onResume()
        show()
    }

    override fun onPause() {
        if (!pickers.take()) pickers.close()
        super.onPause()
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
        if (working) return
        @Suppress("DEPRECATION")
        startActivityForResult(Intent(this, PictureChoiceActivity::class.java), REQUEST_CHOICE)
    }

    private fun nightTimeText() = InkButton(this).apply { isBordered = false }

    private fun nightTimeEdit(title: Int, time: InkButton) =
        iconButton(this, R.drawable.ic_edit, getString(title)).also { edit -> time.setOnClickListener { edit.performClick() } }

    private fun wide() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

    private fun pickFromGallery() {
        @Suppress("DEPRECATION")
        try {
            startActivityForResult(Intent(MediaStore.ACTION_PICK_IMAGES), REQUEST_PICTURE)
        } catch (_: ActivityNotFoundException) {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), REQUEST_PICTURE)
        }
    }

    private fun relayUnderTheClock() =
        if (picture.fit == PictureFit.UNDER_CLOCK) work("the picture under the clock") { picture.relay() } else show()

    private fun import(name: String, crisp: Boolean, source: () -> ImageDecoder.Source) =
        // The picker grants the read only while this activity lives, so the picture is copied at once.
        work(name) { picture.import(source(), crisp) }

    private fun work(name: String, task: () -> Unit) {
        working = true
        workFailed = false
        show()
        worker.execute {
            val failed = try {
                task()
                false
            } catch (e: Exception) {
                Log.w(TAG, "Could not lay $name", e)
                true
            }
            runOnUiThread {
                working = false
                workFailed = failed
                if (!isDestroyed) show()
            }
        }
    }

    private fun show() {
        val state = when {
            working -> R.string.lock_screen_picture_importing
            workFailed -> R.string.lock_screen_picture_failed
            picture.isSet -> R.string.lock_screen_picture_set
            picture.isStored -> R.string.lock_screen_picture_off
            else -> R.string.lock_screen_picture_none
        }
        pictureRow.text = pictureRow.headedLines(getString(R.string.lock_screen_picture), getString(state))
        clockRow.text = clockRow.headedLines(getString(R.string.lock_screen_clock), getString(R.string.lock_screen_clock_summary))
        clockRow.isChecked = picture.isClockShown
        fitRow.visibility = if (picture.isSet) View.VISIBLE else View.GONE
        fadeRow.visibility = if (picture.isSet && picture.isClockShown && picture.fit != PictureFit.UNDER_CLOCK) View.VISIBLE else View.GONE
        summaryRow.text = summaryRow.headedLines(getString(R.string.lock_screen_day), getString(R.string.lock_screen_summary_on))
        summaryRow.isChecked = summary.isEnabled
        nightRow.text = nightRow.headedLines(getString(R.string.lock_screen_night), getString(R.string.lock_screen_night_summary))
        nightRow.isChecked = night.isEnabled
        if (!night.isEnabled) pickers.close()
        nightTimes.visibility = if (night.isEnabled) View.VISIBLE else View.GONE
        val time = DatePatterns.time(this)
        nightStartTime.text = time.format(night.start)
        nightEndTime.text = time.format(night.end)
        nightStartLabel.text = nightStartLabel.headed(getString(R.string.lock_screen_night_start))
        val endTitle = getString(R.string.lock_screen_night_end)
        nightEndLabel.text = nightEndNote()?.let { nightEndLabel.headedLines(endTitle, it) } ?: nightEndLabel.headed(endTitle)
    }

    private fun nightEndNote() = when {
        night.end == night.start -> getString(R.string.lock_screen_night_empty)
        night.end < night.start -> getString(R.string.lock_screen_night_next_day)
        else -> null
    }

    private fun fadeLabel(percent: Int) =
        if (percent == 0) getString(R.string.lock_screen_fade_none) else getString(R.string.lock_screen_fade_percent, percent)

    private fun dp(value: Float) = (value * resources.displayMetrics.density).roundToInt()

    private companion object {
        const val TAG = "LockScreenPicture"
        const val REQUEST_PICTURE = 1
        const val REQUEST_CHOICE = 2
        const val NIGHT_START = "night_start"
        const val NIGHT_END = "night_end"
        const val GAP_DP = 8f
        const val PADDING_DP = 16f
    }
}
