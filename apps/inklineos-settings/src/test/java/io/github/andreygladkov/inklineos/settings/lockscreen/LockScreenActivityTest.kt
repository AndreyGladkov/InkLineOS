package io.github.andreygladkov.inklineos.settings.lockscreen

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Looper
import android.provider.MediaStore
import android.view.KeyEvent
import android.view.inputmethod.InputMethodManager
import android.graphics.ImageDecoder
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.time.LocalTime
import io.github.andreygladkov.ink.A9_QUALIFIERS
import io.github.andreygladkov.ink.assertPureBlackAndWhite
import io.github.andreygladkov.ink.contentRoot
import io.github.andreygladkov.ink.find
import io.github.andreygladkov.ink.render
import io.github.andreygladkov.ink.typeDigits
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.ink.ui.DigitField
import io.github.andreygladkov.ink.ui.InkTextView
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

    @Test fun thePictureIsLaidOnTheScreenAsChosenAndClearOfTheClockGoesWithoutTheFade() {
        val controller = Robolectric.buildActivity(LockScreenActivity::class.java).setup()
        val root = contentRoot(controller.get())
        val labels = listOf("Весь экран", "По центру", "Под часами")
        val fits = { root.find<InkButton>().filter { it.text.toString() in labels } }
        assertTrue(fits().none { it.isShown })

        LockScreenPicture(context).import(ImageDecoder.createSource(context.resources, LockScreenPresets.all.first()), crisp = true)
        controller.pause().resume()
        assertEquals(labels, fits().filter { it.isShown }.map { it.text.toString() })
        assertTrue(fits().single { it.text.toString() == "Весь экран" }.isSelected)
        val token = LockScreenPicture(context).token

        fits().single { it.text.toString() == "Под часами" }.performClick()
        awaitImport(root.find<InkButton>().single { it.text.startsWith("Картинка") })
        assertEquals(PictureFit.UNDER_CLOCK, LockScreenPicture(context).fit)
        assertTrue(LockScreenPicture(context).token > token)
        assertTrue(root.find<InkButton>().none { it.text.endsWith("%") && it.isShown })
        assertPureBlackAndWhite(render(root))
    }

    @Test fun theWaysOfLayingThePictureFitTheirButtonsOnTheA9() {
        LockScreenPicture(context).import(ImageDecoder.createSource(context.resources, LockScreenPresets.all.first()), crisp = true)
        val root = contentRoot(Robolectric.buildActivity(LockScreenActivity::class.java).setup().get())
        val labels = listOf("Весь экран", "По центру", "Под часами")
        val fits = root.find<InkButton>().filter { it.text.toString() in labels }

        assertEquals(labels.size, fits.size)
        fits.forEach { assertEquals(0, it.layout.getEllipsisCount(0), it.text.toString()) }
    }

    @Test fun switchingTheClockLaysAPictureUnderItAgain() {
        LockScreenPicture(context).import(ImageDecoder.createSource(context.resources, LockScreenPresets.all.first()), crisp = true)
        LockScreenPicture(context).refit(PictureFit.UNDER_CLOCK)
        val token = LockScreenPicture(context).token
        val root = contentRoot(Robolectric.buildActivity(LockScreenActivity::class.java).setup().get())

        root.find<SwitchRow>().single { it.text.startsWith("Часы") }.performClick()
        awaitImport(root.find<InkButton>().single { it.text.startsWith("Картинка") })
        assertTrue(LockScreenPicture(context).token > token)
    }

    @Test fun switchingTheDayLaysAPictureUnderTheClockAgain() {
        LockScreenPicture(context).import(ImageDecoder.createSource(context.resources, LockScreenPresets.all.first()), crisp = true)
        LockScreenPicture(context).refit(PictureFit.UNDER_CLOCK)
        val token = LockScreenPicture(context).token
        val root = contentRoot(Robolectric.buildActivity(LockScreenActivity::class.java).setup().get())

        root.find<SwitchRow>().single { it.text.startsWith("День") }.performClick()
        awaitImport(root.find<InkButton>().single { it.text.startsWith("Картинка") })
        assertTrue(LockScreenPicture(context).token > token)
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

    @Test fun theMoonHoursStandAcrossFromTheirTitlesOnlyWhileTheMoonIsOn() {
        val activity = Robolectric.buildActivity(LockScreenActivity::class.java).setup().get()
        val root = contentRoot(activity)
        val moon = root.find<SwitchRow>().single { it.text.startsWith("Луна ночью") }
        assertTrue(moon.isChecked)
        assertEquals("Начало ночи", root.find<InkTextView>().single { it.text.startsWith("Начало ночи") }.text.toString())
        assertEquals("Конец ночи\nСледующего дня", root.find<InkTextView>().single { it.text.startsWith("Конец ночи") }.text.toString())
        val start = root.find<InkButton>().single { it.text.toString() == "23:00" }
        assertEquals(1, root.find<InkButton>().count { it.text.toString() == "07:00" })
        assertEquals(listOf("Начало ночи", "Конец ночи"), root.find<InkButton>().filter { it.icon == R.drawable.ic_edit }.map { it.contentDescription })
        assertPureBlackAndWhite(render(root))

        moon.performClick()
        assertFalse(AodNight(context).isEnabled)
        assertFalse(start.isShown)
    }

    @Test fun aTapOnTheTimeOpensTheKeyboardAsItsEditButtonDoes() {
        val activity = Robolectric.buildActivity(LockScreenActivity::class.java).setup().get()
        val root = contentRoot(activity)
        root.find<InkButton>().single { it.text.toString() == "23:00" }.performClick()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(root.find<DigitField>().single().hasFocus())
    }

    @Test fun theEditButtonOpensTheKeyboardRightUnderTheTime() {
        val activity = Robolectric.buildActivity(LockScreenActivity::class.java).setup().get()
        val root = contentRoot(activity)
        root.find<InkButton>().single { it.contentDescription == "Начало ночи" }.performClick()
        shadowOf(Looper.getMainLooper()).idle()
        val digits = root.find<DigitField>().single()
        assertTrue(digits.hasFocus())
        assertTrue(shadowOf(context.getSystemService(InputMethodManager::class.java)).isSoftInputVisible)

        root.typeDigits("0700")
        digits.onKeyDown(KeyEvent.KEYCODE_ENTER, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        assertEquals(LocalTime.of(7, 0), AodNight(context).start)
        assertTrue(root.find<DigitField>().isEmpty())
        assertEquals("Конец ночи\nСовпадает с началом, ночи нет", root.find<InkTextView>().single { it.text.startsWith("Конец ночи") }.text.toString())
    }

    @Test fun leavingTheScreenKeepsATypedTime() {
        val controller = Robolectric.buildActivity(LockScreenActivity::class.java).setup()
        val root = contentRoot(controller.get())
        root.find<InkButton>().single { it.contentDescription == "Конец ночи" }.performClick()
        root.typeDigits("0630")

        controller.pause()
        assertEquals(LocalTime.of(6, 30), AodNight(context).end)
    }
}
