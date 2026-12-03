package io.github.andreygladkov.inklineos.settings.offline

import java.time.LocalDate
import java.time.LocalDateTime

val FRIDAY_DATE: LocalDate = LocalDate.of(2026, 11, 27)
val SATURDAY_DATE: LocalDate = FRIDAY_DATE.plusDays(1)
val SUNDAY_DATE: LocalDate = FRIDAY_DATE.plusDays(2)
val MONDAY_DATE: LocalDate = FRIDAY_DATE.plusDays(3)

fun at(date: LocalDate, hour: Int, minute: Int): LocalDateTime = date.atTime(hour, minute)
