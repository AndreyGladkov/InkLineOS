package io.github.andreygladkov.inklineos.settings.offline

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class OfflineInterval(
    val start: LocalTime,
    val end: LocalTime,
    val days: Set<DayOfWeek>,
    val name: String = "",
) {
    init {
        require(start != end) { "An interval cannot start and end at the same time" }
        require(days.isNotEmpty()) { "An interval needs at least one day" }
    }

    val crossesMidnight: Boolean get() = end < start

    fun occurrenceOn(date: LocalDate): Period? {
        if (date.dayOfWeek !in days) return null
        val endDate = if (crossesMidnight) date.plusDays(1) else date
        return Period(date.atTime(start), endDate.atTime(end))
    }
}

data class Period(val start: LocalDateTime, val end: LocalDateTime) {
    operator fun contains(time: LocalDateTime): Boolean = time >= start && time < end
}

/** Overlapping and touching intervals make one period. */
class Schedule(val intervals: List<OfflineInterval>) {
    fun periodAt(time: LocalDateTime): Period? = periodsAround(time).firstOrNull { time in it }

    fun nextChange(time: LocalDateTime): LocalDateTime? = periodAt(time)?.end ?: nextStart(time)

    fun nextStart(time: LocalDateTime): LocalDateTime? = periodsAround(time).firstOrNull { it.start > time }?.start

    private fun periodsAround(time: LocalDateTime): List<Period> {
        val today = time.toLocalDate()
        val occurrences = (-1L..DAYS_AHEAD).flatMap { offset ->
            val date = today.plusDays(offset)
            intervals.mapNotNull { it.occurrenceOn(date) }
        }
        return merge(occurrences)
    }

    private fun merge(occurrences: List<Period>): List<Period> =
        occurrences.sortedBy { it.start }.fold(mutableListOf()) { merged, next ->
            val last = merged.lastOrNull()
            if (last != null && next.start <= last.end) {
                merged[merged.lastIndex] = last.copy(end = maxOf(last.end, next.end))
            } else {
                merged += next
            }
            merged
        }

    private companion object {
        const val DAYS_AHEAD = 7L
    }
}
