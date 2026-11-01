package org.justdeax.queueservice.service

import org.justdeax.queueservice.domain.Ticket
import org.justdeax.queueservice.domain.TicketStatus
import org.justdeax.queueservice.repository.TicketRepository

class QueueProgressionService(
    private val repo: TicketRepository,
    private val scheduler: QueueScheduleService
) {
    fun callNext(pointId: String): Ticket? = repo.findByServicePointId(pointId)
        .filter { it.status == TicketStatus.WAITING }
        .minByOrNull { it.scheduledStartTime }?.let { update(it.copy(status = TicketStatus.CALLED)) }

    fun startServing(pointId: String): Ticket? =
        find(pointId, TicketStatus.CALLED)?.let { update(it.copy(status = TicketStatus.SERVING)) }

    fun completeServing(pointId: String): Ticket? =
        find(pointId, TicketStatus.SERVING)?.let { update(it.copy(status = TicketStatus.COMPLETED)) }

    fun addDelay(pointId: String, minutes: Long): Ticket? =
        find(pointId, TicketStatus.SERVING)?.let { update(it.copy(delayMinutes = it.delayMinutes + minutes)) }

    private fun find(pointId: String, status: TicketStatus) =
        repo.findByServicePointId(pointId).firstOrNull { it.status == status }

    private fun update(ticket: Ticket): Ticket {
        repo.save(ticket)
        scheduler.syncQueue(ticket.servicePointId)
        return repo.findById(ticket.id)!!
    }
}
