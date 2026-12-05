package io.appfactory.inkform.ui

import kotlinx.coroutines.CancellationException

/**
 * Invokes [action] on failure while rethrowing [CancellationException] so structured
 * coroutine cancellation never surfaces as a user-facing error banner.
 */
internal inline fun <T> Result<T>.onSuspendFailure(action: (Throwable) -> Unit): Result<T> =
    onFailure { error ->
        if (error is CancellationException) throw error
        action(error)
    }
