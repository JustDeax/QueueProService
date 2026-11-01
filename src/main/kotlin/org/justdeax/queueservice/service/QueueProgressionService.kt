package org.justdeax.queueservice.service

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.repository.TicketRepository
import java.util.concurrent.CopyOnWriteArrayList

class QueueProgressionService(
    private val repo: TicketRepository, private val scheduler: QueueScheduleService, private val clock: VirtualClock = VirtualClock()
) {
    private val listeners = CopyOnWriteArrayList<QueueEventListener>()
    fun addListener(l: QueueEventListener) = listeners.add(l)
    fun removeListener(l: QueueEventListener) = listeners.remove(l)
    private fun emit(e: QueueEvent) = listeners.forEach { runCatching { it.onEvent(e) } }

    fun callNext(pointId: String, earlyBufferMinutes: Long = 5): CallResult {
        val list = repo.findByServicePointId(pointId)
        if (list.any { it.status == TicketStatus.CALLED || it.status == TicketStatus.SERVING }) return CallResult.DeskBusy
        val next = list.filter { it.status == TicketStatus.WAITING }.minByOrNull { it.scheduledStartTime } ?: return CallResult.QueueEmpty
        val earliest = next.estimatedStartTime.minusMinutes(earlyBufferMinutes)
        if (clock.now().isBefore(earliest)) return CallResult.TooEarly(next, earliest)
        return CallResult.Success(update(next.copy(status = TicketStatus.CALLED, calledAt = clock.now())) { TicketCalled(it) })
    }

    fun startServing(pointId: String): Ticket? = find(pointId, TicketStatus.CALLED)?.let { update(it.copy(status = TicketStatus.SERVING)) { s -> TicketServingStarted(s) } }
    fun completeServing(pointId: String): Ticket? = find(pointId, TicketStatus.SERVING)?.let { update(it.copy(status = TicketStatus.COMPLETED)) { s -> TicketCompleted(s) } }
    fun addDelay(pointId: String, minutes: Long): Ticket? = find(pointId, TicketStatus.SERVING)?.let { update(it.copy(delayMinutes = it.delayMinutes + minutes)) }
    fun cancelTicket(id: String): Ticket? = repo.findById(id)?.takeIf { it.status != TicketStatus.COMPLETED && it.status != TicketStatus.CANCELLED }
        ?.let { update(it.copy(status = TicketStatus.CANCELLED)) { s -> TicketCancelled(s) } }

    fun processTimeouts(pointId: String, timeoutMinutes: Long = 10): List<Ticket> = repo.findByServicePointId(pointId)
        .filter { it.status == TicketStatus.CALLED && it.calledAt != null && !clock.now().isBefore(it.estimatedStartTime) && !clock.now().isBefore(it.calledAt.plusMinutes(timeoutMinutes)) }
        .map { update(it.copy(status = TicketStatus.CANCELLED)) { s -> TicketNoShow(s) } }

    private fun find(pointId: String, status: TicketStatus) = repo.findByServicePointId(pointId).firstOrNull { it.status == status }
    private fun update(t: Ticket, event: ((Ticket) -> QueueEvent)? = null): Ticket {
        repo.save(t); scheduler.syncQueue(t.servicePointId); return repo.findById(t.id)!!.also { s -> event?.let { emit(it(s)) } }
    }
}
