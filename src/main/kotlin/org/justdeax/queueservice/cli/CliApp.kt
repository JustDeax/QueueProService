package org.justdeax.queueservice.cli

import org.justdeax.queueservice.repository.*
import org.justdeax.queueservice.service.*
import java.util.Scanner

class CliApp(
    private val deskService: DeskService, private val ticketService: TicketService,
    private val progression: QueueProgressionService, private val supervisor: QueueSupervisor,
    private val actions: CliActions, private val deskActions: DeskActions,
    private val clock: VirtualClock, private val scanner: Scanner
) {
    fun start() {
        progression.addListener { e -> println("\n[EVENT] Ticket #${e.ticket.number} status changed -> ${e::class.simpleName}") }
        supervisor.start()
        try { QueueCli(deskService, ticketService, actions, deskActions, clock, scanner).start() }
        finally { supervisor.stop() }
    }

    companion object {
        fun create(db: Database = Database()): CliApp {
            val clock = VirtualClock(); val deskRepo = DeskRepository(db); val ticketRepo = TicketRepository(db)
            val deskService = DeskService(deskRepo, ticketRepo); val scheduler = QueueScheduleService(ticketRepo, clock)
            val ticketService = TicketService(ticketRepo, scheduler, clock); val progression = QueueProgressionService(ticketRepo, scheduler, clock)
            val supervisor = QueueSupervisor(deskService, progression); val scanner = Scanner(System.`in`)
            return CliApp(deskService, ticketService, progression, supervisor,
                CliActions(ticketService, progression, scheduler, clock, scanner),
                DeskActions(deskService, ticketService, scanner), clock, scanner)
        }
    }
}
