package io.github.andreygladkov.inklineos.settings.offline

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class TimeToday(val date: LocalDate, val counted: Duration = Duration.ZERO, val since: Instant? = null) {
    fun total(now: Instant, zone: ZoneId): Duration {
        val day = rolledTo(now, zone)
        return day.counted + (day.since?.let { stretch(it, now) } ?: Duration.ZERO)
    }

    fun isRunning(now: Instant, zone: ZoneId): Boolean = rolledTo(now, zone).since != null

    fun update(running: Boolean, now: Instant, zone: ZoneId): TimeToday {
        val day = rolledTo(now, zone)
        return when {
            running && day.since == null -> day.copy(since = now)
            !running && day.since != null -> TimeToday(day.date, day.counted + stretch(day.since, now))
            else -> day
        }
    }

    private fun rolledTo(now: Instant, zone: ZoneId): TimeToday {
        val today = now.atZone(zone).toLocalDate()
        if (today == date) return this
        val midnight = today.atStartOfDay(zone).toInstant()
        return TimeToday(today, since = since?.let { maxOf(it, midnight) })
    }

    private fun stretch(from: Instant, to: Instant): Duration =
        Duration.between(from, to).takeUnless { it.isNegative } ?: Duration.ZERO

    companion object {
        fun startingAt(now: Instant, zone: ZoneId) = TimeToday(now.atZone(zone).toLocalDate())
    }
}

data class DayTime(val online: Duration, val onlineRunning: Boolean, val modeOn: Duration, val modeOnRunning: Boolean)
