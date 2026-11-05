package org.justdeax.queueservice.domain

import java.time.LocalDateTime
import java.time.LocalTime

data class Desk(
    val id: String,
    val ownerId: Long = 0L,
    val name: String,
    val slotDurationMinutes: Long = 15,
    val maxWaitTimeMinutes: Long = 15,
    val openingTime: LocalTime = LocalTime.of(9, 0),
    val closingTime: LocalTime = LocalTime.of(18, 0),
    val createdAt: LocalDateTime = LocalDateTime.now()
)
