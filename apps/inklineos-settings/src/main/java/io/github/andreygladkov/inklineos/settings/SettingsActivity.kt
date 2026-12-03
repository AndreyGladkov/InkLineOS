package io.github.andreygladkov.inklineos.settings

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.ink.ui.InkHeader
import io.github.andreygladkov.ink.ui.InkWindow
import io.github.andreygladkov.ink.ui.twoLines
import io.github.andreygladkov.inklineos.settings.navigation.HandleHold
import io.github.andreygladkov.inklineos.settings.offline.offlineController
import io.github.andreygladkov.inklineos.settings.offline.ui.OfflineActivity
import io.github.andreygladkov.inklineos.settings.offline.widget.ResourceWords
import io.github.andreygladkov.inklineos.settings.ui.SwitchRow
import kotlin.math.roundToInt

class SettingsActivity : Activity() {
    private val onChange = { show() }
    private val handleHold by lazy { HandleHold(this) }
    private lateinit var offline: InkButton
    private lateinit var handleHoldRow: SwitchRow

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        offline = section { startActivity(OfflineActivity.fromSettings(this)) }
        handleHoldRow = SwitchRow(this).apply {
            setOnClickListener {
                handleHold.isEnabled = !handleHold.isEnabled
                show()
            }
        }
        InkWindow.setContent(this, LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(InkHeader.of(this@SettingsActivity, getString(R.string.app_name), ::finish))
            addView(LinearLayout(this@SettingsActivity).apply {
                orientation = LinearLayout.VERTICAL
                val padding = dp(PADDING_DP)
                setPadding(padding, 0, padding, padding)
                addView(offline, wide())
                addView(handleHoldRow, wide())
            })
        })
    }

    override fun onResume() {
        super.onResume()
        offlineController.addListener(onChange)
        show()
    }

    override fun onPause() {
        offlineController.removeListener(onChange)
        super.onPause()
    }

    private fun show() {
        offline.text = twoLines(getString(R.string.offline), offlineController.widgetContent().title(ResourceWords(this)))
        handleHoldRow.text = twoLines(getString(R.string.handle_hold),
            getString(if (handleHold.isGestureNavigation) R.string.handle_hold_on else R.string.handle_hold_gestures_only))
        handleHoldRow.isChecked = handleHold.isEnabled
    }

    private fun section(onClick: () -> Unit) = InkButton(this).apply {
        isBordered = false
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
        setOnClickListener { onClick() }
    }

    private fun wide() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

    private fun dp(value: Float) = (value * resources.displayMetrics.density).roundToInt()

    private companion object {
        const val PADDING_DP = 16f
    }
}
