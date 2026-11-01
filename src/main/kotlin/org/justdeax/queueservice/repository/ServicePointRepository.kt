package org.justdeax.queueservice.repository

import org.justdeax.queueservice.domain.ServicePoint
import java.util.concurrent.ConcurrentHashMap

class ServicePointRepository {
    private val storage = ConcurrentHashMap<String, ServicePoint>()

    fun save(point: ServicePoint): ServicePoint {
        storage[point.id] = point
        return point
    }

    fun update(point: ServicePoint): ServicePoint = save(point)

    fun findById(id: String): ServicePoint? = storage[id]

    fun findAll(): List<ServicePoint> = storage.values.toList()

    fun findByOrganizationId(orgId: String): List<ServicePoint> =
        storage.values.filter { it.organizationId == orgId }

    fun deleteById(id: String): Boolean = storage.remove(id) != null
}
