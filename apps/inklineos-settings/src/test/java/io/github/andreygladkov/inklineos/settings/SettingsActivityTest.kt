package io.github.andreygladkov.inklineos.settings

import android.app.Application
import android.content.pm.PackageManager
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.text.Spanned
import android.text.style.TypefaceSpan
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import io.github.andreygladkov.ink.A9_QUALIFIERS
import io.github.andreygladkov.ink.assertPureBlackAndWhite
import io.github.andreygladkov.ink.contentRoot
import io.github.andreygladkov.ink.find
import io.github.andreygladkov.ink.render
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.ink.ui.InkTextView
import io.github.andreygladkov.inklineos.settings.backlight.BacklightActivity
import io.github.andreygladkov.inklineos.settings.backlight.BacklightThreshold
import io.github.andreygladkov.inklineos.settings.lockscreen.LockScreenActivity
import io.github.andreygladkov.inklineos.settings.lockscreen.LockScreenPicture
import io.github.andreygladkov.inklineos.settings.lockscreen.LockScreenSummary
import io.github.andreygladkov.inklineos.settings.navigation.HandleHold
import io.github.andreygladkov.inklineos.settings.navigation.HandleHoldActivity
import io.github.andreygladkov.inklineos.settings.notifications.LauncherNotifications
import io.github.andreygladkov.inklineos.settings.offline.offlineController
import io.github.andreygladkov.inklineos.settings.offline.ui.OfflineActivity
import io.github.andreygladkov.inklineos.settings.scrollpause.ScrollPause
import io.github.andreygladkov.inklineos.settings.scrollpause.ScrollPauseActivity
import io.github.andreygladkov.inklineos.settings.ui.SwitchRow
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = A9_QUALIFIERS)
class SettingsActivityTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test fun theOfflineSectionFollowsTheModeAndOpensItsScreenWithAWayBack() {
        val activity = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        val offline = contentRoot(activity).find<InkButton>().single { it.text.startsWith("Офлайн") }
        assertEquals("Офлайн\nВ сети", offline.text.toString())
        context.offlineController.toggle()
        assertEquals("Офлайн\nОфлайн", offline.text.toString())
        offline.performClick()
        val opened = shadowOf(activity).nextStartedActivity
        assertEquals(OfflineActivity::class.java.name, opened.component?.className)
        val offlineScreen = Robolectric.buildActivity(OfflineActivity::class.java, opened).setup().get()
        contentRoot(offlineScreen).find<InkButton>().single { it.contentDescription == "Назад" }.performClick()
        assertTrue(offlineScreen.isFinishing)
    }

    @Test fun everySectionOpensItsScreenOnTopOfTheMenuSoBackReturnsToIt() {
        val activity = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        val sections = contentRoot(activity).find<InkButton>().filter { it !is SwitchRow && it.contentDescription != "Назад" }
        assertEquals(5, sections.size, sections.map { it.text }.toString())
        sections.forEach { section ->
            section.performClick()
            val opened = shadowOf(activity).nextStartedActivity
            assertEquals(0, opened.flags and Intent.FLAG_ACTIVITY_NEW_TASK, section.text.toString())
        }
        val activities = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_ACTIVITIES).activities!!
        assertEquals(emptyList(), activities.filter { it.launchMode != ActivityInfo.LAUNCH_MULTIPLE }.map { it.name })
    }

    @Test fun eachSectionTitleIsBoldAboveARegularSummary() {
        val activity = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        val offline = contentRoot(activity).find<InkButton>().single { it.text.startsWith("Офлайн") }
        val text = offline.text as Spanned
        val titleEnd = text.indexOf('\n')
        val bold = text.getSpans(0, titleEnd, TypefaceSpan::class.java).single()
        assertEquals(0 to titleEnd, text.getSpanStart(bold) to text.getSpanEnd(bold))
        assertSame(InkTextView(activity).apply { isBold = true }.typeface, bold.typeface)
        assertTrue(text.getSpans(titleEnd + 1, text.length, TypefaceSpan::class.java).isEmpty())
    }

    @Test fun theSectionsAreSeparatedByADottedLineInsetToTheirText() {
        val activity = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        val root = contentRoot(activity)
        val rows = root.find<InkButton>().filter { it.text.startsWith("Офлайн") || it.text.startsWith("Пауза") }
        val first = Rect().also { rows.first().getDrawingRect(it) }.apply { root.offsetDescendantRectToMyCoords(rows.first(), this) }
        val bitmap = render(root)
        val line = IntArray(bitmap.width).also { bitmap.getPixels(it, 0, bitmap.width, 0, first.bottom, bitmap.width, 1) }
        val inked = line.indices.filter { line[it] == Color.BLACK }
        assertEquals(first.left + rows.first().paddingLeft, inked.first())
        assertTrue(inked.size * 2 < inked.last() - inked.first(), "dots, not a solid line: $inked")
    }

    @Test fun theHandleSectionSaysWhatHoldingDoesAndOpensItsScreen() {
        Settings.Secure.putInt(context.contentResolver, "navigation_mode", 2)
        val controller = Robolectric.buildActivity(SettingsActivity::class.java).setup()
        val section = contentRoot(controller.get()).find<InkButton>().single { it.text.startsWith("Удержание") }
        assertEquals("Удержание полоски навигации\nОткрывает шторку, ещё 300\u00A0мс — целиком", section.text.toString())
        HandleHold(context).fullOpenMillis = 0
        controller.pause().resume()
        assertEquals("Удержание полоски навигации\nОткрывает и закрывает шторку", section.text.toString())
        HandleHold(context).isEnabled = false
        controller.pause().resume()
        assertEquals("Удержание полоски навигации\nВыключено", section.text.toString())
        section.performClick()
        assertEquals(HandleHoldActivity::class.java.name, shadowOf(controller.get()).nextStartedActivity.component?.className)
    }

    @Test fun holdingTheHandleSaysItNeedsGestureNavigation() {
        Settings.Secure.putInt(context.contentResolver, "navigation_mode", 0)
        val activity = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        val section = contentRoot(activity).find<InkButton>().single { it.text.startsWith("Удержание") }
        assertEquals("Удержание полоски навигации\nРаботает только с навигацией жестами", section.text.toString())
    }

    @Test fun notificationsGoOnlyToInkLauncherFromTheirRowOffByDefault() {
        val activity = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        val row = contentRoot(activity).find<SwitchRow>().single { it.text.startsWith("Уведомления") }
        assertEquals("Уведомления только в Ink Launcher\nВ шторке остаются звонки, будильники и постоянные уведомления", row.text.toString())
        assertFalse(row.isChecked)
        row.performClick()
        assertEquals(1, Settings.Secure.getInt(context.contentResolver, LauncherNotifications.KEY))
        assertTrue(row.isChecked)
        assertPureBlackAndWhite(render(contentRoot(activity)))
        row.performClick()
        assertEquals(0, Settings.Secure.getInt(context.contentResolver, LauncherNotifications.KEY))
        assertFalse(row.isChecked)
    }

    @Test fun theLockScreenSectionSaysWhatItShowsAndOpensItsScreen() {
        val controller = Robolectric.buildActivity(SettingsActivity::class.java).setup()
        val section = contentRoot(controller.get()).find<InkButton>().single { it.text.startsWith("Экран блокировки") }
        assertEquals("Экран блокировки\nЧасы, день", section.text.toString())
        LockScreenPicture(context).import(ImageDecoder.createSource(ByteBuffer.wrap(png())))
        LockScreenPicture(context).isClockShown = false
        LockScreenSummary(context).isEnabled = false
        controller.pause().resume()
        assertEquals("Экран блокировки\nКартинка", section.text.toString())
        LockScreenPicture(context).isShown = false
        controller.pause().resume()
        assertEquals("Экран блокировки\nБелая бумага", section.text.toString())
        section.performClick()
        assertEquals(LockScreenActivity::class.java.name, shadowOf(controller.get()).nextStartedActivity.component?.className)
    }

    @Test fun theScrollPauseSectionSaysWhatItDoesAndOpensItsScreen() {
        val controller = Robolectric.buildActivity(SettingsActivity::class.java).setup()
        val section = contentRoot(controller.get()).find<InkButton>().single { it.text.startsWith("Пауза листания") }
        assertEquals("Пауза листания\nВыключена", section.text.toString())
        ScrollPause(context).isEnabled = true
        controller.pause().resume()
        assertEquals("Пауза листания\n30 свайпов за минуту, затем пауза 3\u00A0мин", section.text.toString())
        section.performClick()
        assertEquals(ScrollPauseActivity::class.java.name, shadowOf(controller.get()).nextStartedActivity.component?.className)
    }

    @Test fun theBacklightSectionShowsTheThresholdAndOpensItsScreen() {
        BacklightThreshold(context).offLux = 40
        val activity = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        val section = contentRoot(activity).find<InkButton>().single { it.text.startsWith("Подсветка") }
        assertEquals("Подсветка\nВключается темнее 40\u00A0лк", section.text.toString())
        section.performClick()
        assertEquals(BacklightActivity::class.java.name, shadowOf(activity).nextStartedActivity.component?.className)
    }

    private fun png() = ByteArrayOutputStream().also {
        Bitmap.createBitmap(10, 20, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it)
    }.toByteArray()
}
