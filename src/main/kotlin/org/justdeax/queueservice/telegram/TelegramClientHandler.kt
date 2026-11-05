package org.justdeax.queueservice.telegram

import com.pengrad.telegrambot.model.request.Keyboard
import org.justdeax.queueservice.service.*
import java.time.format.DateTimeFormatter

class TelegramClientHandler(
    private val deskService: DeskService, private val ticketService: TicketService,
    scheduler: QueueScheduleService, clock: AppClock, private val send: (Long, String, Keyboard?) -> Unit
) {
    val booking = TelegramBookingFlow(deskService, ticketService, scheduler, clock, send)
    private val regFmt = DateTimeFormatter.ofPattern("HH:mm yyyy-MM-dd")
    private val arrFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    val helpText = "👋 Welcome to Service Pro Queue!\n\nCommands:\n/book - Browse and join a queue\n/my - View my active tickets\n/create_desk - Create my service desk\n/desk - Open desk operator control panel"

    fun handleMsg(cid: Long, txt: String) {
        val cmd = txt.trim().substringBefore(" ").substringBefore("@").lowercase()
        when (cmd) {
            "/start", "/help" -> send(cid, helpText, null)
            "/book", "/desks" -> booking.catalog(cid)
            "/my", "/my_tickets" -> ticketService.getActiveTickets(cid).takeIf { it.isNotEmpty() }?.forEach { t ->
                val desk = deskService.getById(t.deskId)
                send(cid, "Ticket #${t.number}\nDesk: \"${desk?.name ?: "Desk"}\"\nRegistered time: ${t.issuedAt.format(regFmt)}\nEstimated time for arrival: ${t.estimatedStartTime.format(arrFmt)}", TelegramKeyboardFactory.cancel(t.id))
            } ?: send(cid, "ℹ️ You have no active tickets.", null)
            else -> send(cid, helpText, null)
        }
    }

    fun handleCb(cid: Long, d: String, user: String, username: String? = null) = when {
        d.startsWith("page_") -> booking.catalog(cid, d.removePrefix("page_").toIntOrNull() ?: 1)
        d.startsWith("book_desk_") -> booking.selectDate(cid, d.removePrefix("book_desk_"))
        d.startsWith("desk_") -> booking.selectDate(cid, d.removePrefix("desk_"))
        d.startsWith("book_date_") -> d.removePrefix("book_date_").split("_").let { (id, dt) -> booking.selectSlot(cid, id, dt) }
        d.startsWith("date_") -> d.removePrefix("date_").split("_").let { (id, dt) -> booking.selectSlot(cid, id, dt) }
        d.startsWith("book_slot_") -> d.removePrefix("book_slot_").split("_").let { (id, sl) -> booking.bookSlot(cid, id, sl, user, username) }
        d.startsWith("book_") -> d.removePrefix("book_").split("_").let { (id, sl) -> booking.bookSlot(cid, id, sl, user, username) }
        d.startsWith("cancel_") -> ticketService.cancelByCustomer(d.removePrefix("cancel_"), cid)
            ?.let { send(cid, "✅ Ticket #${it.number} cancelled.", null) } ?: send(cid, "⚠️ Could not cancel ticket.", null)
        else -> Unit
    }
}
