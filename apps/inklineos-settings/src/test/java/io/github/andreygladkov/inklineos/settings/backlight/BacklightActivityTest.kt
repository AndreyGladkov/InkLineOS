package io.github.andreygladkov.inklineos.settings.backlight

import android.app.Application
import android.hardware.Sensor
import android.hardware.SensorManager
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import io.github.andreygladkov.ink.A9_QUALIFIERS
import io.github.andreygladkov.ink.assertPureBlackAndWhite
import io.github.andreygladkov.ink.contentRoot
import io.github.andreygladkov.ink.find
import io.github.andreygladkov.ink.render
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.ink.ui.InkTextView
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.SensorEventBuilder
import org.robolectric.shadows.ShadowSensor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = A9_QUALIFIERS)
class BacklightActivityTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val sensors = context.getSystemService(SensorManager::class.java)
    private val light = ShadowSensor.newInstance(Sensor.TYPE_LIGHT)

    @Before fun addLightSensor() {
        shadowOf(sensors).addSensor(light)
        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC)
    }

    @Test fun theLightNowBecomesTheThresholdAndStepsMoveIt() {
        val activity = Robolectric.buildActivity(BacklightActivity::class.java).setup().get()
        val root = contentRoot(activity)
        assertTrue(root.texts().contains("150 лк"))
        sense(86.9f)
        assertTrue(root.texts().contains("85 лк"))
        root.button("Установить значение").performClick()
        assertEquals(85, BacklightThreshold(context).offLux)
        root.button("Темнее").performClick()
        assertEquals(80, BacklightThreshold(context).offLux)
        assertPureBlackAndWhite(render(root))
        root.button("Вернуть 150 лк").performClick()
        assertEquals(150, BacklightThreshold(context).offLux)
    }

    @Test fun aStepPastTheLastOneCannotBeTaken() {
        BacklightThreshold(context).offLux = BacklightThreshold.STEPS.first()
        val root = contentRoot(Robolectric.buildActivity(BacklightActivity::class.java).setup().get())
        assertFalse(root.button("Темнее").isEnabled)
        assertTrue(root.button("Светлее").isEnabled)
    }

    @Test fun itSaysWhenAdaptiveBrightnessIsOff() {
        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
        val root = contentRoot(Robolectric.buildActivity(BacklightActivity::class.java).setup().get())
        assertTrue(root.find<InkTextView>().single { it.text.startsWith("Автояркость выключена") }.isShown)
    }

    @Test fun theSensorIsListenedToOnlyWhileTheScreenIsOpen() {
        val controller = Robolectric.buildActivity(BacklightActivity::class.java).setup()
        assertTrue(shadowOf(sensors).hasListener(controller.get()))
        controller.pause()
        assertFalse(shadowOf(sensors).hasListener(controller.get()))
    }

    private fun sense(lux: Float) =
        shadowOf(sensors).sendSensorEventToListeners(SensorEventBuilder.newBuilder().setSensor(light).setValues(floatArrayOf(lux)).build())

    private fun android.view.View.texts() = find<InkTextView>().filter { it.isShown }.map { it.text.toString() }

    private fun android.view.View.button(label: String) = find<InkButton>().single { it.text.toString() == label }
}
