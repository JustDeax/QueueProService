package org.justdeax.queueservice

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.telegram.TelegramQueueBoardFormatter
import java.time.LocalDateTime
import kotlin.test.*

class TelegramQueueBoardFormatterTest {
    @Test
    fun testEmptyQueueMessage() {
        assertEquals("📋 *Queue is currently empty.*", TelegramQueueBoardFormatter.format("Desk 1", emptyList()))
    }

    @Test
    fun testFormattedQueueTable() {
        val now = LocalDateTime.of(2026, 11, 2, 9, 15)
        val t1 = Ticket("1", "T-1", "d1", "Alexander", TicketStatus.SERVING, now, now, 15, delayMinutes = 10)
        val t2 = Ticket("2", "T-2", "d1", "Bob", TicketStatus.CALLED, now.plusMinutes(15), now.plusMinutes(25), 15)
        val t3 = Ticket("3", "T-3", "d1", "Charlie", TicketStatus.WAITING, now.plusMinutes(30), now.plusMinutes(40), 15)
        val t4 = Ticket("4", "T-4", "d1", "Dave", TicketStatus.COMPLETED, now.minusMinutes(15), now.minusMinutes(15), 15)

        val out = TelegramQueueBoardFormatter.format("General Desk", listOf(t1, t2, t3, t4))
        assertTrue(out.startsWith("📋 *Live Queue Board: General Desk*\n```\n"))
        assertTrue(out.contains("No   | Client   | Status  | Time  | Dly\n"))
        assertTrue(out.contains("-----+----------+---------+-------+----\n"))
        assertTrue(out.contains("T-1  | Alexande | SERVING | 09:15 | +10m\n"))
        assertTrue(out.contains("T-2  | Bob      | CALLED  | 09:40 | -\n"))
        assertTrue(out.contains("T-3  | Charlie  | WAITING | 09:55 | -\n"))
        assertFalse(out.contains("Dave"), "Completed ticket should not be listed in active board")
        assertTrue(out.endsWith("```"))
    }
}
