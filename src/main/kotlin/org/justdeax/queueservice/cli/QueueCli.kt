package org.justdeax.queueservice.cli

import org.justdeax.queueservice.domain.ServicePoint
import org.justdeax.queueservice.service.*
import java.util.Scanner

class QueueCli(
    private val pointService: ServicePointService, private val ticketService: TicketService,
    private val actions: CliActions, private val deskActions: DeskActions, private val clock: VirtualClock,
    private val scanner: Scanner = Scanner(System.`in`)
) {
    fun start() {
        var curDesk: ServicePoint? = pointService.getAll().firstOrNull()
        while (prompt(curDesk?.name ?: "No Desk")) {
            val cmd = if (scanner.hasNextLine()) scanner.nextLine().trim() else "0"
            if (cmd in listOf("1", "2", "3", "4", "5", "6", "8")) {
                val d = curDesk ?: run { println("No active desk. Use 'D' to create or select a desk first."); continue }
                when (cmd) {
                    "1" -> actions.issueTicket(d)
                    "2" -> actions.callNext(d)
                    "3" -> actions.startServing(d)
                    "4" -> actions.addDelay(d)
                    "5" -> actions.completeServing(d)
                    "6" -> QueuePrinter.printQueue(d.name, ticketService.getQueue(d.id))
                    "8" -> actions.advanceTime(d)
                }
            } else when (cmd) {
                "D", "d" -> curDesk = deskActions.menu(curDesk) ?: curDesk
                "7" -> curDesk = deskActions.create()
                "0" -> return println("Goodbye!")
                else -> println("Invalid option '$cmd'.")
            }
        }
    }
    private fun prompt(desk: String): Boolean {
        print("\n[${clock.now().toString().replace('T', ' ')} | Desk: $desk] 1:Issue 2:Call 3:Serve 4:Delay 5:Complete 6:Queue 7:NewDesk 8:Advance D:Desks 0:Exit\n> ")
        return scanner.hasNextLine()
    }
}
