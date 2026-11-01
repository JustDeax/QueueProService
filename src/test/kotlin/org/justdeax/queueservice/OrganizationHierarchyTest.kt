package org.justdeax.queueservice

import org.justdeax.queueservice.repository.*
import org.justdeax.queueservice.service.*
import kotlin.test.*

class OrganizationHierarchyTest {
    @Test
    fun testOrganizationCreationAndPointListing() {
        val orgRepo = OrganizationRepository()
        val orgService = OrganizationService(orgRepo)
        val pointRepo = ServicePointRepository()
        val pointService = ServicePointService(pointRepo)

        val clinicA = orgService.register("Clinic A")
        val clinicB = orgService.register("Clinic B")
        assertEquals(2, orgService.getAll().size)
        assertEquals("Clinic A", orgService.getById(clinicA.id)?.name)

        val deskA1 = pointService.register("Room 101", 15, clinicA.id)
        val deskA2 = pointService.register("Room 102", 20, clinicA.id)
        val deskB1 = pointService.register("Lab 1", 30, clinicB.id)

        val pointsA = pointService.getByOrganizationId(clinicA.id)
        assertEquals(2, pointsA.size)
        assertTrue(pointsA.any { it.id == deskA1.id } && pointsA.any { it.id == deskA2.id })

        val pointsB = pointService.getByOrganization(clinicB.id)
        assertEquals(1, pointsB.size)
        assertEquals(deskB1.id, pointsB[0].id)
    }
}
