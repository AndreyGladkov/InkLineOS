package io.github.andreygladkov.inklineos.settings.offline

import java.time.LocalDateTime

/**
 * A mode entered by hand outside the schedule has no [leavesAt]. [scheduleSkippedUntil] is the end
 * of a scheduled period the user left early.
 */
data class OfflineState(
    val on: Boolean = false,
    val leavesAt: LocalDateTime? = null,
    val scheduleSkippedUntil: LocalDateTime? = null,
)

enum class NetworkCommand { TURN_OFF, TURN_ON }

data class Transition(val state: OfflineState, val command: NetworkCommand? = null)

/**
 * The mode turns off mobile data, and Wi-Fi unless the user leaves Wi-Fi out of it. Leaving it turns on the Wi-Fi it
 * turned off whether or not it was on before, and mobile data as [DataOnLeaving] says. The mode does not hold the
 * network off: turning on by hand a switch it turned off ends it.
 */
class OfflineMode(private val schedule: Schedule) {
    fun onScheduleTick(state: OfflineState, now: LocalDateTime): Transition {
        val period = schedule.periodAt(now)
        val skippedUntil = state.scheduleSkippedUntil?.takeIf { now < it }
        val current = state.copy(scheduleSkippedUntil = skippedUntil)
        return when {
            period == null && current.on && current.leavesAt != null ->
                Transition(OfflineState(scheduleSkippedUntil = skippedUntil), NetworkCommand.TURN_ON)
            period == null || skippedUntil != null -> Transition(current)
            current.on -> Transition(current.copy(leavesAt = period.end))
            else -> Transition(current.copy(on = true, leavesAt = period.end), NetworkCommand.TURN_OFF)
        }
    }

    fun onUserToggle(state: OfflineState, now: LocalDateTime): Transition {
        if (state.on) return leave(now)
        return Transition(OfflineState(on = true, leavesAt = schedule.periodAt(now)?.end), NetworkCommand.TURN_OFF)
    }

    fun onNetworkTurnedOnByUser(state: OfflineState, now: LocalDateTime): Transition =
        if (state.on) Transition(OfflineState(scheduleSkippedUntil = schedule.periodAt(now)?.end)) else Transition(state)

    fun nextTick(state: OfflineState, now: LocalDateTime): LocalDateTime? =
        listOfNotNull(schedule.nextChange(now), state.scheduleSkippedUntil?.takeIf { it > now }).minOrNull()

    private fun leave(now: LocalDateTime) =
        Transition(OfflineState(scheduleSkippedUntil = schedule.periodAt(now)?.end), NetworkCommand.TURN_ON)
}
