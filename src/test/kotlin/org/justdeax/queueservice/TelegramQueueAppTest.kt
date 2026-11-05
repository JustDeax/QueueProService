package org.justdeax.queueservice

import org.justdeax.queueservice.repository.Database
import org.justdeax.queueservice.telegram.TelegramQueueApp
import kotlin.test.*

class TelegramQueueAppTest {
    @Test
    fun testDefaultSeededDesks() {
        val app = TelegramQueueApp("dummy:token", db = Database.memory(seedDefaults = true))
        val desks = app.deskService.getAll()
        assertEquals(5, desks.size, "App should seed 5 default desks on empty database")
        assertEquals("General Practitioner (Room 101)", desks[0].name)
        assertEquals("Visa & Passport Services", desks[1].name)
        assertEquals("Dean's Office (Student Affairs)", desks[2].name)
        assertEquals("Tech Support Bar (Genius Desk)", desks[3].name)
        assertEquals("Barbershop (Master Alex)", desks[4].name)
        assertEquals(10001L, desks[0].ownerId)
        assertEquals(15L, desks[0].slotDurationMinutes)
        assertEquals(15L, desks[0].maxWaitTimeMinutes)
    }

    @Test
    fun testCleanStartAndOperatorQuota() {
        val app = TelegramQueueApp("dummy:token", db = Database.memory(seedDefaults = false))
        assertTrue(app.deskService.getAll().isEmpty(), "App should start clean when seedDefaults is false")

        val desk = app.deskService.register("Doctor Consultation", 15, ownerId = 42L)
        assertEquals(1, app.deskService.getAll().size)
        assertEquals("Doctor Consultation", desk.name)

        assertFailsWith<IllegalStateException> {
            app.deskService.register("Second Desk", 15, ownerId = 42L)
        }

        app.supervisor.start()
        app.stop()
    }
}
