package org.justdeax.queueservice.repository

import org.justdeax.queueservice.domain.*
import java.util.concurrent.ConcurrentHashMap

class TicketRepository {
    private val storage = ConcurrentHashMap<String, Ticket>()

    fun save(ticket: Ticket): Ticket {
        storage[ticket.id] = ticket
        return ticket
    }

    fun findById(id: String): Ticket? = storage[id]

    fun findAll(): List<Ticket> = storage.values.toList()

    fun findByServicePointId(pointId: String): List<Ticket> =
        storage.values.filter { it.servicePointId == pointId }

    fun findActiveByChatId(chatId: Long): List<Ticket> = storage.values.filter {
        it.chatId == chatId && (it.status == TicketStatus.WAITING || it.status == TicketStatus.CALLED || it.status == TicketStatus.SERVING)
    }
}
