package com.efenlbnt.fitnesslog.domain.repository

/** Decides when to explain, once per install, why rest notifications need the exact alarm permission. */
interface ExactAlarmRationale {

    /**
     * Suspends until a rest timer is running while exact alarms are not allowed, then returns. If the rationale
     * has already been shown ([markShown]), it never returns.
     */
    suspend fun awaitFirstNeed()

    /** Records that the rationale was actually shown, so [awaitFirstNeed] never returns again. */
    suspend fun markShown()
}
