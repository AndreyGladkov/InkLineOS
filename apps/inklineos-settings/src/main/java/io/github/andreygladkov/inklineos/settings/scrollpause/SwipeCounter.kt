package io.github.andreygladkov.inklineos.settings.scrollpause

/**
 * An app reports a burst of scroll events for each swipe, for as long as the swipe and its fling move the
 * content; a quiet spell of [SWIPE_GAP_MS] ends the swipe. Swiping again before the fling stops continues the
 * burst, so a burst also counts a swipe for each [swipeDistancePx] it scrolls past its start.
 */
class SwipeCounter(private val swipeDistancePx: Int) {
    private val swipes = mutableMapOf<String, ArrayDeque<Long>>()
    private val lastScroll = mutableMapOf<String, Long>()
    private val travelled = mutableMapOf<String, Int>()

    /** True when [app] has had [limit] swipes within a minute; its count then starts over. */
    fun onScroll(app: String, atMillis: Long, distancePx: Int, limit: Int): Boolean {
        val previous = lastScroll.put(app, atMillis)
        if (previous != null && atMillis - previous < SWIPE_GAP_MS) {
            val distance = travelled.getOrDefault(app, 0) + distancePx
            if (distance < swipeDistancePx) {
                travelled[app] = distance
                return false
            }
            travelled[app] = distance - swipeDistancePx
        } else {
            travelled[app] = 0
        }
        val times = swipes.getOrPut(app) { ArrayDeque() }
        times.addLast(atMillis)
        while (atMillis - times.first() >= WINDOW_MS) times.removeFirst()
        if (times.size < limit) return false
        times.clear()
        return true
    }

    companion object {
        const val SWIPE_GAP_MS = 300L
        const val WINDOW_MS = 60_000L
    }
}
