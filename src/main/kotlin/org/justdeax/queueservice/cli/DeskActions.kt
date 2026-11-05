package org.justdeax.queueservice.cli

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.service.*
import java.util.Scanner

class DeskActions(
    private val deskService: DeskService, private val ticketService: TicketService, private val scanner: Scanner
) {
    fun menu(desk: Desk?): Desk? = when (read("1:Switch 2:Create 3:Edit 4:Delete\n> ")) {
        "1" -> choose(desk); "2" -> create(); "3" -> desk?.let { edit(it) } ?: desk; "4" -> desk?.let { delete(it) }; else -> desk
    }
    fun choose(cur: Desk?): Desk? {
        val list = deskService.getAll(); println("Desks: " + list.mapIndexed { i, d -> "${i + 1}:${d.name}" }.joinToString(" "))
        return read("Pick desk: ").toIntOrNull()?.let { list.getOrNull(it - 1) } ?: cur
    }
    fun create(): Desk = deskService.register(
        read("Name: ").ifEmpty { "Desk ${deskService.getAll().size + 1}" }, read("Duration [15]: ").toLongOrNull() ?: 15L
    ).also { println("Created: ${it.name}") }

    fun edit(cur: Desk): Desk = deskService.update(
        cur.id, read("New name [${cur.name}]: ").takeIf { it.isNotBlank() }, read("New duration [${cur.slotDurationMinutes}]: ").toLongOrNull()
    )?.also { println("Updated ${it.name}") } ?: cur

    fun delete(cur: Desk): Desk? = when (deskService.delete(cur.id)) {
        DeletionResult.Success -> println("Deleted ${cur.name}.").run { deskService.getAll().firstOrNull() }
        DeletionResult.HasActiveTickets -> cur.also {
            val count = ticketService.getQueue(cur.id).count { it.status == TicketStatus.WAITING || it.status == TicketStatus.CALLED || it.status == TicketStatus.SERVING }
            println("Cannot delete ${cur.name}: $count pending ticket(s).")
        }
        DeletionResult.NotFound -> cur.also { println("Not found.") }
    }
    private fun read(p: String): String = run { print(p); if (scanner.hasNextLine()) scanner.nextLine().trim() else "" }
}
