package org.justdeax.queueservice.service

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class VirtualClock(
    private var current: LocalDateTime = LocalDate.now().atTime(LocalTime.of(9, 0))
) : AppClock {
    override fun now(): LocalDateTime = current

    fun advanceMinutes(minutes: Long): LocalDateTime {
        current = current.plusMinutes(minutes)
        return current
    }

    fun advanceDays(days: Long): LocalDateTime {
        current = current.plusDays(days)
        return current
    }

    fun setTime(time: LocalDateTime) {
        current = time
    }
}
