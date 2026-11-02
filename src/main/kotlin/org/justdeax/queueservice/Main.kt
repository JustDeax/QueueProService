package org.justdeax.queueservice

import org.justdeax.queueservice.cli.CliApp
import org.justdeax.queueservice.telegram.TelegramQueueApp

fun main(args: Array<String>) {
    val token = args.firstOrNull() ?: System.getenv("BOT_TOKEN")
    if (!token.isNullOrBlank()) {
        val app = TelegramQueueApp(token)
        app.start()
        Runtime.getRuntime().addShutdownHook(Thread { app.stop() })
    } else {
        println("Notice: BOT_TOKEN not set. Launching interactive terminal CLI.")
        val app = CliApp.create()
        app.start()
    }
}
