package org.justdeax.queueservice.cli

import org.justdeax.queueservice.domain.ServicePoint
import org.justdeax.queueservice.service.QueueProgressionService
import org.justdeax.queueservice.service.TicketService
import java.time.LocalTime
import java.util.Scanner

class CliActions(
    private val ticketService: TicketService,
    private val progressionService: QueueProgressionService, private val scanner: Scanner
) {
    fun issueTicket(point: ServicePoint) {
        print("Enter client name (optional HH:mm, e.g. Alice 11:00): ")
        val parts = (if (scanner.hasNextLine()) scanner.nextLine().trim() else "").split("\\s+".toRegex()).filter { it.isNotBlank() }
        val time = parts.getOrNull(1)?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
        val ticket = ticketService.issueTicket(point, parts.firstOrNull() ?: "Guest", time)
        println("Issued ${ticket.number} for ${ticket.clientName} at ${ticket.scheduledStartTime}")
    }

    fun callNext(point: ServicePoint) = progressionService.callNext(point.id)
        ?.let { println("Called: ${it.number} (${it.clientName})") } ?: println("No waiting clients.")

    fun startServing(point: ServicePoint) = progressionService.startServing(point.id)
        ?.let { println("Serving: ${it.number} (${it.clientName})") } ?: println("No client is called.")

    fun completeServing(point: ServicePoint) = progressionService.completeServing(point.id)
        ?.let { println("Completed: ${it.number} (${it.clientName})") } ?: println("No client is serving.")

    fun addDelay(point: ServicePoint) {
        print("Enter delay in minutes: ")
        val mins = (if (scanner.hasNextLine()) scanner.nextLine().trim() else "").toLongOrNull() ?: 10L
        progressionService.addDelay(point.id, mins)?.let { println("Delay +${mins}m added to ${it.number}. Adjusted.") }
            ?: println("No active appointment to delay.")
    }
}
