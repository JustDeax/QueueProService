package org.justdeax.queueservice.service

import org.justdeax.queueservice.domain.ServicePoint
import org.justdeax.queueservice.domain.Ticket
import org.justdeax.queueservice.repository.TicketRepository
import java.time.LocalTime
import java.util.UUID

class TicketService(
    private val repo: TicketRepository,
    private val scheduler: QueueScheduleService,
    private val clock: VirtualClock = VirtualClock()
) {
    fun issueTicket(point: ServicePoint, client: String, preferredTime: LocalTime? = null): Ticket {
        val slots = scheduler.getAvailableSlots(point, clock.now())
        val startTime = if (preferredTime != null && slots.contains(preferredTime)) preferredTime
            else slots.firstOrNull() ?: error("No available slots for ${point.name}")
        val ticket = Ticket(
            id = UUID.randomUUID().toString().take(8),
            number = "T-${getQueue(point.id).size + 1}",
            servicePointId = point.id,
            clientName = client,
            scheduledStartTime = startTime,
            durationMinutes = point.slotDurationMinutes
        )
        repo.save(ticket)
        scheduler.syncQueue(point.id)
        return repo.findById(ticket.id)!!
    }

    fun getQueue(pointId: String): List<Ticket> =
        repo.findByServicePointId(pointId).sortedBy { it.scheduledStartTime }
}
