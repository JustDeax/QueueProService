package org.justdeax.queueservice.domain

import java.time.LocalTime

data class ServicePoint(
    val id: String,
    val name: String,
    val slotDurationMinutes: Long = 15,
    val openingTime: LocalTime = LocalTime.of(9, 0),
    val closingTime: LocalTime = LocalTime.of(18, 0),
    val organizationId: String = ""
)
