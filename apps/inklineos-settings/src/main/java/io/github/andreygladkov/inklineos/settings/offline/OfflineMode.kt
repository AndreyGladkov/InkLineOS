package io.github.andreygladkov.inklineos.settings.offline

import java.time.LocalDateTime

/**
 * A mode entered by hand outside the schedule has no [leavesAt]. [scheduleSkippedUntil] is the end
 * of a scheduled period the user left early.
 */
data class OfflineState(
    val on: Boolean = false,
    val kind: OfflineKind = OfflineKind.FULL,
    val leavesAt: LocalDateTime? = null,
    val scheduleSkippedUntil: LocalDateTime? = null,
)

enum class NetworkCommand { TURN_OFF, TURN_ON }

data class Transition(val state: OfflineState, val command: NetworkCommand? = null)

/**
 * The full kind turns off Wi-Fi and mobile data; the partial kind leaves them alone and only cuts the
 * drifting apps off, which the controller derives from the state. Leaving the full kind turns on both
 * Wi-Fi and mobile data rather than bringing back what was on before, and the mode does not hold the
 * network off: turning either on by hand ends it.
 *
 * [defaultKind] is the kind for the mode entered by hand and for intervals without their own kind.
 * While [partialAvailable] is false the partial kind cannot run: the caller passes the full kind as
 * [defaultKind], intervals of the partial kind do not start and a running partial mode ends.
 */
class OfflineMode(
    private val schedule: Schedule,
    private val defaultKind: OfflineKind = OfflineKind.FULL,
    private val partialAvailable: Boolean = true,
) {
    fun onScheduleTick(state: OfflineState, now: LocalDateTime): Transition {
        if (state.on && state.kind == OfflineKind.PARTIAL && !partialAvailable) {
            return onScheduleTick(OfflineState(scheduleSkippedUntil = state.scheduleSkippedUntil), now)
        }
        val period = schedule.periodAt(now)
        val skippedUntil = state.scheduleSkippedUntil?.takeIf { now < it }
        val current = state.copy(scheduleSkippedUntil = skippedUntil)
        return when {
            period == null && current.on && current.leavesAt != null ->
                Transition(OfflineState(scheduleSkippedUntil = skippedUntil), leaving(current.kind))
            period == null || skippedUntil != null -> Transition(current)
            current.on && current.leavesAt != null && current.kind != period.kind ->
                Transition(current.copy(kind = period.kind, leavesAt = period.end), switching(period.kind))
            current.on -> Transition(current.copy(leavesAt = period.end))
            else -> Transition(current.copy(on = true, kind = period.kind, leavesAt = period.end), entering(period.kind))
        }
    }

    fun onUserToggle(state: OfflineState, now: LocalDateTime): Transition {
        if (state.on) return leave(state, now)
        val period = schedule.periodAt(now)
        val kind = period?.kind ?: defaultKind
        return Transition(OfflineState(on = true, kind = kind, leavesAt = period?.end), entering(kind))
    }

    fun onNetworkTurnedOnByUser(state: OfflineState, now: LocalDateTime): Transition =
        if (state.on && state.kind == OfflineKind.FULL) {
            Transition(OfflineState(scheduleSkippedUntil = schedule.periodAt(now)?.end))
        } else {
            Transition(state)
        }

    fun nextTick(state: OfflineState, now: LocalDateTime): LocalDateTime? =
        listOfNotNull(schedule.nextChange(now), state.scheduleSkippedUntil?.takeIf { it > now }).minOrNull()

    private fun leave(state: OfflineState, now: LocalDateTime) =
        Transition(OfflineState(scheduleSkippedUntil = schedule.periodAt(now)?.end), leaving(state.kind))

    private fun entering(kind: OfflineKind) = if (kind == OfflineKind.FULL) NetworkCommand.TURN_OFF else null

    private fun leaving(kind: OfflineKind) = if (kind == OfflineKind.FULL) NetworkCommand.TURN_ON else null

    private fun switching(to: OfflineKind) = if (to == OfflineKind.FULL) NetworkCommand.TURN_OFF else NetworkCommand.TURN_ON
}
