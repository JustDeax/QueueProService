package org.justdeax.queueservice

import org.justdeax.queueservice.domain.DeletionResult
import org.justdeax.queueservice.repository.*
import org.justdeax.queueservice.service.*
import java.time.LocalTime
import kotlin.test.*

class ServicePointCrudTest {
    @Test
    fun testUpdateAndDeletionValidation() {
        val ticketRepo = TicketRepository()
        val pointRepo = ServicePointRepository()
        val pointService = ServicePointService(pointRepo, ticketRepo)
        val scheduler = QueueScheduleService(ticketRepo)
        val ticketService = TicketService(ticketRepo, scheduler)
        val progression = QueueProgressionService(ticketRepo, scheduler)

        val desk = pointService.register("Desk 1", 15)
        val updated = pointService.update(desk.id, name = "Dr. House", slotDurationMinutes = 20, openingTime = LocalTime.of(8, 0))
        assertNotNull(updated)
        assertEquals("Dr. House", updated.name)
        assertEquals(20, updated.slotDurationMinutes)
        assertEquals(LocalTime.of(8, 0), updated.openingTime)

        ticketService.issueTicket(desk, "Alice")
        assertEquals(DeletionResult.HasActiveTickets, pointService.delete(desk.id))
        assertNotNull(pointService.getById(desk.id))

        progression.callNext(desk.id)
        assertEquals(DeletionResult.HasActiveTickets, pointService.delete(desk.id))

        progression.startServing(desk.id); progression.completeServing(desk.id)

        assertEquals(DeletionResult.Success, pointService.delete(desk.id))
        assertNull(pointService.getById(desk.id))
        assertEquals(DeletionResult.NotFound, pointService.delete("unknown"))
    }
}
