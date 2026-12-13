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
import java.util.Base64

class OfflineStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    var state: OfflineState
        get() = OfflineState(
            // Builds with a partial mode stored its kind; that mode left the network on, so it reads as off.
            on = prefs.getBoolean(KEY_ON, false) && prefs.getString(KEY_KIND, null) != PARTIAL,
            leavesAt = prefs.getString(KEY_LEAVES_AT, null)?.let(LocalDateTime::parse),
            scheduleSkippedUntil = prefs.getString(KEY_SKIPPED_UNTIL, null)?.let(LocalDateTime::parse),
        )
        set(value) {
            prefs.edit {
                putBoolean(KEY_ON, value.on)
                remove(KEY_KIND)
                putString(KEY_LEAVES_AT, value.leavesAt?.toString())
                putString(KEY_SKIPPED_UNTIL, value.scheduleSkippedUntil?.toString())
            }
        }

    var intervals: List<OfflineInterval>
        get() = IntervalCodec.decode(prefs.getString(KEY_INTERVALS, "").orEmpty())
        set(value) {
            prefs.edit { putString(KEY_INTERVALS, IntervalCodec.encode(value)) }
        }

    var settings: OfflineSettings
        get() = OfflineSettings(
            turnsOffLocation = prefs.getBoolean(KEY_TURNS_OFF_LOCATION, false),
            turnsOffBluetooth = prefs.getBoolean(KEY_TURNS_OFF_BLUETOOTH, false),
        )
        set(value) {
            prefs.edit {
                remove(KEY_SETTINGS_KIND)
                putBoolean(KEY_TURNS_OFF_LOCATION, value.turnsOffLocation)
                putBoolean(KEY_TURNS_OFF_BLUETOOTH, value.turnsOffBluetooth)
            }
        }

    fun onlineToday(today: LocalDate): TimeToday = timeToday(ONLINE, today)

    fun saveOnlineToday(time: TimeToday, waitForDisk: Boolean = false) = saveTimeToday(ONLINE, time, waitForDisk)

    fun modeOnToday(today: LocalDate): TimeToday = timeToday(MODE_ON, today)

    fun saveModeOnToday(time: TimeToday, waitForDisk: Boolean = false) = saveTimeToday(MODE_ON, time, waitForDisk)

    private fun timeToday(keys: TimeKeys, today: LocalDate): TimeToday {
        val date = prefs.getString(keys.date, null)?.let(LocalDate::parse) ?: return TimeToday(today)
        return TimeToday(
            date = date,
            counted = Duration.ofMillis(prefs.getLong(keys.counted, 0)),
            since = prefs.getLong(keys.since, NONE).takeIf { it != NONE }?.let(Instant::ofEpochMilli),
        )
    }

    private fun saveTimeToday(keys: TimeKeys, time: TimeToday, waitForDisk: Boolean) {
        prefs.edit(commit = waitForDisk) {
            putString(keys.date, time.date.toString())
            putLong(keys.counted, time.counted.toMillis())
            putLong(keys.since, time.since?.toEpochMilli() ?: NONE)
        }
    }

    private companion object {
        const val FILE = "offline"
        const val KEY_ON = "on"
        const val KEY_KIND = "kind"
        const val KEY_SETTINGS_KIND = "settings_kind"
        const val PARTIAL = "PARTIAL"
        const val KEY_TURNS_OFF_LOCATION = "turns_off_location"
        const val KEY_TURNS_OFF_BLUETOOTH = "turns_off_bluetooth"
        const val KEY_LEAVES_AT = "leaves_at"
        const val KEY_SKIPPED_UNTIL = "schedule_skipped_until"
        const val KEY_INTERVALS = "intervals"
        const val NONE = -1L
        val ONLINE = TimeKeys("online_date", "online_counted_ms", "online_since_ms")
        val MODE_ON = TimeKeys("mode_on_date", "mode_on_counted_ms", "mode_on_since_ms")
    }

    private class TimeKeys(val date: String, val counted: String, val since: String)
}

data class OfflineSettings(
    val turnsOffLocation: Boolean = false,
    val turnsOffBluetooth: Boolean = false,
)

/**
 * The fourth field held the kind of an interval while there was a partial mode: it is read past and written
 * empty, so names stay the fifth field. An unnamed interval is written without either, as all were before names.
 * A name is kept in Base64, whose alphabet has neither separator, so it may hold any text.
 */
object IntervalCodec {
    fun encode(intervals: List<OfflineInterval>): String = intervals.joinToString(";") { interval ->
        val name = interval.name.takeIf { it.isNotEmpty() }?.let { Base64.getEncoder().encodeToString(it.toByteArray()) }
        listOfNotNull(
            interval.start.toString(),
            interval.end.toString(),
            interval.days.sorted().joinToString("") { it.value.toString() },
            name?.let { "" },
            name,
        ).joinToString("-")
    }

    fun decode(text: String): List<OfflineInterval> = text.split(";").filter { it.isNotBlank() }.map { entry ->
        val fields = entry.split("-")
        val (start, end, days) = fields
        OfflineInterval(
            LocalTime.parse(start),
            LocalTime.parse(end),
            days.map { DayOfWeek.of(it.digitToInt()) }.toSet(),
            fields.getOrNull(4)?.let { String(Base64.getDecoder().decode(it)) }.orEmpty(),
        )
    }
}
