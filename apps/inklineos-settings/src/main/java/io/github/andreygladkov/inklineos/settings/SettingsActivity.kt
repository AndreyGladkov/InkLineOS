package io.github.andreygladkov.inklineos.settings

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import io.github.andreygladkov.ink.ui.DottedDrawable
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.ink.ui.InkHeader
import io.github.andreygladkov.ink.ui.InkWindow
import io.github.andreygladkov.inklineos.settings.backlight.BacklightActivity
import io.github.andreygladkov.inklineos.settings.backlight.BacklightThreshold
import io.github.andreygladkov.inklineos.settings.lockscreen.LockScreenSummary
import io.github.andreygladkov.inklineos.settings.navigation.HandleHold
import io.github.andreygladkov.inklineos.settings.notifications.LauncherNotifications
import io.github.andreygladkov.inklineos.settings.offline.offlineController
import io.github.andreygladkov.inklineos.settings.offline.ui.OfflineActivity
import io.github.andreygladkov.inklineos.settings.offline.widget.ResourceWords
import io.github.andreygladkov.inklineos.settings.scrollpause.ScrollPause
import io.github.andreygladkov.inklineos.settings.scrollpause.ScrollPauseActivity
import io.github.andreygladkov.inklineos.settings.ui.SwitchRow
import io.github.andreygladkov.inklineos.settings.ui.flushRowParams
import io.github.andreygladkov.inklineos.settings.ui.headedLines
import kotlin.math.roundToInt

class SettingsActivity : Activity() {
    private val onChange = { show() }
    private val handleHold by lazy { HandleHold(this) }
    private val launcherNotifications by lazy { LauncherNotifications(this) }
    private val lockScreenSummary by lazy { LockScreenSummary(this) }
    private val scrollPause by lazy { ScrollPause(this) }
    private val backlightThreshold by lazy { BacklightThreshold(this) }
    private lateinit var offline: InkButton
    private lateinit var scrollPauseRow: InkButton
    private lateinit var backlight: InkButton
    private lateinit var handleHoldRow: SwitchRow
    private lateinit var notificationsRow: SwitchRow
    private lateinit var lockScreenSummaryRow: SwitchRow

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        offline = section { startActivity(OfflineActivity.fromSettings(this)) }
        scrollPauseRow = section { startActivity(Intent(this, ScrollPauseActivity::class.java)) }
        backlight = section { startActivity(Intent(this, BacklightActivity::class.java)) }
        handleHoldRow = SwitchRow(this).apply {
            setOnClickListener {
                handleHold.isEnabled = !handleHold.isEnabled
                show()
            }
        }
        notificationsRow = SwitchRow(this).apply {
            setOnClickListener {
                launcherNotifications.isEnabled = !launcherNotifications.isEnabled
                show()
            }
        }
        lockScreenSummaryRow = SwitchRow(this).apply {
            setOnClickListener {
                lockScreenSummary.isEnabled = !lockScreenSummary.isEnabled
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
                dividerDrawable = DottedDrawable(this@SettingsActivity)
                showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
                listOf(offline, scrollPauseRow, lockScreenSummaryRow, handleHoldRow, notificationsRow, backlight)
                    .forEach { addView(it, flushRowParams(this@SettingsActivity)) }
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
        offline.text = offline.headedLines(getString(R.string.offline), offlineController.widgetContent().title(ResourceWords(this)))
        scrollPauseRow.text = scrollPauseRow.headedLines(getString(R.string.scroll_pause),
            if (scrollPause.isEnabled) resources.getQuantityString(R.plurals.scroll_pause_on, scrollPause.swipesPerMinute, scrollPause.swipesPerMinute, scrollPause.pauseMinutes)
            else getString(R.string.scroll_pause_off))
        backlight.text = backlight.headedLines(getString(R.string.backlight), getString(R.string.backlight_summary, backlightThreshold.offLux))
        lockScreenSummaryRow.text = lockScreenSummaryRow.headedLines(getString(R.string.lock_screen_summary), getString(R.string.lock_screen_summary_on))
        lockScreenSummaryRow.isChecked = lockScreenSummary.isEnabled
        handleHoldRow.text = handleHoldRow.headedLines(getString(R.string.handle_hold),
            getString(if (handleHold.isGestureNavigation) R.string.handle_hold_on else R.string.handle_hold_gestures_only))
        handleHoldRow.isChecked = handleHold.isEnabled
        notificationsRow.text = notificationsRow.headedLines(getString(R.string.notifications_in_launcher), getString(R.string.notifications_in_launcher_summary))
        notificationsRow.isChecked = launcherNotifications.isEnabled
    }

    private fun section(onClick: () -> Unit) = InkButton(this).apply {
        isBordered = false
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
        setOnClickListener { onClick() }
    }


    private fun dp(value: Float) = (value * resources.displayMetrics.density).roundToInt()

    private companion object {
        const val PADDING_DP = 16f
    }
}
