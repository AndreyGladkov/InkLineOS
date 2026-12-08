package io.github.andreygladkov.inklineos.settings.offline

import java.time.DayOfWeek
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SUNDAY
import java.time.LocalTime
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
    fun `an interval with its own kind keeps it`() {
        val partial = lunch.copy(kind = OfflineKind.PARTIAL)
        val full = night.copy(kind = OfflineKind.FULL)

        assertEquals("13:00-14:00-17-P", IntervalCodec.encode(listOf(partial)))
        assertEquals(listOf(partial, full, lunch), IntervalCodec.decode(IntervalCodec.encode(listOf(partial, full, lunch))))
    }

    @Test
    fun `a named interval keeps its name whatever it is made of`() {
        val named = night.copy(name = "Сон; без-сети 23:00")
        val namedPartial = lunch.copy(kind = OfflineKind.PARTIAL, name = "Обед")

        assertEquals(listOf(named, namedPartial, lunch), IntervalCodec.decode(IntervalCodec.encode(listOf(named, namedPartial, lunch))))
    }

    @Test
    fun `an unnamed interval is written as before names`() {
        assertEquals("13:00-14:00-17-P", IntervalCodec.encode(listOf(lunch.copy(kind = OfflineKind.PARTIAL, name = ""))))
    }
}
