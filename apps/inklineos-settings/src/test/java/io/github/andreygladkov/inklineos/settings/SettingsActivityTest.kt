package io.github.andreygladkov.inklineos.settings

import android.app.Application
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import io.github.andreygladkov.ink.A9_QUALIFIERS
import io.github.andreygladkov.ink.contentRoot
import io.github.andreygladkov.ink.find
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.inklineos.settings.navigation.HandleHold
import io.github.andreygladkov.inklineos.settings.offline.offlineController
import io.github.andreygladkov.inklineos.settings.offline.ui.OfflineActivity
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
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

    @Test fun holdingTheHandleIsTurnedOffAndOnFromItsRow() {
        Settings.Secure.putInt(context.contentResolver, "navigation_mode", 2)
        val activity = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        val row = contentRoot(activity).find<InkButton>().single { it.text.startsWith("Удержание") }
        assertEquals("Удержание полоски навигации\nОткрывает быстрые настройки", row.text.toString())
        row.performClick()
        assertFalse(HandleHold(context).isEnabled)
        assertEquals("Удержание полоски навигации\nВыключено", row.text.toString())
        row.performClick()
        assertTrue(HandleHold(context).isEnabled)
    }

    @Test fun holdingTheHandleSaysItNeedsGestureNavigation() {
        Settings.Secure.putInt(context.contentResolver, "navigation_mode", 0)
        val activity = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        val row = contentRoot(activity).find<InkButton>().single { it.text.startsWith("Удержание") }
        assertEquals("Удержание полоски навигации\nРаботает только с навигацией жестами", row.text.toString())
    }
}
