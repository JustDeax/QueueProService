package org.justdeax.queueservice.cli

import org.justdeax.queueservice.domain.Ticket

object QueuePrinter {
    fun printQueue(pointName: String, tickets: List<Ticket>) {
        println("\n=== Queue Board: $pointName ===")
        if (tickets.isEmpty()) return println("No tickets in queue.")
        val header = String.format("%-5s | %-10s | %-10s | %-16s | %-16s | %-6s", "No", "Client", "Status", "Sched", "Est", "Delay")
        println(header)
        println("-".repeat(header.length))
        tickets.forEach { t ->
            val delayStr = if (t.delayMinutes > 0) "+${t.delayMinutes}m" else "-"
            val sched = t.scheduledStartTime.toString().replace('T', ' ')
            val est = t.estimatedStartTime.toString().replace('T', ' ')
            println(String.format("%-5s | %-10s | %-10s | %-16s | %-16s | %-6s", t.number, t.clientName, t.status, sched, est, delayStr))
        }
        println()
    }
}
