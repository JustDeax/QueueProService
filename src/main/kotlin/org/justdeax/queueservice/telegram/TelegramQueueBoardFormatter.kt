package org.justdeax.queueservice.telegram

import org.justdeax.queueservice.domain.*
import java.time.format.DateTimeFormatter

object TelegramQueueBoardFormatter {
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

    fun format(deskName: String, tickets: List<Ticket>): String {
        val active = tickets.filter { it.status == TicketStatus.WAITING || it.status == TicketStatus.CALLED || it.status == TicketStatus.SERVING }
            .sortedBy { it.scheduledStartTime }
        if (active.isEmpty()) return "📋 *Queue is currently empty.*"
        val sb = StringBuilder("📋 *Live Queue Board: $deskName*\n```\n")
        sb.append(String.format("%-4s | %-8s | %-7s | %-5s | %s\n", "No", "Client", "Status", "Time", "Dly"))
        sb.append("-----+----------+---------+-------+----\n")
        active.forEach { t ->
            val dly = if (t.delayMinutes > 0) "+${t.delayMinutes}m" else "-"
            sb.append(String.format("%-4s | %-8s | %-7s | %-5s | %s\n", t.number, t.clientName.take(8), t.status, t.estimatedStartTime.format(timeFmt), dly))
        }
        return sb.append("```").toString()
    }
}
