package com.venomai.admin.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.venomai.admin.auth.AdminAuthManager
import com.venomai.admin.auth.AdminAuthUser
import com.venomai.admin.data.AdminAccentTheme
import com.venomai.admin.data.AdminLicenseRecord
import com.venomai.admin.data.AdminRtdbRepository
import com.venomai.admin.data.AdminSessionRecord
import com.venomai.admin.data.AdminUserRecord
import com.venomai.admin.data.BottomNavTab
import com.venomai.admin.data.RtdbConnectionState
import com.venomai.admin.security.AdminSecureVault
import com.venomai.admin.security.DeviceIntegrityGuard
import com.venomai.admin.security.DeviceIntegrityReport
import com.venomai.admin.security.LicensePreset
import com.venomai.admin.security.PinLockEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ConfirmGuardRequest(
    val title: String,
    val message: String,
    val confirmLabel: String,
    val requireTypedDelete: Boolean = false,
    val onConfirm: () -> Unit
)

data class AdminUiState(
    val firebaseConfigured: Boolean = false,
    val authUser: AdminAuthUser? = null,
    val isAllowlistVerified: Boolean = false,
    val authStatusMessage: String = "",
    val isPinConfigured: Boolean = false,
    val isAppLocked: Boolean = true,
    val pinError: String = "",
    val pinLockoutSeconds: Long = 0L,
    val selectedTab: BottomNavTab = BottomNavTab.DASHBOARD,
    val omniSearchQuery: String = "",
    val connectionState: RtdbConnectionState = RtdbConnectionState.NOT_CONFIGURED,
    val latencyMs: Long = 0L,
    val users: List<AdminUserRecord> = emptyList(),
    val licenses: List<AdminLicenseRecord> = emptyList(),
    val sessions: List<AdminSessionRecord> = emptyList(),
    val emergencyLockdownEnabled: Boolean = false,
    val lastGeneratedKeys: List<String> = emptyList(),
    val flagSecureEnabled: Boolean = true,
    val maskSensitiveByDefault: Boolean = true,
    val revealedItemIds: Set<String> = emptySet(),
    val autoLockTimeoutSeconds: Int = 120,
    val accentTheme: AdminAccentTheme = AdminAccentTheme.OBSIDIAN_CYAN,
    val integrityReport: DeviceIntegrityReport? = null,
    val confirmDialog: ConfirmGuardRequest? = null,
    val toastMessage: String = ""
)

class AdminViewModel(application: Application) : AndroidViewModel(application) {
    private val vault = AdminSecureVault(application)
    private val authManager = AdminAuthManager(application)
    private val repo = AdminRtdbRepository(application)
    private var revealJob: Job? = null

    private val _state = MutableStateFlow(
        AdminUiState(
            firebaseConfigured = authManager.isFirebaseConfigured(),
            authUser = authManager.currentUser(),
            isPinConfigured = vault.hasPinConfigured(),
            isAppLocked = vault.hasPinConfigured(),
            flagSecureEnabled = vault.flagSecureEnabled,
            maskSensitiveByDefault = vault.maskSensitiveByDefault,
            autoLockTimeoutSeconds = vault.autoLockTimeoutSeconds,
            accentTheme = vault.accentTheme,
            integrityReport = DeviceIntegrityGuard.inspect(application),
            connectionState = if (authManager.isFirebaseConfigured()) {
                RtdbConnectionState.CONNECTING
            } else {
                RtdbConnectionState.NOT_CONFIGURED
            }
        )
    )
    val state: StateFlow<AdminUiState> = _state.asStateFlow()

