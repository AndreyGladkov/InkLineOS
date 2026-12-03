package io.github.andreygladkov.inklineos.settings

import android.app.Application
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import io.github.andreygladkov.ink.A9_QUALIFIERS
import io.github.andreygladkov.ink.assertPureBlackAndWhite
import io.github.andreygladkov.ink.contentRoot
import io.github.andreygladkov.ink.find
import io.github.andreygladkov.ink.render
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.inklineos.settings.navigation.HandleHold
import io.github.andreygladkov.inklineos.settings.offline.offlineController
import io.github.andreygladkov.inklineos.settings.offline.ui.OfflineActivity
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

    @Test fun holdingTheHandleIsSwitchedOffAndOnFromItsRow() {
        Settings.Secure.putInt(context.contentResolver, "navigation_mode", 2)
        val activity = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        val row = contentRoot(activity).find<SwitchRow>().single()
        assertEquals("Удержание полоски навигации\nОткрывает и закрывает быстрые настройки", row.text.toString())
        assertTrue(row.isChecked)
        assertPureBlackAndWhite(render(contentRoot(activity)))
        row.performClick()
        assertFalse(HandleHold(context).isEnabled)
        assertFalse(row.isChecked)
        assertPureBlackAndWhite(render(contentRoot(activity)))
        row.performClick()
        assertTrue(HandleHold(context).isEnabled)
        assertTrue(row.isChecked)
    }

    @Test fun holdingTheHandleSaysItNeedsGestureNavigation() {
        Settings.Secure.putInt(context.contentResolver, "navigation_mode", 0)
        val activity = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        val row = contentRoot(activity).find<SwitchRow>().single()
        assertEquals("Удержание полоски навигации\nРаботает только с навигацией жестами", row.text.toString())
    }
}
