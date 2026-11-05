package org.justdeax.queueservice

import org.justdeax.queueservice.repository.Database
import org.justdeax.queueservice.telegram.TelegramQueueApp
import kotlin.test.*

class TelegramQueueAppTest {
    @Test
    fun testZeroMockAndOperatorQuota() {
        val app = TelegramQueueApp("dummy:token", db = Database.memory())
        assertTrue(app.deskService.getAll().isEmpty(), "App should start clean with zero mock data")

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
