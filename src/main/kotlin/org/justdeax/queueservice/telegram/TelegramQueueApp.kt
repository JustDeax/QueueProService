package org.justdeax.queueservice.telegram

import com.pengrad.telegrambot.TelegramBot
import com.pengrad.telegrambot.UpdatesListener
import org.justdeax.queueservice.repository.*
import org.justdeax.queueservice.service.*

class TelegramQueueApp(
    private val token: String,
    val clock: AppClock = SystemClock,
    db: Database = Database("jdbc:sqlite:queue.db")
) {
    val pointRepo = ServicePointRepository(db)
    val ticketRepo = TicketRepository(db)
    val pointService = ServicePointService(pointRepo, ticketRepo)
    val scheduler = QueueScheduleService(ticketRepo, clock)
    val ticketService = TicketService(ticketRepo, scheduler, clock)
    val progression = QueueProgressionService(ticketRepo, scheduler, clock)
    val supervisor = QueueSupervisor(pointService, progression)
    private var bot: TelegramBot? = null

    fun start() {
        val b = TelegramBot(token).also { bot = it }
        progression.addListener(TelegramNotificationListener(b, pointService))
        val handler = TelegramBotHandler(b, pointService, ticketService, scheduler, progression, clock)
        b.setUpdatesListener { updates -> updates.forEach { handler.handle(it) }; UpdatesListener.CONFIRMED_UPDATES_ALL }
        supervisor.start()
        println("🚀 Peer-to-Peer Smart Queue Bot is live! Long polling active.")
    }

    fun stop() {
        supervisor.stop()
        bot?.shutdown()
        bot = null
    }
}
