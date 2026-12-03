package io.github.andreygladkov.inklineos.settings

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.github.andreygladkov.ink.A9_QUALIFIERS
import io.github.andreygladkov.ink.contentRoot
import io.github.andreygladkov.ink.find
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.inklineos.settings.offline.offlineController
import io.github.andreygladkov.inklineos.settings.offline.ui.OfflineActivity
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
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
}
