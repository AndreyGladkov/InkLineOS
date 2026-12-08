package io.github.andreygladkov.inklineos.settings.scrollpause

import android.app.Activity
import android.os.Bundle
import android.widget.LinearLayout
import io.github.andreygladkov.ink.eink.InkStyle
import io.github.andreygladkov.ink.ui.InkChoiceRow
import io.github.andreygladkov.ink.ui.InkHeader
import io.github.andreygladkov.ink.ui.InkTextView
import io.github.andreygladkov.ink.ui.InkWindow
import io.github.andreygladkov.inklineos.settings.R
import io.github.andreygladkov.inklineos.settings.ui.SwitchRow
import io.github.andreygladkov.inklineos.settings.ui.flushRowParams
import kotlin.math.roundToInt

class ScrollPauseActivity : Activity() {
    private val scrollPause by lazy { ScrollPause(this) }
    private lateinit var enabledRow: SwitchRow

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enabledRow = SwitchRow(this).apply {
            setText(R.string.scroll_pause)
            isBold = true
            isChecked = scrollPause.isEnabled
            setOnClickListener {
                scrollPause.isEnabled = !scrollPause.isEnabled
                isChecked = scrollPause.isEnabled
            }
        }
        InkWindow.setContent(this, LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(InkHeader.of(this@ScrollPauseActivity, getString(R.string.scroll_pause), ::finish))
            addView(LinearLayout(this@ScrollPauseActivity).apply {
                orientation = LinearLayout.VERTICAL
                val padding = dp(PADDING_DP)
                setPadding(padding, padding, padding, padding)
                addView(InkTextView(this@ScrollPauseActivity).apply {
                    setText(R.string.scroll_pause_explanation)
                    textScale = InkStyle.SECONDARY_SCALE
                }, wide())
                addView(enabledRow, flushRowParams(this@ScrollPauseActivity))
                addView(InkChoiceRow(
                    this@ScrollPauseActivity,
                    getString(R.string.scroll_pause_swipes),
                    ScrollPause.SWIPE_CHOICES.map { it to it.toString() },
                    scrollPause.swipesPerMinute,
                ) { scrollPause.swipesPerMinute = it }, wide())
                addView(InkChoiceRow(
                    this@ScrollPauseActivity,
                    getString(R.string.scroll_pause_length),
                    ScrollPause.PAUSE_CHOICES.map { it to getString(R.string.scroll_pause_minutes, it) },
                    scrollPause.pauseMinutes,
                ) { scrollPause.pauseMinutes = it }, wide())
            })
        })
    }

    private fun wide() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

    private fun dp(value: Float) = (value * resources.displayMetrics.density).roundToInt()

    private companion object {
        const val PADDING_DP = 16f
    }
}
