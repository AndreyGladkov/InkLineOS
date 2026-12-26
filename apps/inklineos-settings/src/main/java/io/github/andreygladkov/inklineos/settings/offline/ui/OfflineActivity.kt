package io.github.andreygladkov.inklineos.settings.offline.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import io.github.andreygladkov.ink.eink.InkStyle
import io.github.andreygladkov.ink.ui.DatePatterns
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.ink.ui.InkChoiceRow
import io.github.andreygladkov.ink.ui.InkHeader
import io.github.andreygladkov.ink.ui.InkTextView
import io.github.andreygladkov.ink.ui.InkWindow
import io.github.andreygladkov.ink.ui.addSection
import io.github.andreygladkov.inklineos.settings.R
import io.github.andreygladkov.inklineos.settings.offline.DataOnLeaving
import io.github.andreygladkov.inklineos.settings.offline.OfflineInterval
import io.github.andreygladkov.inklineos.settings.offline.offlineController
import io.github.andreygladkov.inklineos.settings.offline.widget.ResourceWords
import io.github.andreygladkov.inklineos.settings.ui.SwitchRow
import io.github.andreygladkov.inklineos.settings.ui.flushRowParams
import io.github.andreygladkov.inklineos.settings.ui.headedLines
import kotlin.math.roundToInt

class OfflineActivity : Activity() {
    private val controller get() = offlineController
    private val handler = Handler(Looper.getMainLooper())
    private val minuteTick = Runnable { showStatus() }
    private val onChange = { show() }
    private lateinit var status: SwitchRow
    private lateinit var details: InkTextView
    private lateinit var intervals: LinearLayout
    private lateinit var wifi: SwitchRow
    private lateinit var location: SwitchRow
    private lateinit var bluetooth: SwitchRow

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        InkWindow.setContent(this, LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(InkHeader.of(this@OfflineActivity, getString(R.string.offline), if (intent.getBooleanExtra(EXTRA_FROM_SETTINGS, false)) ::finish else null))
            addView(ScrollView(this@OfflineActivity).apply {
                isVerticalScrollBarEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER
                addView(body())
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        })
    }

    override fun onResume() {
        super.onResume()
        controller.addListener(onChange)
        show()
    }

    override fun onPause() {
        controller.removeListener(onChange)
        handler.removeCallbacks(minuteTick)
        super.onPause()
    }

