package org.justdeax.queueservice

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.repository.*
import org.justdeax.queueservice.service.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VirtualClockTimeoutTest {
    @Test
    fun testVirtualClockAndTimeoutCancellation() {
        val clock = VirtualClock()
        val ticketRepo = TicketRepository()
        val scheduler = QueueScheduleService(ticketRepo, clock)
        val pointService = ServicePointService(ServicePointRepository())
        val ticketService = TicketService(ticketRepo, scheduler, clock)
        val progression = QueueProgressionService(ticketRepo, scheduler, clock)
        val desk = pointService.register("Desk 1", 15)
        val today = clock.now().toLocalDate()

        val t1 = ticketService.issueTicket(desk, "Alice")
        val called = (progression.callNext(desk.id) as CallResult.Success).ticket
        assertEquals(today.atTime(9, 0), called.calledAt)

        clock.advanceMinutes(5)
        assertTrue(progression.processTimeouts(desk.id, 10).isEmpty())

        clock.advanceMinutes(6)
        val cancelled = progression.processTimeouts(desk.id, 10)
        assertEquals(1, cancelled.size)
        assertEquals(TicketStatus.CANCELLED, cancelled[0].status)
    }
}
