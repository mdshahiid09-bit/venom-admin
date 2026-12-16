package com.venomai.admin.security

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.provider.Settings
import java.io.File

data class DeviceIntegrityReport(
    val deviceId: String,
    val deviceModel: String,
    val rootIndicatorsFound: Boolean,
    val testKeysDetected: Boolean,
    val debuggableBuild: Boolean
) {
    val isClean: Boolean
        get() = !rootIndicatorsFound && !testKeysDetected
}

object DeviceIntegrityGuard {
    private val suPaths = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/su/bin/su",
        "/data/local/su",
        "/data/local/bin/su",
        "/sbin/.magisk"
    )

    @SuppressLint("HardwareIds")
    fun inspect(context: Context): DeviceIntegrityReport {
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty().ifBlank { "UNKNOWN_DEVICE" }

        val hasSu = suPaths.any { path -> runCatching { File(path).exists() }.getOrDefault(false) }
        val testKeys = Build.TAGS?.contains("test-keys", ignoreCase = true) == true
        val debuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val model = "${Build.MANUFACTURER} ${Build.MODEL}".trim()

        return DeviceIntegrityReport(
            deviceId = androidId,
            deviceModel = model,
            rootIndicatorsFound = hasSu,
            testKeysDetected = testKeys,
            debuggableBuild = debuggable
        )
    }
}
