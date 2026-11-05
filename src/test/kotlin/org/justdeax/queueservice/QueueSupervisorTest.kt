package org.justdeax.queueservice

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.repository.*
import org.justdeax.queueservice.service.*
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.*

class QueueSupervisorTest {
    @Test
    fun testAutonomousTimeoutProcessingAndEventPublishing() {
        val clock = VirtualClock()
        val ticketRepo = TicketRepository()
        val scheduler = QueueScheduleService(ticketRepo, clock)
        val deskService = DeskService(DeskRepository())
        val ticketService = TicketService(ticketRepo, scheduler, clock)
        val progression = QueueProgressionService(ticketRepo, scheduler, clock)
        val desk = deskService.register("Desk 1", 15, maxWaitTimeMinutes = 10L)

        val ticket = ticketService.issueTicket(desk, "Alice")
        progression.callNext(desk.id)
        clock.advanceMinutes(11)

        val latch = CountDownLatch(1)
        var receivedEvent: QueueEvent? = null
        progression.addListener { if (it is TicketNoShow) { receivedEvent = it; latch.countDown() } }

        val supervisor = QueueSupervisor(deskService, progression, timeoutMinutes = 10, period = 20, unit = TimeUnit.MILLISECONDS, initialDelay = 0)
        supervisor.start()
        assertTrue(supervisor.isRunning && latch.await(3, TimeUnit.SECONDS))
        supervisor.stop()
        assertFalse(supervisor.isRunning)

        assertNotNull(receivedEvent)
        assertEquals(ticket.number, receivedEvent.ticket.number)
        assertEquals(TicketStatus.CANCELLED, ticketRepo.findById(ticket.id)?.status)
    }
}
