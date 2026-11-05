package org.justdeax.queueservice.service

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.repository.TicketRepository
import java.time.LocalDateTime
import java.util.UUID

class TicketService(
    private val repo: TicketRepository, private val scheduler: QueueScheduleService,
    private val clock: AppClock = VirtualClock()
) {
    fun issueTicket(
        desk: Desk, client: String, preferredTime: LocalDateTime? = null,
        chatId: Long? = null, clientUsername: String? = null
    ): Ticket {
        val start = if (preferredTime != null && isAvailable(desk, preferredTime)) preferredTime else findEarliestSlot(desk)
        val ticket = Ticket(
            UUID.randomUUID().toString().take(8), "T-${getQueue(desk.id).size + 1}", desk.id, client,
            clientUsername = clientUsername, scheduledStartTime = start, durationMinutes = desk.slotDurationMinutes,
            chatId = chatId, issuedAt = clock.now()
        )
        repo.save(ticket); scheduler.syncQueue(desk.id); return repo.findById(ticket.id)!!
    }

    fun getQueue(deskId: String): List<Ticket> = repo.findByDeskId(deskId).sortedBy { it.scheduledStartTime }
    fun getActiveTickets(chatId: Long): List<Ticket> = repo.findActiveByChatId(chatId)
    fun deleteAll() = repo.deleteAll()

    fun cancelByCustomer(ticketId: String, chatId: Long): Ticket? {
        val t = repo.findById(ticketId)?.takeIf { it.chatId == chatId && it.status != TicketStatus.COMPLETED && it.status != TicketStatus.CANCELLED } ?: return null
        repo.save(t.copy(status = TicketStatus.CANCELLED)); scheduler.syncQueue(t.deskId); return repo.findById(t.id)
    }

    private fun isAvailable(d: Desk, t: LocalDateTime): Boolean = scheduler.getAvailableSlots(d, t.toLocalDate(), clock.now()).contains(t)
    private fun findEarliestSlot(d: Desk): LocalDateTime = (0L..14L).firstNotNullOfOrNull {
        scheduler.getAvailableSlots(d, clock.now().toLocalDate().plusDays(it), clock.now()).firstOrNull()
    } ?: error("No available slots found for ${d.name}")
}
