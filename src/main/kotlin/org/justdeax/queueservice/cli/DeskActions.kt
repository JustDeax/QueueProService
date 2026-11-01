package org.justdeax.queueservice.cli

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.service.*
import java.util.Scanner

class DeskActions(
    private val orgService: OrganizationService, private val pointService: ServicePointService,
    private val ticketService: TicketService, private val scanner: Scanner
) {
    fun menu(org: Organization, desk: ServicePoint): ServicePoint = when (read("1:Switch 2:Create 3:Edit 4:Delete\n> ")) {
        "1" -> choose(org, desk); "2" -> create(org); "3" -> edit(desk); "4" -> delete(org, desk); else -> desk
    }
    fun choose(org: Organization, cur: ServicePoint): ServicePoint {
        val list = pointService.getByOrganizationId(org.id); println("Desks: " + list.mapIndexed { i, d -> "${i + 1}:${d.name}" }.joinToString(" "))
        return read("Pick desk: ").toIntOrNull()?.let { list.getOrNull(it - 1) } ?: cur
    }
    fun create(org: Organization): ServicePoint = pointService.register(
        read("Name: ").ifEmpty { "Desk ${pointService.getByOrganizationId(org.id).size + 1}" }, read("Duration [15]: ").toLongOrNull() ?: 15L, org.id
    ).also { println("Created: ${it.name}") }
    fun edit(cur: ServicePoint): ServicePoint = pointService.update(
        cur.id, read("New name [${cur.name}]: ").takeIf { it.isNotBlank() }, read("New duration [${cur.slotDurationMinutes}]: ").toLongOrNull()
    )?.also { println("Updated ${it.name}") } ?: cur
    fun delete(org: Organization, cur: ServicePoint): ServicePoint = when (pointService.delete(cur.id)) {
        DeletionResult.Success -> println("Deleted ${cur.name}.").run { pointService.getByOrganizationId(org.id).firstOrNull() ?: pointService.register("Desk 1", 15, org.id) }
        DeletionResult.HasActiveTickets -> cur.also {
            val count = ticketService.getQueue(cur.id).count { it.status == TicketStatus.WAITING || it.status == TicketStatus.CALLED || it.status == TicketStatus.SERVING }
            println("Cannot delete ${cur.name}: $count pending ticket(s).")
        }
        DeletionResult.NotFound -> cur.also { println("Not found.") }
    }
    fun switchOrg(cur: Organization): Organization {
        val orgs = orgService.getAll(); println("0:New " + orgs.mapIndexed { i, o -> "${i + 1}:${o.name}" }.joinToString(" "))
        val pick = read("Select org: ").toIntOrNull()
        return if (pick == 0) orgService.register(read("Org name: ").ifEmpty { "New Org" }).also { println("Created: ${it.name}") } else pick?.let { orgs.getOrNull(it - 1) } ?: cur
    }
    private fun read(p: String): String = run { print(p); if (scanner.hasNextLine()) scanner.nextLine().trim() else "" }
}
