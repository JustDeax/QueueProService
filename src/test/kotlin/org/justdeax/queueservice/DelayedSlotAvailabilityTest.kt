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
import kotlin.test.assertTrue

class DelayedSlotAvailabilityTest {
    @Test
    fun testDelayBlocksSubsequentSlots() {
        val ticketRepo = TicketRepository()
        val scheduler = QueueScheduleService(ticketRepo)
        val pointService = ServicePointService(ServicePointRepository())
        val ticketService = TicketService(ticketRepo, scheduler)
        val progression = QueueProgressionService(ticketRepo, scheduler)
        val desk = pointService.register("Desk 1", 15)

        ticketService.issueTicket(desk, "Alice")
        progression.callNext(desk.id)
        progression.startServing(desk.id)
        progression.addDelay(desk.id, 10)

        val slots = scheduler.getAvailableSlots(desk)
        assertTrue(LocalTime.of(9, 15) !in slots)
        assertEquals(LocalTime.of(9, 30), slots.first())
    }
}
