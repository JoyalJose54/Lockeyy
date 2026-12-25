package com.ssecure.applock.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LockSecurityTest {
    @Test
    fun correctCredentialIsAcceptedAndOthersAreNot() {
        val stored = CredentialHasher.hash("4821")
        assertTrue(CredentialHasher.verify("4821", stored))
        for (wrong in listOf("1234", "012", "482", "")) assertFalse(CredentialHasher.verify(wrong, stored))
    }

    @Test
    fun samePinGivesDifferentHashes() {
        assertNotEquals(CredentialHasher.hash("4821"), CredentialHasher.hash("4821"))
    }

    @Test
    fun oldHashStillWorksAndIsMarkedForUpgrade() {
        val old = CredentialHasher.legacyHash("4821")
        assertTrue(CredentialHasher.isLegacy(old))
        assertTrue(CredentialHasher.verify("4821", old))
        assertFalse(CredentialHasher.verify("4822", old))
        assertFalse(CredentialHasher.isLegacy(CredentialHasher.hash("4821")))
    }

    @Test
    fun damagedHashIsRejected() {
        for (bad in listOf("", "v2:", "v2:a:b:c", "v2:!!:??")) assertFalse(CredentialHasher.verify("4821", bad))
    }

    @Test
    fun waitGrowsAfterFiveWrongAttempts() {
        assertEquals(0L, AttemptLimiter.waitAfter(4))
        assertEquals(30_000L, AttemptLimiter.waitAfter(5))
        assertEquals(60_000L, AttemptLimiter.waitAfter(6))
        assertEquals(3_600_000L, AttemptLimiter.waitAfter(500))
    }

    @Test
    fun waitCountsDownAndRebootDoesNotSkipIt() {
        assertEquals(30_000L, AttemptLimiter.remaining(5, 100_000L, 100_000L))
        assertEquals(10_000L, AttemptLimiter.remaining(5, 100_000L, 120_000L))
        assertEquals(0L, AttemptLimiter.remaining(5, 100_000L, 130_000L))
        assertEquals(30_000L, AttemptLimiter.remaining(5, 100_000L, 5_000L))
    }
}
