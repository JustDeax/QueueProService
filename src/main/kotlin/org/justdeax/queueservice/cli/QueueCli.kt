package org.justdeax.queueservice.cli

import org.justdeax.queueservice.domain.ServicePoint
import org.justdeax.queueservice.service.ServicePointService
import org.justdeax.queueservice.service.TicketService
import org.justdeax.queueservice.service.VirtualClock
import java.util.Scanner

class QueueCli(
    private val pointService: ServicePointService, private val ticketService: TicketService,
    private val actions: CliActions, private val clock: VirtualClock,
    private val scanner: Scanner = Scanner(System.`in`)
) {
    fun start() {
        var cur = pointService.getAll().firstOrNull() ?: pointService.register("Desk 1")
        while (prompt(cur.name)) {
            when (scanner.nextLine().trim()) {
                "1" -> actions.issueTicket(cur)
                "2" -> actions.callNext(cur)
                "3" -> actions.startServing(cur)
                "4" -> actions.addDelay(cur)
                "5" -> actions.completeServing(cur)
                "6" -> QueuePrinter.printQueue(cur.name, ticketService.getQueue(cur.id))
                "7" -> cur = newPoint()
                "8" -> actions.advanceTime(cur)
                "0" -> return println("Goodbye!")
                else -> println("Invalid option.")
            }
        }
    }
    private fun prompt(name: String): Boolean {
        print("\n[${clock.now().toString().replace('T', ' ')} | $name] 1:Issue 2:Call 3:Serve 4:Delay 5:Complete 6:Queue 7:NewDesk 8:Advance 0:Exit\n> ")
        return scanner.hasNextLine()
    }
    private fun newPoint(): ServicePoint {
        print("Desk name: "); return pointService.register((if (scanner.hasNextLine()) scanner.nextLine().trim() else "").ifEmpty { "Desk 2" })
    }
}
