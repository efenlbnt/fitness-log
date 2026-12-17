package com.efenlbnt.fitnesslog.domain.repository

import kotlinx.coroutines.flow.Flow

/** Signals that the user comes back to the app after it had been in the background. */
interface ForegroundReturns {
    /** Emits once per return to the foreground; the first start of the process is not a return. */
    val returns: Flow<Unit>
}
