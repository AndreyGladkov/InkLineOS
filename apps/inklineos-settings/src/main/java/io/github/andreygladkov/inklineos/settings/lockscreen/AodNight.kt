package io.github.andreygladkov.inklineos.settings.lockscreen

import android.content.Context
import android.provider.Settings
import java.time.LocalTime

/**
 * The hours when the always-on display stops redrawing and hides the time under a moon. SystemUI of InkLine OS
 * reads [KEY_ENABLED], [KEY_START] and [KEY_END] each time it schedules the next redraw, and takes equal start
 * and end as no night.
 */
class AodNight(context: Context) {
    private val resolver = context.contentResolver

    var isEnabled: Boolean
        get() = Settings.Secure.getInt(resolver, KEY_ENABLED, 1) == 1
        set(value) {
            Settings.Secure.putInt(resolver, KEY_ENABLED, if (value) 1 else 0)
        }

    var start: LocalTime
        get() = read(KEY_START, DEFAULT_START)
        set(value) = write(KEY_START, value)

    var end: LocalTime
        get() = read(KEY_END, DEFAULT_END)
        set(value) = write(KEY_END, value)

    private fun read(key: String, default: LocalTime): LocalTime {
        val minute = Settings.Secure.getInt(resolver, key, default.toSecondOfDay() / 60)
        return if (minute in 0 until MINUTES_PER_DAY) LocalTime.ofSecondOfDay(minute * 60L) else default
    }

    private fun write(key: String, time: LocalTime) {
        Settings.Secure.putInt(resolver, key, time.hour * 60 + time.minute)
    }

    companion object {
        const val KEY_ENABLED = "inklineos_aod_night"
        const val KEY_START = "inklineos_aod_night_start"
        const val KEY_END = "inklineos_aod_night_end"
        val DEFAULT_START: LocalTime = LocalTime.of(23, 0)
        val DEFAULT_END: LocalTime = LocalTime.of(7, 0)
        private const val MINUTES_PER_DAY = 24 * 60
    }
}
