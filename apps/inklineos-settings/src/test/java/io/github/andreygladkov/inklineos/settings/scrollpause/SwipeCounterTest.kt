package io.github.andreygladkov.inklineos.settings.scrollpause

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SwipeCounterTest {
    private val counter = SwipeCounter(swipeDistancePx = SCREEN)

    @Test fun theBurstOfEventsOfOneSwipeCountsOnce() {
        repeat(20) { assertFalse(counter.onScroll(APP, it * 100L, distancePx = 0, limit = 2)) }
        assertTrue(counter.onScroll(APP, 2_400, distancePx = 0, limit = 2))
    }

    @Test fun theLimitWithinAMinutePausesAndStartsTheCountOver() {
        assertEquals(listOf(false, false, true, false), (0 until 4).map { counter.onScroll(APP, it * 1_000L, distancePx = 0, limit = 3) })
    }

    @Test fun swipesOlderThanAMinuteNoLongerCount() {
        counter.onScroll(APP, 0, distancePx = 0, limit = 3)
        counter.onScroll(APP, 30_000, distancePx = 0, limit = 3)
        assertFalse(counter.onScroll(APP, 61_000, distancePx = 0, limit = 3))
        assertTrue(counter.onScroll(APP, 62_000, distancePx = 0, limit = 3))
    }

    @Test fun eachAppHasItsOwnCount() {
        counter.onScroll(APP, 0, distancePx = 0, limit = 2)
        assertFalse(counter.onScroll(OTHER, 1_000, distancePx = 0, limit = 2))
        assertTrue(counter.onScroll(APP, 2_000, distancePx = 0, limit = 2))
    }

    @Test fun swipingOnBeforeTheFlingStopsCountsASwipeForEachScreenScrolled() {
        val paused = (0..30).map { counter.onScroll(APP, it * 100L, distancePx = SCREEN / 10, limit = 4) }
        assertEquals(listOf(30), paused.indices.filter { paused[it] })
    }

    private companion object {
        const val APP = "com.example.feed"
        const val OTHER = "com.example.other"
        const val SCREEN = 1_000
    }
}
