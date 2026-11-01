package org.justdeax.queueservice.telegram

import com.pengrad.telegrambot.TelegramBot
import com.pengrad.telegrambot.model.Update
import com.pengrad.telegrambot.request.*
import org.justdeax.queueservice.service.*
import java.time.LocalDateTime

class TelegramBotHandler(
    private val bot: TelegramBot, private val orgService: OrganizationService,
    private val pointService: ServicePointService, private val ticketService: TicketService,
    private val scheduler: QueueScheduleService, private val clock: AppClock
) {
    fun handle(u: Update) {
        u.message()?.let { handleMsg(it.chat().id(), it.text().orEmpty()) }
        u.callbackQuery()?.let {
            bot.execute(AnswerCallbackQuery(it.id()))
            handleCb(it.maybeInaccessibleMessage()?.chat()?.id() ?: it.from().id(), it.data(), it.from()?.username() ?: it.from()?.firstName() ?: "User")
        }
    }
    private fun handleMsg(cid: Long, txt: String) = when (txt) {
        "/start" -> send(cid, "👋 Welcome to Smart Queue! Choose an organization:", TelegramKeyboardFactory.orgs(orgService.getAll()))
        "/my" -> ticketService.getActiveTickets(cid).takeIf { it.isNotEmpty() }?.forEach { t ->
            send(cid, "🎫 Ticket #${t.number}\n📍 Desk: ${pointService.getById(t.servicePointId)?.name ?: "Desk"}\n⏰ Time: ${t.scheduledStartTime.toString().replace('T', ' ')}", TelegramKeyboardFactory.cancel(t.id))
        } ?: send(cid, "ℹ️ You have no active bookings.")
        else -> send(cid, "Commands: /start - Book appointment, /my - View bookings")
    }
    private fun handleCb(cid: Long, d: String, user: String) = when {
        d.startsWith("org_") -> send(cid, "🏢 Select a service desk:", TelegramKeyboardFactory.desks(pointService.getByOrganizationId(d.removePrefix("org_"))))
        d.startsWith("desk_") -> pointService.getById(d.removePrefix("desk_"))?.let { desk ->
            val slots = scheduler.getAvailableSlots(desk, clock.today(), clock.now()).take(6)
            if (slots.isEmpty()) send(cid, "⚠️ No slots available for ${desk.name} today.")
            else send(cid, "🕒 Available slots for ${desk.name}:", TelegramKeyboardFactory.slots(desk.id, slots))
        } ?: Unit
        d.startsWith("book_") -> d.removePrefix("book_").split("_").let { (id, t) ->
            pointService.getById(id)?.let { desk ->
                runCatching { ticketService.issueTicket(desk, user, LocalDateTime.parse(t), cid) }
                    .onSuccess { send(cid, "✅ Confirmed!\n🎫 Ticket: #${it.number}\n📍 Desk: ${desk.name}\n⏰ Time: ${it.scheduledStartTime.toString().replace('T', ' ')}") }
                    .onFailure { send(cid, "❌ Slot no longer available. Please select another slot.") }
            }
        } ?: Unit
        d.startsWith("cancel_") -> ticketService.cancelByCustomer(d.removePrefix("cancel_"), cid)
            ?.let { send(cid, "✅ Ticket #${it.number} has been cancelled.") } ?: send(cid, "⚠️ Could not cancel ticket.")
        else -> Unit
    }
    private fun send(cid: Long, text: String, kb: com.pengrad.telegrambot.model.request.Keyboard? = null) =
        bot.execute(SendMessage(cid, text).apply { if (kb != null) replyMarkup(kb) })
}
