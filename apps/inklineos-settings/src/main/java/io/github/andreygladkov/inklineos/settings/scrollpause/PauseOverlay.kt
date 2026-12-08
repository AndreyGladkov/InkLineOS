package io.github.andreygladkov.inklineos.settings.scrollpause

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import io.github.andreygladkov.ink.eink.InkStyle
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.ink.ui.InkTextView
import io.github.andreygladkov.inklineos.settings.R
import kotlin.math.roundToInt

/**
 * Covers the app below the status and navigation bars and swallows its touches, so the app stays in sight but
 * cannot be scrolled, while the system bars and their gestures still work.
 */
class PauseOverlay(private val context: Context, private val onLeave: () -> Unit) {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private var view: View? = null
    private var message: InkTextView? = null

    val isShown: Boolean get() = view != null

    fun show(text: String) {
        if (view == null) {
            val created = create()
            windowManager.addView(created, layoutParams())
            view = created
        }
        message?.text = text
    }

    fun hide() {
        view?.let(windowManager::removeView)
        view = null
        message = null
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun create(): View {
        val style = InkStyle.of(context)
        val padding = dp(PADDING_DP)
        val text = InkTextView(context).apply { gravity = Gravity.CENTER_HORIZONTAL }
        message = text
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding, padding, padding)
            background = GradientDrawable().apply {
                setColor(style.background)
                setStroke(dp(InkStyle.LINE_DP).coerceAtLeast(1), style.foreground)
            }
            addView(text, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            addView(InkButton(context).apply {
                setText(R.string.scroll_pause_leave)
                setOnClickListener { onLeave() }
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = padding
            })
        }
        return FrameLayout(context).apply {
            setOnTouchListener { _, _ -> true }
            addView(card, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER).apply {
                leftMargin = padding
                rightMargin = padding
            })
        }
    }

    private fun layoutParams() = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSPARENT,
    )

    private fun dp(value: Float) = (value * context.resources.displayMetrics.density).roundToInt()

    private companion object {
        const val PADDING_DP = 24f
    }
}
