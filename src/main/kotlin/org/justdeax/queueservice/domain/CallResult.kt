package org.justdeax.queueservice.domain

import java.time.LocalDateTime

sealed interface CallResult {
    data class Success(val ticket: Ticket) : CallResult
    data class TooEarly(val ticket: Ticket, val earliestCallTime: LocalDateTime) : CallResult
    object DeskBusy : CallResult
    object QueueEmpty : CallResult
}
