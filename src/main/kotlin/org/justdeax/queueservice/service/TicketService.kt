package org.justdeax.queueservice.service

import org.justdeax.queueservice.domain.ServicePoint
import org.justdeax.queueservice.domain.Ticket
import org.justdeax.queueservice.repository.TicketRepository
import java.time.LocalDateTime
import java.util.UUID

class TicketService(
    private val repo: TicketRepository, private val scheduler: QueueScheduleService,
    private val clock: VirtualClock = VirtualClock()
) {
    fun issueTicket(point: ServicePoint, client: String, preferredTime: LocalDateTime? = null): Ticket {
        val start = if (preferredTime != null && isAvailable(point, preferredTime)) preferredTime
            else findEarliestSlot(point)
        val ticket = Ticket(
            id = UUID.randomUUID().toString().take(8),
            number = "T-${getQueue(point.id).size + 1}",
            servicePointId = point.id,
            clientName = client,
            scheduledStartTime = start,
            durationMinutes = point.slotDurationMinutes
        )
        repo.save(ticket)
        scheduler.syncQueue(point.id)
        return repo.findById(ticket.id)!!
    }

    fun getQueue(pointId: String): List<Ticket> =
        repo.findByServicePointId(pointId).sortedBy { it.scheduledStartTime }

    private fun isAvailable(p: ServicePoint, t: LocalDateTime): Boolean =
        scheduler.getAvailableSlots(p, t.toLocalDate(), clock.now()).contains(t)

    private fun findEarliestSlot(p: ServicePoint): LocalDateTime =
        (0L..14L).firstNotNullOfOrNull {
            scheduler.getAvailableSlots(p, clock.now().toLocalDate().plusDays(it), clock.now()).firstOrNull()
        } ?: error("No available slots found for ${p.name}")
}
