package org.justdeax.queueservice

import org.justdeax.queueservice.domain.CallResult
import org.justdeax.queueservice.domain.TicketStatus
import org.justdeax.queueservice.repository.ServicePointRepository
import org.justdeax.queueservice.repository.TicketRepository
import org.justdeax.queueservice.service.QueueProgressionService
import org.justdeax.queueservice.service.QueueScheduleService
import org.justdeax.queueservice.service.ServicePointService
import org.justdeax.queueservice.service.TicketService
import kotlin.test.Test
import kotlin.test.assertEquals

class QueueProgressionTest {
    @Test
    fun testStatusTransitions() {
        val ticketRepo = TicketRepository()
        val scheduler = QueueScheduleService(ticketRepo)
        val pointService = ServicePointService(ServicePointRepository())
        val ticketService = TicketService(ticketRepo, scheduler)
        val progression = QueueProgressionService(ticketRepo, scheduler)

        val desk = pointService.register("Desk 1", 15)
        ticketService.issueTicket(desk, "Alice")

        val called = (progression.callNext(desk.id) as CallResult.Success).ticket
        assertEquals(TicketStatus.CALLED, called.status)

        val serving = progression.startServing(desk.id)
        assertEquals(TicketStatus.SERVING, serving?.status)

        val completed = progression.completeServing(desk.id)
        assertEquals(TicketStatus.COMPLETED, completed?.status)
    }
}
