package com.venomai.admin.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.venomai.admin.data.AdminAccentTheme

class AdminSecureVault(context: Context) {
    private val prefs: SharedPreferences = runCatching {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "venom_command_secure_vault",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }.getOrElse {
        context.getSharedPreferences("venom_command_vault_fallback", Context.MODE_PRIVATE)
    }

    var flagSecureEnabled: Boolean
        get() = prefs.getBoolean(KEY_FLAG_SECURE, true)
        set(value) = prefs.edit().putBoolean(KEY_FLAG_SECURE, value).apply()

    var maskSensitiveByDefault: Boolean
        get() = prefs.getBoolean(KEY_MASK_SENSITIVE, true)
        set(value) = prefs.edit().putBoolean(KEY_MASK_SENSITIVE, value).apply()

    var autoLockTimeoutSeconds: Int
        get() = prefs.getInt(KEY_AUTO_LOCK_SEC, 120)
        set(value) = prefs.edit().putInt(KEY_AUTO_LOCK_SEC, value).apply()

    var accentTheme: AdminAccentTheme
        get() = AdminAccentTheme.fromId(prefs.getString(KEY_ACCENT_THEME, AdminAccentTheme.OBSIDIAN_CYAN.id))
        set(value) = prefs.edit().putString(KEY_ACCENT_THEME, value.id).apply()

    var failedPinAttempts: Int
        get() = prefs.getInt(KEY_FAILED_ATTEMPTS, 0)
        set(value) = prefs.edit().putInt(KEY_FAILED_ATTEMPTS, value).apply()

    var lockedUntilMs: Long
        get() = prefs.getLong(KEY_LOCKED_UNTIL_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_LOCKED_UNTIL_MS, value).apply()

    var lastBackgroundAtMs: Long
        get() = prefs.getLong(KEY_LAST_BG_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_BG_MS, value).apply()

    fun hasPinConfigured(): Boolean =
        !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank() &&
            !prefs.getString(KEY_PIN_SALT, null).isNullOrBlank()

    fun savePin(pin: String) {
        val salt = PinLockEngine.generateSaltHex()
        val hash = PinLockEngine.hashPin(pin, salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, salt)
            .putString(KEY_PIN_HASH, hash)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKED_UNTIL_MS, 0L)
            .apply()
    }

    fun clearPin() {
        prefs.edit()
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_HASH)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKED_UNTIL_MS, 0L)
            .apply()
    }

    fun verifyPin(enteredPin: String, nowMs: Long = System.currentTimeMillis()): PinVerifyResult {
        val salt = prefs.getString(KEY_PIN_SALT, "").orEmpty()
        val hash = prefs.getString(KEY_PIN_HASH, "").orEmpty()
        val res = PinLockEngine.verifyPin(
            enteredPin = enteredPin,
            storedSaltHex = salt,
            storedHashHex = hash,
            currentFailedAttempts = failedPinAttempts,
            lockedUntilMs = lockedUntilMs,
            nowMs = nowMs
        )
        failedPinAttempts = res.failedAttempts
        lockedUntilMs = res.lockedUntilMs
        return res
    }

    companion object {
        private const val KEY_FLAG_SECURE = "flag_secure_enabled"
        private const val KEY_MASK_SENSITIVE = "mask_sensitive_default"
        private const val KEY_AUTO_LOCK_SEC = "auto_lock_timeout_sec"
        private const val KEY_ACCENT_THEME = "accent_theme"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_FAILED_ATTEMPTS = "pin_failed_attempts"
        private const val KEY_LOCKED_UNTIL_MS = "pin_locked_until_ms"
        private const val KEY_LAST_BG_MS = "last_background_ms"
    }
}
