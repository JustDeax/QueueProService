package org.justdeax.queueservice.cli

import org.justdeax.queueservice.repository.*
import org.justdeax.queueservice.service.*
import java.util.Scanner

class CliApp(
    private val pointService: ServicePointService, private val ticketService: TicketService,
    private val actions: CliActions, private val clock: VirtualClock, private val scanner: Scanner
) {
    fun start() {
        val desk = pointService.register("Dr. Smith (Room 101)", 15)
        listOf("Alice", "Bob", "Charlie").forEach { ticketService.issueTicket(desk, it) }
        QueueCli(pointService, ticketService, actions, clock, scanner).start()
    }

    companion object {
        fun create(): CliApp {
            val clock = VirtualClock()
            val pointRepo = ServicePointRepository()
            val ticketRepo = TicketRepository()
            val scheduler = QueueScheduleService(ticketRepo, clock)
            val pointService = ServicePointService(pointRepo, ticketRepo)
            val ticketService = TicketService(ticketRepo, scheduler, clock)
            val progression = QueueProgressionService(ticketRepo, scheduler, clock)
            val scanner = Scanner(System.`in`)
            val actions = CliActions(ticketService, progression, scheduler, clock, scanner)
            return CliApp(pointService, ticketService, actions, clock, scanner)
        }
    }
}
