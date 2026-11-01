package org.justdeax.queueservice.cli

import org.justdeax.queueservice.repository.*
import org.justdeax.queueservice.service.*
import java.util.Scanner

class CliApp(
    private val orgService: OrganizationService, private val pointService: ServicePointService,
    private val ticketService: TicketService, private val progression: QueueProgressionService,
    private val supervisor: QueueSupervisor, private val actions: CliActions,
    private val deskActions: DeskActions, private val clock: VirtualClock, private val scanner: Scanner
) {
    fun start() {
        val org = orgService.getAll().firstOrNull() ?: orgService.register("City Polyclinic")
        val desk = pointService.getByOrganizationId(org.id).firstOrNull() ?: pointService.register("Dr. Smith (Room 101)", 15, org.id)
        listOf("Alice", "Bob", "Charlie").forEach { ticketService.issueTicket(desk, it) }
        progression.addListener { e -> println("\n[EVENT] Ticket #${e.ticket.number} status changed -> ${e::class.simpleName}") }
        supervisor.start()
        try { QueueCli(orgService, pointService, ticketService, actions, deskActions, clock, scanner).start() }
        finally { supervisor.stop() }
    }

    companion object {
        fun create(): CliApp {
            val clock = VirtualClock(); val orgRepo = OrganizationRepository(); val pointRepo = ServicePointRepository()
            val ticketRepo = TicketRepository(); val orgService = OrganizationService(orgRepo)
            val pointService = ServicePointService(pointRepo, ticketRepo); val scheduler = QueueScheduleService(ticketRepo, clock)
            val ticketService = TicketService(ticketRepo, scheduler, clock); val progression = QueueProgressionService(ticketRepo, scheduler, clock)
            val supervisor = QueueSupervisor(pointService, progression); val scanner = Scanner(System.`in`)
            return CliApp(orgService, pointService, ticketService, progression, supervisor,
                CliActions(ticketService, progression, scheduler, clock, scanner),
                DeskActions(orgService, pointService, ticketService, scanner), clock, scanner)
        }
    }
}
