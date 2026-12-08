package io.github.andreygladkov.inklineos.settings.offline

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class OfflineKind { FULL, PARTIAL }

/** An interval without its own [kind] follows the kind chosen for the whole mode. */
data class OfflineInterval(
    val start: LocalTime,
    val end: LocalTime,
    val days: Set<DayOfWeek>,
    val kind: OfflineKind? = null,
    val name: String = "",
) {
    init {
        require(start != end) { "An interval cannot start and end at the same time" }
        require(days.isNotEmpty()) { "An interval needs at least one day" }
    }

    val crossesMidnight: Boolean get() = end < start

    fun occurrenceOn(date: LocalDate, kind: OfflineKind): Period? {
        if (date.dayOfWeek !in days) return null
        val endDate = if (crossesMidnight) date.plusDays(1) else date
        return Period(date.atTime(start), endDate.atTime(end), kind)
    }
}

data class Period(val start: LocalDateTime, val end: LocalDateTime, val kind: OfflineKind = OfflineKind.FULL) {
    operator fun contains(time: LocalDateTime): Boolean = time >= start && time < end
}

/**
 * Intervals of the partial kind are left out while [partialAvailable] is false. Where intervals overlap,
 * the full kind wins, as the stricter one; touching intervals of different kinds stay apart, so the
 * kind changes at their border.
 */
class Schedule(
    val intervals: List<OfflineInterval>,
    private val defaultKind: OfflineKind = OfflineKind.FULL,
    private val partialAvailable: Boolean = true,
) {
    fun periodAt(time: LocalDateTime): Period? = periodsAround(time).firstOrNull { time in it }

    fun nextChange(time: LocalDateTime): LocalDateTime? = periodAt(time)?.end ?: nextStart(time)

    fun nextStart(time: LocalDateTime): LocalDateTime? = periodsAround(time).firstOrNull { it.start > time }?.start

    private fun periodsAround(time: LocalDateTime): List<Period> {
        val today = time.toLocalDate()
        val occurrences = (-1L..DAYS_AHEAD).flatMap { offset ->
            val date = today.plusDays(offset)
            intervals.mapNotNull { interval ->
                val kind = interval.kind ?: defaultKind
                if (kind == OfflineKind.PARTIAL && !partialAvailable) null else interval.occurrenceOn(date, kind)
            }
        }
        return merge(occurrences)
    }

    private fun merge(occurrences: List<Period>): List<Period> =
        occurrences.sortedBy { it.start }.fold(mutableListOf()) { merged, next ->
            val last = merged.lastOrNull()
            if (last != null && (next.start < last.end || next.start == last.end && next.kind == last.kind)) {
                val kind = if (OfflineKind.FULL in setOf(last.kind, next.kind)) OfflineKind.FULL else OfflineKind.PARTIAL
                merged[merged.lastIndex] = last.copy(end = maxOf(last.end, next.end), kind = kind)
            } else {
                merged += next
            }
            merged
        }

    private companion object {
        const val DAYS_AHEAD = 7L
    }
}
