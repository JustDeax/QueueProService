package org.justdeax.queueservice.service

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.repository.*
import java.time.LocalTime
import java.util.UUID

class ServicePointService(
    private val repository: ServicePointRepository, private val ticketRepository: TicketRepository = TicketRepository()
) {
    fun register(name: String, slotDuration: Long = 15, organizationId: String = "", open: LocalTime = LocalTime.of(9, 0), close: LocalTime = LocalTime.of(18, 0)) =
        repository.save(ServicePoint(UUID.randomUUID().toString(), name, slotDuration, open, close, organizationId))

    fun getById(id: String) = repository.findById(id)
    fun getAll(): List<ServicePoint> = repository.findAll()
    fun getByOrganizationId(orgId: String) = repository.findByOrganizationId(orgId)
    fun getByOrganization(orgId: String) = getByOrganizationId(orgId)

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
