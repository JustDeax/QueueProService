package org.justdeax.queueservice

import org.justdeax.queueservice.repository.*
import org.justdeax.queueservice.service.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DelayedSlotAvailabilityTest {
    @Test
    fun testDelayBlocksSubsequentSlots() {
        val clock = VirtualClock()
        val ticketRepo = TicketRepository()
        val scheduler = QueueScheduleService(ticketRepo, clock)
        val pointService = ServicePointService(ServicePointRepository())
        val ticketService = TicketService(ticketRepo, scheduler, clock)
        val progression = QueueProgressionService(ticketRepo, scheduler, clock)
        val desk = pointService.register("Desk 1", 15)
        val today = clock.now().toLocalDate()

        ticketService.issueTicket(desk, "Alice")
        progression.callNext(desk.id)
        progression.startServing(desk.id)
        progression.addDelay(desk.id, 10)

        val slots = scheduler.getAvailableSlots(desk, today)
        assertTrue(today.atTime(9, 15) !in slots)
        assertEquals(today.atTime(9, 30), slots.first())
    }
}
