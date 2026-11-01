package org.justdeax.queueservice.cli

import org.justdeax.queueservice.repository.ServicePointRepository
import org.justdeax.queueservice.repository.TicketRepository
import org.justdeax.queueservice.service.QueueProgressionService
import org.justdeax.queueservice.service.QueueScheduleService
import org.justdeax.queueservice.service.ServicePointService
import org.justdeax.queueservice.service.TicketService
import org.justdeax.queueservice.service.VirtualClock
import java.util.Scanner

class CliApp(
    private val pointService: ServicePointService,
    private val ticketService: TicketService,
    private val actions: CliActions,
    private val clock: VirtualClock,
    private val scanner: Scanner
) {

    fun start() {
        generateInitialData()
        QueueCli(pointService, ticketService, actions, clock, scanner).start()
    }

    private fun generateInitialData() {
        val desk = pointService.register("Dr. Smith (Room 101)", 15)
        ticketService.issueTicket(desk, "Alice")
        ticketService.issueTicket(desk, "Bob")
        ticketService.issueTicket(desk, "Charlie")
    }

    companion object {
        fun create(): CliApp {
            val clock = VirtualClock()
            val pointRepo = ServicePointRepository()
            val ticketRepo = TicketRepository()
            val scheduler = QueueScheduleService(ticketRepo)
            val pointService = ServicePointService(pointRepo)
            val ticketService = TicketService(ticketRepo, scheduler, clock)
            val progression = QueueProgressionService(ticketRepo, scheduler, clock)
            val scanner = Scanner(System.`in`)
            val actions = CliActions(ticketService, progression, scheduler, clock, scanner)

            return CliApp(pointService, ticketService, actions, clock, scanner)
        }
    }
}