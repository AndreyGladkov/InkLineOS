package io.github.andreygladkov.inklineos.settings.backlight

import android.app.Application
import android.os.Looper
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class BacklightThresholdTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val threshold = BacklightThreshold(context)

    @Test fun theFrontlightGoesOffWhereTheCurveEndsUntilATresholdIsSet() {
        assertEquals(150, threshold.offLux)
        threshold.offLux = 85
        assertEquals(85f, Settings.Secure.getFloat(context.contentResolver, BacklightThreshold.KEY))
        assertEquals(85, threshold.offLux)
    }

    @Test fun stepsGoToTheNextDarkerOrLighterStepAndStopAtTheEnds() {
        threshold.darker()
        assertEquals(125, threshold.offLux)
        threshold.offLux = 85
        threshold.lighter()
        assertEquals(100, threshold.offLux)
        threshold.offLux = 5
        assertFalse(threshold.canDarken)
        threshold.darker()
        assertEquals(5, threshold.offLux)
        threshold.offLux = 1000
        assertEquals(300, threshold.offLux)
        assertFalse(threshold.canLighten)
        threshold.reset()
        assertEquals(150, threshold.offLux)
        assertTrue(threshold.canDarken && threshold.canLighten)
    }

    @Test fun eachNewThresholdChangesTheAdaptiveAdjustmentWhichIsThenPutBack() {
        Settings.System.putFloat(context.contentResolver, BacklightThreshold.AUTO_BRIGHTNESS_ADJUSTMENT, 0.25f)
        threshold.offLux = 40
        assertNotEquals(0.25f, adjustment())
        threshold.lighter()
        assertEquals(0.25f, adjustment())
        threshold.lighter()
        assertNotEquals(0.25f, adjustment())
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2))
        assertEquals(0.25f, adjustment())
    }

    @Test fun luxAreRoundedMoreCoarselyTheBrighterItIs() {
        assertEquals(7, BacklightThreshold.rounded(7.4f))
        assertEquals(85, BacklightThreshold.rounded(86.9f))
        assertEquals(240, BacklightThreshold.rounded(236f))
    }

    private fun adjustment() = Settings.System.getFloat(context.contentResolver, BacklightThreshold.AUTO_BRIGHTNESS_ADJUSTMENT)
}
