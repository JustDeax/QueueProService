package org.justdeax.queueservice

import org.justdeax.queueservice.domain.CallResult
import org.justdeax.queueservice.repository.*
import org.justdeax.queueservice.service.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CallProgressionResultTest {
    @Test
    fun testCallResultVariants() {
        val clock = VirtualClock()
        val ticketRepo = TicketRepository()
        val scheduler = QueueScheduleService(ticketRepo, clock)
        val pointService = ServicePointService(ServicePointRepository())
        val ticketService = TicketService(ticketRepo, scheduler, clock)
        val progression = QueueProgressionService(ticketRepo, scheduler, clock)
        val desk = pointService.register("Desk 1", 15)
        val today = clock.now().toLocalDate()

        assertEquals(CallResult.QueueEmpty, progression.callNext(desk.id))
        ticketService.issueTicket(desk, "Alice")
        ticketService.issueTicket(desk, "Bob")

        assertTrue(progression.callNext(desk.id) is CallResult.Success)
        assertEquals(CallResult.DeskBusy, progression.callNext(desk.id))

        progression.startServing(desk.id)
        assertEquals(CallResult.DeskBusy, progression.callNext(desk.id))

        progression.completeServing(desk.id)
        val tooEarly = progression.callNext(desk.id) as CallResult.TooEarly
        assertEquals(today.atTime(9, 10), tooEarly.earliestCallTime)

        clock.advanceMinutes(10)
        assertTrue(progression.callNext(desk.id) is CallResult.Success)
    }
}
