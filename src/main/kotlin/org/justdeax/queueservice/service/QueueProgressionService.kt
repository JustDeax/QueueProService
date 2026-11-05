package org.justdeax.queueservice.service

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.repository.TicketRepository
import java.util.concurrent.CopyOnWriteArrayList

class QueueProgressionService(
    private val repo: TicketRepository, private val scheduler: QueueScheduleService, private val clock: AppClock = VirtualClock()
) {
    private val listeners = CopyOnWriteArrayList<QueueEventListener>()
    fun addListener(l: QueueEventListener) = listeners.add(l)
    private fun emit(e: QueueEvent) = listeners.forEach { runCatching { it.onEvent(e) } }

    fun callNext(deskId: String, earlyBufferMinutes: Long = 5): CallResult {
        val list = repo.findByDeskId(deskId)
        if (list.any { it.status == TicketStatus.CALLED || it.status == TicketStatus.SERVING }) return CallResult.DeskBusy
        val next = list.filter { it.status == TicketStatus.WAITING }.minByOrNull { it.scheduledStartTime } ?: return CallResult.QueueEmpty
        val earliest = next.estimatedStartTime.minusMinutes(earlyBufferMinutes)
        if (clock.now().isBefore(earliest)) return CallResult.TooEarly(next, earliest)
        return CallResult.Success(update(next.copy(status = TicketStatus.CALLED, calledAt = clock.now())) { TicketCalled(it) })
    }

    fun startServing(deskId: String): Ticket? = find(deskId, TicketStatus.CALLED)?.let { update(it.copy(status = TicketStatus.SERVING)) { s -> TicketServingStarted(s) } }
    fun completeServing(deskId: String): Ticket? = find(deskId, TicketStatus.SERVING)?.let { update(it.copy(status = TicketStatus.COMPLETED)) { s -> TicketCompleted(s) } }
    fun addDelay(deskId: String, minutes: Long): Ticket? = find(deskId, TicketStatus.SERVING)?.let { update(it.copy(delayMinutes = it.delayMinutes + minutes)) }
    fun cancelTicket(id: String): Ticket? = repo.findById(id)?.takeIf { it.status != TicketStatus.COMPLETED && it.status != TicketStatus.CANCELLED }
        ?.let { update(it.copy(status = TicketStatus.CANCELLED)) { s -> TicketCancelled(s) } }

    fun processTimeouts(deskId: String, timeoutMinutes: Long = 10): List<Ticket> = repo.findByDeskId(deskId)
        .filter { it.status == TicketStatus.CALLED && it.calledAt != null && !clock.now().isBefore(it.estimatedStartTime) && !clock.now().isBefore(it.calledAt.plusMinutes(timeoutMinutes)) }
        .map { update(it.copy(status = TicketStatus.CANCELLED)) { s -> TicketNoShow(s) } }

    private fun find(deskId: String, status: TicketStatus) = repo.findByDeskId(deskId).firstOrNull { it.status == status }
    private fun update(t: Ticket, event: ((Ticket) -> QueueEvent)? = null): Ticket {
        repo.save(t); scheduler.syncQueue(t.deskId); return repo.findById(t.id)!!.also { s -> event?.let { emit(it(s)) } }
    }
}
