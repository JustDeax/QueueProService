package org.justdeax.queueservice

import org.justdeax.queueservice.domain.ServicePoint
import org.justdeax.queueservice.telegram.TelegramKeyboardFactory
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.test.*

class TelegramKeyboardFactoryTest {
    @Test
    fun testKeyboardLayouts() {
        val desks = listOf(ServicePoint("d-1", "Room 101", 15))
        val deskKb = TelegramKeyboardFactory.desks(desks)
        assertEquals("desk_d-1", deskKb.inlineKeyboard()[0][0].callbackData)

        val dates = listOf(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 3))
        val datesKb = TelegramKeyboardFactory.dates("d-1", dates)
        assertTrue(datesKb.inlineKeyboard()[0][0].text?.startsWith("Today") == true)
        assertEquals("date_d-1_2026-11-02", datesKb.inlineKeyboard()[0][0].callbackData)

        val now = LocalDateTime.of(2026, 11, 2, 9, 30)
        val slotsKb = TelegramKeyboardFactory.slots("d-1", listOf(now))
        assertEquals("[ 09:30 ]", slotsKb.inlineKeyboard()[0][0].text)
        assertEquals("book_d-1_2026-11-02T09:30", slotsKb.inlineKeyboard()[0][0].callbackData)
        assertEquals("desk_d-1", slotsKb.inlineKeyboard()[1][0].callbackData)

        val opKb = TelegramKeyboardFactory.operatorConsole("d-1")
        assertEquals("op_call_d-1", opKb.inlineKeyboard()[0][0].callbackData)
        assertEquals("op_serve_d-1", opKb.inlineKeyboard()[0][1].callbackData)
        assertEquals("op_comp_d-1", opKb.inlineKeyboard()[1][0].callbackData)
        assertEquals("op_delay_d-1", opKb.inlineKeyboard()[1][1].callbackData)
        assertEquals("op_board_d-1", opKb.inlineKeyboard()[2][0].callbackData)
        assertEquals("op_del_d-1", opKb.inlineKeyboard()[2][1].callbackData)

        val cancelKb = TelegramKeyboardFactory.cancel("t-123")
        assertEquals("cancel_t-123", cancelKb.inlineKeyboard()[0][0].callbackData)
    }
}
