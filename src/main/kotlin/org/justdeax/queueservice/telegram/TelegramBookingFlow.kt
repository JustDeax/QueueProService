package org.justdeax.queueservice.telegram

import com.pengrad.telegrambot.model.request.Keyboard
import org.justdeax.queueservice.service.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class TelegramBookingFlow(
    private val deskService: DeskService, private val ticketService: TicketService,
    private val scheduler: QueueScheduleService, private val clock: AppClock,
    private val send: (Long, String, Keyboard?) -> Unit
) {
    val sessions = BookingSessionTracker()
    private val dtFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    fun catalog(cid: Long, page: Int = 1) {
        sessions.clear(cid)
        val desks = deskService.getAll(); val total = ((desks.size + 4) / 5).coerceAtLeast(1); val p = page.coerceIn(1, total)
        val title = "👋 Welcome to Service Pro Queue!\n\nChoose which \"desk\" you would like to join the queue for.\n\nList of desks (Page $p/$total | Total: ${desks.size})"
        send(cid, title, TelegramKeyboardFactory.deskCatalog(desks, p))
    }

    fun selectDate(cid: Long, deskId: String) = deskService.getById(deskId)?.let { desk ->
        sessions.set(cid, BookingStep.AwaitingDate(desk.id))
        send(cid, "You would like to sign up for a slot at \"${desk.name}\".\n| Working hours: ${desk.openingTime} – ${desk.closingTime}\n| Slot duration: ${desk.slotDurationMinutes} min\n| Please select a quick date below or TYPE ANY DATE (e.g. 11.06 or 2026-11-06):",
            TelegramKeyboardFactory.dates(desk.id, listOf(clock.today(), clock.today().plusDays(1))))
    }

    fun selectSlot(cid: Long, deskId: String, dateStr: String) = deskService.getById(deskId)?.let { desk ->
        val date = LocalDate.parse(dateStr); sessions.set(cid, BookingStep.AwaitingTime(desk.id, date))
        val slots = scheduler.getAvailableSlots(desk, date, clock.now())
        if (slots.isEmpty()) send(cid, "⚠️ No slots available for \"${desk.name}\" on $dateStr.", TelegramKeyboardFactory.dates(desk.id, listOf(clock.today(), clock.today().plusDays(1))))
        else send(cid, "You would like to sign up for a slot at \"${desk.name}\".\n| Working hours: ${desk.openingTime} – ${desk.closingTime}\n| Slot duration: ${desk.slotDurationMinutes} min\n| Please pick a quick slot below or TYPE ANY TIME (e.g. 14:30):", TelegramKeyboardFactory.slots(desk.id, slots.take(2)))
    }

    fun bookSlot(cid: Long, deskId: String, slotStr: String, user: String, username: String? = null) = deskService.getById(deskId)?.let { desk ->
        sessions.clear(cid)
        val raw = username ?: if (user.startsWith("@")) user else null
        val uName = raw?.let { if (it.startsWith("@")) it else "@$it" }
        runCatching { ticketService.issueTicket(desk, user.removePrefix("@"), LocalDateTime.parse(slotStr), cid, uName) }
            .onSuccess { send(cid, "Confirmed!\n| Ticket: #${it.number}\n| Desk: ${desk.name}\n| Time: ${it.scheduledStartTime.format(dtFmt)}", null) }
            .onFailure { send(cid, "❌ Slot no longer available. Please select another slot.", null) }
    }
}
