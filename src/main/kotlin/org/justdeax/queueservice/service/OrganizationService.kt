package org.justdeax.queueservice.service

import org.justdeax.queueservice.domain.Organization
import org.justdeax.queueservice.repository.OrganizationRepository
import java.util.UUID

class OrganizationService(private val repository: OrganizationRepository) {
    fun register(name: String): Organization =
        repository.save(Organization(id = UUID.randomUUID().toString(), name = name))

    fun getById(id: String): Organization? = repository.findById(id)

    fun getAll(): List<Organization> = repository.findAll()

    fun delete(id: String): Boolean = repository.deleteById(id)
}
