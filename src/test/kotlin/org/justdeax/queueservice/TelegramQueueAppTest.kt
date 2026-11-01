package org.justdeax.queueservice

import org.justdeax.queueservice.domain.*
import org.justdeax.queueservice.telegram.TelegramNotificationListener
import org.justdeax.queueservice.telegram.TelegramQueueApp
import kotlin.test.*

class TelegramQueueAppTest {
    @Test
    fun testDemoSeeding() {
        val app = TelegramQueueApp("dummy:token")
        app.seedDemoData()
        val orgs = app.orgService.getAll()
        assertEquals(1, orgs.size)
        assertEquals("City Medical Clinic", orgs[0].name)
        val desks = app.pointService.getByOrganizationId(orgs[0].id)
        assertEquals(3, desks.size)
        app.seedDemoData()
        assertEquals(1, app.orgService.getAll().size)
    }
}
