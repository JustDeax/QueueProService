package org.justdeax.queueservice.telegram

import org.justdeax.queueservice.domain.*
import java.time.format.DateTimeFormatter

object TelegramQueueBoardFormatter {
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

    fun format(deskName: String, tickets: List<Ticket>): String {
        val active = tickets.filter { it.status in listOf(TicketStatus.WAITING, TicketStatus.CALLED, TicketStatus.SERVING) }
            .sortedBy { it.estimatedStartTime }
        val header = "Live Queue Board: \"$deskName\""
        if (active.isEmpty()) return "$header\n\n📋 Queue is currently empty."
        val rows = active.joinToString("\n") { t ->
            val user = t.clientUsername?.takeIf { it.isNotBlank() }?.let { " (@${it.removePrefix("@")})" } ?: ""
            "`${t.number} ${t.estimatedStartTime.format(timeFmt)}` ${t.clientName}$user (${t.status})"
        }
        return "$header\n\n$rows"
    }
}
