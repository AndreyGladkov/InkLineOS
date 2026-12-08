package io.github.andreygladkov.inklineos.settings.offline.widget

import android.content.Context
import io.github.andreygladkov.ink.ui.DatePatterns
import io.github.andreygladkov.inklineos.settings.R
import java.time.LocalTime

class ResourceWords(private val context: Context) : WidgetWords {
    private val time = DatePatterns.time(context)

    override val online: String get() = context.getString(R.string.widget_online)
    override val offline: String get() = context.getString(R.string.widget_offline)
    override val partialOffline: String get() = context.getString(R.string.widget_partial_offline)
    override fun partialOfflineUntil(time: LocalTime) = context.getString(R.string.widget_partial_offline_until, this.time.format(time))
    override fun offlineUntil(time: LocalTime) = context.getString(R.string.widget_offline_until, this.time.format(time))
    override fun offlineFrom(time: LocalTime) = context.getString(R.string.widget_offline_from, this.time.format(time))
    override fun offlineTomorrowFrom(time: LocalTime) = context.getString(R.string.widget_offline_tomorrow_from, this.time.format(time))
    override fun onlineToday(duration: String) = context.getString(R.string.widget_online_today, duration)
    override fun hours(hours: Long) = context.getString(R.string.duration_hours, hours)
    override fun minutes(minutes: Long) = context.getString(R.string.duration_minutes, minutes)
    override fun hoursMinutes(hours: Long, minutes: Long) = context.getString(R.string.duration_hours_minutes, hours, minutes)
}
