package org.justdeax.queueservice.domain

import java.time.LocalTime

data class Ticket(
    val id: String,
    val number: String,
    val servicePointId: String,
    val clientName: String,
    val status: TicketStatus = TicketStatus.WAITING,
    val scheduledStartTime: LocalTime,
    val estimatedStartTime: LocalTime = scheduledStartTime,
    val durationMinutes: Long = 15,
    val delayMinutes: Long = 0,
    val calledAt: LocalTime? = null
) {
    val estimatedEndTime: LocalTime
        get() = estimatedStartTime.plusMinutes(durationMinutes + delayMinutes)
}
