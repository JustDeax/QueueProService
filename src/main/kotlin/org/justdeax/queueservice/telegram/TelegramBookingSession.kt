package org.justdeax.queueservice.telegram

import org.justdeax.queueservice.domain.Desk
import org.justdeax.queueservice.service.AppClock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.ConcurrentHashMap

sealed interface BookingStep {
    data class AwaitingDate(val deskId: String) : BookingStep
    data class AwaitingTime(val deskId: String, val date: LocalDate) : BookingStep
}

class BookingSessionTracker {
    val userSessions = ConcurrentHashMap<Long, BookingStep>()
    fun get(cid: Long): BookingStep? = userSessions[cid]
    fun set(cid: Long, step: BookingStep) { userSessions[cid] = step }
    fun clear(cid: Long) { userSessions.remove(cid) }

    fun parseDate(txt: String, year: Int): LocalDate? = runCatching {
        val s = txt.trim()
        if (s.matches("\\d{4}-\\d{1,2}-\\d{1,2}".toRegex())) LocalDate.parse(s)
        else if (s.matches("\\d{1,2}[./-]\\d{1,2}".toRegex())) {
            val p = s.split("[./-]".toRegex()); LocalDate.of(year, p[0].toInt(), p[1].toInt())
        } else null
    }.getOrNull()

    fun parseTime(txt: String): LocalTime? = runCatching {
        val s = txt.trim()
        if (s.matches("\\d{1,2}:\\d{2}".toRegex())) {
            val p = s.split(":"); LocalTime.of(p[0].toInt(), p[1].toInt())
        } else null
    }.getOrNull()

    fun validate(t: LocalTime, date: LocalDate, desk: Desk, clock: AppClock, slots: List<LocalDateTime>): Boolean {
        val dt = date.atTime(t); val limit = desk.closingTime.minusMinutes(desk.slotDurationMinutes)
        return !t.isBefore(desk.openingTime) && !t.isAfter(limit) && !dt.isBefore(clock.now()) && slots.contains(dt)
    }
}
