package io.github.andreygladkov.inklineos.settings.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.Gravity
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Switch
import io.github.andreygladkov.ink.eink.InkStyle
import io.github.andreygladkov.ink.ui.InkButton
import kotlin.math.roundToInt

class SwitchRow(context: Context) : InkButton(context) {
    var isChecked: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    override val invertsWhilePressed: Boolean get() = false

    private var previewsToggle = false

    private val shownChecked get() = isChecked != previewsToggle

    private val density = resources.displayMetrics.density
    private val paint = Paint().apply { isAntiAlias = false }
    private val track = RectF()
    private val trackWidthPx = px(TRACK_WIDTH_DP)
    private val trackHeightPx = px(TRACK_HEIGHT_DP)
    private val linePx = px(InkStyle.LINE_DP).coerceAtLeast(1)

    init {
        isBordered = false
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
        setPadding(paddingLeft, paddingTop, paddingRight + trackWidthPx + px(GAP_DP), paddingBottom)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val ink = currentTextColor
        val paper = if (ink == style.foreground) style.background else style.foreground
        val right = trackRight
        // On a half pixel the aliased arcs and straight edges round differently, leaving a step on one side.
        val top = ((height - trackHeightPx) / 2).toFloat()
        track.set(right - trackWidthPx, top, right, top + trackHeightPx)
        val radius = trackHeightPx / 2f
        paint.color = ink
        canvas.drawRoundRect(track, radius, radius, paint)
        if (!shownChecked) {
            paint.color = paper
            track.inset(linePx.toFloat(), linePx.toFloat())
            canvas.drawRoundRect(track, radius - linePx, radius - linePx, paint)
        }
        paint.color = if (shownChecked) paper else ink
        val knobX = if (shownChecked) right - radius else right - trackWidthPx + radius
        canvas.drawCircle(knobX, top + radius, radius - px(KNOB_GAP_DP), paint)
    }

    override fun setPressed(pressed: Boolean) {
        previewsToggle = pressed
        super.setPressed(pressed)
    }

    // Android runs the click before it releases the press, so a preview kept until the release would show the old
    // position for one more frame.
    override fun performClick(): Boolean {
        previewsToggle = false
        invalidate()
        return super.performClick()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN && event.x < trackRight - trackWidthPx - px(GAP_DP)) return false
        return super.onTouchEvent(event)
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = Switch::class.java.name
        info.isCheckable = true
        info.isChecked = isChecked
    }

    private val trackRight get() = (width - px(paddingDp)).toFloat()

    private fun px(dp: Float) = (dp * density).roundToInt()

    private companion object {
        const val TRACK_WIDTH_DP = 44f
        const val TRACK_HEIGHT_DP = 24f
        const val KNOB_GAP_DP = 5f
        const val GAP_DP = 12f
    }
}
