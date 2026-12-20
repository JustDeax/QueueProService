package org.justdeax.queueservice

import org.justdeax.queueservice.cli.CliApp
import org.justdeax.queueservice.telegram.TelegramQueueApp

fun main(args: Array<String>) {
    val arg = args.firstOrNull()?.trim()
    val token = when {
        arg.equals("CLI", ignoreCase = true) -> null
        !arg.isNullOrEmpty() -> arg
        else -> System.getenv("BOT_TOKEN")?.trim()?.ifEmpty { null }
    }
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
