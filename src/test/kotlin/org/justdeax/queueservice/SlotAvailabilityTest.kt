package org.justdeax.queueservice

import org.justdeax.queueservice.repository.ServicePointRepository
import org.justdeax.queueservice.repository.TicketRepository
import org.justdeax.queueservice.service.QueueScheduleService
import org.justdeax.queueservice.service.ServicePointService
import org.justdeax.queueservice.service.TicketService
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SlotAvailabilityTest {
    @Test
    fun testPreferredAndAvailableSlots() {
        val ticketRepo = TicketRepository()
        val scheduler = QueueScheduleService(ticketRepo)
        val pointService = ServicePointService(ServicePointRepository())
        val ticketService = TicketService(ticketRepo, scheduler)
        val desk = pointService.register("Desk 1", 15)

        val slotsBefore = scheduler.getAvailableSlots(desk)
        assertEquals(LocalTime.of(9, 0), slotsBefore.first())
        assertEquals(LocalTime.of(17, 45), slotsBefore.last())

        val t1 = ticketService.issueTicket(desk, "Alice", LocalTime.of(10, 0))
        assertEquals(LocalTime.of(10, 0), t1.scheduledStartTime)

        val slotsAfter = scheduler.getAvailableSlots(desk)
        assertTrue(LocalTime.of(10, 0) !in slotsAfter)

        val t2 = ticketService.issueTicket(desk, "Bob", LocalTime.of(10, 0))
        assertEquals(LocalTime.of(9, 0), t2.scheduledStartTime)
    }
}
