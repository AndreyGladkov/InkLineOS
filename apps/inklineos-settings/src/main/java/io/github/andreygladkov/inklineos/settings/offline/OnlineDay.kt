package io.github.andreygladkov.inklineos.settings.offline

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class OnlineDay(val date: LocalDate, val counted: Duration = Duration.ZERO, val onlineSince: Instant? = null) {
    fun total(now: Instant, zone: ZoneId): Duration {
        val day = rolledTo(now, zone)
        return day.counted + (day.onlineSince?.let { stretch(it, now) } ?: Duration.ZERO)
    }

    fun update(online: Boolean, now: Instant, zone: ZoneId): OnlineDay {
        val day = rolledTo(now, zone)
        return when {
            online && day.onlineSince == null -> day.copy(onlineSince = now)
            !online && day.onlineSince != null -> OnlineDay(day.date, day.counted + stretch(day.onlineSince, now))
            else -> day
        }
    }

    private fun rolledTo(now: Instant, zone: ZoneId): OnlineDay {
        val today = now.atZone(zone).toLocalDate()
        if (today == date) return this
        val midnight = today.atStartOfDay(zone).toInstant()
        return OnlineDay(today, onlineSince = onlineSince?.let { maxOf(it, midnight) })
    }

    private fun stretch(from: Instant, to: Instant): Duration =
        Duration.between(from, to).takeUnless { it.isNegative } ?: Duration.ZERO

    companion object {
        fun startingAt(now: Instant, zone: ZoneId) = OnlineDay(now.atZone(zone).toLocalDate())
    }
}
