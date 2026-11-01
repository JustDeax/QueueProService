package org.justdeax.queueservice

import org.justdeax.queueservice.service.AppClock
import org.justdeax.queueservice.service.SystemClock
import org.justdeax.queueservice.service.VirtualClock
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.test.*

class AppClockTest {
    @Test
    fun testSystemAndVirtualClock() {
        val sysClock: AppClock = SystemClock
        val before = LocalDateTime.now().minusSeconds(1)
        val now = sysClock.now()
        val after = LocalDateTime.now().plusSeconds(1)
        assertTrue(!now.isBefore(before) && !now.isAfter(after))
        assertEquals(LocalDate.now(), sysClock.today())

        val virtClock: AppClock = VirtualClock()
        val virtToday = virtClock.today()
        assertEquals(virtToday.atTime(9, 0), virtClock.now())
        (virtClock as VirtualClock).advanceMinutes(30)
        assertEquals(virtToday.atTime(9, 30), virtClock.now())
        virtClock.advanceDays(2)
        assertEquals(virtToday.plusDays(2).atTime(9, 30), virtClock.now())
    }
}
