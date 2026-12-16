package com.venomai.admin.data

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.venomai.admin.BuildConfig
import com.venomai.admin.security.LicenseKeyGenerator
import com.venomai.admin.security.LicensePreset
import com.venomai.admin.security.SingleAdminBindingRecord
import com.venomai.admin.security.SingleBindingVerdict
import com.venomai.admin.security.SingleDeviceBindingPolicy
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AdminRtdbRepository(private val context: Context) {

    private var usersListener: ValueEventListener? = null
    private var licensesListener: ValueEventListener? = null
    private var sessionsListener: ValueEventListener? = null
    private var lockdownListener: ValueEventListener? = null
    private var bindingWatchdogListener: ValueEventListener? = null

    private fun dbOrNull(): FirebaseDatabase? {
        if (runCatching { FirebaseApp.getApps(context).isEmpty() }.getOrDefault(true)) return null
        return runCatching { FirebaseDatabase.getInstance(BuildConfig.RTDB_URL) }.getOrNull()
    }

    suspend fun verifyAndEnforceSingleDeviceBinding(
        uid: String,
        email: String,
        deviceId: String,
        deviceModel: String
    ): Result<String> = runCatching {
        val db = dbOrNull() ?: error("Firebase not configured")
        val ownerSnap = db.getReference(FirebaseRtdbPaths.ADMIN_OWNERS_PATH).child(uid).get().await()
        val isOwner = ownerSnap.getValue(Boolean::class.java) == true
        if (!isOwner) {
            error("Access denied: This Google account (UID: $uid) is not authorized in admin_allowlist/owners.")
        }

        val bindingRef = db.getReference(FirebaseRtdbPaths.ADMIN_SINGLE_BINDING_PATH)
        val snap = bindingRef.get().await()
        val existing = if (snap.exists()) {
            SingleAdminBindingRecord(
                ownerUid = snap.child("ownerUid").getValue(String::class.java).orEmpty(),
                ownerEmail = snap.child("ownerEmail").getValue(String::class.java).orEmpty(),
                boundDeviceId = snap.child("boundDeviceId").getValue(String::class.java).orEmpty(),
                boundDeviceModel = snap.child("boundDeviceModel").getValue(String::class.java).orEmpty(),
                boundAtMs = snap.child("boundAtMs").getValue(Long::class.java) ?: 0L,
                active = snap.child("active").getValue(Boolean::class.java) == true
            )
        } else {
            null
        }

        when (SingleDeviceBindingPolicy.evaluate(existing, uid, deviceId)) {
            SingleBindingVerdict.ALLOW_FIRST_CLAIM -> {
                val now = System.currentTimeMillis()
                val claim = mapOf(
                    "ownerUid" to uid,
                    "ownerEmail" to email,
                    "boundDeviceId" to deviceId,
                    "boundDeviceModel" to deviceModel,
                    "boundAtMs" to now,
                    "active" to true
                )
                bindingRef.setValue(claim).await()
                appendAuditLog(uid, email, "SINGLE_DEVICE_BIND", FirebaseRtdbPaths.ADMIN_SINGLE_BINDING_PATH, "Bound exclusive admin access to $deviceModel ($deviceId)")
                "Exclusive 1-Device 1-Admin lock bound to this phone."
            }
            SingleBindingVerdict.ALLOW_MATCHED_DEVICE_AND_ACCOUNT -> {
                "Verified: Exclusive 1-Device 1-Admin match."
            }
            SingleBindingVerdict.DENY_DIFFERENT_DEVICE -> {
                error("Blocked (1 Device Only): Admin access is already locked to another device (${existing?.boundDeviceModel.orEmpty()}). Unbind from that device first.")
            }
            SingleBindingVerdict.DENY_DIFFERENT_ACCOUNT -> {
                error("Blocked (1 Admin Account Only): Admin access is already bound to another Owner account.")
            }
            SingleBindingVerdict.DENY_INVALID_INPUT -> {
                error("Blocked: Unable to verify hardware Device ID or Owner UID.")
            }
        }
    }

    fun attachSingleBindingWatchdog(
        expectedUid: String,
        expectedDeviceId: String,
        onBindingRevoked: (String) -> Unit
    ) {
        val db = dbOrNull() ?: return
        bindingWatchdogListener?.let { db.getReference(FirebaseRtdbPaths.ADMIN_SINGLE_BINDING_PATH).removeEventListener(it) }
        bindingWatchdogListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) {
                    onBindingRevoked("Admin device binding was cleared. Signed out.")
                    return
                }
                val active = snapshot.child("active").getValue(Boolean::class.java) == true
                val uid = snapshot.child("ownerUid").getValue(String::class.java).orEmpty()
                val dev = snapshot.child("boundDeviceId").getValue(String::class.java).orEmpty()
                if (!active || uid != expectedUid || dev != expectedDeviceId) {
                    onBindingRevoked("Exclusive 1-Device 1-Admin binding changed remotely. Signed out.")
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        db.getReference(FirebaseRtdbPaths.ADMIN_SINGLE_BINDING_PATH).addValueEventListener(bindingWatchdogListener!!)
    }

    suspend fun unbindSingleAdminDevice(actorUid: String, actorEmail: String): Result<Unit> = runCatching {
        val db = dbOrNull() ?: error("Firebase not configured")
        db.getReference(FirebaseRtdbPaths.ADMIN_SINGLE_BINDING_PATH).removeValue().await()
        db.getReference(FirebaseRtdbPaths.ADMIN_SESSIONS_ROOT).removeValue().await()
        appendAuditLog(actorUid, actorEmail, "SINGLE_DEVICE_UNBIND", FirebaseRtdbPaths.ADMIN_SINGLE_BINDING_PATH, "Owner unbound exclusive admin device")
    }

    fun attachCoreListeners(
        onConnectionChanged: (RtdbConnectionState, Long) -> Unit,
        onUsersUpdated: (List<AdminUserRecord>) -> Unit,
        onLicensesUpdated: (List<AdminLicenseRecord>) -> Unit,
        onSessionsUpdated: (List<AdminSessionRecord>) -> Unit,
        onLockdownUpdated: (Boolean) -> Unit
    ) {
        val db = dbOrNull()
        if (db == null) {
            onConnectionChanged(RtdbConnectionState.NOT_CONFIGURED, 0L)
            return
        }
        detachAll()
        onConnectionChanged(RtdbConnectionState.CONNECTING, 0L)
        val startedMs = System.currentTimeMillis()

        usersListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val latency = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
                onConnectionChanged(RtdbConnectionState.LIVE, latency)
                val list = snapshot.children.mapNotNull { child ->
                    val uid = child.key ?: return@mapNotNull null
                    AdminUserRecord(
                        uid = uid,
                        email = child.child("email").getValue(String::class.java).orEmpty(),
                        displayName = child.child("displayName").getValue(String::class.java).orEmpty(),
                        planTier = child.child("planTier").getValue(String::class.java) ?: "FREE",
                        planLabel = child.child("planLabel").getValue(String::class.java) ?: "Free",
                        licenseKeyId = child.child("licenseKeyId").getValue(String::class.java).orEmpty(),
                        licenseStatus = child.child("licenseStatus").getValue(String::class.java) ?: "FREE",
                        expiresAtMs = child.child("expiresAtMs").getValue(Long::class.java) ?: 0L,
                        boundDeviceId = child.child("boundDeviceId").getValue(String::class.java).orEmpty(),
                        appVersion = child.child("appVersion").getValue(String::class.java).orEmpty(),
                        lastActiveAtMs = child.child("lastActiveAtMs").getValue(Long::class.java) ?: 0L,
                        banned = child.child("banned").getValue(Boolean::class.java) == true,
                        banReason = child.child("banReason").getValue(String::class.java).orEmpty(),
                        warningMessage = child.child("warningMessage").getValue(String::class.java).orEmpty(),
                        customDailyFreeMinutes = child.child("customDailyFreeMinutes").getValue(Int::class.java) ?: 0
                    )
                }.sortedByDescending { it.lastActiveAtMs }
                onUsersUpdated(list)
            }

            override fun onCancelled(error: DatabaseError) {
                val state = if (error.code == DatabaseError.PERMISSION_DENIED) {
                    RtdbConnectionState.ACCESS_DENIED
                } else {
                    RtdbConnectionState.ERROR
                }
                onConnectionChanged(state, 0L)
            }
        }
        db.getReference(FirebaseRtdbPaths.USERS_ROOT).addValueEventListener(usersListener!!)

        licensesListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    val keyId = child.key ?: return@mapNotNull null
                    AdminLicenseRecord(
                        keyId = keyId,
                        plan = child.child("plan").getValue(String::class.java) ?: "PRO",
                        status = child.child("status").getValue(String::class.java) ?: "UNKNOWN",
                        isEvaluation = child.child("isEvaluation").getValue(Boolean::class.java) == true,
                        evaluationType = child.child("evaluationType").getValue(String::class.java).orEmpty(),
                        expiresAtMs = child.child("expiresAtMs").getValue(Long::class.java) ?: 0L,
                        maxDevices = child.child("maxDevices").getValue(Int::class.java) ?: 1,
                        boundDeviceId = child.child("boundDeviceId").getValue(String::class.java).orEmpty(),
                        boundUid = child.child("boundUid").getValue(String::class.java).orEmpty(),
                        boundEmail = child.child("boundEmail").getValue(String::class.java).orEmpty(),
                        updatedAtMs = child.child("updatedAtMs").getValue(Long::class.java) ?: 0L
                    )
                }.sortedByDescending { it.updatedAtMs }
                onLicensesUpdated(list)
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        db.getReference(FirebaseRtdbPaths.LICENSES_PUBLIC_STATUS_ROOT).addValueEventListener(licensesListener!!)

        sessionsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    val sid = child.key ?: return@mapNotNull null
                    AdminSessionRecord(
                        sessionId = sid,
                        uid = child.child("uid").getValue(String::class.java).orEmpty(),
                        email = child.child("email").getValue(String::class.java).orEmpty(),
                        deviceId = child.child("deviceId").getValue(String::class.java).orEmpty(),
                        deviceModel = child.child("deviceModel").getValue(String::class.java).orEmpty(),
                        lastSeenAtMs = child.child("lastSeenAtMs").getValue(Long::class.java) ?: 0L,
                        active = child.child("active").getValue(Boolean::class.java) != false
                    )
                }.sortedByDescending { it.lastSeenAtMs }
                onSessionsUpdated(list)
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        db.getReference(FirebaseRtdbPaths.ADMIN_SESSIONS_ROOT).addValueEventListener(sessionsListener!!)

        lockdownListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                onLockdownUpdated(snapshot.getValue(Boolean::class.java) == true)
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        db.getReference(FirebaseRtdbPaths.ADMIN_LOCKDOWN_MODE_PATH).addValueEventListener(lockdownListener!!)
    }

    fun detachAll() {
        val db = dbOrNull() ?: return
        usersListener?.let { db.getReference(FirebaseRtdbPaths.USERS_ROOT).removeEventListener(it) }
        licensesListener?.let { db.getReference(FirebaseRtdbPaths.LICENSES_PUBLIC_STATUS_ROOT).removeEventListener(it) }
        sessionsListener?.let { db.getReference(FirebaseRtdbPaths.ADMIN_SESSIONS_ROOT).removeEventListener(it) }
        lockdownListener?.let { db.getReference(FirebaseRtdbPaths.ADMIN_LOCKDOWN_MODE_PATH).removeEventListener(it) }
        bindingWatchdogListener?.let { db.getReference(FirebaseRtdbPaths.ADMIN_SINGLE_BINDING_PATH).removeEventListener(it) }
        usersListener = null
        licensesListener = null
        sessionsListener = null
        lockdownListener = null
        bindingWatchdogListener = null
    }

    suspend fun registerAdminSession(uid: String, email: String, deviceId: String, deviceModel: String) {
        val db = dbOrNull() ?: return
        val sessionId = "${FirebaseRtdbPaths.sanitizeKey(uid)}_${FirebaseRtdbPaths.sanitizeKey(deviceId)}"
        val payload = mapOf(
            "sessionId" to sessionId,
            "uid" to uid,
            "email" to email,
            "deviceId" to deviceId,
            "deviceModel" to deviceModel,
            "lastSeenAtMs" to System.currentTimeMillis(),
            "active" to true
        )
        runCatching {
            db.getReference(FirebaseRtdbPaths.ADMIN_SESSIONS_ROOT).child(sessionId).setValue(payload).await()
        }
    }

    suspend fun forceLogoutAllSessions(actorUid: String, actorEmail: String): Result<Unit> = runCatching {
        val db = dbOrNull() ?: error("Firebase not configured")
        db.getReference(FirebaseRtdbPaths.ADMIN_SESSIONS_ROOT).removeValue().await()
        appendAuditLog(actorUid, actorEmail, "FORCE_LOGOUT_ALL", FirebaseRtdbPaths.ADMIN_SESSIONS_ROOT, "Cleared all active admin sessions")
    }

    suspend fun setEmergencyLockdown(enabled: Boolean, actorUid: String, actorEmail: String): Result<Unit> = runCatching {
        val db = dbOrNull() ?: error("Firebase not configured")
        db.getReference(FirebaseRtdbPaths.ADMIN_LOCKDOWN_MODE_PATH).setValue(enabled).await()
        appendAuditLog(
            actorUid,
            actorEmail,
            if (enabled) "EMERGENCY_LOCKDOWN_ON" else "EMERGENCY_LOCKDOWN_OFF",
            FirebaseRtdbPaths.ADMIN_LOCKDOWN_MODE_PATH,
            "Emergency lockdown set to $enabled"
        )
    }

    suspend fun updateUserBan(
        uid: String,
        banned: Boolean,
        reason: String,
        actorUid: String,
        actorEmail: String
    ): Result<Unit> = runCatching {
        val db = dbOrNull() ?: error("Firebase not configured")
        val path = FirebaseRtdbPaths.userProfilePath(uid)
        val updates = mapOf(
            "banned" to banned,
            "banReason" to if (banned) reason.trim() else "",
            "updatedAtMs" to System.currentTimeMillis()
        )
        db.getReference(path).updateChildren(updates).await()
        appendAuditLog(actorUid, actorEmail, if (banned) "USER_BAN" else "USER_UNBAN", path, "User $uid banned=$banned ($reason)")
    }

    suspend fun overrideUserPlan(
        uid: String,
        planTier: String,
        actorUid: String,
        actorEmail: String
    ): Result<Unit> = runCatching {
        val db = dbOrNull() ?: error("Firebase not configured")
        val path = FirebaseRtdbPaths.userProfilePath(uid)
        val cleanTier = planTier.uppercase()
        val label = when (cleanTier) {
            "MAX" -> "Max"
            "PRO" -> "Pro"
            else -> "Free"
        }
        val updates = mapOf(
            "planTier" to cleanTier,
            "planLabel" to label,
            "licenseStatus" to if (cleanTier == "FREE") "FREE" else "ACTIVE",
            "updatedAtMs" to System.currentTimeMillis()
        )
        db.getReference(path).updateChildren(updates).await()
        appendAuditLog(actorUid, actorEmail, "USER_PLAN_OVERRIDE", path, "Set $uid plan to $cleanTier")
    }

    suspend fun sendUserWarning(
        uid: String,
        warningMessage: String,
        actorUid: String,
        actorEmail: String
    ): Result<Unit> = runCatching {
        val db = dbOrNull() ?: error("Firebase not configured")
        val path = FirebaseRtdbPaths.userProfilePath(uid)
        db.getReference(path).updateChildren(
            mapOf("warningMessage" to warningMessage.trim(), "updatedAtMs" to System.currentTimeMillis())
        ).await()
        appendAuditLog(actorUid, actorEmail, "USER_WARNING", path, "Sent warning to $uid")
    }

    suspend fun resetUserFreeQuota(
        uid: String,
        deviceId: String,
        actorUid: String,
        actorEmail: String
    ): Result<Unit> = runCatching {
        val db = dbOrNull() ?: error("Firebase not configured")
        if (deviceId.isNotBlank()) {
            db.getReference(FirebaseRtdbPaths.freeVoiceUsagePath(deviceId)).removeValue().await()
        }
        appendAuditLog(actorUid, actorEmail, "QUOTA_RESET", FirebaseRtdbPaths.userProfilePath(uid), "Reset free voice quota for $uid")
    }

    suspend fun generateLicenses(
        preset: LicensePreset,
        count: Int,
        existingKeys: Set<String>,
        actorUid: String,
        actorEmail: String
    ): Result<List<String>> = runCatching {
        val db = dbOrNull() ?: error("Firebase not configured")
        val keys = LicenseKeyGenerator.generateBatch(count, existingKeys)
        val now = System.currentTimeMillis()
        val expiresAt = LicenseKeyGenerator.computeExpiryMs(preset.durationDays, now)
        val multiUpdates = HashMap<String, Any>()
        for (keyId in keys) {
            multiUpdates[FirebaseRtdbPaths.licenseStatusPath(keyId)] = mapOf(
                "keyId" to keyId,
                "plan" to preset.planTier,
                "status" to "ACTIVE",
                "isEvaluation" to preset.isTrial,
                "evaluationType" to if (preset.isTrial) preset.label else "",
                "expiresAtMs" to expiresAt,
                "maxDevices" to 1,
                "boundDeviceId" to "",
                "boundUid" to "",
                "boundEmail" to "",
                "updatedAtMs" to now
            )
        }
        db.reference.updateChildren(multiUpdates).await()
        appendAuditLog(
            actorUid,
            actorEmail,
            "LICENSE_GENERATE",
            FirebaseRtdbPaths.LICENSES_PUBLIC_STATUS_ROOT,
            "Generated ${keys.size} x ${preset.label} keys"
        )
        keys
    }

    suspend fun unbindLicenseDevice(keyId: String, actorUid: String, actorEmail: String): Result<Unit> = runCatching {
        val db = dbOrNull() ?: error("Firebase not configured")
        val now = System.currentTimeMillis()
        val updates = mapOf<String, Any?>(
            "${FirebaseRtdbPaths.licenseStatusPath(keyId)}/boundDeviceId" to "",
            "${FirebaseRtdbPaths.licenseStatusPath(keyId)}/boundUid" to "",
            "${FirebaseRtdbPaths.licenseStatusPath(keyId)}/updatedAtMs" to now,
            FirebaseRtdbPaths.licenseDeviceBindingPath(keyId) to null
        )
        db.reference.updateChildren(updates).await()
        appendAuditLog(actorUid, actorEmail, "LICENSE_UNBIND", FirebaseRtdbPaths.licenseStatusPath(keyId), "Unbound device from $keyId")
    }

    suspend fun extendLicenseDays(
        record: AdminLicenseRecord,
        extraDays: Int,
        actorUid: String,
        actorEmail: String
    ): Result<Unit> = runCatching {
        val db = dbOrNull() ?: error("Firebase not configured")
        val now = System.currentTimeMillis()
        val base = maxOf(record.expiresAtMs, now)
        val newExpiry = base + extraDays.toLong() * 24L * 60L * 60L * 1000L
        db.getReference(FirebaseRtdbPaths.licenseStatusPath(record.keyId)).updateChildren(
            mapOf("expiresAtMs" to newExpiry, "status" to "ACTIVE", "updatedAtMs" to now)
        ).await()
        appendAuditLog(actorUid, actorEmail, "LICENSE_EXTEND", FirebaseRtdbPaths.licenseStatusPath(record.keyId), "Extended ${record.keyId} by +${extraDays}d")
    }

    suspend fun setLicenseStatus(
        keyId: String,
        newStatus: String,
        actorUid: String,
        actorEmail: String
    ): Result<Unit> = runCatching {
        val db = dbOrNull() ?: error("Firebase not configured")
        val clean = newStatus.uppercase()
        db.getReference(FirebaseRtdbPaths.licenseStatusPath(keyId)).updateChildren(
            mapOf("status" to clean, "updatedAtMs" to System.currentTimeMillis())
        ).await()
        appendAuditLog(actorUid, actorEmail, "LICENSE_$clean", FirebaseRtdbPaths.licenseStatusPath(keyId), "Set $keyId status to $clean")
    }

    private suspend fun appendAuditLog(
        actorUid: String,
        actorEmail: String,
        action: String,
        targetPath: String,
        summary: String
    ) {
        val db = dbOrNull() ?: return
        val id = "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
        val payload = mapOf(
            "id" to id,
            "actorUid" to actorUid,
            "actorEmail" to actorEmail,
            "action" to action,
            "targetPath" to targetPath,
            "summary" to summary,
            "timestampMs" to System.currentTimeMillis()
        )
        runCatching {
            db.getReference(FirebaseRtdbPaths.ADMIN_AUDIT_LOGS_ROOT).child(id).setValue(payload).await()
        }
    }
}
