package org.justdeax.queueservice.service

import org.justdeax.queueservice.domain.ServicePoint
import org.justdeax.queueservice.repository.ServicePointRepository
import java.util.UUID

class ServicePointService(private val repository: ServicePointRepository) {
    fun register(name: String, slotDuration: Long = 15): ServicePoint {
        val point = ServicePoint(
            id = UUID.randomUUID().toString(),
            name = name,
            slotDurationMinutes = slotDuration
        )
        return repository.save(point)
    }

    fun getById(id: String): ServicePoint? = repository.findById(id)

    fun getAll(): List<ServicePoint> = repository.findAll()
}
