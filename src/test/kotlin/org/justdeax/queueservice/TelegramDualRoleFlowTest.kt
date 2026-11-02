package org.justdeax.queueservice

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.repository.*
import org.justdeax.queueservice.service.*
import org.justdeax.queueservice.telegram.*
import java.time.LocalDateTime
import kotlin.test.*

class TelegramDualRoleFlowTest {
    private val db = Database.memory()
    private val clock = VirtualClock(LocalDateTime.of(2026, 11, 2, 9, 0))
    private val pointRepo = ServicePointRepository(db)
    private val ticketRepo = TicketRepository(db)
    private val pointService = ServicePointService(pointRepo, ticketRepo)
    private val scheduler = QueueScheduleService(ticketRepo, clock)
    private val ticketService = TicketService(ticketRepo, scheduler, clock)
    private val progression = QueueProgressionService(ticketRepo, scheduler, clock)
    private val sent = mutableListOf<Pair<Long, String>>()
    private val client = TelegramClientHandler(pointService, ticketService, scheduler, clock) { cid, txt, _ -> sent.add(cid to txt) }
    private val op = TelegramOperatorHandler(pointService, progression, ticketService) { cid, txt, _ -> sent.add(cid to txt) }

    @Test
    fun testOperatorJourneyAndQuota() {
        val opId = 555L
        op.handleMsg(opId, "/create_desk Support 15")
        val desk = pointService.getByOwnerId(opId)
        assertNotNull(desk)
        assertEquals("Support", desk.name)

        op.handleMsg(opId, "/create_desk Duplicate 20")
        assertTrue(sent.last().second.contains("already own a desk"))

        op.handleMsg(opId, "/my_desk")
        assertTrue(sent.last().second.contains("Console: Support"))

        op.handleCb(opId, "op_board_${desk.id}")
        assertTrue(sent.last().second.contains("Queue is currently empty"))

        op.handleCb(opId, "op_del_${desk.id}")
        assertTrue(sent.last().second.contains("deleted"))
        assertNull(pointService.getByOwnerId(opId))
    }

    @Test
    fun testClientMultiDayBookingAndOperatorConsole() {
        val desk = pointService.register("Consultation", 30, ownerId = 100L)
        val clientId = 777L

        client.handleMsg(clientId, "/desks")
        assertTrue(sent.any { it.first == clientId && it.second.contains("Available Desks") })

        client.handleCb(clientId, "desk_${desk.id}", "Alice")
        val tomorrow = clock.today().plusDays(1)
        client.handleCb(clientId, "date_${desk.id}_$tomorrow", "Alice")

        val targetSlot = tomorrow.atTime(10, 0)
        client.handleCb(clientId, "book_${desk.id}_$targetSlot", "Alice")
        val active = ticketService.getActiveTickets(clientId)
        assertEquals(1, active.size)
        assertEquals(targetSlot, active[0].scheduledStartTime)

        op.handleCb(100L, "op_del_${desk.id}")
        assertTrue(sent.last().second.contains("Cannot delete"))

        clock.advanceDays(1); clock.advanceMinutes(60)
        op.handleCb(100L, "op_board_${desk.id}")
        assertTrue(sent.last().second.contains("Live Queue Board: Consultation"))
        assertTrue(sent.last().second.contains("Alice"))

        op.handleCb(100L, "op_call_${desk.id}")
        assertEquals(TicketStatus.CALLED, ticketRepo.findById(active[0].id)!!.status)

        op.handleCb(100L, "op_serve_${desk.id}")
        assertEquals(TicketStatus.SERVING, ticketRepo.findById(active[0].id)!!.status)

        op.handleCb(100L, "op_comp_${desk.id}")
        assertEquals(TicketStatus.COMPLETED, ticketRepo.findById(active[0].id)!!.status)

        op.handleCb(100L, "op_del_${desk.id}")
        assertTrue(sent.last().second.contains("deleted"))
    }
}
