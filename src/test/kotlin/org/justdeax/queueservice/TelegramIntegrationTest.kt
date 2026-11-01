package org.justdeax.queueservice

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.repository.*
import org.justdeax.queueservice.service.*
import kotlin.test.*

class TelegramIntegrationTest {
    @Test
    fun testTelegramUserMappingAndCancellation() {
        val clock = VirtualClock()
        val repo = TicketRepository()
        val scheduler = QueueScheduleService(repo, clock)
        val pointService = ServicePointService(ServicePointRepository())
        val ticketService = TicketService(repo, scheduler, clock)
        val progression = QueueProgressionService(repo, scheduler, clock)
        val desk = pointService.register("Desk 1", 15)

        val events = mutableListOf<QueueEvent>()
        progression.addListener { events.add(it) }

        val chatId = 987654321L
        val t1 = ticketService.issueTicket(desk, "Alice", chatId = chatId)
        assertEquals(chatId, t1.chatId)
        assertEquals(1, ticketService.getActiveTickets(chatId).size)

        progression.callNext(desk.id)
        assertEquals(chatId, events.last().ticket.chatId)

        assertNull(ticketService.cancelByCustomer(t1.id, 111111L))
        val cancelled = ticketService.cancelByCustomer(t1.id, chatId)
        assertNotNull(cancelled)
        assertEquals(TicketStatus.CANCELLED, cancelled.status)
        assertTrue(ticketService.getActiveTickets(chatId).isEmpty())
    }
}
