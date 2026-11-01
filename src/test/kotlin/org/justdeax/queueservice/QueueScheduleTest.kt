package org.justdeax.queueservice

import org.justdeax.queueservice.repository.*
import org.justdeax.queueservice.service.*
import kotlin.test.Test
import kotlin.test.assertEquals

class QueueScheduleTest {
    @Test
    fun testDynamicDelayAdjustment() {
        val clock = VirtualClock()
        val ticketRepo = TicketRepository()
        val scheduler = QueueScheduleService(ticketRepo, clock)
        val pointService = ServicePointService(ServicePointRepository())
        val ticketService = TicketService(ticketRepo, scheduler, clock)
        val progression = QueueProgressionService(ticketRepo, scheduler, clock)

        val desk = pointService.register("Desk 1", 15)
        ticketService.issueTicket(desk, "Alice")
        ticketService.issueTicket(desk, "Bob")
        ticketService.issueTicket(desk, "Charlie")

        progression.callNext(desk.id)
        progression.startServing(desk.id)
        progression.addDelay(desk.id, 10)

        val queue = ticketService.getQueue(desk.id)
        val today = clock.now().toLocalDate()
        assertEquals(today.atTime(9, 0), queue[0].estimatedStartTime)
        assertEquals(10, queue[0].delayMinutes)
        assertEquals(today.atTime(9, 25), queue[1].estimatedStartTime)
        assertEquals(today.atTime(9, 40), queue[2].estimatedStartTime)
    }
}
