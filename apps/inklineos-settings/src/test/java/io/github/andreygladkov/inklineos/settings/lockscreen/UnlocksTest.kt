package io.github.andreygladkov.inklineos.settings.lockscreen

import android.app.Application
import android.app.usage.UsageEvents.Event
import android.app.usage.UsageStatsManager
import androidx.test.core.app.ApplicationProvider
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowUsageStatsManager
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class UnlocksTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val zone = ZoneId.of("Europe/Moscow")

    private fun at(day: Int, hour: Int) = LocalDateTime.of(2026, 12, day, hour, 0).atZone(zone).toInstant()

    private fun event(type: Int, day: Int, hour: Int) = ShadowUsageStatsManager.EventBuilder.buildEvent()
        .setEventType(type)
        .setTimeStamp(at(day, hour).toEpochMilli())
        .setPackage("android")
        .build()

    @Test fun onlyTheKeyguardHiddenSinceMidnightAreUnlocks() {
        val usage = shadowOf(context.getSystemService(UsageStatsManager::class.java))
        usage.addEvent(event(Event.KEYGUARD_HIDDEN, day = 3, hour = 23))
        usage.addEvent(event(Event.KEYGUARD_HIDDEN, day = 4, hour = 8))
        usage.addEvent(event(Event.KEYGUARD_SHOWN, day = 4, hour = 9))
        usage.addEvent(event(Event.ACTIVITY_RESUMED, day = 4, hour = 10))
        usage.addEvent(event(Event.KEYGUARD_HIDDEN, day = 4, hour = 12))

        assertEquals(2, Unlocks(context, Clock.fixed(at(4, 15), zone)).today())
    }
}
