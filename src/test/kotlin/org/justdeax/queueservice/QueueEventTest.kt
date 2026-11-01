package org.justdeax.queueservice

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.repository.*
import org.justdeax.queueservice.service.*
import kotlin.test.*

class QueueEventTest {
    @Test
    fun testDomainEventsLifecycle() {
        val clock = VirtualClock()
        val ticketRepo = TicketRepository()
        val scheduler = QueueScheduleService(ticketRepo, clock)
        val pointService = ServicePointService(ServicePointRepository())
        val ticketService = TicketService(ticketRepo, scheduler, clock)
        val progression = QueueProgressionService(ticketRepo, scheduler, clock)
        val desk = pointService.register("Desk 1", 15)

        val events = mutableListOf<QueueEvent>()
        progression.addListener { events.add(it) }

        val t1 = ticketService.issueTicket(desk, "Alice")
        val t2 = ticketService.issueTicket(desk, "Bob")

        progression.callNext(desk.id)
        assertTrue(events.last() is TicketCalled)
        assertEquals(t1.number, events.last().ticket.number)

        progression.startServing(desk.id)
        assertTrue(events.last() is TicketServingStarted)

        progression.completeServing(desk.id)
        assertTrue(events.last() is TicketCompleted)

        progression.cancelTicket(t2.id)
        assertTrue(events.last() is TicketCancelled)
        assertEquals(t2.number, events.last().ticket.number)
    }
}
