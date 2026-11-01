package org.justdeax.queueservice.service

import java.time.LocalTime

class VirtualClock(private var current: LocalTime = LocalTime.of(9, 0)) {
    fun now(): LocalTime = current

    fun advanceMinutes(minutes: Long): LocalTime {
        current = current.plusMinutes(minutes)
        return current
    }

    fun setTime(time: LocalTime) {
        current = time
    }
}