    private fun body() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        val padding = dp(PADDING_DP)
        setPadding(padding, padding, padding, padding)
        status = SwitchRow(this@OfflineActivity).apply {
            textScale = InkStyle.DISPLAY_SCALE
            isBold = true
            setOnClickListener { controller.toggle() }
        }
        addView(status, flushRowParams(this@OfflineActivity))
        details = InkTextView(this@OfflineActivity)
        addView(details, wide())
        addSection(getString(R.string.mode_settings))
        wifi = SwitchRow(this@OfflineActivity).apply {
            setOnClickListener { controller.settings = controller.settings.copy(turnsOffWifi = !controller.settings.turnsOffWifi) }
        }
        addView(wifi, flushRowParams(this@OfflineActivity).apply { topMargin = dp(GAP_DP) })
        location = SwitchRow(this@OfflineActivity).apply {
            setOnClickListener { controller.settings = controller.settings.copy(turnsOffLocation = !controller.settings.turnsOffLocation) }
        }
        addView(location, flushRowParams(this@OfflineActivity).apply { topMargin = dp(GAP_DP) })
        bluetooth = SwitchRow(this@OfflineActivity).apply { setOnClickListener { toggleBluetooth() } }
        addView(bluetooth, flushRowParams(this@OfflineActivity).apply { topMargin = dp(GAP_DP) })
        addView(InkChoiceRow(
            this@OfflineActivity,
            getString(R.string.data_on_leaving),
            listOf(
                DataOnLeaving.TURN_ON to getString(R.string.data_on_leaving_turn_on),
                DataOnLeaving.AS_BEFORE to getString(R.string.data_on_leaving_as_before),
                DataOnLeaving.LEAVE_OFF to getString(R.string.data_on_leaving_leave_off),
            ),
            controller.settings.dataOnLeaving,
        ) { controller.settings = controller.settings.copy(dataOnLeaving = it) }, wide())
        addSection(getString(R.string.schedule))
        intervals = LinearLayout(this@OfflineActivity).apply { orientation = LinearLayout.VERTICAL }
        addView(intervals, wide())
        addView(InkButton(this@OfflineActivity).apply {
            setText(R.string.add_interval)
            icon = R.drawable.ic_add
            iconPosition = InkButton.IconPosition.START
            setOnClickListener { startActivity(IntervalEditActivity.create(this@OfflineActivity)) }
        }, wide().apply { topMargin = dp(GAP_DP) })
    }

    private fun show() {
        showStatus()
        showSettings()
        showIntervals(controller.intervals)
    }

    private fun showStatus() {
        val content = controller.widgetContent()
        val words = ResourceWords(this)
        status.setTextIfChanged(content.title(words))
        status.isChecked = !content.modeOn
        details.setTextIfChanged(content.details(words).joinToString("\n"))
        handler.removeCallbacks(minuteTick)
        if (content.online) handler.postDelayed(minuteTick, MINUTE_MS - content.onlineToday.toMillis() % MINUTE_MS)
    }

    private fun showSettings() {
        val settings = controller.settings
        wifi.text = wifi.headedLines(getString(R.string.turns_off_wifi), getString(R.string.turned_back_on_summary))
        wifi.isChecked = settings.turnsOffWifi
        location.text = location.headedLines(getString(R.string.turns_off_location), getString(R.string.turned_back_on_summary))
        location.isChecked = settings.turnsOffLocation
        bluetooth.text = bluetooth.headedLines(getString(R.string.turns_off_bluetooth), getString(R.string.turned_back_on_summary))
        bluetooth.isChecked = settings.turnsOffBluetooth
    }

    private fun toggleBluetooth() {
        val turnsOff = !controller.settings.turnsOffBluetooth
        if (turnsOff && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), REQUEST_BLUETOOTH)
        } else {
            controller.settings = controller.settings.copy(turnsOffBluetooth = turnsOff)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        if (requestCode == REQUEST_BLUETOOTH && grantResults.firstOrNull() == PERMISSION_GRANTED) {
            controller.settings = controller.settings.copy(turnsOffBluetooth = true)
        }
    }

    private fun showIntervals(list: List<OfflineInterval>) {
        intervals.removeAllViews()
        if (list.isEmpty()) {
            intervals.addView(InkTextView(this).apply {
                setText(R.string.no_intervals)
                textScale = InkStyle.SECONDARY_SCALE
                setPadding(0, dp(GAP_DP), 0, 0)
            }, wide())
            return
        }
        val time = DatePatterns.time(this)
        val days = DayLabels(this)
        list.forEachIndexed { index, interval ->
            intervals.addView(InkButton(this).apply {
                isBordered = false
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                val range = getString(R.string.interval_range, time.format(interval.start), time.format(interval.end))
                text = if (interval.name.isEmpty()) headedLines(range, days.days(interval.days)) else headedLines(interval.name, "$range · ${days.days(interval.days)}")
                setOnClickListener { startActivity(IntervalEditActivity.edit(this@OfflineActivity, index)) }
            }, flushRowParams(this))
        }
    }

    private fun InkTextView.setTextIfChanged(value: String) {
        if (text.toString() != value) text = value
    }

    private fun wide() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

    private fun dp(value: Float) = (value * resources.displayMetrics.density).roundToInt()

    companion object {
        private const val EXTRA_FROM_SETTINGS = "from_settings"
        private const val PADDING_DP = 16f
        private const val GAP_DP = 8f
        private const val MINUTE_MS = 60_000L
        private const val REQUEST_BLUETOOTH = 1

        fun fromSettings(context: Context): Intent = Intent(context, OfflineActivity::class.java).putExtra(EXTRA_FROM_SETTINGS, true)

        // The launcher's own intent: the system then brings the screen's task forward instead of stacking another
        // screen on it, which it does for any intent that differs from the one the task was started with.
        fun standalone(context: Context): Intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClass(context, OfflineActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    }
}
