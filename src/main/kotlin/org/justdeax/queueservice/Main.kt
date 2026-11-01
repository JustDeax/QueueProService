package org.justdeax.queueservice

import org.justdeax.queueservice.cli.CliActions
import org.justdeax.queueservice.cli.QueueCli
import org.justdeax.queueservice.repository.ServicePointRepository
import org.justdeax.queueservice.repository.TicketRepository
import org.justdeax.queueservice.service.QueueProgressionService
import org.justdeax.queueservice.service.QueueScheduleService
import org.justdeax.queueservice.service.ServicePointService
import org.justdeax.queueservice.service.TicketService
import org.justdeax.queueservice.service.VirtualClock
import java.util.Scanner

fun main() {
    val clock = VirtualClock()
    val pointRepo = ServicePointRepository()
    val ticketRepo = TicketRepository()
    val scheduler = QueueScheduleService(ticketRepo)
    val pointService = ServicePointService(pointRepo)
    val ticketService = TicketService(ticketRepo, scheduler, clock)
    val progression = QueueProgressionService(ticketRepo, scheduler, clock)
    val scanner = Scanner(System.`in`)
    val actions = CliActions(ticketService, progression, scheduler, clock, scanner)

    val desk = pointService.register("Dr. Smith (Room 101)", 15)
    ticketService.issueTicket(desk, "Alice")
    ticketService.issueTicket(desk, "Bob")
    ticketService.issueTicket(desk, "Charlie")

    QueueCli(pointService, ticketService, actions, clock, scanner).start()
}
