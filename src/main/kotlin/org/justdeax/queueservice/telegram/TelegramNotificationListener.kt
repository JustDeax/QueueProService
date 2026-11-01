package org.justdeax.queueservice.telegram

import com.pengrad.telegrambot.TelegramBot
import com.pengrad.telegrambot.request.SendMessage
import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.service.ServicePointService

class TelegramNotificationListener(
    private val bot: TelegramBot,
    private val pointService: ServicePointService
) : QueueEventListener {
    override fun onEvent(event: QueueEvent) {
        val chatId = event.ticket.chatId ?: return
        val msg = when (event) {
            is TicketCalled -> {
                val desk = pointService.getById(event.ticket.servicePointId)
                "🔔 Ticket #${event.ticket.number}: It is your turn! Please proceed to ${desk?.name ?: "your desk"}."
            }
            is TicketNoShow ->
                "⚠️ Ticket #${event.ticket.number}: You were marked as absent. The appointment has been cancelled."
            else -> return
        }
        runCatching { bot.execute(SendMessage(chatId, msg)) }
    }
}
