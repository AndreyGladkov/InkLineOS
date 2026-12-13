package io.github.andreygladkov.inklineos.settings.navigation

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

class HandleHoldActivity : Activity() {
    private val handleHold by lazy { HandleHold(this) }
    private lateinit var enabledRow: SwitchRow

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enabledRow = SwitchRow(this).apply {
            setText(R.string.handle_hold)
            isBold = true
            isChecked = handleHold.isEnabled
            setOnClickListener {
                handleHold.isEnabled = !handleHold.isEnabled
                isChecked = handleHold.isEnabled
            }
        }
        InkWindow.setContent(this, LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(InkHeader.of(this@HandleHoldActivity, getString(R.string.handle_hold), ::finish))
            addView(LinearLayout(this@HandleHoldActivity).apply {
                orientation = LinearLayout.VERTICAL
                val padding = dp(PADDING_DP)
                setPadding(padding, padding, padding, padding)
                addView(InkTextView(this@HandleHoldActivity).apply {
                    setText(R.string.handle_hold_explanation)
                    textScale = InkStyle.SECONDARY_SCALE
                }, wide())
                addView(enabledRow, flushRowParams(this@HandleHoldActivity))
                addView(InkChoiceRow(
                    this@HandleHoldActivity,
                    getString(R.string.handle_hold_fully_after),
                    HandleHold.FULL_OPEN_CHOICES.map { it to millisLabel(it) },
                    handleHold.fullOpenMillis,
                ) { handleHold.fullOpenMillis = it }, wide())
            })
        })
    }

    private fun millisLabel(millis: Int) =
        if (millis == 0) getString(R.string.handle_hold_fully_never) else getString(R.string.handle_hold_millis, millis)

    private fun wide() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

    private fun dp(value: Float) = (value * resources.displayMetrics.density).roundToInt()

    private companion object {
        const val PADDING_DP = 16f
    }
}
