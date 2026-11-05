package org.justdeax.queueservice

import org.justdeax.queueservice.domain.DeletionResult
import org.justdeax.queueservice.repository.*
import org.justdeax.queueservice.service.*
import java.time.LocalTime
import kotlin.test.*

class DeskCrudTest {
    @Test
    fun testUpdateAndDeletionValidation() {
        val ticketRepo = TicketRepository()
        val deskRepo = DeskRepository()
        val deskService = DeskService(deskRepo, ticketRepo)
        val scheduler = QueueScheduleService(ticketRepo)
        val ticketService = TicketService(ticketRepo, scheduler)
        val progression = QueueProgressionService(ticketRepo, scheduler)

        val desk = deskService.register("Desk 1", 15, ownerId = 444L)
        val updated = deskService.update(desk.id, name = "Dr. House", slotDurationMinutes = 20, openingTime = LocalTime.of(8, 0))
        assertNotNull(updated)
        assertEquals("Dr. House", updated.name)
        assertEquals(20, updated.slotDurationMinutes)
        assertEquals(LocalTime.of(8, 0), updated.openingTime)

        ticketService.issueTicket(desk, "Alice")
        assertEquals(DeletionResult.HasActiveTickets, deskService.delete(desk.id))
        assertEquals(DeletionResult.HasActiveTickets, deskService.deleteByOwner(444L))
        assertNotNull(deskService.getById(desk.id))

        progression.callNext(desk.id)
        assertEquals(DeletionResult.HasActiveTickets, deskService.delete(desk.id))

        progression.startServing(desk.id); progression.completeServing(desk.id)

        assertEquals(DeletionResult.Success, deskService.deleteByOwner(444L))
        assertNull(deskService.getById(desk.id))
        assertEquals(DeletionResult.NotFound, deskService.deleteByOwner(444L))
        assertEquals(DeletionResult.NotFound, deskService.delete("unknown"))
    }
}
