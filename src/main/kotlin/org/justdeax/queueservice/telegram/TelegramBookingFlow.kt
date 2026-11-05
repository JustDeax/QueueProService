package org.justdeax.queueservice.telegram

import com.pengrad.telegrambot.model.request.Keyboard
import org.justdeax.queueservice.service.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

class TelegramBookingFlow(
    private val deskService: DeskService, private val ticketService: TicketService,
    private val scheduler: QueueScheduleService, private val clock: AppClock,
    private val send: (Long, String, Keyboard?) -> Unit
) {
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
    private val dtFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    fun catalog(cid: Long, page: Int = 1) {
        val desks = deskService.getAll()
        val total = ((desks.size + 4) / 5).coerceAtLeast(1)
        val p = page.coerceIn(1, total)
        val title = "👋 Welcome to Service Pro Queue!\n\nChoose which \"desk\" you would like to join the queue for.\n\nList of desks (Page $p/$total | Total: ${desks.size})"
        send(cid, title, TelegramKeyboardFactory.deskCatalog(desks, p))
    }

    fun selectDate(cid: Long, deskId: String) = deskService.getById(deskId)?.let { desk ->
        val dates = (0L..6L).map { clock.today().plusDays(it) }
        val ex = dates.take(2).joinToString("; ") { "${it.format(DateTimeFormatter.ofPattern("MM.dd"))} (${it.dayOfMonth} ${it.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)})" }
        send(cid, "You would like to sign up for a slot at \"${desk.name}\".\n| Working hours: ${desk.openingTime} – ${desk.closingTime}\n| Slot duration: ${desk.slotDurationMinutes} min\n| Please select the date for which you would like to book an appointment. Example: ($ex)", TelegramKeyboardFactory.dates(desk.id, dates))
    }

    fun selectSlot(cid: Long, deskId: String, dateStr: String) = deskService.getById(deskId)?.let { desk ->
        val slots = scheduler.getAvailableSlots(desk, LocalDate.parse(dateStr), clock.now())
        if (slots.isEmpty()) send(cid, "⚠️ No slots available for \"${desk.name}\" on $dateStr.", TelegramKeyboardFactory.dates(desk.id, (0L..6L).map { clock.today().plusDays(it) }))
        else {
            val ex = slots.take(2).joinToString(", ") { it.format(timeFmt) }
            send(cid, "You would like to sign up for a slot at \"${desk.name}\".\n| Working hours: ${desk.openingTime} – ${desk.closingTime}\n| Slot duration: ${desk.slotDurationMinutes} min\n| Please specify the time you would like to sign up for. Example: ($ex)", TelegramKeyboardFactory.slots(desk.id, slots))
        }
    }

    fun bookSlot(cid: Long, deskId: String, slotStr: String, user: String, username: String? = null) = deskService.getById(deskId)?.let { desk ->
        val raw = username ?: if (user.startsWith("@")) user else null
        val uName = raw?.let { if (it.startsWith("@")) it else "@$it" }
        runCatching { ticketService.issueTicket(desk, user.removePrefix("@"), LocalDateTime.parse(slotStr), cid, uName) }
            .onSuccess { send(cid, "✅ Confirmed!\n🎫 Ticket: #${it.number}\n📍 Desk: ${desk.name}\n⏰ Time: ${it.scheduledStartTime.format(dtFmt)}", null) }
            .onFailure { send(cid, "❌ Slot no longer available. Please select another slot.", null) }
    }
}
