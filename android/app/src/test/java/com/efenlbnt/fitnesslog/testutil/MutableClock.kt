package com.efenlbnt.fitnesslog.testutil

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** A [Clock] whose time is set by the test. */
class MutableClock(var instant: Instant = Instant.EPOCH) : Clock() {

    fun advanceBy(duration: Duration) {
        instant += duration
    }

    override fun instant(): Instant = instant

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = throw UnsupportedOperationException("Not needed in tests")
}
