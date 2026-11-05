package org.justdeax.queueservice

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.repository.*
import org.justdeax.queueservice.service.*
import org.justdeax.queueservice.telegram.*
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.test.*

class TelegramDualRoleFlowTest {
    private val db = Database.memory(seedDefaults = false)
    private val clock = VirtualClock(LocalDateTime.of(2026, 11, 2, 9, 0))
    private val deskRepo = DeskRepository(db)
    private val ticketRepo = TicketRepository(db)
    private val deskService = DeskService(deskRepo, ticketRepo)
    private val scheduler = QueueScheduleService(ticketRepo, clock)
    private val ticketService = TicketService(ticketRepo, scheduler, clock)
    private val progression = QueueProgressionService(ticketRepo, scheduler, clock)
    private val sent = mutableListOf<Pair<Long, String>>()
    private val client = TelegramClientHandler(deskService, ticketService, scheduler, clock) { cid, txt, _ -> sent.add(cid to txt) }
    private val op = TelegramOperatorHandler(deskService, progression, ticketService) { cid, txt, _ -> sent.add(cid to txt) }

    @Test
    fun testOperatorJourneyAndQuota() {
        val opId = 555L
        op.handleMsg(opId, "/create_desk Consultation 9:00-18:00 15 20")
        val desk = deskService.getByOwnerId(opId)
        assertNotNull(desk)
        assertEquals("Consultation", desk.name)
        assertEquals(LocalTime.of(9, 0), desk.openingTime)
        assertEquals(LocalTime.of(18, 0), desk.closingTime)
        assertEquals(15, desk.slotDurationMinutes)
        assertEquals(20, desk.maxWaitTimeMinutes)
        assertTrue(sent.last().second.contains("Desk control panel: \"Consultation\""))

        op.handleMsg(opId, "/create_desk Duplicate 20")
        assertTrue(sent.last().second.contains("already own a desk"))

        op.handleMsg(opId, "/desk")
        assertTrue(sent.last().second.contains("Desk control panel: \"Consultation\""))

        op.handleCb(opId, "op_board_${desk.id}")
        assertTrue(sent.last().second.contains("Queue is currently empty"))

        op.handleCb(opId, "op_del_${desk.id}")
        assertTrue(sent.last().second.contains("deleted"))
        assertNull(deskService.getByOwnerId(opId))
    }

    @Test
    fun testOperatorDeskDeletionFallback() {
        val opId = 888L
        op.handleMsg(opId, "/create_desk QuickDesk 15")
        val desk = deskService.getByOwnerId(opId)
        assertNotNull(desk)
        op.handleCb(opId, "op_del_")
        assertTrue(sent.last().second.contains("Desk 'QuickDesk' deleted."))
        assertNull(deskService.getByOwnerId(opId))
    }

    @Test
    fun testNormalizedCommands() {
        val cid = 999L
        client.handleMsg(cid, "/start")
        assertTrue(sent.last().second.contains("👋 Welcome to Service Pro Queue!"))

        client.handleMsg(cid, "/start payload_123")
        assertTrue(sent.last().second.contains("👋 Welcome to Service Pro Queue!"))

        client.handleMsg(cid, "/help@ServiceBot")
        assertTrue(sent.last().second.contains("/book - Browse and join a queue"))

        client.handleMsg(cid, "/book@ServiceBot")
        assertTrue(sent.last().second.contains("Choose which \"desk\" you would like to join the queue for."))
    }

    @Test
    fun testManualDateAndTimeTyping() {
        val desk = deskService.register("Visa Express", 30, ownerId = 200L)
        val cid = 1234L

        client.handleCb(cid, "book_desk_${desk.id}", "David", "david_tg")
        assertTrue(sent.last().second.contains("TYPE ANY DATE"))

        client.handleMsg(cid, "invalid_date", "David", "david_tg")
        assertTrue(sent.last().second.contains("Invalid date"))

        client.handleMsg(cid, "11.07", "David", "david_tg")
        assertTrue(sent.last().second.contains("TYPE ANY TIME"))

        client.handleMsg(cid, "99:99", "David", "david_tg")
        assertTrue(sent.last().second.contains("Invalid time"))

        client.handleMsg(cid, "15:00", "David", "david_tg")
        assertTrue(sent.last().second.contains("Confirmed"))
        assertTrue(sent.last().second.contains("2026-11-07 15:00"))

        val active = ticketService.getActiveTickets(cid)
        assertEquals(1, active.size)
        assertEquals(LocalDateTime.of(2026, 11, 7, 15, 0), active[0].scheduledStartTime)
        assertEquals("@david_tg", active[0].clientUsername)

        // Session cleared check: sending another text without step shows help
        client.handleMsg(cid, "hello")
        assertTrue(sent.last().second.contains("Commands:"))
    }

    @Test
    fun testClientMultiDayBookingAndOperatorConsole() {
        val desk = deskService.register("Consultation", 30, ownerId = 100L)
        val clientId = 777L

        client.handleMsg(clientId, "/book")
        assertTrue(sent.last().second.contains("Choose which \"desk\" you would like to join the queue for."))

        client.handleCb(clientId, "book_desk_${desk.id}", "Alice", "alice_tg")
        assertTrue(sent.last().second.contains("You would like to sign up for a slot at \"Consultation\"."))
        assertTrue(sent.last().second.contains("TYPE ANY DATE"))

        val tomorrow = clock.today().plusDays(1)
        client.handleCb(clientId, "book_date_${desk.id}_$tomorrow", "Alice", "alice_tg")
        assertTrue(sent.last().second.contains("TYPE ANY TIME"))

        val targetSlot = tomorrow.atTime(10, 0)
        client.handleCb(clientId, "book_slot_${desk.id}_$targetSlot", "Alice", "alice_tg")
        val active = ticketService.getActiveTickets(clientId)
        assertEquals(1, active.size)
        assertEquals(targetSlot, active[0].scheduledStartTime)
        assertEquals("@alice_tg", active[0].clientUsername)

        client.handleMsg(clientId, "/my")
        assertTrue(sent.last().second.contains("Ticket #${active[0].number}"))
        assertTrue(sent.last().second.contains("Registered time:"))
        assertTrue(sent.last().second.contains("Estimated time for arrival:"))

        op.handleCb(100L, "op_del_${desk.id}")
        assertTrue(sent.last().second.contains("Cannot delete"))

        clock.advanceDays(1); clock.advanceMinutes(60)
        op.handleCb(100L, "op_call_${desk.id}")
        assertEquals(TicketStatus.CALLED, ticketRepo.findById(active[0].id)!!.status)

        op.handleCb(100L, "op_serve_${desk.id}")
        assertEquals(TicketStatus.SERVING, ticketRepo.findById(active[0].id)!!.status)

        op.handleCb(100L, "op_board_${desk.id}")
        assertTrue(sent.last().second.contains("Live Queue Board: \"Consultation\""))
        assertTrue(sent.last().second.contains("`T-1 10:00` Alice (@alice_tg) (SERVING)"))

        op.handleCb(100L, "op_end_${desk.id}")
        assertEquals(TicketStatus.COMPLETED, ticketRepo.findById(active[0].id)!!.status)

        op.handleCb(100L, "op_del_${desk.id}")
        assertTrue(sent.last().second.contains("deleted"))

        op.handleMsg(100L, "/admin_delete_all")
        assertTrue(sent.last().second.contains("All data has been deleted"))
        assertTrue(deskService.getAll().isEmpty())
    }
}
