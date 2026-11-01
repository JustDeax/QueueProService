package org.justdeax.queueservice

import org.justdeax.queueservice.repository.*
import org.justdeax.queueservice.service.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SlotAvailabilityTest {
    @Test
    fun testPreferredAndAvailableSlots() {
        val clock = VirtualClock()
        val ticketRepo = TicketRepository()
        val scheduler = QueueScheduleService(ticketRepo, clock)
        val pointService = ServicePointService(ServicePointRepository())
        val ticketService = TicketService(ticketRepo, scheduler, clock)
        val desk = pointService.register("Desk 1", 15)
        val today = clock.now().toLocalDate()

        val slotsBefore = scheduler.getAvailableSlots(desk, today)
        assertEquals(today.atTime(9, 0), slotsBefore.first())
        assertEquals(today.atTime(17, 45), slotsBefore.last())

        val t1 = ticketService.issueTicket(desk, "Alice", today.atTime(10, 0))
        assertEquals(today.atTime(10, 0), t1.scheduledStartTime)

        val slotsAfter = scheduler.getAvailableSlots(desk, today)
        assertTrue(today.atTime(10, 0) !in slotsAfter)

        val t2 = ticketService.issueTicket(desk, "Bob", today.atTime(10, 0))
        assertEquals(today.atTime(9, 0), t2.scheduledStartTime)
    }
}
