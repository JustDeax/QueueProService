package org.justdeax.queueservice.telegram

import com.pengrad.telegrambot.model.request.InlineKeyboardButton
import com.pengrad.telegrambot.model.request.InlineKeyboardMarkup
import org.justdeax.queueservice.domain.Organization
import org.justdeax.queueservice.domain.ServicePoint
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object TelegramKeyboardFactory {
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

    fun orgs(list: List<Organization>): InlineKeyboardMarkup =
        InlineKeyboardMarkup().apply { list.forEach { addRow(InlineKeyboardButton(it.name).callbackData("org_${it.id}")) } }

    fun desks(list: List<ServicePoint>): InlineKeyboardMarkup =
        InlineKeyboardMarkup().apply { list.forEach { addRow(InlineKeyboardButton("${it.name} (${it.slotDurationMinutes}m)").callbackData("desk_${it.id}")) } }

    fun slots(deskId: String, slots: List<LocalDateTime>): InlineKeyboardMarkup {
        val markup = InlineKeyboardMarkup()
        slots.chunked(3).forEach { row ->
            val buttons = row.map { InlineKeyboardButton("[ ${it.format(timeFmt)} ]").callbackData("book_${deskId}_$it") }
            markup.addRow(*buttons.toTypedArray())
        }
        return markup
    }

    fun cancel(ticketId: String): InlineKeyboardMarkup =
        InlineKeyboardMarkup(InlineKeyboardButton("❌ Cancel").callbackData("cancel_$ticketId"))
}
