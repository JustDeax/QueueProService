package org.justdeax.queueservice.cli

import org.justdeax.queueservice.service.*
import java.util.Scanner

class QueueCli(
    private val orgService: OrganizationService, private val pointService: ServicePointService,
    private val ticketService: TicketService, private val actions: CliActions,
    private val deskActions: DeskActions, private val clock: VirtualClock,
    private val scanner: Scanner = Scanner(System.`in`)
) {
    fun start() {
        var curOrg = orgService.getAll().firstOrNull() ?: orgService.register("City Polyclinic")
        var curDesk = pointService.getByOrganizationId(curOrg.id).firstOrNull() ?: pointService.register("Desk 1", 15, curOrg.id)
        while (prompt(curOrg.name, curDesk.name)) {
            when (val cmd = if (scanner.hasNextLine()) scanner.nextLine().trim() else "0") {
                "1" -> actions.issueTicket(curDesk)
                "2" -> actions.callNext(curDesk)
                "3" -> actions.startServing(curDesk)
                "4" -> actions.addDelay(curDesk)
                "5" -> actions.completeServing(curDesk)
                "6" -> QueuePrinter.printQueue(curDesk.name, ticketService.getQueue(curDesk.id))
                "8" -> actions.advanceTime(curDesk)
                "D", "d" -> curDesk = deskActions.menu(curOrg, curDesk)
                "O", "o" -> {
                    curOrg = deskActions.switchOrg(curOrg)
                    curDesk = pointService.getByOrganizationId(curOrg.id).firstOrNull() ?: pointService.register("Desk 1", 15, curOrg.id)
                }
                "7" -> curDesk = deskActions.create(curOrg)
                "0" -> return println("Goodbye!")
                else -> println("Invalid option '$cmd'.")
            }
        }
    }
    private fun prompt(org: String, desk: String): Boolean {
        print("\n[${clock.now().toString().replace('T', ' ')} | Org: $org | Desk: $desk] 1:Issue 2:Call 3:Serve 4:Delay 5:Complete 6:Queue 8:Advance D:Desks O:Org 0:Exit\n> ")
        return scanner.hasNextLine()
    }
}
