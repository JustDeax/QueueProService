package org.justdeax.queueservice.domain

sealed interface QueueEvent {
    val ticket: Ticket
    data class TicketCalled(override val ticket: Ticket) : QueueEvent
    data class TicketServingStarted(override val ticket: Ticket) : QueueEvent
    data class TicketCompleted(override val ticket: Ticket) : QueueEvent
    data class TicketNoShow(override val ticket: Ticket) : QueueEvent
    data class TicketCancelled(override val ticket: Ticket) : QueueEvent
}

typealias TicketCalled = QueueEvent.TicketCalled
typealias TicketServingStarted = QueueEvent.TicketServingStarted
typealias TicketCompleted = QueueEvent.TicketCompleted
typealias TicketNoShow = QueueEvent.TicketNoShow
typealias TicketCancelled = QueueEvent.TicketCancelled

fun interface QueueEventListener {
    fun onEvent(event: QueueEvent)
}
