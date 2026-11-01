package org.justdeax.queueservice.telegram

import com.pengrad.telegrambot.TelegramBot
import com.pengrad.telegrambot.UpdatesListener
import org.justdeax.queueservice.repository.*
import org.justdeax.queueservice.service.*

class TelegramQueueApp(private val token: String, val clock: AppClock = SystemClock) {
    val orgRepo = OrganizationRepository(); val pointRepo = ServicePointRepository(); val ticketRepo = TicketRepository()
    val orgService = OrganizationService(orgRepo); val pointService = ServicePointService(pointRepo, ticketRepo)
    val scheduler = QueueScheduleService(ticketRepo, clock); val ticketService = TicketService(ticketRepo, scheduler, clock)
    val progression = QueueProgressionService(ticketRepo, scheduler, clock); val supervisor = QueueSupervisor(pointService, progression)
    private var bot: TelegramBot? = null

    fun start() {
        seedDemoData()
        val b = TelegramBot(token).also { bot = it }
        progression.addListener(TelegramNotificationListener(b, pointService))
        val handler = TelegramBotHandler(b, orgService, pointService, ticketService, scheduler, clock)
        b.setUpdatesListener { updates -> updates.forEach { handler.handle(it) }; UpdatesListener.CONFIRMED_UPDATES_ALL }
        supervisor.start()
        println("🚀 Telegram Smart Queue Bot is live! Long polling active.")
    }

    fun stop() {
        supervisor.stop()
        bot?.shutdown()
        bot = null
    }

    fun seedDemoData() {
        if (orgService.getAll().isNotEmpty()) return
        val org = orgService.register("City Medical Clinic")
        listOf("General Practitioner" to 15L, "Cardiologist" to 20L, "Diagnostics & Lab" to 10L)
            .forEach { (name, dur) -> pointService.register(name, dur, org.id) }
    }
}
