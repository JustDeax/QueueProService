package org.justdeax.queueservice.repository

import java.sql.Connection
import java.sql.DriverManager
import java.util.UUID

class Database(val url: String = "jdbc:sqlite:queue.db") {
    val conn: Connection = DriverManager.getConnection(url).also { init(it) }

    private fun init(c: Connection) = c.createStatement().use { s ->
        s.executeUpdate("CREATE TABLE IF NOT EXISTS service_points (id TEXT PRIMARY KEY, name TEXT NOT NULL, slot_duration INTEGER NOT NULL, opening_time TEXT NOT NULL, closing_time TEXT NOT NULL, owner_id INTEGER NOT NULL)")
        s.executeUpdate("CREATE TABLE IF NOT EXISTS tickets (id TEXT PRIMARY KEY, number TEXT NOT NULL, service_point_id TEXT NOT NULL, client_name TEXT NOT NULL, status TEXT NOT NULL, scheduled_start TEXT NOT NULL, estimated_start TEXT NOT NULL, duration_minutes INTEGER NOT NULL, delay_minutes INTEGER NOT NULL, called_at TEXT, chat_id INTEGER)")
    }

    companion object {
        fun memory(): Database = Database("jdbc:sqlite:file:mem_${UUID.randomUUID()}?mode=memory&cache=shared")
    }
}
