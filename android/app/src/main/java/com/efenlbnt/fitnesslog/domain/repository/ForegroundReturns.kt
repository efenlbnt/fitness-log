package com.efenlbnt.fitnesslog.domain.repository

import kotlinx.coroutines.flow.Flow

/** Signals that the app comes to the foreground. */
interface ForegroundReturns {
    /** Emits on every start of the app to the foreground, including the first one of the process. */
    val returns: Flow<Unit>
}
