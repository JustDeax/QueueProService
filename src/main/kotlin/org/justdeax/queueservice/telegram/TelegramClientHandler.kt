package org.justdeax.queueservice.telegram

import com.pengrad.telegrambot.model.request.Keyboard
import org.justdeax.queueservice.service.*
import java.time.LocalDate
import java.time.LocalDateTime

class TelegramClientHandler(
    private val pointService: ServicePointService, private val ticketService: TicketService,
    private val scheduler: QueueScheduleService, private val clock: AppClock,
    private val send: (Long, String, Keyboard?) -> Unit
) {
    fun handleMsg(cid: Long, txt: String) = when (txt.trim()) {
        "/start" -> pointService.getAll().let { d ->
            val msg = "👋 Welcome to P2P Smart Queue!\n\nCommands: /start, /desks, /my, /create_desk <name> [m], /my_desk"
            if (d.isNotEmpty()) send(cid, "$msg\n\n🏢 Available Desks:", TelegramKeyboardFactory.desks(d))
            else send(cid, "$msg\n\nℹ️ No desks available yet. Create one with /create_desk!", null)
        }
        "/desks" -> pointService.getAll().let { d ->
            if (d.isEmpty()) send(cid, "ℹ️ No desks available. Create one with /create_desk <name> [min]!", null)
            else send(cid, "🏢 Available Desks:", TelegramKeyboardFactory.desks(d))
        }
        "/my", "/my_tickets" -> ticketService.getActiveTickets(cid).takeIf { it.isNotEmpty() }?.forEach { t ->
            val name = pointService.getById(t.servicePointId)?.name ?: "Desk"
            send(cid, "🎫 Ticket #${t.number}\n📍 Desk: $name\n⏰ Time: ${t.scheduledStartTime.toString().replace('T', ' ')}", TelegramKeyboardFactory.cancel(t.id))
        } ?: send(cid, "ℹ️ You have no active bookings.", null)
        else -> send(cid, "Commands: /start, /desks, /my, /create_desk <name> [min], /my_desk", null)
    }

    fun handleCb(cid: Long, d: String, user: String) = when {
        d.startsWith("desk_") -> pointService.getById(d.removePrefix("desk_"))?.let {
            send(cid, "📅 Select date for ${it.name}:", TelegramKeyboardFactory.dates(it.id, (0L..6L).map { i -> clock.today().plusDays(i) }))
        } ?: Unit
        d.startsWith("date_") -> d.removePrefix("date_").split("_").let { (id, dateStr) ->
            pointService.getById(id)?.let { desk ->
                val slots = scheduler.getAvailableSlots(desk, LocalDate.parse(dateStr), clock.now()).take(12)
                if (slots.isEmpty()) send(cid, "⚠️ No slots available for ${desk.name} on $dateStr.", null)
                else send(cid, "🕒 Available slots for ${desk.name} on $dateStr:", TelegramKeyboardFactory.slots(desk.id, slots))
            }
        } ?: Unit
        d.startsWith("book_") -> d.removePrefix("book_").split("_").let { (id, tStr) ->
            pointService.getById(id)?.let { desk ->
                runCatching { ticketService.issueTicket(desk, user, LocalDateTime.parse(tStr), cid) }
                    .onSuccess { send(cid, "✅ Confirmed!\n🎫 Ticket: #${it.number}\n📍 Desk: ${desk.name}\n⏰ Time: ${it.scheduledStartTime.toString().replace('T', ' ')}", null) }
                    .onFailure { send(cid, "❌ Slot no longer available. Please select another slot.", null) }
            }
        } ?: Unit
        d.startsWith("cancel_") -> ticketService.cancelByCustomer(d.removePrefix("cancel_"), cid)
            ?.let { send(cid, "✅ Ticket #${it.number} has been cancelled.", null) } ?: send(cid, "⚠️ Could not cancel ticket.", null)
        else -> Unit
    }
}
