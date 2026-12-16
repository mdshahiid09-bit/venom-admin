package com.venomai.admin

import com.venomai.admin.security.PinLockEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinLockEngineTest {
    @Test
    fun pinVerificationAndBruteForceLockout() {
        val salt = PinLockEngine.generateSaltHex()
        val hash = PinLockEngine.hashPin("482910", salt)
        val now = 1_700_000_000_000L

        val ok = PinLockEngine.verifyPin("482910", salt, hash, 0, 0L, now)
        assertTrue(ok.success)
        assertEquals(0, ok.failedAttempts)

        var fails = 0
        var lockedUntil = 0L
        repeat(5) {
            val res = PinLockEngine.verifyPin("000000", salt, hash, fails, lockedUntil, now)
            assertFalse(res.success)
            fails = res.failedAttempts
            lockedUntil = res.lockedUntilMs
        }
        assertEquals(5, fails)
        assertTrue(lockedUntil > now)

        // Even correct PIN must be blocked during active lockout
        val blocked = PinLockEngine.verifyPin("482910", salt, hash, fails, lockedUntil, now + 5_000L)
        assertFalse(blocked.success)
        assertTrue(blocked.remainingLockSeconds > 0L)
    }

    @Test
    fun autoLockEvaluatesInstantAndTimedThreshold() {
        val t0 = 1_700_000_000_000L
        assertTrue(PinLockEngine.shouldAutoLock(t0, t0 + 100L, 0))
        assertFalse(PinLockEngine.shouldAutoLock(t0, t0 + 30_000L, 120))
        assertTrue(PinLockEngine.shouldAutoLock(t0, t0 + 120_000L, 120))
    }
}
