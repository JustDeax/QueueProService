package org.justdeax.queueservice

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.telegram.TelegramQueueBoardFormatter
import java.time.LocalDateTime
import kotlin.test.*

class TelegramQueueBoardFormatterTest {
    @Test
    fun testEmptyQueueMessage() {
        assertEquals("Live Queue Board: \"Desk 1\"\n\n📋 Queue is currently empty.", TelegramQueueBoardFormatter.format("Desk 1", emptyList()))
    }

    @Test
    fun testFormattedQueueTable() {
        val now = LocalDateTime.of(2026, 11, 2, 9, 15)
        val t1 = Ticket("1", "T-1", "d1", "Alice", clientUsername = "alice_tg", status = TicketStatus.SERVING, scheduledStartTime = now, estimatedStartTime = now)
        val t2 = Ticket("2", "T-2", "d1", "Bob", clientUsername = "@bob99", status = TicketStatus.WAITING, scheduledStartTime = now.plusMinutes(15), estimatedStartTime = now.plusMinutes(15))
        val t3 = Ticket("3", "T-3", "d1", "Charlie", clientUsername = null, status = TicketStatus.WAITING, scheduledStartTime = now.plusMinutes(30), estimatedStartTime = now.plusMinutes(30))
        val t4 = Ticket("4", "T-4", "d1", "Dave", status = TicketStatus.COMPLETED, scheduledStartTime = now.minusMinutes(15), estimatedStartTime = now.minusMinutes(15))

        val out = TelegramQueueBoardFormatter.format("Consultation", listOf(t1, t2, t3, t4))
        assertTrue(out.startsWith("Live Queue Board: \"Consultation\"\n\n"))
        assertTrue(out.contains("`T-1 09:15` Alice (@alice_tg) (SERVING)"))
        assertTrue(out.contains("`T-2 09:30` Bob (@bob99) (WAITING)"))
        assertTrue(out.contains("`T-3 09:45` Charlie (WAITING)"))
        assertFalse(out.contains("Dave"), "Completed ticket should not be listed in active board")
    }
}
