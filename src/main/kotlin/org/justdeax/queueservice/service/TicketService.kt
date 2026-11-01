package org.justdeax.queueservice.service

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.repository.TicketRepository
import java.time.LocalDateTime
import java.util.UUID

class TicketService(
    private val repo: TicketRepository, private val scheduler: QueueScheduleService,
    private val clock: AppClock = VirtualClock()
) {
    fun issueTicket(point: ServicePoint, client: String, preferredTime: LocalDateTime? = null, chatId: Long? = null): Ticket {
        val start = if (preferredTime != null && isAvailable(point, preferredTime)) preferredTime else findEarliestSlot(point)
        val ticket = Ticket(UUID.randomUUID().toString().take(8), "T-${getQueue(point.id).size + 1}", point.id, client, scheduledStartTime = start, durationMinutes = point.slotDurationMinutes, chatId = chatId)
        repo.save(ticket); scheduler.syncQueue(point.id); return repo.findById(ticket.id)!!
    }

    fun getQueue(pointId: String): List<Ticket> = repo.findByServicePointId(pointId).sortedBy { it.scheduledStartTime }
    fun getActiveTickets(chatId: Long): List<Ticket> = repo.findActiveByChatId(chatId)

    fun cancelByCustomer(ticketId: String, chatId: Long): Ticket? {
        val t = repo.findById(ticketId)?.takeIf { it.chatId == chatId && it.status != TicketStatus.COMPLETED && it.status != TicketStatus.CANCELLED } ?: return null
        repo.save(t.copy(status = TicketStatus.CANCELLED)); scheduler.syncQueue(t.servicePointId); return repo.findById(t.id)
    }

    private fun isAvailable(p: ServicePoint, t: LocalDateTime): Boolean = scheduler.getAvailableSlots(p, t.toLocalDate(), clock.now()).contains(t)
    private fun findEarliestSlot(p: ServicePoint): LocalDateTime = (0L..14L).firstNotNullOfOrNull {
        scheduler.getAvailableSlots(p, clock.now().toLocalDate().plusDays(it), clock.now()).firstOrNull()
    } ?: error("No available slots found for ${p.name}")
}
