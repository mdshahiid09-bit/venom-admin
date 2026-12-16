package com.venomai.admin.data

import kotlinx.serialization.Serializable

enum class RtdbConnectionState {
    NOT_CONFIGURED,
    CONNECTING,
    LIVE,
    OFFLINE,
    ACCESS_DENIED,
    ERROR
}

enum class AdminAccentTheme(val id: String, val label: String) {
    OBSIDIAN_CYAN("obsidian_cyan", "Obsidian Cyan"),
    CYBER_PURPLE("cyber_purple", "Cyber Purple"),
    EMERALD_MATRIX("emerald_matrix", "Emerald Matrix"),
    STEALTH_GOLD("stealth_gold", "Stealth Gold");

    companion object {
        fun fromId(raw: String?): AdminAccentTheme =
            entries.firstOrNull { it.id == raw } ?: OBSIDIAN_CYAN
    }
}

enum class BottomNavTab(val route: String, val label: String) {
    DASHBOARD("dashboard", "Dashboard"),
    USERS_KEYS("users_keys", "Users & Keys"),
    CONTROLS("controls", "Controls"),
    SALES_BOT("sales_bot", "Sales & Bot"),
    SYSTEM("system", "System")
}

@Serializable
data class AdminUserRecord(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val planTier: String = "FREE",
    val planLabel: String = "Free",
    val licenseKeyId: String = "",
    val licenseStatus: String = "FREE",
    val expiresAtMs: Long = 0L,
    val boundDeviceId: String = "",
    val appVersion: String = "",
    val lastActiveAtMs: Long = 0L,
    val banned: Boolean = false,
    val banReason: String = "",
    val warningMessage: String = "",
    val customDailyFreeMinutes: Int = 0
)

@Serializable
data class AdminLicenseRecord(
    val keyId: String = "",
    val plan: String = "PRO",
    val status: String = "ACTIVE",
    val isEvaluation: Boolean = false,
    val evaluationType: String = "",
    val expiresAtMs: Long = 0L,
    val maxDevices: Int = 1,
    val boundDeviceId: String = "",
    val boundUid: String = "",
    val boundEmail: String = "",
    val updatedAtMs: Long = 0L
) {
    fun isLifetime(): Boolean = expiresAtMs == 0L
}

@Serializable
data class AdminSessionRecord(
    val sessionId: String = "",
    val uid: String = "",
    val email: String = "",
    val deviceId: String = "",
    val deviceModel: String = "",
    val lastSeenAtMs: Long = 0L,
    val active: Boolean = true
)

@Serializable
data class AdminAuditLogEntry(
    val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetPath: String = "",
    val summary: String = "",
    val timestampMs: Long = 0L
)

data class BlueprintModuleItem(
    val number: Int,
    val title: String,
    val phase: Int,
    val tab: BottomNavTab,
    val liveInCurrentPhase: Boolean
)

object BlueprintCatalog {
    val all20Screens: List<BlueprintModuleItem> = listOf(
        BlueprintModuleItem(1, "Live KPI Dashboard & Telemetry", 1, BottomNavTab.DASHBOARD, true),
        BlueprintModuleItem(2, "Users & Devices Manager", 1, BottomNavTab.USERS_KEYS, true),
        BlueprintModuleItem(3, "License Key Vault", 1, BottomNavTab.USERS_KEYS, true),
        BlueprintModuleItem(4, "Plans, Benefits & Monetization", 4, BottomNavTab.SALES_BOT, false),
        BlueprintModuleItem(5, "Poster Announcements & Ticker", 4, BottomNavTab.SALES_BOT, false),
        BlueprintModuleItem(6, "All 85 Tools Master Matrix", 2, BottomNavTab.CONTROLS, false),
        BlueprintModuleItem(7, "All 55 App Sections & Privacy", 2, BottomNavTab.CONTROLS, false),
        BlueprintModuleItem(8, "Automation, Productivity & Media", 2, BottomNavTab.CONTROLS, false),
        BlueprintModuleItem(9, "Girlfriend, Telegram, WhatsApp & Mood", 2, BottomNavTab.CONTROLS, false),
        BlueprintModuleItem(10, "Creative, Vision, Voice & 30+ Orbs", 3, BottomNavTab.CONTROLS, false),
        BlueprintModuleItem(11, "Audio, Thermal, Vision & Memory", 3, BottomNavTab.CONTROLS, false),
        BlueprintModuleItem(12, "API Key, Models & Tier Quotas", 3, BottomNavTab.CONTROLS, false),
        BlueprintModuleItem(13, "Custom Voice Greetings & Prompts", 4, BottomNavTab.CONTROLS, false),
        BlueprintModuleItem(14, "Render System, @venom_zbot & UPI Queue", 5, BottomNavTab.SALES_BOT, false),
        BlueprintModuleItem(15, "Support Tickets, Push & Feedback", 5, BottomNavTab.SALES_BOT, false),
        BlueprintModuleItem(16, "Onboarding, Live FAQ & Legal Policies", 5, BottomNavTab.SYSTEM, false),
        BlueprintModuleItem(17, "APK Releases, Beta & Sub-Admins", 6, BottomNavTab.SYSTEM, false),
        BlueprintModuleItem(18, "App Config, RTDB Cleaner & Backup", 6, BottomNavTab.SYSTEM, false),
        BlueprintModuleItem(19, "Retention, Streak, Promo & Festival", 6, BottomNavTab.SALES_BOT, false),
        BlueprintModuleItem(20, "Security Center, Lockdown & Compliance", 1, BottomNavTab.SYSTEM, true)
    )
}
