package org.justdeax.queueservice.cli

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.service.*
import java.time.LocalTime
import java.util.Scanner

class CliActions(
    private val ticketService: TicketService, private val progressionService: QueueProgressionService,
    private val scheduler: QueueScheduleService, private val clock: VirtualClock, private val scanner: Scanner
) {
    fun issueTicket(point: ServicePoint) {
        val slots = scheduler.getAvailableSlots(point, clock.now()).take(5)
        println("Slots: ${slots.mapIndexed { i, t -> "${i + 1}:$t" }.joinToString(" ")}")
        val parts = readInput("Name (optional slot): ").split("\\s+".toRegex()).filter { it.isNotBlank() }
        val raw = if (parts.size > 1) parts[1] else readInput("Pick slot: ")
        val pref = raw.toIntOrNull()?.let { slots.getOrNull(it - 1) } ?: runCatching { LocalTime.parse(raw) }.getOrNull()
        val t = ticketService.issueTicket(point, parts.firstOrNull() ?: "Guest", pref)
        println("Issued ${t.number} for ${t.clientName} at ${t.scheduledStartTime}")
    }
    fun callNext(point: ServicePoint) = when (val res = progressionService.callNext(point.id)) {
        is CallResult.Success -> println("Called: ${res.ticket.number} (${res.ticket.clientName})")
        is CallResult.TooEarly -> println("Too early for ${res.ticket.number}. Earliest: ${res.earliestCallTime}.")
        CallResult.DeskBusy -> println("Desk is busy.")
        CallResult.QueueEmpty -> println("No waiting clients.")
    }
    fun startServing(point: ServicePoint) = progressionService.startServing(point.id)
        ?.let { println("Serving: ${it.number} (${it.clientName})") } ?: println("No client is called.")
    fun completeServing(point: ServicePoint) = progressionService.completeServing(point.id)
        ?.let { println("Completed: ${it.number} (${it.clientName})") } ?: println("No client is serving.")
    fun addDelay(point: ServicePoint) = progressionService.addDelay(point.id, readInput("Delay minutes: ").toLongOrNull() ?: 10L)
        ?.let { println("Delay added to ${it.number}.") } ?: println("No active appointment.")
    fun advanceTime(point: ServicePoint) {
        println("Clock: ${clock.advanceMinutes(readInput("Advance minutes: ").toLongOrNull() ?: 10L)}")
        progressionService.processTimeouts(point.id).takeIf { it.isNotEmpty() }
            ?.let { println("Auto-cancelled: ${it.joinToString { t -> t.number }}") }
    }
    private fun readInput(p: String): String { print(p); return if (scanner.hasNextLine()) scanner.nextLine().trim() else "" }
}
