package io.github.andreygladkov.inklineos.settings.offline

import java.time.Duration

interface DurationWords {
    fun hours(hours: Long): String
    fun minutes(minutes: Long): String
    fun hoursMinutes(hours: Long, minutes: Long): String
}

fun DurationWords.format(duration: Duration): String {
    val hours = duration.toHours()
    val minutes = duration.toMinutesPart().toLong()
    return when {
        hours == 0L -> minutes(minutes)
        minutes == 0L -> hours(hours)
        else -> hoursMinutes(hours, minutes)
    }
}
