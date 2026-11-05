package org.justdeax.queueservice.telegram

import com.pengrad.telegrambot.model.request.*
import org.justdeax.queueservice.domain.Desk
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object TelegramKeyboardFactory {
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
    private val dateFmt = DateTimeFormatter.ofPattern("MMM dd")

    fun deskCatalog(desks: List<Desk>, page: Int = 1, pageSize: Int = 5) = InlineKeyboardMarkup().apply {
        desks.drop((page - 1) * pageSize).take(pageSize).forEach {
            addRow(InlineKeyboardButton("${it.name} (${it.slotDurationMinutes}m)").callbackData("book_desk_${it.id}"))
        }
        val total = ((desks.size + pageSize - 1) / pageSize).coerceAtLeast(1)
        if (total > 1) addRow(
            InlineKeyboardButton("⬅️ Prev").callbackData("page_${(page - 1).coerceAtLeast(1)}"),
            InlineKeyboardButton("Next ➡️").callbackData("page_${(page + 1).coerceAtMost(total)}")
        )
    }

    fun desks(list: List<Desk>) = deskCatalog(list, 1)

    fun dates(deskId: String, dates: List<LocalDate>) = InlineKeyboardMarkup().apply {
        dates.chunked(2).forEach { row ->
            addRow(*row.map { InlineKeyboardButton(it.format(dateFmt)).callbackData("book_date_${deskId}_$it") }.toTypedArray())
        }
        addRow(InlineKeyboardButton("⬅️ Back to Desks").callbackData("page_1"))
    }

    fun slots(deskId: String, slots: List<LocalDateTime>) = InlineKeyboardMarkup().apply {
        slots.chunked(3).forEach { row ->
            addRow(*row.map { InlineKeyboardButton("[ ${it.format(timeFmt)} ]").callbackData("book_slot_${deskId}_$it") }.toTypedArray())
        }
        addRow(InlineKeyboardButton("⬅️ Back to Dates").callbackData("book_desk_$deskId"))
    }

    fun operatorConsole(id: String) = InlineKeyboardMarkup(
        arrayOf(InlineKeyboardButton("📢 Call Next").callbackData("op_call_$id"), InlineKeyboardButton("▶️ Start Serving").callbackData("op_serve_$id")),
        arrayOf(InlineKeyboardButton("⏹ End Serving").callbackData("op_end_$id"), InlineKeyboardButton("⏱ Add Delay").callbackData("op_delay_$id")),
        arrayOf(InlineKeyboardButton("📋 Queue board").callbackData("op_board_$id"), InlineKeyboardButton("🗑 Delete desk").callbackData("op_del_$id"))
    )

    fun cancel(id: String) = InlineKeyboardMarkup(InlineKeyboardButton("❌ Cancel Ticket").callbackData("cancel_$id"))
}
