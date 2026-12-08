package io.github.andreygladkov.inklineos.settings.offline.widget

import io.github.andreygladkov.inklineos.settings.offline.DurationWords
import io.github.andreygladkov.inklineos.settings.offline.format
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

interface WidgetWords : DurationWords {
    val online: String
    val offline: String
    val partialOffline: String
    fun offlineUntil(time: LocalTime): String
    fun partialOfflineUntil(time: LocalTime): String
    fun offlineFrom(time: LocalTime): String
    fun offlineTomorrowFrom(time: LocalTime): String
    fun onlineToday(duration: String): String
}

data class WidgetContent(
    val today: LocalDate,
    val modeOn: Boolean,
    val partial: Boolean = false,
    val online: Boolean,
    val leavesAt: LocalDateTime?,
    val onlineToday: Duration,
    val nextOfflineAt: LocalDateTime?,
) {
    fun title(words: WidgetWords): String = when {
        partial && leavesAt != null -> words.partialOfflineUntil(leavesAt.toLocalTime())
        partial -> words.partialOffline
        modeOn && leavesAt != null -> words.offlineUntil(leavesAt.toLocalTime())
        modeOn || !online -> words.offline
        else -> words.online
    }

    fun details(words: WidgetWords): List<String> = listOfNotNull(words.onlineToday(words.format(onlineToday)), nextOffline(words))

    private fun nextOffline(words: WidgetWords): String? {
        if (modeOn || nextOfflineAt == null) return null
        return when (nextOfflineAt.toLocalDate()) {
            today -> words.offlineFrom(nextOfflineAt.toLocalTime())
            today.plusDays(1) -> words.offlineTomorrowFrom(nextOfflineAt.toLocalTime())
            else -> null
        }
    }
}
