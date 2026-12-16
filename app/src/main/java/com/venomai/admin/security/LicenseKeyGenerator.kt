package com.venomai.admin.security

import java.security.SecureRandom

enum class LicensePreset(val label: String, val planTier: String, val durationDays: Int, val isTrial: Boolean) {
    TRIAL_1D("1 Day Trial", "PRO", 1, true),
    TRIAL_3D("3 Day Trial", "PRO", 3, true),
    PRO_7D("7 Days PRO", "PRO", 7, false),
    PRO_30D("30 Days PRO", "PRO", 30, false),
    PRO_90D("90 Days PRO", "PRO", 90, false),
    MAX_365D("365 Days MAX", "MAX", 365, false),
    LIFETIME_MAX("Lifetime MAX", "MAX", 0, false)
}

object LicenseKeyGenerator {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val random = SecureRandom()

    fun generateSingle(existingKeys: Set<String> = emptySet()): String {
        repeat(64) {
            val candidate = buildString {
                append("VNM-")
                repeat(3) { block ->
                    repeat(4) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
                    if (block < 2) append('-')
                }
            }
            if (candidate !in existingKeys) return candidate
        }
        error("Unable to generate collision-free license key")
    }

    fun generateBatch(count: Int, existingKeys: Set<String> = emptySet()): List<String> {
        val bounded = count.coerceIn(1, 50)
        val seen = existingKeys.toMutableSet()
        val result = ArrayList<String>(bounded)
        repeat(bounded) {
            val key = generateSingle(seen)
            seen.add(key)
            result.add(key)
        }
        return result
    }

    fun computeExpiryMs(durationDays: Int, nowMs: Long = System.currentTimeMillis()): Long {
        if (durationDays <= 0) return 0L
        return nowMs + durationDays.toLong() * 24L * 60L * 60L * 1000L
    }

    fun buildCustomerDeliveryMessage(keyId: String, planTier: String, durationLabel: String): String =
        "Venom AI $planTier License Activated\nKey: $keyId\nValidity: $durationLabel\nOpen Venom AI -> Plans & License -> Paste key to activate."
}
