package org.justdeax.queueservice.service

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.repository.TicketRepository
import java.time.LocalDate
import java.time.LocalDateTime

class QueueScheduleService(
    private val repository: TicketRepository, private val clock: VirtualClock = VirtualClock()
) {
    fun syncQueue(pointId: String) {
        var lastEnd: LocalDateTime? = null
        repository.findByServicePointId(pointId).sortedBy { it.scheduledStartTime }.forEach { ticket ->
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

    fun getAvailableSlots(point: ServicePoint, date: LocalDate, fromTime: LocalDateTime = clock.now()): List<LocalDateTime> {
        val active = repository.findByServicePointId(point.id)
            .filter { it.status != TicketStatus.COMPLETED && it.status != TicketStatus.CANCELLED }
        val slots = mutableListOf<LocalDateTime>()
        var slot = date.atTime(point.openingTime)
        val limit = date.atTime(point.closingTime).minusMinutes(point.slotDurationMinutes)
        while (!slot.isAfter(limit)) {
            val end = slot.plusMinutes(point.slotDurationMinutes)
            if (!slot.isBefore(fromTime) && active.none { it.estimatedStartTime.isBefore(end) && slot.isBefore(it.estimatedEndTime) }) slots.add(slot)
            slot = end
        }
        return slots
    }
}
