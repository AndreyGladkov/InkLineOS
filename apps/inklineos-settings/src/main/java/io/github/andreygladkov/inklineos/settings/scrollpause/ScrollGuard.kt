package io.github.andreygladkov.inklineos.settings.scrollpause

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import io.github.andreygladkov.ink.ui.DatePatterns
import io.github.andreygladkov.inklineos.settings.R
import java.time.Instant
import java.time.ZoneId

/**
 * Pauses scrolling in a drifting app once it has been swiped too often within a minute. A paused app is
 * covered whenever it is the active window until its pause ends, and left alone while another window is.
 */
class ScrollGuard(
    private val context: Context,
    private val driftingApps: () -> Set<String>,
    private val activeApp: () -> String?,
    onLeave: () -> Unit,
) {
    private val settings = ScrollPause(context)
    private val screenPx = context.resources.displayMetrics.heightPixels
    private val counter = SwipeCounter(swipeDistancePx = screenPx)
    private val distance = ScrollDistance(maxPx = screenPx)
    private val pausedUntil = mutableMapOf<String, Long>()
    private val handler = Handler(Looper.getMainLooper())
    private val overlay = PauseOverlay(context, onLeave)
    private val refresh = Runnable { coverActiveApp() }

    val isCovering: Boolean get() = overlay.isShown

    fun onEvent(event: AccessibilityEvent) {
        when (event.eventType) {
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> event.packageName?.let { onScrolled(it.toString(), distance.of(event)) }
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED, AccessibilityEvent.TYPE_WINDOWS_CHANGED -> coverActiveApp()
            else -> Unit
        }
    }

    fun stop() {
        handler.removeCallbacks(refresh)
        overlay.hide()
    }

    private fun onScrolled(app: String, distancePx: Int) {
        val now = SystemClock.elapsedRealtime()
        if (app in pausedUntil) return coverActiveApp()
        if (!settings.isEnabled || app !in driftingApps()) return
        if (!counter.onScroll(app, now, distancePx, settings.swipesPerMinute)) return
        pausedUntil[app] = now + settings.pauseMinutes * MINUTE_MS
        coverActiveApp()
    }

    private fun coverActiveApp() {
        val now = SystemClock.elapsedRealtime()
        pausedUntil.values.removeAll { it <= now }
        handler.removeCallbacks(refresh)
        pausedUntil.values.minOrNull()?.let { handler.postDelayed(refresh, it - now) }
        val until = activeApp()?.let(pausedUntil::get)
        if (until == null) overlay.hide() else overlay.show(context.getString(R.string.scroll_paused_until, endTime(until - now)))
    }

    private fun endTime(remainingMillis: Long): String =
        DatePatterns.time(context).format(Instant.ofEpochMilli(System.currentTimeMillis() + remainingMillis).atZone(ZoneId.systemDefault()))

    private companion object {
        const val MINUTE_MS = 60_000L
    }
}
