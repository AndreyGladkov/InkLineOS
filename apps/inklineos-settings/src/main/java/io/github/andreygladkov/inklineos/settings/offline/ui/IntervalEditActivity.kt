package io.github.andreygladkov.inklineos.settings.offline.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.core.widget.doAfterTextChanged
import io.github.andreygladkov.ink.eink.InkStyle
import io.github.andreygladkov.ink.ui.AutosaveActivity
import io.github.andreygladkov.ink.ui.DatePatterns
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.ink.ui.InkButtonRow
import io.github.andreygladkov.ink.ui.InkEditText
import io.github.andreygladkov.ink.ui.InkHeader
import io.github.andreygladkov.ink.ui.InkTextView
import io.github.andreygladkov.ink.ui.InkTimeActivity
import io.github.andreygladkov.ink.ui.InkWindow
import io.github.andreygladkov.ink.ui.addSection
import io.github.andreygladkov.ink.ui.confirmBeforeAction
import io.github.andreygladkov.inklineos.settings.R
import io.github.andreygladkov.inklineos.settings.offline.OfflineInterval
import io.github.andreygladkov.inklineos.settings.offline.OfflineKind
import io.github.andreygladkov.inklineos.settings.offline.offlineController
import java.time.DayOfWeek
import java.time.LocalTime
import kotlin.math.roundToInt

class IntervalEditActivity : AutosaveActivity() {
    private val controller get() = offlineController
    private var index: Int? = null
    private var start = DEFAULT_START
    private var end = DEFAULT_END
    private var days = DayOfWeek.entries.toSet()
    private var kind: OfflineKind? = null
    private var name = ""
    private lateinit var kindChoice: KindChoice
    private lateinit var opened: List<Any?>
    private lateinit var startButton: InkButton
    private lateinit var endButton: InkButton
    private lateinit var nextDay: InkTextView
    private lateinit var error: InkTextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        index = intent.getIntExtra(EXTRA_INDEX, -1).takeIf { it >= 0 && it < controller.intervals.size }
        index?.let { controller.intervals[it] }?.let { existing ->
            start = existing.start
            end = existing.end
            days = existing.days
            kind = existing.kind
            name = existing.name
        }
        opened = shown()
        savedInstanceState?.let { saved ->
            start = LocalTime.ofSecondOfDay(saved.getLong(STATE_START))
            end = LocalTime.ofSecondOfDay(saved.getLong(STATE_END))
            days = saved.getIntArray(STATE_DAYS)!!.map(DayOfWeek::of).toSet()
            kind = saved.getString(STATE_KIND)?.let(OfflineKind::valueOf)
            name = saved.getString(STATE_NAME).orEmpty()
        }
        InkWindow.setContent(this, LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(header())
            addView(ScrollView(this@IntervalEditActivity).apply {
                isVerticalScrollBarEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER
                addView(body())
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        })
        showTimes()
        showKind()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(STATE_START, start.toSecondOfDay().toLong())
        outState.putLong(STATE_END, end.toSecondOfDay().toLong())
        outState.putIntArray(STATE_DAYS, days.map { it.value }.toIntArray())
        outState.putString(STATE_KIND, kind?.name)
        outState.putString(STATE_NAME, name)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        val chosen = InkTimeActivity.chosen(data).takeIf { resultCode == RESULT_OK } ?: return
        when (requestCode) {
            REQUEST_START -> start = chosen
            REQUEST_END -> end = chosen
        }
        showTimes()
    }

    private fun header() = InkHeader.of(this, getString(if (index == null) R.string.new_interval else R.string.interval), ::leave)

