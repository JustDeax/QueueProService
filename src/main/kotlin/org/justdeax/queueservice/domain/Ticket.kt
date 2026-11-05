package org.justdeax.queueservice.domain

import java.time.LocalDateTime

data class Ticket(
    val id: String,
    val number: String,
    val deskId: String,
    val clientName: String,
    val clientUsername: String? = null,
    val status: TicketStatus = TicketStatus.WAITING,
    val scheduledStartTime: LocalDateTime,
    val estimatedStartTime: LocalDateTime = scheduledStartTime,
    val durationMinutes: Long = 15,
    val delayMinutes: Long = 0,
    val calledAt: LocalDateTime? = null,
    val chatId: Long? = null,
    val issuedAt: LocalDateTime = LocalDateTime.now()
) {
    val estimatedEndTime: LocalDateTime
        get() = estimatedStartTime.plusMinutes(durationMinutes + delayMinutes)
}
