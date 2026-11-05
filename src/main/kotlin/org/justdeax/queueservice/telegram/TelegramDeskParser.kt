package org.justdeax.queueservice.telegram

import java.time.LocalTime

data class ParsedDeskArgs(
    val name: String,
    val open: LocalTime = LocalTime.of(9, 0),
    val close: LocalTime = LocalTime.of(18, 0),
    val slotDur: Long = 15L,
    val maxWait: Long = 15L
)

object TelegramDeskParser {
    fun parse(raw: String): ParsedDeskArgs? {
        if (raw.isBlank()) return null
        val tokens = raw.trim().split("\\s+".toRegex())
        val hoursIdx = tokens.indexOfFirst { it.matches("\\d{1,2}:\\d{2}-\\d{1,2}:\\d{2}".toRegex()) }
        if (hoursIdx >= 0) {
            val name = tokens.subList(0, hoursIdx).joinToString(" ").trim()
            if (name.isBlank()) return null
            val (h1, h2) = tokens[hoursIdx].split("-")
            val open = LocalTime.parse(h1.padStart(5, '0'))
            val close = LocalTime.parse(h2.padStart(5, '0'))
            val rem = tokens.subList(hoursIdx + 1, tokens.size)
            val dur = rem.getOrNull(0)?.toLongOrNull() ?: 15L
            val max = rem.getOrNull(1)?.toLongOrNull() ?: 15L
            return ParsedDeskArgs(name, open, close, dur, max)
        }
        val nums = tokens.takeLastWhile { it.toLongOrNull() != null }
        val name = tokens.dropLast(nums.size).joinToString(" ").trim()
        if (name.isBlank()) return null
        val dur = nums.getOrNull(0)?.toLong() ?: 15L
        val max = nums.getOrNull(1)?.toLong() ?: 15L
        return ParsedDeskArgs(name, slotDur = dur, maxWait = max)
    }
}