    private fun body() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        val padding = dp(PADDING_DP)
        setPadding(padding, 0, padding, padding)
        addSection(getString(R.string.interval_name))
        addView(InkEditText(this@IntervalEditActivity).apply {
            isBordered = true
            setText(name)
            hint = getString(R.string.interval_name_hint)
            imeOptions = EditorInfo.IME_ACTION_DONE or EditorInfo.IME_FLAG_NO_EXTRACT_UI
            doAfterTextChanged { name = it.toString() }
        }, wide().apply { topMargin = dp(GAP_DP) })
        addSection(getString(R.string.interval_start))
        startButton = timeButton(R.string.interval_start, REQUEST_START) { start }
        addView(startButton, wide().apply { topMargin = dp(GAP_DP) })
        addSection(getString(R.string.interval_end))
        endButton = timeButton(R.string.interval_end, REQUEST_END) { end }
        addView(endButton, wide().apply { topMargin = dp(GAP_DP) })
        nextDay = InkTextView(this@IntervalEditActivity).apply {
            setText(R.string.interval_next_day)
            textScale = InkStyle.SECONDARY_SCALE
        }
        addView(nextDay, wide())
        addSection(getString(R.string.interval_days))
        addView(dayButtons(), wide().apply { topMargin = dp(GAP_DP) })
        addSection(getString(R.string.interval_kind))
        kindChoice = KindChoice(this@IntervalEditActivity, listOf(null, OfflineKind.FULL, OfflineKind.PARTIAL)) { picked ->
            kind = picked
            showKind()
        }
        addView(kindChoice.row, wide().apply { topMargin = dp(GAP_DP) })
        addView(kindChoice.note, wide())
        error = InkTextView(this@IntervalEditActivity).apply {
            textScale = InkStyle.SECONDARY_SCALE
            isBold = true
            visibility = View.GONE
        }
        addView(error, wide().apply { topMargin = dp(GAP_DP) })
        index?.let { existing ->
            addView(InkButton(this@IntervalEditActivity).apply {
                setText(R.string.delete)
                icon = R.drawable.ic_delete
                iconPosition = InkButton.IconPosition.START
                confirmBeforeAction(R.string.delete_confirm) {
                    controller.deleteInterval(existing)
                    finish()
                }
            }, wide().apply { topMargin = dp(SECTION_GAP_DP) })
        }
    }

    private fun timeButton(title: Int, request: Int, current: () -> LocalTime) = InkButton(this).apply {
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
        setOnClickListener {
            @Suppress("DEPRECATION")
            startActivityForResult(InkTimeActivity.intent(this@IntervalEditActivity, getString(title), current()), request)
        }
    }

    private fun dayButtons(): View {
        val labels = DayLabels(this)
        val row = InkButtonRow(this, dp(DAY_GAP_DP), InkStyle.SECONDARY_SCALE)
        labels.week.forEach { day ->
            row.addButton(InkButton(this).apply {
                text = labels.day(day)
                setPadding(0, paddingTop, 0, paddingBottom)
                isSelected = day in days
                setOnClickListener {
                    days = if (day in days) days - day else days + day
                    isSelected = day in days
                }
            })
        }
        return row
    }

    private fun showTimes() {
        val format = DatePatterns.time(this)
        startButton.text = format.format(start)
        endButton.text = format.format(end)
        nextDay.visibility = if (end < start) View.VISIBLE else View.GONE
    }

    private fun showKind() {
        val summary = when (kind) {
            null -> null
            OfflineKind.FULL -> R.string.kind_full_summary
            OfflineKind.PARTIAL -> R.string.kind_partial_summary
        }
        kindChoice.show(kind, controller.partialAvailability, summary?.let(::getString))
    }

    override fun save(): Boolean {
        if (shown() == opened) return true
        val problem = when {
            start == end -> R.string.interval_error_empty
            days.isEmpty() -> R.string.interval_error_days
            else -> null
        }
        if (problem != null) {
            error.setText(problem)
            error.visibility = View.VISIBLE
            return false
        }
        controller.saveInterval(index, OfflineInterval(start, end, days, kind, name.trim()))
        return true
    }

    override fun shown() = listOf(start, end, days, kind, name.trim())

    private fun wide() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

    private fun dp(value: Float) = (value * resources.displayMetrics.density).roundToInt()

    companion object {
        private const val EXTRA_INDEX = "index"
        private const val STATE_START = "start"
        private const val STATE_END = "end"
        private const val STATE_DAYS = "days"
        private const val STATE_KIND = "kind"
        private const val STATE_NAME = "name"
        private const val REQUEST_START = 1
        private const val REQUEST_END = 2
        private const val PADDING_DP = 16f
        private const val GAP_DP = 8f
        private const val DAY_GAP_DP = 4f
        private const val SECTION_GAP_DP = 24f
        private val DEFAULT_START = LocalTime.of(23, 0)
        private val DEFAULT_END = LocalTime.of(7, 0)

        fun create(context: Context) = Intent(context, IntervalEditActivity::class.java)

        fun edit(context: Context, index: Int) = Intent(context, IntervalEditActivity::class.java).putExtra(EXTRA_INDEX, index)
    }
}
