package com.ssecure.applock.data

/**
 * Waiting time after wrong attempts: 30 seconds after the 5th, then double each time, up to 1 hour.
 * Times come from SystemClock.elapsedRealtime(), so changing the phone's clock doesn't help.
 */
object AttemptLimiter {
    const val FREE_ATTEMPTS = 5
    private const val FIRST_WAIT_MS = 30_000L
    private const val MAX_WAIT_MS = 3_600_000L

    fun waitAfter(failures: Int): Long {
        if (failures < FREE_ATTEMPTS) return 0L
        val doublings = (failures - FREE_ATTEMPTS).coerceAtMost(10)
        return (FIRST_WAIT_MS shl doublings).coerceAtMost(MAX_WAIT_MS)
    }

    /** elapsedRealtime restarts at zero after a reboot, so a start time in the future means a reboot. */
    fun hasRebooted(lastFailureAt: Long, now: Long): Boolean = now < lastFailureAt

    fun remaining(failures: Int, lastFailureAt: Long, now: Long): Long {
        val wait = waitAfter(failures)
        if (wait == 0L) return 0L
        if (hasRebooted(lastFailureAt, now)) return wait
        return (lastFailureAt + wait - now).coerceAtLeast(0L)
    }
}
