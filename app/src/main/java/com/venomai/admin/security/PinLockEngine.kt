package com.venomai.admin.security

import java.security.MessageDigest
import java.security.SecureRandom

data class PinVerifyResult(
    val success: Boolean,
    val failedAttempts: Int,
    val lockedUntilMs: Long,
    val remainingLockSeconds: Long
)

object PinLockEngine {
    const val MAX_FAILED_ATTEMPTS = 5
    const val LOCKOUT_DURATION_MS = 15L * 60L * 1000L

    fun isValidPinFormat(pin: String): Boolean =
        pin.length in 4..8 && pin.all { it.isDigit() }

    fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, saltHex: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$saltHex:$pin:venom_command_v1".toByteArray(Charsets.UTF_8)
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(
        enteredPin: String,
        storedSaltHex: String,
        storedHashHex: String,
        currentFailedAttempts: Int,
        lockedUntilMs: Long,
        nowMs: Long
    ): PinVerifyResult {
        if (lockedUntilMs > nowMs) {
            val remSec = ((lockedUntilMs - nowMs) + 999L) / 1000L
            return PinVerifyResult(false, currentFailedAttempts, lockedUntilMs, remSec)
        }
        val expected = hashPin(enteredPin, storedSaltHex)
        if (MessageDigest.isEqual(expected.toByteArray(), storedHashHex.toByteArray())) {
            return PinVerifyResult(true, 0, 0L, 0L)
        }
        val nextFailures = currentFailedAttempts + 1
        return if (nextFailures >= MAX_FAILED_ATTEMPTS) {
            val lockUntil = nowMs + LOCKOUT_DURATION_MS
            PinVerifyResult(false, nextFailures, lockUntil, LOCKOUT_DURATION_MS / 1000L)
        } else {
            PinVerifyResult(false, nextFailures, 0L, 0L)
        }
    }

    fun shouldAutoLock(
        lastBackgroundAtMs: Long,
        nowMs: Long,
        timeoutSeconds: Int
    ): Boolean {
        if (lastBackgroundAtMs <= 0L) return false
        if (timeoutSeconds <= 0) return true
        return (nowMs - lastBackgroundAtMs) >= timeoutSeconds * 1000L
    }
}
