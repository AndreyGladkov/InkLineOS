package io.github.andreygladkov.inklineos.settings.offline

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class OfflineStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    var state: OfflineState
        get() = OfflineState(
            on = prefs.getBoolean(KEY_ON, false),
            leavesAt = prefs.getString(KEY_LEAVES_AT, null)?.let(LocalDateTime::parse),
            scheduleSkippedUntil = prefs.getString(KEY_SKIPPED_UNTIL, null)?.let(LocalDateTime::parse),
        )
        set(value) {
            prefs.edit {
                putBoolean(KEY_ON, value.on)
                putString(KEY_LEAVES_AT, value.leavesAt?.toString())
                putString(KEY_SKIPPED_UNTIL, value.scheduleSkippedUntil?.toString())
            }
        }

    var schedule: Schedule
        get() = Schedule(IntervalCodec.decode(prefs.getString(KEY_INTERVALS, "").orEmpty()))
        set(value) {
            prefs.edit { putString(KEY_INTERVALS, IntervalCodec.encode(value.intervals)) }
        }

    fun onlineDay(today: LocalDate): OnlineDay {
        val date = prefs.getString(KEY_ONLINE_DATE, null)?.let(LocalDate::parse) ?: return OnlineDay(today)
        return OnlineDay(
            date = date,
            counted = Duration.ofMillis(prefs.getLong(KEY_ONLINE_COUNTED, 0)),
            onlineSince = prefs.getLong(KEY_ONLINE_SINCE, NONE).takeIf { it != NONE }?.let(Instant::ofEpochMilli),
        )
    }

    fun saveOnlineDay(day: OnlineDay, waitForDisk: Boolean = false) {
        prefs.edit(commit = waitForDisk) {
            putString(KEY_ONLINE_DATE, day.date.toString())
            putLong(KEY_ONLINE_COUNTED, day.counted.toMillis())
            putLong(KEY_ONLINE_SINCE, day.onlineSince?.toEpochMilli() ?: NONE)
        }
    }

    private companion object {
        const val FILE = "offline"
        const val KEY_ON = "on"
        const val KEY_LEAVES_AT = "leaves_at"
        const val KEY_SKIPPED_UNTIL = "schedule_skipped_until"
        const val KEY_INTERVALS = "intervals"
        const val KEY_ONLINE_DATE = "online_date"
        const val KEY_ONLINE_COUNTED = "online_counted_ms"
        const val KEY_ONLINE_SINCE = "online_since_ms"
        const val NONE = -1L
    }
}

object IntervalCodec {
    fun encode(intervals: List<OfflineInterval>): String = intervals.joinToString(";") { interval ->
        "${interval.start}-${interval.end}-" + interval.days.sorted().joinToString("") { it.value.toString() }
    }

    fun decode(text: String): List<OfflineInterval> = text.split(";").filter { it.isNotBlank() }.map { entry ->
        val (start, end, days) = entry.split("-")
        OfflineInterval(LocalTime.parse(start), LocalTime.parse(end), days.map { DayOfWeek.of(it.digitToInt()) }.toSet())
    }
}
