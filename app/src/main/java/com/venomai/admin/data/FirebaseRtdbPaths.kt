package com.venomai.admin.data

object FirebaseRtdbPaths {
    const val RTDB_URL: String = "https://venom-ai-pro-default-rtdb.asia-southeast1.firebasedatabase.app"
    const val SCHEMA_VERSION: Int = 1

    const val PUBLIC_ROOT: String = "public"
    const val PUBLIC_APP_CONFIG: String = "public/app_config"
    const val PUBLIC_PLANS: String = "public/plans"
    const val PUBLIC_FREE_PLAN_POLICY: String = "public/free_plan_policy"
    const val PUBLIC_ANNOUNCEMENTS: String = "public/announcements"
    const val PUBLIC_MAINTENANCE: String = "public/maintenance"
    const val PUBLIC_VERSION_POLICY: String = "public/version_policy"
    const val PUBLIC_FEATURE_FLAGS: String = "public/feature_flags"
    const val PUBLIC_SUPPORT: String = "public/support"
    const val PUBLIC_WHATSAPP_AUTOMATION: String = "public/whatsapp_automation"

    const val LICENSES_PUBLIC_STATUS_ROOT: String = "licenses_public_status"
    const val LICENSE_DEVICE_BINDINGS_ROOT: String = "license_device_bindings"
    const val FREE_VOICE_USAGE_ROOT: String = "free_voice_usage"
    const val USERS_ROOT: String = "users"

    const val ADMIN_RECORDS_ROOT: String = "admin_records"
    const val ADMIN_ALLOWLIST_ROOT: String = "admin_allowlist"
    const val ADMIN_OWNERS_PATH: String = "admin_allowlist/owners"
    const val ADMIN_SUB_ADMINS_PATH: String = "admin_allowlist/sub_admins"
    const val ADMIN_DEVICE_WHITELIST_PATH: String = "admin_allowlist/approved_devices"
    const val ADMIN_LOCKDOWN_MODE_PATH: String = "admin_allowlist/lockdown_mode"
    const val ADMIN_SINGLE_BINDING_PATH: String = "admin_allowlist/single_admin_binding"
    const val ADMIN_SESSIONS_ROOT: String = "admin_sessions"
    const val ADMIN_AUDIT_LOGS_ROOT: String = "admin_audit_logs"

    fun sanitizeKey(raw: String): String =
        raw.trim().replace(Regex("[^A-Za-z0-9_-]"), "")

    fun licenseStatusPath(keyId: String): String =
        "$LICENSES_PUBLIC_STATUS_ROOT/${sanitizeKey(keyId)}"

    fun licenseDeviceBindingPath(keyId: String): String =
        "$LICENSE_DEVICE_BINDINGS_ROOT/${sanitizeKey(keyId)}"

    fun userProfilePath(uid: String): String =
        "$USERS_ROOT/${sanitizeKey(uid)}"

    fun freeVoiceUsagePath(deviceHash: String): String =
        "$FREE_VOICE_USAGE_ROOT/${sanitizeKey(deviceHash)}"
}
