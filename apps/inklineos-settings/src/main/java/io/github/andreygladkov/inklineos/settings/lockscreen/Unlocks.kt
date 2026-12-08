package io.github.andreygladkov.inklineos.settings.lockscreen

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import java.time.Clock
import java.time.LocalDate

/** Counted from the same events as the unlocks Ink Launcher shows, so both say the same number. */
class Unlocks(context: Context, private val clock: Clock = Clock.systemDefaultZone()) {
    private val usage = context.getSystemService(UsageStatsManager::class.java)

    fun today(): Int {
        val midnight = LocalDate.now(clock).atStartOfDay(clock.zone).toInstant().toEpochMilli()
        val events = usage.queryEvents(midnight, clock.millis())
        val event = UsageEvents.Event()
        var count = 0
        while (events.getNextEvent(event)) {
            if (event.eventType == UsageEvents.Event.KEYGUARD_HIDDEN) count++
        }
        return count
    }
}
