package io.github.andreygladkov.inklineos.settings.lockscreen

import android.app.Application
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class AodNightTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val resolver = context.contentResolver

    @Test fun withoutSettingsTheMoonShowsFromElevenToSeven() {
        val night = AodNight(context)
        assertTrue(night.isEnabled)
        assertEquals(LocalTime.of(23, 0), night.start)
        assertEquals(LocalTime.of(7, 0), night.end)
    }

    @Test fun timesAreStoredAsMinutesOfTheDayForSystemUi() {
        val night = AodNight(context)
        night.start = LocalTime.of(22, 30)
        night.end = LocalTime.of(6, 15)
        night.isEnabled = false
        assertEquals(22 * 60 + 30, Settings.Secure.getInt(resolver, AodNight.KEY_START))
        assertEquals(6 * 60 + 15, Settings.Secure.getInt(resolver, AodNight.KEY_END))
        assertEquals(0, Settings.Secure.getInt(resolver, AodNight.KEY_ENABLED))
        assertFalse(AodNight(context).isEnabled)
    }

    @Test fun aMinuteOutsideTheDayFallsBackToTheDefault() {
        Settings.Secure.putInt(resolver, AodNight.KEY_START, 24 * 60)
        Settings.Secure.putInt(resolver, AodNight.KEY_END, -1)
        assertEquals(AodNight.DEFAULT_START, AodNight(context).start)
        assertEquals(AodNight.DEFAULT_END, AodNight(context).end)
    }
}
