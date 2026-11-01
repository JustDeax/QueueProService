package org.justdeax.queueservice.repository

import org.justdeax.queueservice.domain.Organization
import java.util.concurrent.ConcurrentHashMap

class OrganizationRepository {
    private val storage = ConcurrentHashMap<String, Organization>()

    fun save(org: Organization): Organization {
        storage[org.id] = org
        return org
    }

    fun findById(id: String): Organization? = storage[id]

    fun findAll(): List<Organization> = storage.values.toList()

    fun deleteById(id: String): Boolean = storage.remove(id) != null
}