    init {
        val user = _state.value.authUser
        if (user != null) {
            verifyAllowlistAndConnect(user)
        }
    }

    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            _state.update { it.copy(authStatusMessage = "Signing in with Google...") }
            authManager.signInWithGoogle(activityContext)
                .onSuccess { user ->
                    _state.update { it.copy(authUser = user, authStatusMessage = "Verifying Owner allowlist...") }
                    verifyAllowlistAndConnect(user)
                }
                .onFailure { err ->
                    _state.update { it.copy(authStatusMessage = err.message ?: "Google Sign-In failed") }
                }
        }
    }

    private fun verifyAllowlistAndConnect(user: AdminAuthUser) {
        viewModelScope.launch {
            val report = _state.value.integrityReport ?: DeviceIntegrityGuard.inspect(getApplication())
            repo.verifyAndEnforceSingleDeviceBinding(user.uid, user.email, report.deviceId, report.deviceModel)
                .onSuccess { msg ->
                    _state.update {
                        it.copy(
                            isAllowlistVerified = true,
                            authStatusMessage = msg
                        )
                    }
                    repo.registerAdminSession(user.uid, user.email, report.deviceId, report.deviceModel)
                    attachRealtimeData()
                    repo.attachSingleBindingWatchdog(user.uid, report.deviceId) { reason ->
                        signOutWithReason(reason)
                    }
                }
                .onFailure { err ->
                    authManager.signOut()
                    _state.update {
                        it.copy(
                            authUser = null,
                            isAllowlistVerified = false,
                            authStatusMessage = err.message ?: "Exclusive 1-Device 1-Admin verification failed"
                        )
                    }
                }
        }
    }

    fun unbindExclusiveDeviceAndSignOut() {
        val (uid, email) = actor()
        viewModelScope.launch {
            repo.unbindSingleAdminDevice(uid, email)
                .onSuccess {
                    signOutWithReason("Device unbound cleanly. You can now bind a new Owner device.")
                }
                .onFailure { e ->
                    _state.update { it.copy(toastMessage = e.message ?: "Unbind failed") }
                }
        }
    }

    private fun signOutWithReason(reason: String) {
        repo.detachAll()
        authManager.signOut()
        _state.update {
            it.copy(
                authUser = null,
                isAllowlistVerified = false,
                users = emptyList(),
                licenses = emptyList(),
                sessions = emptyList(),
                authStatusMessage = reason
            )
        }
    }

    private fun attachRealtimeData() {
        repo.attachCoreListeners(
            onConnectionChanged = { conn, latency ->
                _state.update { it.copy(connectionState = conn, latencyMs = latency) }
            },
            onUsersUpdated = { list ->
                _state.update { it.copy(users = list) }
            },
            onLicensesUpdated = { list ->
                _state.update { it.copy(licenses = list) }
            },
            onSessionsUpdated = { list ->
                _state.update { it.copy(sessions = list) }
            },
            onLockdownUpdated = { locked ->
                _state.update { it.copy(emergencyLockdownEnabled = locked) }
            }
        )
    }

    fun setupPin(pin: String) {
        if (!PinLockEngine.isValidPinFormat(pin)) {
            _state.update { it.copy(pinError = "PIN must be 4 to 8 digits") }
            return
        }
        vault.savePin(pin)
        _state.update {
            it.copy(
                isPinConfigured = true,
                isAppLocked = false,
                pinError = "",
                pinLockoutSeconds = 0L,
                toastMessage = "Admin PIN saved in Android Keystore"
            )
        }
    }

    fun submitPin(pin: String) {
        val result = vault.verifyPin(pin)
        if (result.success) {
            _state.update { it.copy(isAppLocked = false, pinError = "", pinLockoutSeconds = 0L) }
        } else {
            val msg = if (result.remainingLockSeconds > 0L) {
                "Too many attempts. Locked for ${result.remainingLockSeconds}s."
            } else {
                "Wrong PIN (${result.failedAttempts}/${PinLockEngine.MAX_FAILED_ATTEMPTS})"
            }
            _state.update { it.copy(pinError = msg, pinLockoutSeconds = result.remainingLockSeconds) }
        }
    }

    fun unlockWithBiometric() {
        vault.failedPinAttempts = 0
        vault.lockedUntilMs = 0L
        _state.update { it.copy(isAppLocked = false, pinError = "", pinLockoutSeconds = 0L) }
    }

    fun resetPinAfterGoogleReauth() {
        vault.clearPin()
        _state.update {
            it.copy(
                isPinConfigured = false,
                isAppLocked = true,
                pinError = "",
                toastMessage = "PIN reset. Set a new 4-8 digit PIN."
            )
        }
    }

    fun onAppBackgrounded() {
        vault.lastBackgroundAtMs = System.currentTimeMillis()
    }

    fun onAppResumed() {
        if (!vault.hasPinConfigured()) return
        if (PinLockEngine.shouldAutoLock(vault.lastBackgroundAtMs, System.currentTimeMillis(), vault.autoLockTimeoutSeconds)) {
            _state.update { it.copy(isAppLocked = true) }
        }
    }

    fun selectTab(tab: BottomNavTab) {
        _state.update { it.copy(selectedTab = tab) }
    }

    fun updateOmniSearch(query: String) {
        _state.update { it.copy(omniSearchQuery = query) }
    }

    fun toggleFlagSecure(enabled: Boolean) {
        vault.flagSecureEnabled = enabled
        _state.update { it.copy(flagSecureEnabled = enabled, toastMessage = if (enabled) "FLAG_SECURE enabled" else "FLAG_SECURE disabled") }
    }

    fun toggleMaskSensitive(enabled: Boolean) {
        vault.maskSensitiveByDefault = enabled
        _state.update { it.copy(maskSensitiveByDefault = enabled, revealedItemIds = emptySet()) }
    }

    fun revealTemporarily(itemId: String) {
        _state.update { it.copy(revealedItemIds = it.revealedItemIds + itemId) }
        revealJob?.cancel()
        revealJob = viewModelScope.launch {
            delay(10_000L)
            _state.update { it.copy(revealedItemIds = emptySet()) }
        }
    }

    fun setAutoLockTimeout(seconds: Int) {
        vault.autoLockTimeoutSeconds = seconds
        _state.update { it.copy(autoLockTimeoutSeconds = seconds) }
    }

    fun setAccentTheme(theme: AdminAccentTheme) {
        vault.accentTheme = theme
        _state.update { it.copy(accentTheme = theme) }
    }

    fun requestConfirm(request: ConfirmGuardRequest) {
        _state.update { it.copy(confirmDialog = request) }
    }

    fun dismissConfirm() {
        _state.update { it.copy(confirmDialog = null) }
    }

    fun clearToast() {
        _state.update { it.copy(toastMessage = "") }
    }

    private fun actor(): Pair<String, String> {
        val u = _state.value.authUser
        return (u?.uid ?: "unknown") to (u?.email ?: "unknown")
    }

    fun banOrUnbanUser(user: AdminUserRecord, ban: Boolean, reason: String) {
        val (uid, email) = actor()
        viewModelScope.launch {
            repo.updateUserBan(user.uid, ban, reason, uid, email)
                .onSuccess { _state.update { it.copy(toastMessage = if (ban) "User banned live in RTDB" else "User unbanned live in RTDB") } }
                .onFailure { e -> _state.update { it.copy(toastMessage = e.message ?: "Ban update failed") } }
        }
    }

    fun overrideUserPlan(user: AdminUserRecord, planTier: String) {
        val (uid, email) = actor()
        viewModelScope.launch {
            repo.overrideUserPlan(user.uid, planTier, uid, email)
                .onSuccess { _state.update { it.copy(toastMessage = "Plan updated to $planTier") } }
                .onFailure { e -> _state.update { it.copy(toastMessage = e.message ?: "Plan update failed") } }
        }
    }

    fun sendWarning(user: AdminUserRecord, msg: String) {
        val (uid, email) = actor()
        viewModelScope.launch {
            repo.sendUserWarning(user.uid, msg, uid, email)
                .onSuccess { _state.update { it.copy(toastMessage = "Warning saved to user profile") } }
                .onFailure { e -> _state.update { it.copy(toastMessage = e.message ?: "Warning failed") } }
        }
    }

    fun resetQuota(user: AdminUserRecord) {
        val (uid, email) = actor()
        viewModelScope.launch {
            repo.resetUserFreeQuota(user.uid, user.boundDeviceId, uid, email)
                .onSuccess { _state.update { it.copy(toastMessage = "Daily free quota reset") } }
                .onFailure { e -> _state.update { it.copy(toastMessage = e.message ?: "Quota reset failed") } }
        }
    }

    fun generateLicenses(preset: LicensePreset, count: Int) {
        val (uid, email) = actor()
        val existing = _state.value.licenses.map { it.keyId }.toSet()
        viewModelScope.launch {
            repo.generateLicenses(preset, count, existing, uid, email)
                .onSuccess { generated ->
                    _state.update {
                        it.copy(
                            lastGeneratedKeys = generated,
                            toastMessage = "Generated ${generated.size} x ${preset.label} key(s) in RTDB"
                        )
                    }
                }
                .onFailure { e -> _state.update { it.copy(toastMessage = e.message ?: "Key generation failed") } }
        }
    }

    fun unbindLicense(record: AdminLicenseRecord) {
        val (uid, email) = actor()
        viewModelScope.launch {
            repo.unbindLicenseDevice(record.keyId, uid, email)
                .onSuccess { _state.update { it.copy(toastMessage = "Device unbound from ${record.keyId}") } }
                .onFailure { e -> _state.update { it.copy(toastMessage = e.message ?: "Unbind failed") } }
        }
    }

    fun extendLicense(record: AdminLicenseRecord, days: Int) {
        val (uid, email) = actor()
        viewModelScope.launch {
            repo.extendLicenseDays(record, days, uid, email)
                .onSuccess { _state.update { it.copy(toastMessage = "Extended ${record.keyId} by +${days} days") } }
                .onFailure { e -> _state.update { it.copy(toastMessage = e.message ?: "Extend failed") } }
        }
    }

    fun setLicenseStatus(record: AdminLicenseRecord, status: String) {
        val (uid, email) = actor()
        viewModelScope.launch {
            repo.setLicenseStatus(record.keyId, status, uid, email)
                .onSuccess { _state.update { it.copy(toastMessage = "${record.keyId} marked $status") } }
                .onFailure { e -> _state.update { it.copy(toastMessage = e.message ?: "Status update failed") } }
        }
    }

    fun setEmergencyLockdown(enabled: Boolean) {
        val (uid, email) = actor()
        viewModelScope.launch {
            repo.setEmergencyLockdown(enabled, uid, email)
                .onSuccess { _state.update { it.copy(toastMessage = if (enabled) "Emergency Lockdown ACTIVE" else "Emergency Lockdown lifted") } }
                .onFailure { e -> _state.update { it.copy(toastMessage = e.message ?: "Lockdown update failed") } }
        }
    }

    fun forceLogoutAllDevices() {
        val (uid, email) = actor()
        viewModelScope.launch {
            repo.forceLogoutAllSessions(uid, email)
                .onSuccess { _state.update { it.copy(toastMessage = "All admin sessions cleared") } }
                .onFailure { e -> _state.update { it.copy(toastMessage = e.message ?: "Session clear failed") } }
        }
    }

    fun signOut() {
        repo.detachAll()
        authManager.signOut()
        _state.update {
            it.copy(
                authUser = null,
                isAllowlistVerified = false,
                users = emptyList(),
                licenses = emptyList(),
                sessions = emptyList(),
                authStatusMessage = "Signed out"
            )
        }
    }

    override fun onCleared() {
        repo.detachAll()
        super.onCleared()
    }
}
