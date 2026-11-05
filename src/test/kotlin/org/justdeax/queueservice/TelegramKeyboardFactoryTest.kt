package org.justdeax.queueservice

import org.justdeax.queueservice.domain.Desk
import org.justdeax.queueservice.telegram.TelegramKeyboardFactory
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.test.*

class TelegramKeyboardFactoryTest {
    @Test
    fun testKeyboardLayouts() {
        val desks = listOf(Desk("d-1", 0L, "Room 101", 15))
        val deskKb = TelegramKeyboardFactory.desks(desks)
        assertEquals("book_desk_d-1", deskKb.inlineKeyboard()[0][0].callbackData)

        val dates = listOf(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 3))
        val datesKb = TelegramKeyboardFactory.dates("d-1", dates)
        assertEquals("book_date_d-1_2026-11-02", datesKb.inlineKeyboard()[0][0].callbackData)
        assertEquals("page_1", datesKb.inlineKeyboard()[1][0].callbackData)

        val now = LocalDateTime.of(2026, 11, 2, 9, 30)
        val slotsKb = TelegramKeyboardFactory.slots("d-1", listOf(now))
        assertEquals("[ 09:30 ]", slotsKb.inlineKeyboard()[0][0].text)
        assertEquals("book_slot_d-1_2026-11-02T09:30", slotsKb.inlineKeyboard()[0][0].callbackData)
        assertEquals("book_desk_d-1", slotsKb.inlineKeyboard()[1][0].callbackData)

        val opKb = TelegramKeyboardFactory.operatorConsole("d-1")
        assertEquals("op_call_d-1", opKb.inlineKeyboard()[0][0].callbackData)
        assertEquals("op_serve_d-1", opKb.inlineKeyboard()[0][1].callbackData)
        assertEquals("op_end_d-1", opKb.inlineKeyboard()[1][0].callbackData)
        assertEquals("op_delay_d-1", opKb.inlineKeyboard()[1][1].callbackData)
        assertEquals("op_board_d-1", opKb.inlineKeyboard()[2][0].callbackData)
        assertEquals("op_del_d-1", opKb.inlineKeyboard()[2][1].callbackData)

        val cancelKb = TelegramKeyboardFactory.cancel("t-123")
        assertEquals("cancel_t-123", cancelKb.inlineKeyboard()[0][0].callbackData)
        assertEquals("❌ Cancel Ticket", cancelKb.inlineKeyboard()[0][0].text)
    }

    @Test
    fun testPaginationButtons() {
        val sixDesks = (1..6).map { Desk("d-$it", 0L, "Desk $it", 15) }
        val p1 = TelegramKeyboardFactory.deskCatalog(sixDesks, page = 1)
        assertEquals(6, p1.inlineKeyboard().size) // 5 desk rows + 1 nav row
        val nav = p1.inlineKeyboard().last()
        assertEquals("⬅️ Prev", nav[0].text)
        assertEquals("page_1", nav[0].callbackData)
        assertEquals("Next ➡️", nav[1].text)
        assertEquals("page_2", nav[1].callbackData)
    }
}
