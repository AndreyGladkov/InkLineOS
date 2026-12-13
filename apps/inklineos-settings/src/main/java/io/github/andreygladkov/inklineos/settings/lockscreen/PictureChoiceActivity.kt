package io.github.andreygladkov.inklineos.settings.lockscreen

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import io.github.andreygladkov.ink.eink.InkStyle
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.ink.ui.InkHeader
import io.github.andreygladkov.ink.ui.InkTextView
import io.github.andreygladkov.ink.ui.InkWindow
import io.github.andreygladkov.inklineos.settings.R
import io.github.andreygladkov.inklineos.settings.ui.SwitchRow
import io.github.andreygladkov.inklineos.settings.ui.flushRowParams
import io.github.andreygladkov.inklineos.settings.ui.headedLines
import kotlin.math.roundToInt

/**
 * Asks where the lock screen picture comes from: the gallery or one of [LockScreenPresets]. A stored picture can be
 * switched off here too, leaving white paper.
 */
class PictureChoiceActivity : Activity() {
    private val picture by lazy { LockScreenPicture(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val shown = SwitchRow(this).apply {
            text = headedLines(getString(R.string.lock_screen_picture_shown), getString(R.string.lock_screen_picture_shown_summary))
            isChecked = picture.isShown
            visibility = if (picture.isStored) View.VISIBLE else View.GONE
            setOnClickListener {
                picture.isShown = !picture.isShown
                isChecked = picture.isShown
            }
        }
        val gallery = InkButton(this).apply {
            isBordered = false
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setText(R.string.lock_screen_picture_gallery)
            setOnClickListener { choose(GALLERY) }
        }
        InkWindow.setContent(this, LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(InkHeader.of(this@PictureChoiceActivity, getString(R.string.lock_screen_picture), ::finish))
            addView(LinearLayout(this@PictureChoiceActivity).apply {
                orientation = LinearLayout.VERTICAL
                val padding = dp(PADDING_DP)
                setPadding(padding, 0, padding, padding)
                addView(shown, flushRowParams(this@PictureChoiceActivity))
                addView(gallery, flushRowParams(this@PictureChoiceActivity))
                addView(InkTextView(this@PictureChoiceActivity).apply {
                    setText(R.string.lock_screen_picture_presets)
                    textScale = InkStyle.SECONDARY_SCALE
                    setPadding(0, padding, 0, padding / 2)
                })
                LockScreenPresets.all.indices.chunked(COLUMNS).forEach { addView(row(it)) }
            })
        })
    }

    private fun row(presets: List<Int>) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        val gap = dp(GAP_DP)
        setPadding(0, gap / 2, 0, gap / 2)
        presets.forEachIndexed { column, preset ->
            addView(PictureTile(this@PictureChoiceActivity).apply {
                setImageResource(LockScreenPresets.all[preset])
                contentDescription = getString(R.string.lock_screen_picture_preset, preset + 1)
                setOnClickListener { choose(preset) }
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (column > 0) marginStart = gap
            })
        }
    }

    private fun choose(preset: Int) {
        setResult(RESULT_OK, Intent().putExtra(EXTRA_PRESET, preset))
        finish()
    }

    private fun dp(value: Float) = (value * resources.displayMetrics.density).roundToInt()

    /** A preset in the proportions of the screen, outlined in ink. */
    private class PictureTile(context: Context) : ImageView(context) {
        private val style = InkStyle.of(context)
        private val outline = Paint().apply {
            style = Paint.Style.STROKE
            color = this@PictureTile.style.foreground
            strokeWidth = InkStyle.LINE_DP * context.resources.displayMetrics.density
        }

        init {
            scaleType = ScaleType.FIT_XY
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val width = MeasureSpec.getSize(widthMeasureSpec)
            setMeasuredDimension(width, width * 2)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val inset = outline.strokeWidth / 2
            canvas.drawRect(inset, inset, width - inset, height - inset, outline)
        }
    }

    companion object {
        const val EXTRA_PRESET = "preset"
        const val GALLERY = -1
        private const val COLUMNS = 4
        private const val PADDING_DP = 16f
        private const val GAP_DP = 12f
    }
}
