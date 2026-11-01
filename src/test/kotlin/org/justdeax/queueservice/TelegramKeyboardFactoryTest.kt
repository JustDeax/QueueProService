package org.justdeax.queueservice

import org.justdeax.queueservice.domain.Organization
import org.justdeax.queueservice.domain.ServicePoint
import org.justdeax.queueservice.telegram.TelegramKeyboardFactory
import java.time.LocalDateTime
import kotlin.test.*

class TelegramKeyboardFactoryTest {
    @Test
    fun testKeyboardLayouts() {
        val orgs = listOf(Organization("org-1", "Health Clinic"))
        val orgKb = TelegramKeyboardFactory.orgs(orgs)
        assertEquals("Health Clinic", orgKb.inlineKeyboard()[0][0].text)
        assertEquals("org_org-1", orgKb.inlineKeyboard()[0][0].callbackData)

        val desks = listOf(ServicePoint("d-1", "Room 101", 15))
        val deskKb = TelegramKeyboardFactory.desks(desks)
        assertEquals("desk_d-1", deskKb.inlineKeyboard()[0][0].callbackData)

        val now = LocalDateTime.of(2026, 11, 2, 9, 30)
        val slotsKb = TelegramKeyboardFactory.slots("d-1", listOf(now))
        assertEquals("[ 09:30 ]", slotsKb.inlineKeyboard()[0][0].text)
        assertEquals("book_d-1_2026-11-02T09:30", slotsKb.inlineKeyboard()[0][0].callbackData)

        val cancelKb = TelegramKeyboardFactory.cancel("t-123")
        assertEquals("cancel_t-123", cancelKb.inlineKeyboard()[0][0].callbackData)
    }
}
