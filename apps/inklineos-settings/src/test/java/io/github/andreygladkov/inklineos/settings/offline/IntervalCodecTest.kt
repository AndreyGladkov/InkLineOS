package io.github.andreygladkov.inklineos.settings.offline

import java.time.DayOfWeek
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SUNDAY
import java.time.LocalTime
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals

class IntervalCodecTest {
    private val night = OfflineInterval(LocalTime.of(23, 0), LocalTime.of(7, 30), DayOfWeek.entries.toSet())
    private val lunch = OfflineInterval(LocalTime.of(13, 0), LocalTime.of(14, 0), setOf(SUNDAY, MONDAY))

    @Test
    fun `intervals survive a round trip`() {
        assertEquals(listOf(night, lunch), IntervalCodec.decode(IntervalCodec.encode(listOf(night, lunch))))
    }

    @Test
    fun `days are written as ISO weekday numbers in order`() {
        assertEquals("13:00-14:00-17", IntervalCodec.encode(listOf(lunch)))
    }

    @Test
    fun `no intervals is an empty text`() {
        assertEquals("", IntervalCodec.encode(emptyList()))
        assertEquals(emptyList(), IntervalCodec.decode(""))
    }

    @Test
    fun `a named interval keeps its name whatever it is made of`() {
        val named = night.copy(name = "Сон; без-сети 23:00")

        assertEquals(listOf(named, lunch), IntervalCodec.decode(IntervalCodec.encode(listOf(named, lunch))))
    }

    @Test
    fun `the kind written by builds with a partial mode is read past`() {
        val name = Base64.getEncoder().encodeToString("Обед".toByteArray())

        assertEquals(listOf(lunch, lunch, lunch.copy(name = "Обед")), IntervalCodec.decode("13:00-14:00-17-P;13:00-14:00-17-F;13:00-14:00-17-P-$name"))
        assertEquals("13:00-14:00-17--$name", IntervalCodec.encode(listOf(lunch.copy(name = "Обед"))))
    }
}
