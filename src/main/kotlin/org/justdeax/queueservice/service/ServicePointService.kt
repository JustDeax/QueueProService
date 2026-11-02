package org.justdeax.queueservice.service

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.repository.*
import java.time.LocalTime
import java.util.UUID

class ServicePointService(
    private val repository: ServicePointRepository, private val ticketRepository: TicketRepository = TicketRepository()
) {
    fun register(name: String, slotDuration: Long = 15, ownerId: Long = 0L, open: LocalTime = LocalTime.of(9, 0), close: LocalTime = LocalTime.of(18, 0)): ServicePoint {
        check(ownerId == 0L || repository.findByOwnerId(ownerId) == null) { "User $ownerId already owns an active desk" }
        return repository.save(ServicePoint(UUID.randomUUID().toString(), name, slotDuration, open, close, ownerId))
    }

    fun getById(id: String) = repository.findById(id)
    fun getByOwnerId(ownerId: Long) = repository.findByOwnerId(ownerId)
    fun getAll(): List<ServicePoint> = repository.findAll()

    fun update(pointId: String, name: String? = null, slotDurationMinutes: Long? = null, openingTime: LocalTime? = null, closingTime: LocalTime? = null): ServicePoint? =
        repository.findById(pointId)?.let { p ->
            repository.update(p.copy(
                name = name ?: p.name, slotDurationMinutes = slotDurationMinutes ?: p.slotDurationMinutes,
                openingTime = openingTime ?: p.openingTime, closingTime = closingTime ?: p.closingTime
            ))
        }

    fun delete(pointId: String): DeletionResult {
        repository.findById(pointId) ?: return DeletionResult.NotFound
        val active = ticketRepository.findByServicePointId(pointId).any { it.status == TicketStatus.WAITING || it.status == TicketStatus.CALLED || it.status == TicketStatus.SERVING }
        if (active) return DeletionResult.HasActiveTickets
        repository.deleteById(pointId); return DeletionResult.Success
    }
}
