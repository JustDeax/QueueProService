package org.justdeax.queueservice.service

import org.justdeax.queueservice.domain.ServicePoint
import org.justdeax.queueservice.domain.TicketStatus
import org.justdeax.queueservice.repository.TicketRepository
import java.time.LocalTime

class QueueScheduleService(private val repository: TicketRepository) {
    fun syncQueue(pointId: String) {
        val tickets = repository.findByServicePointId(pointId).sortedBy { it.scheduledStartTime }
        var lastEnd: LocalTime? = null
        tickets.forEach { ticket ->
            val updated = when (ticket.status) {
                TicketStatus.CANCELLED -> ticket
                TicketStatus.COMPLETED -> ticket.also { lastEnd = it.estimatedEndTime }
                else -> {
                    val prev = lastEnd
                    val start = if (prev != null && prev.isAfter(ticket.scheduledStartTime)) prev else ticket.scheduledStartTime
                    ticket.copy(estimatedStartTime = start).also { lastEnd = it.estimatedEndTime }
                }
            }
            repository.save(updated)
        }
    }

    fun getAvailableSlots(point: ServicePoint, fromTime: LocalTime = point.openingTime): List<LocalTime> {
        val active = repository.findByServicePointId(point.id)
            .filter { it.status != TicketStatus.COMPLETED && it.status != TicketStatus.CANCELLED }
        val slots = mutableListOf<LocalTime>()
        var slot = point.openingTime
        while (!slot.isAfter(point.closingTime.minusMinutes(point.slotDurationMinutes))) {
            val end = slot.plusMinutes(point.slotDurationMinutes)
            if (!slot.isBefore(fromTime) && active.none { it.estimatedStartTime.isBefore(end) && slot.isBefore(it.estimatedEndTime) }) slots.add(slot)
            slot = end
        }
        return slots
    }
}
