package org.justdeax.queueservice.repository

import org.justdeax.queueservice.domain.*
import java.sql.ResultSet
import java.time.LocalDateTime

class TicketRepository(private val db: Database = Database.memory()) {
    fun save(t: Ticket): Ticket = db.conn.prepareStatement(
        "INSERT INTO tickets (id, number, desk_id, client_name, client_username, status, scheduled_start, estimated_start, duration_minutes, delay_minutes, called_at, chat_id, issued_at) " +
        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT(id) DO UPDATE SET number=excluded.number, desk_id=excluded.desk_id, " +
        "client_name=excluded.client_name, client_username=excluded.client_username, status=excluded.status, scheduled_start=excluded.scheduled_start, " +
        "estimated_start=excluded.estimated_start, duration_minutes=excluded.duration_minutes, delay_minutes=excluded.delay_minutes, called_at=excluded.called_at, chat_id=excluded.chat_id, issued_at=excluded.issued_at"
    ).use { s ->
        s.setString(1, t.id); s.setString(2, t.number); s.setString(3, t.deskId)
        s.setString(4, t.clientName); s.setString(5, t.clientUsername); s.setString(6, t.status.name)
        s.setString(7, t.scheduledStartTime.toString()); s.setString(8, t.estimatedStartTime.toString())
        s.setLong(9, t.durationMinutes); s.setLong(10, t.delayMinutes)
        s.setString(11, t.calledAt?.toString()); if (t.chatId != null) s.setLong(12, t.chatId) else s.setNull(12, java.sql.Types.BIGINT)
        s.setString(13, t.issuedAt.toString())
        s.executeUpdate(); t
    }

    fun findById(id: String): Ticket? = query("SELECT * FROM tickets WHERE id = ?", id).firstOrNull()
    fun findByDeskId(deskId: String): List<Ticket> = query("SELECT * FROM tickets WHERE desk_id = ?", deskId)
    fun findActiveByChatId(chatId: Long): List<Ticket> =
        query("SELECT * FROM tickets WHERE chat_id = ? AND status IN ('WAITING', 'CALLED', 'SERVING')", chatId)
    fun deleteAll() { db.conn.prepareStatement("DELETE FROM tickets").use { it.executeUpdate() } }

    private fun query(sql: String, param: Any? = null): List<Ticket> = db.conn.prepareStatement(sql).use { s ->
        param?.let { if (it is Long) s.setLong(1, it) else s.setString(1, it.toString()) }
        val list = mutableListOf<Ticket>(); s.executeQuery().use { rs -> while (rs.next()) list.add(map(rs)) }; list
    }
    private fun map(rs: ResultSet) = Ticket(
        id = rs.getString("id"), number = rs.getString("number"), deskId = rs.getString("desk_id"),
        clientName = rs.getString("client_name"), clientUsername = rs.getString("client_username"),
        status = TicketStatus.valueOf(rs.getString("status")),
        scheduledStartTime = LocalDateTime.parse(rs.getString("scheduled_start")),
        estimatedStartTime = LocalDateTime.parse(rs.getString("estimated_start")),
        durationMinutes = rs.getLong("duration_minutes"), delayMinutes = rs.getLong("delay_minutes"),
        calledAt = rs.getString("called_at")?.let { LocalDateTime.parse(it) },
        chatId = rs.getLong("chat_id").takeIf { !rs.wasNull() },
        issuedAt = LocalDateTime.parse(rs.getString("issued_at"))
    )
}
