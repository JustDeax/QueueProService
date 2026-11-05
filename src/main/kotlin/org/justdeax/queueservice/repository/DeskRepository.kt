package org.justdeax.queueservice.repository

import org.justdeax.queueservice.domain.Desk
import java.sql.ResultSet
import java.time.LocalDateTime
import java.time.LocalTime

class DeskRepository(private val db: Database = Database.memory()) {
    fun save(d: Desk): Desk = db.conn.prepareStatement(
        "INSERT INTO desks (id, owner_id, name, slot_duration, max_wait_time_minutes, opening_time, closing_time, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?) " +
        "ON CONFLICT(id) DO UPDATE SET owner_id=excluded.owner_id, name=excluded.name, slot_duration=excluded.slot_duration, " +
        "max_wait_time_minutes=excluded.max_wait_time_minutes, opening_time=excluded.opening_time, closing_time=excluded.closing_time, created_at=excluded.created_at"
    ).use { s ->
        s.setString(1, d.id); s.setLong(2, d.ownerId); s.setString(3, d.name)
        s.setLong(4, d.slotDurationMinutes); s.setLong(5, d.maxWaitTimeMinutes)
        s.setString(6, d.openingTime.toString()); s.setString(7, d.closingTime.toString()); s.setString(8, d.createdAt.toString())
        s.executeUpdate(); d
    }

    fun update(d: Desk): Desk = save(d)
    fun findById(id: String): Desk? = query("SELECT * FROM desks WHERE id = ?", id).firstOrNull()
    fun findByOwnerId(ownerId: Long): Desk? = query("SELECT * FROM desks WHERE owner_id = ?", ownerId).firstOrNull()
    fun findAll(): List<Desk> = query("SELECT * FROM desks ORDER BY created_at DESC")
    fun deleteById(id: String): Boolean = db.conn.prepareStatement("DELETE FROM desks WHERE id = ?").use { s -> s.setString(1, id); s.executeUpdate() > 0 }
    fun deleteAll() { db.conn.prepareStatement("DELETE FROM desks").use { it.executeUpdate() } }

    private fun query(sql: String, param: Any? = null): List<Desk> = db.conn.prepareStatement(sql).use { s ->
        param?.let { if (it is Long) s.setLong(1, it) else s.setString(1, it.toString()) }
        val list = mutableListOf<Desk>(); s.executeQuery().use { rs -> while (rs.next()) list.add(map(rs)) }; list
    }
    private fun map(rs: ResultSet) = Desk(
        rs.getString("id"), rs.getLong("owner_id"), rs.getString("name"),
        rs.getLong("slot_duration"), rs.getLong("max_wait_time_minutes"),
        LocalTime.parse(rs.getString("opening_time")), LocalTime.parse(rs.getString("closing_time")),
        LocalDateTime.parse(rs.getString("created_at"))
    )
}
