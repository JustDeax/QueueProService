package org.justdeax.queueservice.telegram

import com.pengrad.telegrambot.TelegramBot
import com.pengrad.telegrambot.model.Update
import com.pengrad.telegrambot.model.request.Keyboard
import com.pengrad.telegrambot.model.request.ParseMode
import com.pengrad.telegrambot.request.AnswerCallbackQuery
import com.pengrad.telegrambot.request.SendMessage
import org.justdeax.queueservice.service.*

class TelegramBotHandler(
    private val bot: TelegramBot, deskService: DeskService,
    ticketService: TicketService, scheduler: QueueScheduleService,
    progression: QueueProgressionService, clock: AppClock
) {
    val client = TelegramClientHandler(deskService, ticketService, scheduler, clock, ::send)
    val op = TelegramOperatorHandler(deskService, progression, ticketService, ::send)

    fun handle(u: Update) {
        u.message()?.let { m ->
            val cid = m.chat().id(); val txt = m.text().orEmpty().trim()
            val cmd = txt.substringBefore(" ").substringBefore("@").lowercase()
            println("📥 [Telegram] Received from $cid: '$txt' (cmd: '$cmd')")
            if (cmd in listOf("/create", "/create_desk", "/my_desk", "/desk", "/admin_delete_all")) op.handleMsg(cid, txt)
            else client.handleMsg(cid, txt, m.from()?.firstName() ?: m.from()?.username() ?: "User", m.from()?.username())
        }
        u.callbackQuery()?.let { q ->
            bot.execute(AnswerCallbackQuery(q.id()))
            val cid = q.maybeInaccessibleMessage()?.chat()?.id() ?: q.from().id()
            val user = q.from()?.firstName() ?: q.from()?.username() ?: "User"
            val d = q.data().orEmpty()
            if (d.startsWith("op_")) op.handleCb(cid, d) else client.handleCb(cid, d, user, q.from()?.username())
        }
    }

    private fun send(cid: Long, text: String, kb: Keyboard? = null) {
        val req = SendMessage(cid, text).apply { if (kb != null) replyMarkup(kb) }
        if (text.contains("`") || text.contains("*")) req.parseMode(ParseMode.Markdown)
        val resp = bot.execute(req)
        if (!resp.isOk) {
            val retry = SendMessage(cid, text).apply { if (kb != null) replyMarkup(kb) }
            val retryResp = bot.execute(retry)
            if (!retryResp.isOk) System.err.println("❌ [Telegram API Error] Failed to send message to $cid: ${retryResp.errorCode()} - ${retryResp.description()}")
        }
    }
}
