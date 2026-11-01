package org.justdeax.queueservice.domain

import java.time.LocalDateTime

data class Ticket(
    val id: String,
    val number: String,
    val servicePointId: String,
    val clientName: String,
    val status: TicketStatus = TicketStatus.WAITING,
    val scheduledStartTime: LocalDateTime,
    val estimatedStartTime: LocalDateTime = scheduledStartTime,
    val durationMinutes: Long = 15,
    val delayMinutes: Long = 0,
    val calledAt: LocalDateTime? = null,
    val chatId: Long? = null
) {
    val estimatedEndTime: LocalDateTime
        get() = estimatedStartTime.plusMinutes(durationMinutes + delayMinutes)
}
