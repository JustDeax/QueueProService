package org.justdeax.queueservice.domain

sealed interface DeletionResult {
    object Success : DeletionResult
    object NotFound : DeletionResult
    object HasActiveTickets : DeletionResult
    val isSuccess: Boolean get() = this == Success
}
