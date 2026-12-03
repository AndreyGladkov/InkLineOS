package io.github.andreygladkov.inklineos.settings.offline

import io.github.andreygladkov.inklineos.settings.offline.widget.WidgetContent
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

/** Lives on the main thread for as long as the persistent process does. */
class OfflineController(
    private val store: OfflineStore,
    private val network: AndroidNetwork,
    private val alarm: ScheduleAlarm,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    private var switches = network.switches
    private val listeners = mutableListOf<() -> Unit>()

    val intervals: List<OfflineInterval> get() = store.schedule.intervals

    val isOn: Boolean get() = store.state.on

    fun start() {
        network.listen(::onNetworkChanged)
        recordOnline()
        onScheduleTick()
    }

    fun addListener(listener: () -> Unit) {
        listeners += listener
    }

    fun removeListener(listener: () -> Unit) {
        listeners -= listener
    }

    fun toggle() = apply(mode().onUserToggle(store.state, now()))

    fun onScheduleTick() = apply(mode().onScheduleTick(store.state, now()))

    fun saveInterval(index: Int?, interval: OfflineInterval) {
        val current = intervals
        store.schedule = Schedule(if (index == null) current + interval else current.mapIndexed { i, old -> if (i == index) interval else old })
        onScheduleTick()
    }

    fun deleteInterval(index: Int) {
        store.schedule = Schedule(intervals.filterIndexed { i, _ -> i != index })
        onScheduleTick()
    }

    fun widgetContent(): WidgetContent {
        val state = store.state
        return WidgetContent(
            today = today(),
            modeOn = state.on,
            online = switches.online,
            leavesAt = state.leavesAt,
            onlineToday = store.onlineDay(today()).total(Instant.now(clock), clock.zone),
            nextOfflineAt = store.schedule.nextStart(now()),
        )
    }

    fun onShutdown() {
        store.saveOnlineDay(store.onlineDay(today()).update(false, Instant.now(clock), clock.zone), waitForDisk = true)
    }

    private fun onNetworkChanged() {
        val current = network.switches
        val turnedOn = current.turnedOnSince(switches)
        switches = current
        recordOnline()
        if (turnedOn) apply(mode().onNetworkTurnedOnByUser(store.state, now())) else changed()
    }

    private fun recordOnline() {
        store.saveOnlineDay(store.onlineDay(today()).update(switches.online, Instant.now(clock), clock.zone))
    }

    private fun apply(transition: Transition) {
        store.state = transition.state
        when (transition.command) {
            NetworkCommand.TURN_OFF -> network.switchAll(on = false)
            NetworkCommand.TURN_ON -> network.switchAll(on = true)
            null -> Unit
        }
        changed()
    }

    private fun changed() {
        alarm.set(mode().nextTick(store.state, now()), clock.zone)
        listeners.toList().forEach { it() }
    }

    private fun mode() = OfflineMode(store.schedule)

    private fun now(): LocalDateTime = LocalDateTime.now(clock)

    private fun today(): LocalDate = LocalDate.now(clock)
}
