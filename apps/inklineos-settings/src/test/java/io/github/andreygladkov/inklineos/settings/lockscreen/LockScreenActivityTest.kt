package io.github.andreygladkov.inklineos.settings.lockscreen

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Looper
import android.provider.MediaStore
import android.graphics.ImageDecoder
import androidx.test.core.app.ApplicationProvider
import java.io.File
import io.github.andreygladkov.ink.A9_QUALIFIERS
import io.github.andreygladkov.ink.assertPureBlackAndWhite
import io.github.andreygladkov.ink.contentRoot
import io.github.andreygladkov.ink.find
import io.github.andreygladkov.ink.render
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.inklineos.settings.R
import io.github.andreygladkov.inklineos.settings.ui.SwitchRow
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = A9_QUALIFIERS)
class LockScreenActivityTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test fun withoutAPictureTheClockAndTheDayStillHaveTheirSwitches() {
        val activity = Robolectric.buildActivity(LockScreenActivity::class.java).setup().get()
        val root = contentRoot(activity)
        assertEquals("Картинка\nНет, белая бумага", root.find<InkButton>().single { it.text.startsWith("Картинка") }.text.toString())
        val clock = root.find<SwitchRow>().single { it.text.startsWith("Часы") }
        assertEquals("Часы\nВремя, дата и значки уведомлений", clock.text.toString())
        assertTrue(clock.isShown)
        clock.performClick()
        assertFalse(LockScreenPicture(context).isClockShown)
        assertFalse(clock.isChecked)
        assertPureBlackAndWhite(render(root))
    }

    @Test fun theFadeIsChosenOnlyForAPictureUnderTheClock() {
        val controller = Robolectric.buildActivity(LockScreenActivity::class.java).setup()
        val root = contentRoot(controller.get())
        val fadeChoices = { root.find<InkButton>().filter { it.text == "Нет" || it.text.endsWith("%") } }
        assertTrue(fadeChoices().none { it.isShown })

        LockScreenPicture(context).import(ImageDecoder.createSource(context.resources, LockScreenPresets.all.first()), crisp = true)
        controller.pause().resume()
        assertEquals(listOf("Нет", "25\u00A0%", "50\u00A0%", "75\u00A0%"), fadeChoices().filter { it.isShown }.map { it.text.toString() })
        fadeChoices().single { it.text == "75\u00A0%" }.performClick()
        assertEquals(75, LockScreenPicture(context).fadePercent)
        assertPureBlackAndWhite(render(root))

        root.find<SwitchRow>().single { it.text.startsWith("Часы") }.performClick()
        assertTrue(fadeChoices().none { it.isShown })
    }

    @Test fun thePictureRowAsksWhereThePictureComesFrom() {
        val activity = Robolectric.buildActivity(LockScreenActivity::class.java).setup().get()
        contentRoot(activity).find<InkButton>().single { it.text.startsWith("Картинка") }.performClick()
        val choice = shadowOf(activity).nextStartedActivityForResult
        assertEquals(PictureChoiceActivity::class.java.name, choice.intent.component?.className)

        shadowOf(activity).receiveResult(choice.intent, Activity.RESULT_OK, Intent().putExtra(PictureChoiceActivity.EXTRA_PRESET, PictureChoiceActivity.GALLERY))
        assertEquals(MediaStore.ACTION_PICK_IMAGES, shadowOf(activity).nextStartedActivity.action)
    }

    @Test fun aPresetBecomesThePicture() {
        val activity = Robolectric.buildActivity(LockScreenActivity::class.java).setup().get()
        val root = contentRoot(activity)
        val pictureRow = root.find<InkButton>().single { it.text.startsWith("Картинка") }
        pictureRow.performClick()
        val choice = shadowOf(activity).nextStartedActivityForResult
        shadowOf(activity).receiveResult(choice.intent, Activity.RESULT_OK, Intent().putExtra(PictureChoiceActivity.EXTRA_PRESET, 0))
        awaitImport(pictureRow)

        assertTrue(LockScreenPicture(context).isSet)
        assertEquals("Картинка\nВыбрана, нажмите, чтобы заменить", pictureRow.text.toString())
        assertTrue(root.find<SwitchRow>().single { it.text.startsWith("Часы") }.isShown)
    }

    @Test fun aPictureThatCannotBeSavedIsReportedAsFailed() {
        File(LockScreenPicture(context).file, "blocker").apply { parentFile!!.mkdirs(); createNewFile() }
        val activity = Robolectric.buildActivity(LockScreenActivity::class.java).setup().get()
        val pictureRow = contentRoot(activity).find<InkButton>().single { it.text.startsWith("Картинка") }
        pictureRow.performClick()
        val choice = shadowOf(activity).nextStartedActivityForResult
        shadowOf(activity).receiveResult(choice.intent, Activity.RESULT_OK, Intent().putExtra(PictureChoiceActivity.EXTRA_PRESET, 0))
        awaitImport(pictureRow)

        assertEquals("Картинка\n" + context.getString(R.string.lock_screen_picture_failed), pictureRow.text.toString())
    }

    @Test fun aPictureSwitchedOffInTheChoiceIsShownAsOffOnReturn() {
        val controller = Robolectric.buildActivity(LockScreenActivity::class.java).setup()
        LockScreenPicture(context).import(ImageDecoder.createSource(context.resources, LockScreenPresets.all.first()), crisp = true)
        LockScreenPicture(context).isShown = false
        controller.pause().resume()

        val pictureRow = contentRoot(controller.get()).find<InkButton>().single { it.text.startsWith("Картинка") }
        assertEquals("Картинка\nВыключена, белая бумага", pictureRow.text.toString())
    }

    @Test fun theDayIsShownUntilSwitchedOffFromItsRow() {
        val root = contentRoot(Robolectric.buildActivity(LockScreenActivity::class.java).setup().get())
        val row = root.find<SwitchRow>().single { it.text.startsWith("День") }
        assertEquals("День за сегодня\nВремя в сети, время офлайн и разблокировки за сегодня", row.text.toString())
        assertTrue(row.isChecked)
        row.performClick()
        assertFalse(LockScreenSummary(context).isEnabled)
        assertFalse(row.isChecked)
    }

    private fun awaitImport(pictureRow: InkButton) {
        val importing = "Картинка\n" + context.getString(R.string.lock_screen_picture_importing)
        val deadline = System.currentTimeMillis() + 10_000
        do {
            Thread.sleep(20)
            shadowOf(Looper.getMainLooper()).idle()
        } while (pictureRow.text.toString() == importing && System.currentTimeMillis() < deadline)
    }
}
