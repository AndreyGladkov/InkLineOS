package io.github.andreygladkov.inklineos.settings.offline.widget

import io.github.andreygladkov.inklineos.settings.offline.MONDAY_DATE
import io.github.andreygladkov.inklineos.settings.offline.at
import java.time.Duration
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class WidgetContentTest {
    private val words = object : WidgetWords {
        override val online = "online"
        override val offline = "offline"
        override val partialOffline = "partly offline"
        override fun partialOfflineUntil(time: LocalTime) = "partly offline until $time"
        override fun offlineUntil(time: LocalTime) = "offline until $time"
        override fun offlineFrom(time: LocalTime) = "offline from $time"
        override fun offlineTomorrowFrom(time: LocalTime) = "offline tomorrow from $time"
        override fun onlineToday(duration: String) = "today $duration"
        override fun hours(hours: Long) = "${hours}h"
        override fun minutes(minutes: Long) = "${minutes}m"
        override fun hoursMinutes(hours: Long, minutes: Long) = "${hours}h${minutes}m"
    }

    private val online = WidgetContent(MONDAY_DATE, modeOn = false, online = true, leavesAt = null, onlineToday = Duration.ofMinutes(135), nextOfflineAt = null)

    @Test
    fun `online shows the time online today`() {
        assertEquals("online", online.title(words))
        assertEquals(listOf("today 2h15m"), online.details(words))
    }

    @Test
    fun `the duration drops zero hours and zero minutes`() {
        assertEquals(listOf("today 45m"), online.copy(onlineToday = Duration.ofMinutes(45)).details(words))
        assertEquals(listOf("today 0m"), online.copy(onlineToday = Duration.ofSeconds(59)).details(words))
        assertEquals(listOf("today 3h"), online.copy(onlineToday = Duration.ofHours(3)).details(words))
    }

    @Test
    fun `a scheduled mode shows when it ends`() {
        val scheduled = online.copy(modeOn = true, online = false, leavesAt = at(MONDAY_DATE.plusDays(1), 7, 0))

        assertEquals("offline until 07:00", scheduled.title(words))
    }

    @Test
    fun `a mode entered by hand has no end`() {
        assertEquals("offline", online.copy(modeOn = true, online = false).title(words))
    }

    @Test
    fun `no network without the mode is offline too`() {
        assertEquals("offline", online.copy(online = false).title(words))
    }

    @Test
    fun `the next period is shown for today and tomorrow only`() {
        assertEquals("offline from 23:00", online.copy(nextOfflineAt = at(MONDAY_DATE, 23, 0)).details(words)[1])
        assertEquals("offline tomorrow from 13:00", online.copy(nextOfflineAt = at(MONDAY_DATE.plusDays(1), 13, 0)).details(words)[1])
        assertEquals(1, online.copy(nextOfflineAt = at(MONDAY_DATE.plusDays(2), 13, 0)).details(words).size)
    }

    @Test
    fun `the next period is not shown while the mode is on`() {
        val modeOn = online.copy(modeOn = true, online = false, nextOfflineAt = at(MONDAY_DATE, 23, 0))

        assertEquals(1, modeOn.details(words).size)
    }

    @Test
    fun `a partial mode says so while the network stays on`() {
        val partial = online.copy(modeOn = true, partial = true)

        assertEquals("partly offline", partial.title(words))
        assertEquals("partly offline until 07:00", partial.copy(leavesAt = at(MONDAY_DATE.plusDays(1), 7, 0)).title(words))
    }
}
