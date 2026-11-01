package org.justdeax.queueservice.service

import org.justdeax.queueservice.domain.Ticket
import org.justdeax.queueservice.domain.TicketStatus
import org.justdeax.queueservice.repository.TicketRepository

class QueueProgressionService(
    private val repo: TicketRepository, private val scheduler: QueueScheduleService,
    private val clock: VirtualClock = VirtualClock()
) {
    fun callNext(pointId: String): Ticket? = repo.findByServicePointId(pointId)
        .filter { it.status == TicketStatus.WAITING }
        .minByOrNull { it.scheduledStartTime }
        ?.let { update(it.copy(status = TicketStatus.CALLED, calledAt = clock.now())) }

    fun startServing(pointId: String): Ticket? =
        find(pointId, TicketStatus.CALLED)?.let { update(it.copy(status = TicketStatus.SERVING)) }

    fun completeServing(pointId: String): Ticket? =
        find(pointId, TicketStatus.SERVING)?.let { update(it.copy(status = TicketStatus.COMPLETED)) }

    fun addDelay(pointId: String, minutes: Long): Ticket? =
        find(pointId, TicketStatus.SERVING)?.let { update(it.copy(delayMinutes = it.delayMinutes + minutes)) }

    fun processTimeouts(pointId: String, timeoutMinutes: Long = 10): List<Ticket> =
        repo.findByServicePointId(pointId).filter {
            it.status == TicketStatus.CALLED && it.calledAt != null && !clock.now().isBefore(it.calledAt.plusMinutes(timeoutMinutes))
        }.map { update(it.copy(status = TicketStatus.CANCELLED)) }

    private fun find(pointId: String, status: TicketStatus) =
        repo.findByServicePointId(pointId).firstOrNull { it.status == status }

    private fun update(ticket: Ticket): Ticket {
        repo.save(ticket)
        scheduler.syncQueue(ticket.servicePointId)
        return repo.findById(ticket.id)!!
    }
}
