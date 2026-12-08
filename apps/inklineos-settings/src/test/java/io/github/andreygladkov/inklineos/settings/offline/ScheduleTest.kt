package io.github.andreygladkov.inklineos.settings.offline

import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ScheduleTest {
    private val everyDay = DayOfWeek.entries.toSet()
    private val night = OfflineInterval(LocalTime.of(23, 0), LocalTime.of(7, 0), everyDay)
    private val lunchOnWeekdays = OfflineInterval(LocalTime.of(13, 0), LocalTime.of(14, 0), DayOfWeek.entries.toSet() - SATURDAY - SUNDAY)

    @Test
    fun `an interval within a day is active from its start to its end`() {
        val schedule = Schedule(listOf(lunchOnWeekdays))

        assertNull(schedule.periodAt(at(MONDAY_DATE, 12, 59)))
        assertEquals(Period(at(MONDAY_DATE, 13, 0), at(MONDAY_DATE, 14, 0)), schedule.periodAt(at(MONDAY_DATE, 13, 0)))
        assertNull(schedule.periodAt(at(MONDAY_DATE, 14, 0)))
    }

    @Test
    fun `an interval runs only on its days`() {
        val schedule = Schedule(listOf(lunchOnWeekdays))

        assertNull(schedule.periodAt(at(SATURDAY_DATE, 13, 30)))
    }

    @Test
    fun `an interval across midnight belongs to the day it starts on`() {
        val fridayNight = OfflineInterval(LocalTime.of(23, 0), LocalTime.of(7, 0), setOf(FRIDAY))
        val schedule = Schedule(listOf(fridayNight))

        assertEquals(Period(at(FRIDAY_DATE, 23, 0), at(SATURDAY_DATE, 7, 0)), schedule.periodAt(at(SATURDAY_DATE, 6, 0)))
        assertNull(schedule.periodAt(at(SUNDAY_DATE, 6, 0)))
    }

    @Test
    fun `overlapping intervals make one period`() {
        val morning = OfflineInterval(LocalTime.of(6, 0), LocalTime.of(9, 0), everyDay)
        val schedule = Schedule(listOf(night, morning))

        assertEquals(Period(at(SUNDAY_DATE, 23, 0), at(MONDAY_DATE, 9, 0)), schedule.periodAt(at(MONDAY_DATE, 8, 0)))
    }

    @Test
    fun `intervals that touch make one period`() {
        val morning = OfflineInterval(LocalTime.of(7, 0), LocalTime.of(8, 0), everyDay)
        val schedule = Schedule(listOf(night, morning))

        assertEquals(at(MONDAY_DATE, 8, 0), schedule.nextChange(at(MONDAY_DATE, 6, 0)))
    }

    @Test
    fun `the next change is the end of the current period or the start of the next one`() {
        val schedule = Schedule(listOf(night, lunchOnWeekdays))

        assertEquals(at(MONDAY_DATE, 7, 0), schedule.nextChange(at(MONDAY_DATE, 2, 0)))
        assertEquals(at(MONDAY_DATE, 13, 0), schedule.nextChange(at(MONDAY_DATE, 7, 0)))
        assertEquals(at(MONDAY_DATE, 23, 0), schedule.nextChange(at(MONDAY_DATE, 14, 0)))
    }

    @Test
    fun `the next start may be days ahead`() {
        val schedule = Schedule(listOf(OfflineInterval(LocalTime.of(10, 0), LocalTime.of(11, 0), setOf(MONDAY))))

        assertEquals(at(MONDAY_DATE.plusDays(7), 10, 0), schedule.nextChange(at(MONDAY_DATE, 11, 0)))
    }

    @Test
    fun `an empty schedule never changes`() {
        assertNull(Schedule(emptyList()).nextChange(at(MONDAY_DATE, 12, 0)))
    }

    @Test
    fun `an interval needs a length and a day`() {
        assertFailsWith<IllegalArgumentException> { OfflineInterval(LocalTime.NOON, LocalTime.NOON, everyDay) }
        assertFailsWith<IllegalArgumentException> { OfflineInterval(LocalTime.NOON, LocalTime.MIDNIGHT, emptySet()) }
    }

    @Test
    fun `an interval without its own kind takes the mode's kind`() {
        val schedule = Schedule(listOf(night), defaultKind = OfflineKind.PARTIAL)

        assertEquals(OfflineKind.PARTIAL, schedule.periodAt(at(MONDAY_DATE, 1, 0))?.kind)
        assertEquals(OfflineKind.FULL, Schedule(listOf(night.copy(kind = OfflineKind.FULL)), OfflineKind.PARTIAL).periodAt(at(MONDAY_DATE, 1, 0))?.kind)
    }

    @Test
    fun `touching intervals of different kinds change kind at their border`() {
        val morning = OfflineInterval(LocalTime.of(9, 0), LocalTime.of(12, 0), everyDay, OfflineKind.FULL)
        val afternoon = OfflineInterval(LocalTime.of(12, 0), LocalTime.of(18, 0), everyDay, OfflineKind.PARTIAL)
        val schedule = Schedule(listOf(morning, afternoon))

        assertEquals(Period(at(MONDAY_DATE, 9, 0), at(MONDAY_DATE, 12, 0), OfflineKind.FULL), schedule.periodAt(at(MONDAY_DATE, 10, 0)))
        assertEquals(Period(at(MONDAY_DATE, 12, 0), at(MONDAY_DATE, 18, 0), OfflineKind.PARTIAL), schedule.periodAt(at(MONDAY_DATE, 12, 0)))
        assertEquals(at(MONDAY_DATE, 12, 0), schedule.nextChange(at(MONDAY_DATE, 10, 0)))
    }

    @Test
    fun `where intervals of different kinds overlap the full kind wins`() {
        val morning = OfflineInterval(LocalTime.of(9, 0), LocalTime.of(12, 0), everyDay, OfflineKind.PARTIAL)
        val midday = OfflineInterval(LocalTime.of(11, 0), LocalTime.of(14, 0), everyDay, OfflineKind.FULL)

        assertEquals(
            Period(at(MONDAY_DATE, 9, 0), at(MONDAY_DATE, 14, 0), OfflineKind.FULL),
            Schedule(listOf(morning, midday)).periodAt(at(MONDAY_DATE, 10, 0)),
        )
    }

    @Test
    fun `partial intervals are left out while the partial kind is unavailable`() {
        val partialNight = night.copy(kind = OfflineKind.PARTIAL)
        val schedule = Schedule(listOf(partialNight, lunchOnWeekdays), partialAvailable = false)

        assertNull(schedule.periodAt(at(MONDAY_DATE, 1, 0)))
        assertEquals(at(MONDAY_DATE, 13, 0), schedule.nextStart(at(MONDAY_DATE, 1, 0)))
    }
}
