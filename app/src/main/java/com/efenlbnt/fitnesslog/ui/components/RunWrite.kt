package com.efenlbnt.fitnesslog.ui.components

import kotlin.coroutines.cancellation.CancellationException

/**
 * Runs the database write [block] and wraps its outcome. Cancellation is rethrown; any other exception becomes a
 * failure, since the repositories do not specify their exception types and the UI only reports that it failed.
 */
@Suppress("TooGenericExceptionCaught")
internal suspend fun <T> runWrite(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}
