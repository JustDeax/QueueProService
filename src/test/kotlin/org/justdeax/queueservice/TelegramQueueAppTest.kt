package org.justdeax.queueservice

import org.justdeax.queueservice.repository.Database
import org.justdeax.queueservice.telegram.TelegramQueueApp
import kotlin.test.*

class TelegramQueueAppTest {
    @Test
    fun testZeroMockAndOperatorQuota() {
        val app = TelegramQueueApp("dummy:token", db = Database.memory())
        assertTrue(app.pointService.getAll().isEmpty(), "App should start clean with zero mock data")

        val desk = app.pointService.register("Doctor Consultation", 15, ownerId = 42L)
        assertEquals(1, app.pointService.getAll().size)
        assertEquals("Doctor Consultation", desk.name)

        assertFailsWith<IllegalStateException> {
            app.pointService.register("Second Desk", 15, ownerId = 42L)
        }

        app.supervisor.start()
        app.stop()
    }
}
