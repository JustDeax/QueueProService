package org.justdeax.queueservice.telegram

import com.pengrad.telegrambot.model.request.Keyboard
import org.justdeax.queueservice.service.*
import java.time.format.DateTimeFormatter

class TelegramClientHandler(
    private val deskService: DeskService, private val ticketService: TicketService,
    private val scheduler: QueueScheduleService, private val clock: AppClock, private val send: (Long, String, Keyboard?) -> Unit
) {
    val booking = TelegramBookingFlow(deskService, ticketService, scheduler, clock, send)
    private val regFmt = DateTimeFormatter.ofPattern("HH:mm yyyy-MM-dd")
    private val arrFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    val helpText = "👋 Welcome to Service Pro Queue!\n\nCommands:\n/book - Browse and join a queue\n/my - View my active tickets\n/create_desk - Create my service desk\n/desk - Open desk operator control panel\n/admin_delete_all - Wipe all data from the server"

    fun handleMsg(cid: Long, txt: String, user: String = "User", username: String? = null) {
        val raw = txt.trim()
        if (raw.startsWith("/")) {
            booking.sessions.clear(cid)
            when (raw.substringBefore(" ").substringBefore("@").lowercase()) {
                "/start", "/help" -> send(cid, helpText, null)
                "/book", "/desks" -> booking.catalog(cid)
                "/my", "/my_tickets" -> ticketService.getActiveTickets(cid).takeIf { it.isNotEmpty() }?.forEach { t ->
                    send(cid, "Ticket #${t.number}\nDesk: \"${deskService.getById(t.deskId)?.name ?: "Desk"}\"\nRegistered time: ${t.issuedAt.format(regFmt)}\nEstimated time for arrival: ${t.estimatedStartTime.format(arrFmt)}", TelegramKeyboardFactory.cancel(t.id))
                } ?: send(cid, "ℹ️ You have no active tickets.", null)
                else -> send(cid, helpText, null)
            }
        } else when (val s = booking.sessions.get(cid)) {
            is BookingStep.AwaitingDate -> booking.sessions.parseDate(raw, clock.today().year)?.takeIf { !it.isBefore(clock.today()) }?.let { booking.selectSlot(cid, s.deskId, it.toString()) } ?: send(cid, "⚠️ Invalid date. Please enter format MM.DD (e.g. 11.06):", null)
            is BookingStep.AwaitingTime -> handleTime(cid, s, raw, user, username)
            null -> send(cid, helpText, null)
        }
    }

    private fun handleTime(cid: Long, s: BookingStep.AwaitingTime, raw: String, u: String, un: String?) {
        val t = booking.sessions.parseTime(raw) ?: return send(cid, "⚠️ Invalid time. Please enter format HH:mm (e.g. 14:30):", null)
        val desk = deskService.getById(s.deskId) ?: return
        if (booking.sessions.validate(t, s.date, desk, clock, scheduler.getAvailableSlots(desk, s.date, clock.now()))) booking.bookSlot(cid, desk.id, s.date.atTime(t).toString(), u, un) else send(cid, "❌ Slot $raw is not available. Please enter format HH:mm (e.g. 14:30):", null)
    }

    fun handleCb(cid: Long, d: String, user: String, username: String? = null) = when {
        d.startsWith("page_") -> booking.catalog(cid, d.removePrefix("page_").toIntOrNull() ?: 1)
        d.startsWith("book_desk_") || d.startsWith("desk_") -> booking.selectDate(cid, d.removePrefix("book_desk_").removePrefix("desk_"))
        d.startsWith("book_date_") || d.startsWith("date_") -> d.removePrefix("book_date_").removePrefix("date_").split("_").let { (id, dt) -> booking.selectSlot(cid, id, dt) }
        d.startsWith("book_slot_") || d.startsWith("book_") -> d.removePrefix("book_slot_").removePrefix("book_").split("_").let { (id, sl) -> booking.bookSlot(cid, id, sl, user, username) }
        d.startsWith("cancel_") -> ticketService.cancelByCustomer(d.removePrefix("cancel_"), cid)?.let { send(cid, "✅ Ticket #${it.number} cancelled.", null) } ?: send(cid, "⚠️ Could not cancel ticket.", null)
        else -> Unit
    }
}
