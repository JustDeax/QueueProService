package org.justdeax.queueservice

import org.justdeax.queueservice.repository.ServicePointRepository
import org.justdeax.queueservice.repository.TicketRepository
import org.justdeax.queueservice.service.QueueProgressionService
import org.justdeax.queueservice.service.QueueScheduleService
import org.justdeax.queueservice.service.ServicePointService
import org.justdeax.queueservice.service.TicketService
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class QueueScheduleTest {
    @Test
    fun testDynamicDelayAdjustment() {
        val ticketRepo = TicketRepository()
        val scheduler = QueueScheduleService(ticketRepo)
        val pointService = ServicePointService(ServicePointRepository())
        val ticketService = TicketService(ticketRepo, scheduler)
        val progression = QueueProgressionService(ticketRepo, scheduler)

        val desk = pointService.register("Desk 1", 15)
        ticketService.issueTicket(desk, "Alice")
        ticketService.issueTicket(desk, "Bob")
        ticketService.issueTicket(desk, "Charlie")

        progression.callNext(desk.id)
        progression.startServing(desk.id)
        progression.addDelay(desk.id, 10)

        val queue = ticketService.getQueue(desk.id)
        assertEquals(LocalTime.of(9, 0), queue[0].estimatedStartTime)
        assertEquals(10, queue[0].delayMinutes)
        assertEquals(LocalTime.of(9, 25), queue[1].estimatedStartTime)
        assertEquals(LocalTime.of(9, 40), queue[2].estimatedStartTime)
    }
}
