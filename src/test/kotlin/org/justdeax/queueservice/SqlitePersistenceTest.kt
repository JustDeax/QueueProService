package org.justdeax.queueservice

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.repository.*
import java.io.File
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.test.*

class SqlitePersistenceTest {
    @Test
    fun testFileDatabaseAutoSeed() {
        val testDbFile = File("test_queue.db")
        testDbFile.delete()
        try {
            val db = Database("jdbc:sqlite:test_queue.db")
            val deskRepo = DeskRepository(db)
            val desks = deskRepo.findAll()
            assertEquals(5, desks.size)
            assertEquals("General Practitioner (Room 101)", desks[0].name)
            assertEquals(10001L, desks[0].ownerId)
            assertEquals(15L, desks[0].slotDurationMinutes)
            assertEquals(15L, desks[0].maxWaitTimeMinutes)
            assertEquals(LocalTime.of(9, 0), desks[0].openingTime)
            assertEquals(LocalTime.of(18, 0), desks[0].closingTime)
        } finally {
            testDbFile.delete()
        }
    }

    @Test
    fun testDefaultQueueDbAutoSeed() {
        val dbFile = File("queue.db")
        dbFile.delete()
        val db = Database("jdbc:sqlite:queue.db")
        val desks = DeskRepository(db).findAll()
        assertEquals(5, desks.size)
    }

    @Test
    fun testPersistenceAcrossRepositories() {
        val db = Database.memory(seedDefaults = false)
        val deskRepo1 = DeskRepository(db)
        val ticketRepo1 = TicketRepository(db)

        val desk = Desk("d-persist", 1234L, "Dental Care", 30, 20, LocalTime.of(8, 30), LocalTime.of(17, 30))
        deskRepo1.save(desk)

        val ticket = Ticket("t-persist", "T-10", desk.id, "Carol", "@carol", TicketStatus.WAITING,
            LocalDateTime.of(2026, 11, 5, 10, 0), LocalDateTime.of(2026, 11, 5, 10, 0),
            30, 0, null, chatId = 5678L)
        ticketRepo1.save(ticket)

        val deskRepo2 = DeskRepository(db)
        val ticketRepo2 = TicketRepository(db)

        val retrievedDesk = deskRepo2.findById("d-persist")
        assertNotNull(retrievedDesk)
        assertEquals("Dental Care", retrievedDesk.name)
        assertEquals(1234L, retrievedDesk.ownerId)
        assertEquals(20L, retrievedDesk.maxWaitTimeMinutes)
        assertEquals(LocalTime.of(8, 30), retrievedDesk.openingTime)

        val retrievedTicket = ticketRepo2.findById("t-persist")
        assertNotNull(retrievedTicket)
        assertEquals("Carol", retrievedTicket.clientName)
        assertEquals("@carol", retrievedTicket.clientUsername)
        assertEquals(5678L, retrievedTicket.chatId)
        assertEquals(LocalDateTime.of(2026, 11, 5, 10, 0), retrievedTicket.scheduledStartTime)

        val active = ticketRepo2.findActiveByChatId(5678L)
        assertEquals(1, active.size)
    }
}
