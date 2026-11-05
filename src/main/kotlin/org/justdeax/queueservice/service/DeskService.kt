package org.justdeax.queueservice.service

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.repository.*
import java.time.LocalTime
import java.util.UUID

class DeskService(
    private val repository: DeskRepository, private val ticketRepository: TicketRepository = TicketRepository()
) {
    fun register(name: String, slotDuration: Long = 15, ownerId: Long = 0L, open: LocalTime = LocalTime.of(9, 0), close: LocalTime = LocalTime.of(18, 0)): Desk {
        check(ownerId == 0L || repository.findByOwnerId(ownerId) == null) { "User $ownerId already owns an active desk" }
        return repository.save(Desk(UUID.randomUUID().toString(), ownerId, name, slotDuration, open, close))
    }

    fun getById(id: String) = repository.findById(id)
    fun getByOwnerId(ownerId: Long) = repository.findByOwnerId(ownerId)
    fun getAll(): List<Desk> = repository.findAll()

    fun update(deskId: String, name: String? = null, slotDurationMinutes: Long? = null, openingTime: LocalTime? = null, closingTime: LocalTime? = null): Desk? =
        repository.findById(deskId)?.let { d ->
            repository.update(d.copy(
                name = name ?: d.name, slotDurationMinutes = slotDurationMinutes ?: d.slotDurationMinutes,
                openingTime = openingTime ?: d.openingTime, closingTime = closingTime ?: d.closingTime
            ))
        }

    fun delete(deskId: String): DeletionResult {
        repository.findById(deskId) ?: return DeletionResult.NotFound
        val active = ticketRepository.findByDeskId(deskId).any { it.status == TicketStatus.WAITING || it.status == TicketStatus.CALLED || it.status == TicketStatus.SERVING }
        if (active) return DeletionResult.HasActiveTickets
        repository.deleteById(deskId); return DeletionResult.Success
    }
}
