package io.github.andreygladkov.inklineos.settings.offline.widget

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

interface WidgetWords {
    val online: String
    val offline: String
    fun offlineUntil(time: LocalTime): String
    fun offlineFrom(time: LocalTime): String
    fun offlineTomorrowFrom(time: LocalTime): String
    fun onlineToday(duration: String): String
    fun hours(hours: Long): String
    fun minutes(minutes: Long): String
    fun hoursMinutes(hours: Long, minutes: Long): String
}

data class WidgetContent(
    val today: LocalDate,
    val modeOn: Boolean,
    val online: Boolean,
    val leavesAt: LocalDateTime?,
    val onlineToday: Duration,
    val nextOfflineAt: LocalDateTime?,
) {
    fun title(words: WidgetWords): String = when {
        modeOn && leavesAt != null -> words.offlineUntil(leavesAt.toLocalTime())
        modeOn || !online -> words.offline
        else -> words.online
    }

    fun details(words: WidgetWords): List<String> = listOfNotNull(words.onlineToday(duration(words)), nextOffline(words))

    private fun duration(words: WidgetWords): String {
        val hours = onlineToday.toHours()
        val minutes = onlineToday.toMinutesPart().toLong()
        return when {
            hours == 0L -> words.minutes(minutes)
            minutes == 0L -> words.hours(hours)
            else -> words.hoursMinutes(hours, minutes)
        }
    }

    private fun nextOffline(words: WidgetWords): String? {
        if (modeOn || nextOfflineAt == null) return null
        return when (nextOfflineAt.toLocalDate()) {
            today -> words.offlineFrom(nextOfflineAt.toLocalTime())
            today.plusDays(1) -> words.offlineTomorrowFrom(nextOfflineAt.toLocalTime())
            else -> null
        }
    }
}
