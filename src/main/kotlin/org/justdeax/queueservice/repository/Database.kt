package org.justdeax.queueservice.repository

import java.sql.Connection
import java.sql.DriverManager
import java.time.LocalDateTime
import java.util.UUID

class Database(val url: String = "jdbc:sqlite:queue.db", private val seedDefaults: Boolean = true) {
    val conn: Connection = DriverManager.getConnection(url).also { init(it) }

    private fun init(c: Connection) = c.createStatement().use { s ->
        s.executeUpdate("CREATE TABLE IF NOT EXISTS desks (id TEXT PRIMARY KEY, owner_id INTEGER NOT NULL, name TEXT NOT NULL, slot_duration INTEGER NOT NULL, max_wait_time_minutes INTEGER NOT NULL, opening_time TEXT NOT NULL, closing_time TEXT NOT NULL, created_at TEXT NOT NULL)")
        s.executeUpdate("CREATE TABLE IF NOT EXISTS tickets (id TEXT PRIMARY KEY, number TEXT NOT NULL, desk_id TEXT NOT NULL, client_name TEXT NOT NULL, client_username TEXT, status TEXT NOT NULL, scheduled_start TEXT NOT NULL, estimated_start TEXT NOT NULL, duration_minutes INTEGER NOT NULL, delay_minutes INTEGER NOT NULL, called_at TEXT, chat_id INTEGER, issued_at TEXT NOT NULL)")
        if (seedDefaults && s.executeQuery("SELECT COUNT(*) FROM desks").use { it.next() && it.getInt(1) == 0 }) {
            seedDefaults(c)
        }
    }

    private fun seedDefaults(c: Connection) {
        val now = LocalDateTime.now()
        val data = listOf(
            Triple("General Practitioner (Room 101)", 15L to 15L, Triple("09:00", "18:00", 10001L)),
            Triple("Visa & Passport Services", 20L to 20L, Triple("09:30", "18:00", 10002L)),
            Triple("Dean's Office (Student Affairs)", 15L to 10L, Triple("10:00", "16:00", 10003L)),
            Triple("Tech Support Bar (Genius Desk)", 30L to 15L, Triple("10:00", "19:00", 10004L)),
            Triple("Barbershop (Master Alex)", 30L to 20L, Triple("11:00", "20:00", 10005L))
        )
        c.prepareStatement("INSERT INTO desks VALUES (?, ?, ?, ?, ?, ?, ?, ?)").use { ps ->
            data.forEachIndexed { i, (name, times, meta) ->
                ps.setString(1, UUID.randomUUID().toString())
                ps.setLong(2, meta.third); ps.setString(3, name)
                ps.setLong(4, times.first); ps.setLong(5, times.second)
                ps.setString(6, meta.first); ps.setString(7, meta.second)
                ps.setString(8, now.minusMinutes(i.toLong() * 5).toString())
                ps.addBatch()
            }
            ps.executeBatch()
        }
    }

    companion object {
        fun memory(seedDefaults: Boolean = true): Database =
            Database("jdbc:sqlite:file:mem_${UUID.randomUUID()}?mode=memory&cache=shared", seedDefaults)
    }
}
