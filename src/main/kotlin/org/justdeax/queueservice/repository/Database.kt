package org.justdeax.queueservice.repository

import java.sql.Connection
import java.sql.DriverManager
import java.util.UUID

class Database(val url: String = "jdbc:sqlite:queue.db") {
    val conn: Connection = DriverManager.getConnection(url).also { init(it) }

    private fun init(c: Connection) = c.createStatement().use { s ->
        s.executeUpdate("CREATE TABLE IF NOT EXISTS desks (id TEXT PRIMARY KEY, owner_id INTEGER NOT NULL, name TEXT NOT NULL, slot_duration INTEGER NOT NULL, max_wait_time_minutes INTEGER NOT NULL, opening_time TEXT NOT NULL, closing_time TEXT NOT NULL, created_at TEXT NOT NULL)")
        s.executeUpdate("CREATE TABLE IF NOT EXISTS tickets (id TEXT PRIMARY KEY, number TEXT NOT NULL, desk_id TEXT NOT NULL, client_name TEXT NOT NULL, client_username TEXT, status TEXT NOT NULL, scheduled_start TEXT NOT NULL, estimated_start TEXT NOT NULL, duration_minutes INTEGER NOT NULL, delay_minutes INTEGER NOT NULL, called_at TEXT, chat_id INTEGER, issued_at TEXT NOT NULL)")
    }

    companion object {
        fun memory(): Database = Database("jdbc:sqlite:file:mem_${UUID.randomUUID()}?mode=memory&cache=shared")
    }
}
