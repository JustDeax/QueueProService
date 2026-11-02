package org.justdeax.queueservice.telegram

import com.pengrad.telegrambot.TelegramBot
import com.pengrad.telegrambot.model.Update
import com.pengrad.telegrambot.model.request.Keyboard
import com.pengrad.telegrambot.request.AnswerCallbackQuery
import com.pengrad.telegrambot.request.SendMessage
import org.justdeax.queueservice.service.*

class TelegramBotHandler(
    private val bot: TelegramBot, pointService: ServicePointService,
    ticketService: TicketService, scheduler: QueueScheduleService,
    progression: QueueProgressionService, clock: AppClock
) {
    val client = TelegramClientHandler(pointService, ticketService, scheduler, clock, ::send)
    val op = TelegramOperatorHandler(pointService, progression, ticketService, ::send)

    fun handle(u: Update) {
        u.message()?.let { m ->
            val cid = m.chat().id(); val txt = m.text().orEmpty()
            if (txt.startsWith("/create") || txt == "/my_desk" || txt == "/desk") op.handleMsg(cid, txt)
            else client.handleMsg(cid, txt)
        }
        u.callbackQuery()?.let { q ->
            bot.execute(AnswerCallbackQuery(q.id()))
            val cid = q.maybeInaccessibleMessage()?.chat()?.id() ?: q.from().id()
            val user = q.from()?.username() ?: q.from()?.firstName() ?: "User"
            val d = q.data().orEmpty()
            if (d.startsWith("op_")) op.handleCb(cid, d) else client.handleCb(cid, d, user)
        }
    }

    private fun send(cid: Long, text: String, kb: Keyboard? = null) {
        bot.execute(SendMessage(cid, text).parseMode(com.pengrad.telegrambot.model.request.ParseMode.Markdown).apply { if (kb != null) replyMarkup(kb) })
    }
}
