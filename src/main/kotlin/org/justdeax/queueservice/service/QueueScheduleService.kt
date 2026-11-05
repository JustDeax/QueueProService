package org.justdeax.queueservice.service

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.repository.TicketRepository
import java.time.LocalDate
import java.time.LocalDateTime

class QueueScheduleService(
    private val repository: TicketRepository, private val clock: AppClock = VirtualClock()
) {
    fun syncQueue(deskId: String) {
        var lastEnd: LocalDateTime? = null
        repository.findByDeskId(deskId).sortedBy { it.scheduledStartTime }.forEach { ticket ->
            val updated = when (ticket.status) {
                TicketStatus.CANCELLED -> ticket
                TicketStatus.COMPLETED -> ticket.also { lastEnd = it.estimatedEndTime }
                else -> {
                    val start = lastEnd?.takeIf { it.isAfter(ticket.scheduledStartTime) } ?: ticket.scheduledStartTime
                    ticket.copy(estimatedStartTime = start).also { lastEnd = it.estimatedEndTime }
                }
            }
            repository.save(updated)
        }
    }

    fun getAvailableSlots(desk: Desk, date: LocalDate, fromTime: LocalDateTime = clock.now()): List<LocalDateTime> {
        val active = repository.findByDeskId(desk.id)
            .filter { it.status != TicketStatus.COMPLETED && it.status != TicketStatus.CANCELLED }
        val slots = mutableListOf<LocalDateTime>()
        var slot = date.atTime(desk.openingTime)
        val limit = date.atTime(desk.closingTime).minusMinutes(desk.slotDurationMinutes)
        while (!slot.isAfter(limit)) {
            val end = slot.plusMinutes(desk.slotDurationMinutes)
            if (!slot.isBefore(fromTime) && active.none { it.estimatedStartTime.isBefore(end) && slot.isBefore(it.estimatedEndTime) }) slots.add(slot)
            slot = end
        }
        return slots
    }
}
