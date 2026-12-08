package io.github.andreygladkov.inklineos.settings.scrollpause

import android.view.accessibility.AccessibilityEvent
import kotlin.math.abs

/**
 * How far a scroll event moved its content vertically. RecyclerView reports the delta itself; WebView, as in
 * Chrome, leaves it undefined (-1) but reports its scroll position, so the delta is the change from its last
 * event. A jump to another scrolling view is capped at [maxPx].
 */
class ScrollDistance(private val maxPx: Int) {
    private val lastScrollY = mutableMapOf<String, Int>()

    fun of(event: AccessibilityEvent): Int =
        of("${event.packageName}/${event.className}", event.scrollDeltaY, event.scrollY, event.maxScrollY)

    fun of(source: String, deltaY: Int, scrollY: Int, maxScrollY: Int): Int {
        val previousY = if (maxScrollY > 0) lastScrollY.put(source, scrollY) else null
        val distance = when {
            deltaY != UNDEFINED -> abs(deltaY)
            previousY != null -> abs(scrollY - previousY)
            else -> 0
        }
        return distance.coerceAtMost(maxPx)
    }

    private companion object {
        const val UNDEFINED = -1
    }
}
