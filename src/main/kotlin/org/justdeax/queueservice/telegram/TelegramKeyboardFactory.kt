package org.justdeax.queueservice.telegram

import com.pengrad.telegrambot.model.request.InlineKeyboardButton
import com.pengrad.telegrambot.model.request.InlineKeyboardMarkup
import org.justdeax.queueservice.domain.ServicePoint
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object TelegramKeyboardFactory {
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
    private val dateFmt = DateTimeFormatter.ofPattern("MMM dd")

    fun desks(list: List<ServicePoint>): InlineKeyboardMarkup =
        InlineKeyboardMarkup().apply { list.forEach { addRow(InlineKeyboardButton("${it.name} (${it.slotDurationMinutes}m)").callbackData("desk_${it.id}")) } }

    fun dates(deskId: String, dates: List<LocalDate>): InlineKeyboardMarkup {
        val markup = InlineKeyboardMarkup()
        val today = dates.firstOrNull()
        val tomorrow = dates.getOrNull(1)
        dates.chunked(2).forEach { row ->
            val btns = row.map { d ->
                val label = when (d) { today -> "Today"; tomorrow -> "Tomorrow"; else -> d.format(dateFmt) }
                InlineKeyboardButton("$label (${d.format(dateFmt)})").callbackData("date_${deskId}_$d")
            }
            markup.addRow(*btns.toTypedArray())
        }
        return markup
    }

    fun slots(deskId: String, slots: List<LocalDateTime>): InlineKeyboardMarkup {
        val markup = InlineKeyboardMarkup()
        slots.chunked(3).forEach { row ->
            val btns = row.map { InlineKeyboardButton("[ ${it.format(timeFmt)} ]").callbackData("book_${deskId}_$it") }
            markup.addRow(*btns.toTypedArray())
        }
        return markup.addRow(InlineKeyboardButton("⬅️ Back to Dates").callbackData("desk_$deskId"))
    }

    fun operatorConsole(deskId: String): InlineKeyboardMarkup = InlineKeyboardMarkup(
        arrayOf(InlineKeyboardButton("📢 Call Next").callbackData("op_call_$deskId"), InlineKeyboardButton("▶️ Start Serving").callbackData("op_serve_$deskId")),
        arrayOf(InlineKeyboardButton("✅ Complete").callbackData("op_comp_$deskId"), InlineKeyboardButton("⏱ Add Delay").callbackData("op_delay_$deskId")),
        arrayOf(InlineKeyboardButton("📋 Live Board").callbackData("op_board_$deskId"), InlineKeyboardButton("🗑 Delete Desk").callbackData("op_del_$deskId"))
    )

    fun cancel(ticketId: String): InlineKeyboardMarkup =
        InlineKeyboardMarkup(InlineKeyboardButton("❌ Cancel").callbackData("cancel_$ticketId"))
}
