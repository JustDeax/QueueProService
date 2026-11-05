package org.justdeax.queueservice

import org.justdeax.queueservice.domain.TicketStatus
import org.justdeax.queueservice.repository.*
import org.justdeax.queueservice.service.*
import java.time.LocalDateTime
import kotlin.test.*

class DomainAndServiceFoundationsTest {
    @Test
    fun testDeskAndTicketFoundationsAndWipe() {
        val clock = VirtualClock(LocalDateTime.of(2026, 11, 2, 9, 0))
        val db = Database.memory(seedDefaults = false)
        val deskRepo = DeskRepository(db)
        val ticketRepo = TicketRepository(db)
        val deskService = DeskService(deskRepo, ticketRepo)
        val scheduler = QueueScheduleService(ticketRepo, clock)
        val ticketService = TicketService(ticketRepo, scheduler, clock)

        val desk1 = deskService.register("Registration Desk", slotDurationMinutes = 20, maxWaitTimeMinutes = 25)
        assertEquals(25L, desk1.maxWaitTimeMinutes)
        assertNotNull(desk1.createdAt)

        // Wait slightly or verify ordering
        val desk2 = deskRepo.save(desk1.copy(id = "d-newer", name = "Information Desk", createdAt = desk1.createdAt.plusMinutes(5)))
        val allDesks = deskService.getAll()
        assertEquals(2, allDesks.size)
        assertEquals("Information Desk", allDesks.first().name, "Newest desk must be first")

        val ticket = ticketService.issueTicket(desk1, "John Doe", clientUsername = "@johndoe", chatId = 12345L)
        assertEquals("@johndoe", ticket.clientUsername)
        assertEquals(clock.now(), ticket.issuedAt)

        val retrieved = ticketRepo.findById(ticket.id)
        assertNotNull(retrieved)
        assertEquals("@johndoe", retrieved.clientUsername)
        assertEquals(clock.now(), retrieved.issuedAt)

        ticketService.deleteAll()
        assertTrue(ticketRepo.findByDeskId(desk1.id).isEmpty())

        deskService.deleteAll()
        assertTrue(deskService.getAll().isEmpty())
    }

    @Test
    fun testQueueSupervisorRespectsPerDeskMaxWaitTime() {
        val clock = VirtualClock(LocalDateTime.of(2026, 11, 2, 9, 0))
        val db = Database.memory(seedDefaults = false)
        val deskRepo = DeskRepository(db)
        val ticketRepo = TicketRepository(db)
        val deskService = DeskService(deskRepo, ticketRepo)
        val scheduler = QueueScheduleService(ticketRepo, clock)
        val ticketService = TicketService(ticketRepo, scheduler, clock)
        val progression = QueueProgressionService(ticketRepo, scheduler, clock)

        val shortWaitDesk = deskService.register("Express Desk", maxWaitTimeMinutes = 5)
        val longWaitDesk = deskRepo.save(shortWaitDesk.copy(id = "d-long", name = "Consultation Desk", maxWaitTimeMinutes = 30))

        val t1 = ticketService.issueTicket(shortWaitDesk, "Client 1")
        val t2 = ticketService.issueTicket(longWaitDesk, "Client 2")

        progression.callNext(shortWaitDesk.id)
        progression.callNext(longWaitDesk.id)

        // Advance by 6 minutes: short wait desk (5m) should time out, long wait desk (30m) should not
        clock.advanceMinutes(6)

        val supervisor = QueueSupervisor(deskService, progression)
        val timedOut = supervisor.checkTimeouts()

        assertEquals(1, timedOut.size)
        assertEquals(t1.number, timedOut[0].number)
        assertEquals(TicketStatus.CANCELLED, ticketRepo.findById(t1.id)?.status)
        assertEquals(TicketStatus.CALLED, ticketRepo.findById(t2.id)?.status)
    }
}
