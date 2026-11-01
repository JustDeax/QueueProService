package org.justdeax.queueservice.cli

import org.justdeax.queueservice.domain.Ticket

object QueuePrinter {
    fun printQueue(pointName: String, tickets: List<Ticket>) {
        println("\n=== Queue Board: $pointName ===")
        if (tickets.isEmpty()) {
            println("No tickets in queue.")
            return
        }
        val header = String.format("%-5s | %-10s | %-10s | %-8s | %-8s | %-6s", "No", "Client", "Status", "Sched", "Est", "Delay")
        println(header)
        println("-".repeat(header.length))
        tickets.forEach { t ->
            val delayStr = if (t.delayMinutes > 0) "+${t.delayMinutes}m" else "-"
            println(String.format("%-5s | %-10s | %-10s | %-8s | %-8s | %-6s", t.number, t.clientName, t.status, t.scheduledStartTime, t.estimatedStartTime, delayStr))
        }
        println()
    }
}
