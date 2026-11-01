package org.justdeax.queueservice.service

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.repository.TicketRepository

class QueueProgressionService(
    private val repo: TicketRepository, private val scheduler: QueueScheduleService, private val clock: VirtualClock = VirtualClock()
) {
    fun callNext(pointId: String, earlyBufferMinutes: Long = 5): CallResult {
        val list = repo.findByServicePointId(pointId)
        if (list.any { it.status == TicketStatus.CALLED || it.status == TicketStatus.SERVING }) return CallResult.DeskBusy
        val next = list.filter { it.status == TicketStatus.WAITING }.minByOrNull { it.scheduledStartTime } ?: return CallResult.QueueEmpty
        val earliest = next.estimatedStartTime.minusMinutes(earlyBufferMinutes)
        if (clock.now().isBefore(earliest)) return CallResult.TooEarly(next, earliest)
        return CallResult.Success(update(next.copy(status = TicketStatus.CALLED, calledAt = clock.now())))
    }

    fun startServing(pointId: String): Ticket? =
        find(pointId, TicketStatus.CALLED)?.let { update(it.copy(status = TicketStatus.SERVING)) }

    fun completeServing(pointId: String): Ticket? =
        find(pointId, TicketStatus.SERVING)?.let { update(it.copy(status = TicketStatus.COMPLETED)) }

    fun addDelay(pointId: String, minutes: Long): Ticket? =
        find(pointId, TicketStatus.SERVING)?.let { update(it.copy(delayMinutes = it.delayMinutes + minutes)) }

    fun processTimeouts(pointId: String, timeoutMinutes: Long = 10): List<Ticket> =
        repo.findByServicePointId(pointId).filter { it.status == TicketStatus.CALLED && it.calledAt != null &&
            clock.now().isAfter(it.estimatedStartTime) && clock.now().isAfter(it.calledAt.plusMinutes(timeoutMinutes))
        }.map { update(it.copy(status = TicketStatus.CANCELLED)) }

    private fun find(pointId: String, status: TicketStatus) =
        repo.findByServicePointId(pointId).firstOrNull { it.status == status }

    private fun update(t: Ticket): Ticket {
        repo.save(t); scheduler.syncQueue(t.servicePointId); return repo.findById(t.id)!!
    }
}
