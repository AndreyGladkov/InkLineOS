package io.github.andreygladkov.inkoffline.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import androidx.core.content.ContextCompat
import io.github.andreygladkov.inkoffline.OfflineController
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime

/**
 * Nobody looks at the widget while the screen is off, so it is brought up to date when the screen turns
 * on and then follows the minutes of time online, or midnight, until the screen turns off.
 */
class WidgetRefresher(
    private val context: Context,
    private val controller: OfflineController,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    private val handler = Handler(Looper.getMainLooper())
    private val power = context.getSystemService(PowerManager::class.java)
    private val tick = Runnable { refresh() }

    fun start() {
        ContextCompat.registerReceiver(
            context,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) = refresh()
            },
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(Intent.ACTION_LOCALE_CHANGED)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        refresh()
    }

    fun refresh() {
        handler.removeCallbacks(tick)
        val content = controller.widgetContent()
        WidgetUpdater.update(context, content)
        if (power.isInteractive) handler.postDelayed(tick, untilNextChange(content).toMillis())
    }

    private fun untilNextChange(content: WidgetContent): Duration {
        val now = ZonedDateTime.now(clock)
        val untilMidnight = Duration.between(now, LocalDate.now(clock).plusDays(1).atStartOfDay(clock.zone))
        if (!content.online) return untilMidnight
        val untilNextMinute = Duration.ofMinutes(1).minusMillis(content.onlineToday.toMillis() % MINUTE_MS)
        return minOf(untilNextMinute, untilMidnight)
    }

    private companion object {
        const val MINUTE_MS = 60_000L
    }
}
