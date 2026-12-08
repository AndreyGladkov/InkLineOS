package io.github.andreygladkov.inklineos.settings.offline

import java.time.DayOfWeek
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class OfflineModeTest {
    private val night = OfflineInterval(LocalTime.of(23, 0), LocalTime.of(7, 0), DayOfWeek.entries.toSet())
    private val mode = OfflineMode(Schedule(listOf(night)))
    private val nightEnd = at(MONDAY_DATE, 7, 0)

    @Test
    fun `the schedule turns the network off when a period starts`() {
        val transition = mode.onScheduleTick(OfflineState(), at(SUNDAY_DATE, 23, 0))

        assertEquals(Transition(OfflineState(on = true, leavesAt = nightEnd), NetworkCommand.TURN_OFF), transition)
    }

    @Test
    fun `the schedule turns the network on when the period ends`() {
        val transition = mode.onScheduleTick(OfflineState(on = true, leavesAt = nightEnd), nightEnd)

        assertEquals(Transition(OfflineState(), NetworkCommand.TURN_ON), transition)
    }

    @Test
    fun `a tick in the middle of a period changes nothing`() {
        val state = OfflineState(on = true, leavesAt = nightEnd)

        assertEquals(Transition(state), mode.onScheduleTick(state, at(MONDAY_DATE, 3, 0)))
    }

    @Test
    fun `a mode entered by hand outside the schedule stays on`() {
        val entered = mode.onUserToggle(OfflineState(), at(MONDAY_DATE, 12, 0))

        assertEquals(Transition(OfflineState(on = true), NetworkCommand.TURN_OFF), entered)
        assertEquals(Transition(entered.state), mode.onScheduleTick(entered.state, at(MONDAY_DATE, 18, 0)))
    }

    @Test
    fun `a mode entered by hand before a period ends with that period`() {
        val manual = OfflineState(on = true)

        assertEquals(Transition(OfflineState(on = true, leavesAt = nightEnd)), mode.onScheduleTick(manual, at(SUNDAY_DATE, 23, 0)))
    }

    @Test
    fun `leaving by hand during a period keeps the schedule away until it ends`() {
        val left = mode.onUserToggle(OfflineState(on = true, leavesAt = nightEnd), at(MONDAY_DATE, 1, 0))

        assertEquals(Transition(OfflineState(scheduleSkippedUntil = nightEnd), NetworkCommand.TURN_ON), left)
        assertEquals(Transition(left.state), mode.onScheduleTick(left.state, at(MONDAY_DATE, 2, 0)))
    }

    @Test
    fun `the schedule comes back with the next period after a skip`() {
        val skipped = OfflineState(scheduleSkippedUntil = nightEnd)

        assertEquals(Transition(OfflineState()), mode.onScheduleTick(skipped, nightEnd))
        assertEquals(NetworkCommand.TURN_OFF, mode.onScheduleTick(OfflineState(), at(MONDAY_DATE, 23, 0)).command)
    }

    @Test
    fun `entering by hand during a skipped period ends with the period`() {
        val entered = mode.onUserToggle(OfflineState(scheduleSkippedUntil = nightEnd), at(MONDAY_DATE, 3, 0))

        assertEquals(Transition(OfflineState(on = true, leavesAt = nightEnd), NetworkCommand.TURN_OFF), entered)
    }

    @Test
    fun `turning the network on by hand ends the mode without a command`() {
        val transition = mode.onNetworkTurnedOnByUser(OfflineState(on = true, leavesAt = nightEnd), at(MONDAY_DATE, 1, 0))

        assertEquals(Transition(OfflineState(scheduleSkippedUntil = nightEnd)), transition)
    }

    @Test
    fun `turning the network on outside the mode changes nothing`() {
        val state = OfflineState()

        assertEquals(Transition(state), mode.onNetworkTurnedOnByUser(state, at(MONDAY_DATE, 12, 0)))
    }

    @Test
    fun `a removed interval no longer holds the mode`() {
        val withoutSchedule = OfflineMode(Schedule(emptyList()))

        assertEquals(
            Transition(OfflineState(), NetworkCommand.TURN_ON),
            withoutSchedule.onScheduleTick(OfflineState(on = true, leavesAt = nightEnd), at(MONDAY_DATE, 3, 0)),
        )
    }

    @Test
    fun `the next tick is the nearest of the schedule change and the end of a skip`() {
        assertEquals(nightEnd, mode.nextTick(OfflineState(on = true, leavesAt = nightEnd), at(MONDAY_DATE, 1, 0)))
        assertEquals(at(MONDAY_DATE, 23, 0), mode.nextTick(OfflineState(), nightEnd))

        val shortened = OfflineMode(Schedule(listOf(night.copy(end = LocalTime.of(5, 0)))))
        assertEquals(at(MONDAY_DATE, 5, 0), shortened.nextTick(OfflineState(scheduleSkippedUntil = nightEnd), at(MONDAY_DATE, 1, 0)))
    }

    private val partialNight = night.copy(kind = OfflineKind.PARTIAL)
    private val partialMode = OfflineMode(Schedule(listOf(partialNight)))

    @Test
    fun `a partial period leaves the network alone when it starts and ends`() {
        val entered = partialMode.onScheduleTick(OfflineState(), at(SUNDAY_DATE, 23, 0))

        assertEquals(Transition(OfflineState(on = true, kind = OfflineKind.PARTIAL, leavesAt = nightEnd)), entered)
        assertEquals(Transition(OfflineState()), partialMode.onScheduleTick(entered.state, nightEnd))
    }

    @Test
    fun `the mode entered by hand takes the mode's kind`() {
        val mode = OfflineMode(Schedule(listOf(night)), defaultKind = OfflineKind.PARTIAL)

        assertEquals(Transition(OfflineState(on = true, kind = OfflineKind.PARTIAL)), mode.onUserToggle(OfflineState(), at(MONDAY_DATE, 12, 0)))
    }

    @Test
    fun `turning the network on by hand does not end a partial mode`() {
        val partial = OfflineState(on = true, kind = OfflineKind.PARTIAL, leavesAt = nightEnd)

        assertEquals(Transition(partial), partialMode.onNetworkTurnedOnByUser(partial, at(MONDAY_DATE, 1, 0)))
    }

    @Test
    fun `the kind changes at the border of touching intervals`() {
        val morning = OfflineInterval(LocalTime.of(9, 0), LocalTime.of(12, 0), DayOfWeek.entries.toSet(), OfflineKind.FULL)
        val afternoon = OfflineInterval(LocalTime.of(12, 0), LocalTime.of(18, 0), DayOfWeek.entries.toSet(), OfflineKind.PARTIAL)
        val mode = OfflineMode(Schedule(listOf(morning, afternoon)))
        val full = OfflineState(on = true, kind = OfflineKind.FULL, leavesAt = at(MONDAY_DATE, 12, 0))

        val toPartial = mode.onScheduleTick(full, at(MONDAY_DATE, 12, 0))

        assertEquals(Transition(OfflineState(on = true, kind = OfflineKind.PARTIAL, leavesAt = at(MONDAY_DATE, 18, 0)), NetworkCommand.TURN_ON), toPartial)
    }

    @Test
    fun `a partial mode ends when the partial kind becomes unavailable`() {
        val unavailable = OfflineMode(Schedule(listOf(partialNight), partialAvailable = false), partialAvailable = false)
        val partial = OfflineState(on = true, kind = OfflineKind.PARTIAL)

        assertEquals(Transition(OfflineState()), unavailable.onScheduleTick(partial, at(MONDAY_DATE, 1, 0)))
    }

    @Test
    fun `a full period starts right away when a partial mode ends for want of Ink Launcher`() {
        val unavailable = OfflineMode(Schedule(listOf(night), partialAvailable = false), partialAvailable = false)
        val partial = OfflineState(on = true, kind = OfflineKind.PARTIAL)

        assertEquals(
            Transition(OfflineState(on = true, leavesAt = nightEnd), NetworkCommand.TURN_OFF),
            unavailable.onScheduleTick(partial, at(MONDAY_DATE, 1, 0)),
        )
    }
}
