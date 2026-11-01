package org.justdeax.queueservice.service

import java.time.LocalDate
import java.time.LocalDateTime

interface AppClock {
    fun now(): LocalDateTime
    fun today(): LocalDate = now().toLocalDate()
}

open class SystemClock : AppClock {
    override fun now(): LocalDateTime = LocalDateTime.now()
    companion object : SystemClock()
}
