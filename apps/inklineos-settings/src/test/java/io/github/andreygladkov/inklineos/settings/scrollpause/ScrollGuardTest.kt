package io.github.andreygladkov.inklineos.settings.scrollpause

import android.app.Application
import android.os.Looper
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.test.core.app.ApplicationProvider
import io.github.andreygladkov.ink.A9_QUALIFIERS
import io.github.andreygladkov.ink.find
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.ink.ui.InkTextView
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowWindowManagerImpl
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = A9_QUALIFIERS)
class ScrollGuardTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private var active: String? = FEED
    private var left = 0
    private val guard = ScrollGuard(context, { setOf(FEED) }, { active }, { left++ })
    private val screenPx = context.resources.displayMetrics.heightPixels
    private val settings = ScrollPause(context).apply {
        swipesPerMinute = LIMIT
        pauseMinutes = 1
    }

    @Test fun tooManySwipesInADriftingAppPauseItForTheChosenTime() {
        settings.isEnabled = true
        swipe(FEED, times = LIMIT - 1)
        assertFalse(guard.isCovering)
        swipe(FEED, times = 1)
        assertTrue(guard.isCovering)
        idle(Duration.ofSeconds(61))
        assertFalse(guard.isCovering)
    }

    @Test fun aPausedAppIsCoveredOnlyWhileItIsTheActiveWindow() {
        settings.isEnabled = true
        swipe(FEED, times = LIMIT)
        active = "com.android.systemui"
        guard.onEvent(event(AccessibilityEvent.TYPE_WINDOWS_CHANGED, null))
        assertFalse(guard.isCovering)
        active = FEED
        guard.onEvent(event(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED, FEED))
        assertTrue(guard.isCovering)
    }

    @Test fun scrollingAPausedAppCoversItAgainAfterTheCoverWasTakenAway() {
        settings.isEnabled = true
        swipe(FEED, times = LIMIT)
        active = null
        guard.onEvent(event(AccessibilityEvent.TYPE_WINDOWS_CHANGED, null))
        assertFalse(guard.isCovering)
        active = FEED
        guard.onEvent(event(AccessibilityEvent.TYPE_VIEW_SCROLLED, FEED))
        assertTrue(guard.isCovering)
    }

    @Test fun flickingOnThroughAFeedCountsEachScreenItScrolls() {
        settings.isEnabled = true
        repeat(LIMIT * SCREEN_EVENTS) {
            guard.onEvent(event(AccessibilityEvent.TYPE_VIEW_SCROLLED, FEED).apply { scrollDeltaY = screenPx / SCREEN_EVENTS })
            idle(Duration.ofMillis(100))
        }
        assertTrue(guard.isCovering)
    }

    @Test fun otherAppsAndAnOffSettingAreLeftAlone() {
        settings.isEnabled = true
        active = READER
        swipe(READER, times = 30)
        assertFalse(guard.isCovering)
        settings.isEnabled = false
        active = FEED
        swipe(FEED, times = 30)
        assertFalse(guard.isCovering)
    }

    @Test fun theCoverSaysUntilWhenAndLetsTheAppBeLeft() {
        settings.isEnabled = true
        swipe(FEED, times = LIMIT)
        val cover = Shadow.extract<ShadowWindowManagerImpl>(context.getSystemService(WindowManager::class.java)).views.single()
        assertTrue(cover.find<InkTextView>().single { it !is InkButton }.text.startsWith("Листание на паузе до "))
        cover.find<InkButton>().single { it.text == "Выйти" }.performClick()
        assertEquals(1, left)
        guard.stop()
        assertFalse(guard.isCovering)
    }

    private fun swipe(app: String, times: Int) = repeat(times) {
        guard.onEvent(event(AccessibilityEvent.TYPE_VIEW_SCROLLED, app))
        idle(Duration.ofSeconds(1))
    }

    private fun idle(duration: Duration) = shadowOf(Looper.getMainLooper()).idleFor(duration)

    @Suppress("DEPRECATION")
    private fun event(type: Int, app: String?) = AccessibilityEvent.obtain(type).apply { packageName = app }

    private companion object {
        const val FEED = "com.example.feed"
        const val READER = "org.koreader.launcher"
        const val SCREEN_EVENTS = 5
        const val LIMIT = 20
    }
}
