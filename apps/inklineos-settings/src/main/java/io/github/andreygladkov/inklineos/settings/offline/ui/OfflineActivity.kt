package io.github.andreygladkov.inklineos.settings.offline.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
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
import io.github.andreygladkov.ink.ui.InkHeader
import io.github.andreygladkov.ink.ui.InkTextView
import io.github.andreygladkov.ink.ui.InkWindow
import io.github.andreygladkov.ink.ui.addSection
import io.github.andreygladkov.ink.ui.twoLines
import io.github.andreygladkov.inklineos.settings.R
import io.github.andreygladkov.inklineos.settings.offline.OfflineInterval
import io.github.andreygladkov.inklineos.settings.offline.offlineController
import io.github.andreygladkov.inklineos.settings.offline.widget.ResourceWords
import kotlin.math.roundToInt

class OfflineActivity : Activity() {
    private val controller get() = offlineController
    private val handler = Handler(Looper.getMainLooper())
    private val minuteTick = Runnable { showStatus() }
    private val onChange = { show() }
    private lateinit var status: InkTextView
    private lateinit var details: InkTextView
    private lateinit var toggle: InkButton
    private lateinit var intervals: LinearLayout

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
        status = InkTextView(this@OfflineActivity).apply {
            textScale = InkStyle.DISPLAY_SCALE
            isBold = true
        }
        addView(status, wide())
        details = InkTextView(this@OfflineActivity)
        addView(details, wide())
        toggle = InkButton(this@OfflineActivity).apply { setOnClickListener { controller.toggle() } }
        addView(toggle, wide().apply { topMargin = dp(GAP_DP) })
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
        toggle.setText(if (controller.widgetContent().modeOn) R.string.go_online else R.string.go_offline)
        showIntervals(controller.intervals)
    }

    private fun showStatus() {
        val content = controller.widgetContent()
        val words = ResourceWords(this)
        status.setTextIfChanged(content.title(words))
        details.setTextIfChanged(content.details(words).joinToString("\n"))
        handler.removeCallbacks(minuteTick)
        if (content.online) handler.postDelayed(minuteTick, MINUTE_MS - content.onlineToday.toMillis() % MINUTE_MS)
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
                text = twoLines(getString(R.string.interval_range, time.format(interval.start), time.format(interval.end)), days.days(interval.days))
                setOnClickListener { startActivity(IntervalEditActivity.edit(this@OfflineActivity, index)) }
            }, wide())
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

        fun fromSettings(context: Context): Intent = Intent(context, OfflineActivity::class.java).putExtra(EXTRA_FROM_SETTINGS, true)
    }
}
