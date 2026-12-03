package io.github.andreygladkov.inklineos.settings.offline.ui

import android.content.Context
import android.icu.util.Calendar
import io.github.andreygladkov.inklineos.settings.R
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

class DayLabels(private val context: Context, private val locale: Locale = context.resources.configuration.locales[0]) {
    // java.time takes the first day of the week from the locale's region, so a bare "ru" starts on Sunday;
    // ICU fills in the likely region (Russia) and starts on Monday, as people expect.
    val week: List<DayOfWeek> = Calendar.getInstance(locale).firstDayOfWeek.let { first ->
        val start = if (first == Calendar.SUNDAY) DayOfWeek.SUNDAY else DayOfWeek.of(first - 1)
        (0L until 7L).map { start.plus(it) }
    }

    fun day(day: DayOfWeek): String = day.getDisplayName(TextStyle.SHORT_STANDALONE, locale).replaceFirstChar { it.titlecase(locale) }

    fun days(days: Set<DayOfWeek>): String = when (days) {
        DayOfWeek.entries.toSet() -> context.getString(R.string.days_every)
        WEEKDAYS -> context.getString(R.string.days_weekdays)
        WEEKEND -> context.getString(R.string.days_weekend)
        else -> week.filter { it in days }.joinToString(", ", transform = ::day)
    }

    private companion object {
        val WEEKEND = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        val WEEKDAYS = DayOfWeek.entries.toSet() - WEEKEND
    }
}
