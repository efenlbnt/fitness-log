package com.efenlbnt.fitnesslog.data.restalarm

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import javax.inject.Inject

/** Whether the user can currently see the app. */
interface AppVisibility {
    val isInForeground: Boolean
}

/**
 * Based on [ProcessLifecycleOwner]: foreground while at least one activity is started. In a process started
 * only for a broadcast there is no activity, so it is in the background.
 */
class ProcessAppVisibility @Inject constructor() : AppVisibility {
    override val isInForeground: Boolean
        get() = ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
}
