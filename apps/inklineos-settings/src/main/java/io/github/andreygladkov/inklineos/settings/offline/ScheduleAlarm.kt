package io.github.andreygladkov.inklineos.settings.offline

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.LocalDateTime
import java.time.ZoneId

class ScheduleAlarm(private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)

    fun set(at: LocalDateTime?, zone: ZoneId) {
        if (at == null) return alarms.cancel(tick())
        alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.atZone(zone).toInstant().toEpochMilli(), tick())
    }

    private fun tick() = PendingIntent.getBroadcast(context, 0, Intent(context, TickReceiver::class.java), PendingIntent.FLAG_IMMUTABLE)
}

class TickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = context.offlineController.onScheduleTick()
}
