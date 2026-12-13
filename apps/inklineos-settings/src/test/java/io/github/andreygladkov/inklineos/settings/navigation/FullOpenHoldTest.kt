package io.github.andreygladkov.inklineos.settings.navigation

import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class FullOpenHoldTest {
    private var delay = 300
    private var openedFully = 0
    private val hold = FullOpenHold(Handler(Looper.getMainLooper()), { delay }) { openedFully++ }

    @Test fun aFingerKeptOnOpensTheShadeFullyOnceTheDelayIsOver() {
        hold.onShadeOpened()
        idle(299)
        assertEquals(0, openedFully)
        idle(1)
        assertEquals(1, openedFully)
        hold.onTouch(touch(MotionEvent.ACTION_UP))
        idle(1000)
        assertEquals(1, openedFully)
    }

    @Test fun aFingerLiftedOrTakenOverBeforeTheDelayLeavesTheShadeAsItOpened() {
        hold.onShadeOpened()
        idle(200)
        hold.onTouch(touch(MotionEvent.ACTION_MOVE))
        hold.onTouch(touch(MotionEvent.ACTION_UP))
        idle(1000)
        hold.onShadeOpened()
        hold.onTouch(touch(MotionEvent.ACTION_CANCEL))
        idle(1000)
        assertEquals(0, openedFully)
    }

    @Test fun noDelayNeverOpensTheShadeFully() {
        delay = 0
        hold.onShadeOpened()
        idle(1000)
        assertEquals(0, openedFully)
    }

    private fun idle(millis: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis))

    private fun touch(action: Int) = MotionEvent.obtain(0, 0, action, 0f, 0f, 0)
}
