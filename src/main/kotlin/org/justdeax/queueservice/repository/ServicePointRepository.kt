package org.justdeax.queueservice.repository

import org.justdeax.queueservice.domain.ServicePoint
import java.sql.ResultSet
import java.time.LocalTime

class ServicePointRepository(private val db: Database = Database.memory()) {
    fun save(p: ServicePoint): ServicePoint = db.conn.prepareStatement(
        "INSERT INTO service_points (id, name, slot_duration, opening_time, closing_time, owner_id) VALUES (?, ?, ?, ?, ?, ?) " +
        "ON CONFLICT(id) DO UPDATE SET name=excluded.name, slot_duration=excluded.slot_duration, opening_time=excluded.opening_time, closing_time=excluded.closing_time, owner_id=excluded.owner_id"
    ).use { s ->
        s.setString(1, p.id); s.setString(2, p.name); s.setLong(3, p.slotDurationMinutes)
        s.setString(4, p.openingTime.toString()); s.setString(5, p.closingTime.toString()); s.setLong(6, p.ownerId)
        s.executeUpdate(); p
    }

    fun update(p: ServicePoint): ServicePoint = save(p)
    fun findById(id: String): ServicePoint? = query("SELECT * FROM service_points WHERE id = ?", id).firstOrNull()
    fun findByOwnerId(ownerId: Long): ServicePoint? = query("SELECT * FROM service_points WHERE owner_id = ?", ownerId).firstOrNull()
    fun findAll(): List<ServicePoint> = query("SELECT * FROM service_points")
    fun deleteById(id: String): Boolean = db.conn.prepareStatement("DELETE FROM service_points WHERE id = ?").use { s -> s.setString(1, id); s.executeUpdate() > 0 }

    private fun query(sql: String, param: Any? = null): List<ServicePoint> = db.conn.prepareStatement(sql).use { s ->
        param?.let { if (it is Long) s.setLong(1, it) else s.setString(1, it.toString()) }
        val list = mutableListOf<ServicePoint>(); s.executeQuery().use { rs -> while (rs.next()) list.add(map(rs)) }; list
    }
    private fun map(rs: ResultSet) = ServicePoint(
        rs.getString("id"), rs.getString("name"), rs.getLong("slot_duration"),
        LocalTime.parse(rs.getString("opening_time")), LocalTime.parse(rs.getString("closing_time")), rs.getLong("owner_id")
    )
}
