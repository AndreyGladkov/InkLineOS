package io.github.andreygladkov.inklineos.settings.offline

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

class TimeTodayTest {
    private val zone = ZoneId.of("Europe/Moscow")

    private fun instant(hour: Int, minute: Int, date: LocalDate = MONDAY_DATE): Instant =
        at(date, hour, minute).atZone(zone).toInstant()

    @Test
    fun `closed stretches add up`() {
        val day = TimeToday(MONDAY_DATE)
            .update(true, instant(8, 0), zone)
            .update(false, instant(9, 30), zone)
            .update(true, instant(12, 0), zone)
            .update(false, instant(12, 15), zone)

        assertEquals(Duration.ofMinutes(105), day.total(instant(20, 0), zone))
    }

    @Test
    fun `the open stretch counts up to now`() {
        val day = TimeToday(MONDAY_DATE).update(true, instant(10, 0), zone)

        assertEquals(Duration.ofMinutes(45), day.total(instant(10, 45), zone))
    }

    @Test
    fun `repeated online or offline updates do not restart the stretch`() {
        val day = TimeToday(MONDAY_DATE)
            .update(true, instant(10, 0), zone)
            .update(true, instant(10, 30), zone)
            .update(false, instant(11, 0), zone)
            .update(false, instant(11, 30), zone)

        assertEquals(Duration.ofHours(1), day.total(instant(12, 0), zone))
    }

    @Test
    fun `a new day starts from zero`() {
        val sunday = TimeToday(SUNDAY_DATE)
            .update(true, instant(10, 0, SUNDAY_DATE), zone)
            .update(false, instant(11, 0, SUNDAY_DATE), zone)

        assertEquals(Duration.ZERO, sunday.total(instant(9, 0), zone))
    }

    @Test
    fun `a stretch across midnight counts from midnight`() {
        val day = TimeToday(SUNDAY_DATE).update(true, instant(22, 0, SUNDAY_DATE), zone)

        assertEquals(Duration.ofMinutes(90), day.total(instant(1, 30), zone))
        assertEquals(Duration.ofMinutes(90), day.update(false, instant(1, 30), zone).total(instant(9, 0), zone))
    }

    @Test
    fun `a clock set back does not count negative time`() {
        val day = TimeToday(MONDAY_DATE).update(true, instant(10, 0), zone)

        assertEquals(Duration.ZERO, day.update(false, instant(9, 0), zone).total(instant(9, 30), zone))
    }

    @Test
    fun `an open stretch is running and a closed one is not`() {
        val open = TimeToday(MONDAY_DATE).update(true, instant(10, 0), zone)

        assertEquals(true, open.isRunning(instant(11, 0), zone))
        assertEquals(false, open.update(false, instant(11, 0), zone).isRunning(instant(12, 0), zone))
    }
}
