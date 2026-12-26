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
    location: LocationSwitch,
    bluetooth: BluetoothSwitch,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    private var switches = network.switches
    private val listeners = mutableListOf<() -> Unit>()
    private val location = OfflineSwitch(location::set)
    private val bluetooth = OfflineSwitch(bluetooth::set)

    val intervals: List<OfflineInterval> get() = store.intervals

    val state: OfflineState get() = store.state

    val isOn: Boolean get() = store.state.on

    var settings: OfflineSettings
        get() = store.settings
        set(value) {
            store.settings = value
            onScheduleTick()
        }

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
        store.intervals = if (index == null) current + interval else current.mapIndexed { i, old -> if (i == index) interval else old }
        onScheduleTick()
    }

    fun deleteInterval(index: Int) {
        store.intervals = intervals.filterIndexed { i, _ -> i != index }
        onScheduleTick()
    }

    fun widgetContent(): WidgetContent {
        val state = store.state
        return WidgetContent(
            today = today(),
            modeOn = state.on,
            online = switches.online,
            leavesAt = state.leavesAt,
            onlineToday = store.onlineToday(today()).total(Instant.now(clock), clock.zone),
            nextOfflineAt = schedule().nextStart(now()),
        )
    }

    fun timeToday(): DayTime {
        val now = Instant.now(clock)
        val online = store.onlineToday(today())
        val modeOn = store.modeOnToday(today())
        return DayTime(
            online = online.total(now, clock.zone),
            onlineRunning = online.isRunning(now, clock.zone),
            modeOn = modeOn.total(now, clock.zone),
            modeOnRunning = modeOn.isRunning(now, clock.zone),
        )
    }

    fun onShutdown() {
        val now = Instant.now(clock)
        store.saveOnlineToday(store.onlineToday(today()).update(false, now, clock.zone), waitForDisk = true)
        store.saveModeOnToday(store.modeOnToday(today()).update(false, now, clock.zone), waitForDisk = true)
    }

    private fun onNetworkChanged() {
        val current = network.switches
        val turnedOn = current.turnedOnSince(switches, countingWifi = store.wifiOffByMode)
        switches = current
        recordOnline()
        if (turnedOn) apply(mode().onNetworkTurnedOnByUser(store.state, now())) else changed()
    }

    private fun recordOnline() {
        store.saveOnlineToday(store.onlineToday(today()).update(switches.online, Instant.now(clock), clock.zone))
    }

    private fun recordModeOn() {
        store.saveModeOnToday(store.modeOnToday(today()).update(store.state.on, Instant.now(clock), clock.zone))
    }

    private fun apply(transition: Transition) {
        store.state = transition.state
        when (transition.command) {
            NetworkCommand.TURN_OFF -> {
                val turnsOffWifi = store.settings.turnsOffWifi
                store.saveDataBeforeOffline(network.switches.data)
                store.saveWifiOffByMode(turnsOffWifi)
                network.turnOff(wifi = turnsOffWifi)
            }
            NetworkCommand.TURN_ON ->
                network.turnOn(wifi = store.wifiOffByMode, data = store.settings.dataOnLeaving.turnsOn(store.dataBeforeOffline))
            null -> Unit
        }
        changed()
    }

    private fun changed() {
        recordModeOn()
        location.follow(store.state.on && store.settings.turnsOffLocation)
        bluetooth.follow(store.state.on && store.settings.turnsOffBluetooth)
        alarm.set(mode().nextTick(store.state, now()), clock.zone)
        listeners.toList().forEach { it() }
    }

    private fun mode() = OfflineMode(schedule())

    private fun schedule() = Schedule(store.intervals)

    private fun now(): LocalDateTime = LocalDateTime.now(clock)

    private fun today(): LocalDate = LocalDate.now(clock)
}
