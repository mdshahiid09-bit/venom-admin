package com.venomai.admin.security

data class SingleAdminBindingRecord(
    val ownerUid: String = "",
    val ownerEmail: String = "",
    val boundDeviceId: String = "",
    val boundDeviceModel: String = "",
    val boundAtMs: Long = 0L,
    val active: Boolean = false
)

enum class SingleBindingVerdict {
    ALLOW_FIRST_CLAIM,
    ALLOW_MATCHED_DEVICE_AND_ACCOUNT,
    DENY_DIFFERENT_DEVICE,
    DENY_DIFFERENT_ACCOUNT,
    DENY_INVALID_INPUT
}

object SingleDeviceBindingPolicy {
    fun evaluate(
        existing: SingleAdminBindingRecord?,
        candidateUid: String,
        candidateDeviceId: String
    ): SingleBindingVerdict {
        val uid = candidateUid.trim()
        val dev = candidateDeviceId.trim()
        if (uid.isBlank() || dev.isBlank() || dev == "UNKNOWN_DEVICE") {
            return SingleBindingVerdict.DENY_INVALID_INPUT
        }
        if (existing == null || !existing.active || existing.ownerUid.isBlank() || existing.boundDeviceId.isBlank()) {
            return SingleBindingVerdict.ALLOW_FIRST_CLAIM
        }
        if (existing.ownerUid != uid) {
            return SingleBindingVerdict.DENY_DIFFERENT_ACCOUNT
        }
        if (existing.boundDeviceId != dev) {
            return SingleBindingVerdict.DENY_DIFFERENT_DEVICE
        }
        return SingleBindingVerdict.ALLOW_MATCHED_DEVICE_AND_ACCOUNT
    }
}
