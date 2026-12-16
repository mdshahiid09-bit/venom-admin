# Venom Command — Canonical Firebase RTDB Schema (`venom-ai-pro`)

- **RTDB URL:** `https://venom-ai-pro-default-rtdb.asia-southeast1.firebasedatabase.app`
- **Schema Version:** `1` (`ignoreUnknownKeys = true` enforced everywhere for backward compatibility)

| Path | Access | Description |
|---|---|---|
| `public/app_config` | Public Read / Admin Write | App branding & metadata |
| `public/plans/{free,pro,max}` | Public Read / Admin Write | Plan pricing (INR/USD/Discount) & 2,000+ char benefits |
| `public/free_plan_policy` | Public Read / Admin Write | Daily free voice minutes & quota reset epoch |
| `public/announcements` | Public Read / Admin Write | Poster queue (`1/4 -> 4/4`) & urgent ticker |
| `public/maintenance` | Public Read / Admin Write | Global maintenance gate |
| `public/version_policy` | Public Read / Admin Write | Soft/Force update & GitHub APK release URL |
| `public/feature_flags` | Public Read / Admin Write | Feature toggles & tool locks |
| `public/support` | Public Read / Admin Write | Support links & `@venom_zbot` URL |
| `public/whatsapp_automation` | Public Read / Admin Write | WhatsApp bridge config |
| `licenses_public_status/{keyId}` | Key-only Read / Admin Write | License tier, status (`ACTIVE`/`PAUSED`/`REVOKED`), expiry, bound device |
| `license_device_bindings/{keyId}` | Admin Read/Write | Device binding metadata |
| `users/{uid}` | Owner/Admin Read/Write | User profile, plan override, ban status/reason, warning notice |
| `free_voice_usage/{deviceHash}` | Admin Read/Write | Daily free talk-time usage |
| `admin_allowlist/owners/{uid}` | Owner-Only Write | Owner & Backup Owner UIDs + approved `deviceIds` |
| `admin_allowlist/sub_admins/{uid}` | Owner-Only Write | Sub-admin UIDs & granular permissions |
| `admin_allowlist/lockdown_mode` | Owner-Only Write | Boolean `true` freezes all Sub-Admin writes immediately |
| `admin_sessions/{sessionId}` | Admin Read/Write | Active admin device sessions for 1-Tap Force Logout All |
| `admin_audit_logs/{logId}` | Append-Only (`!data.exists()`) | Immutable audit trail (Owner-only retention cleanup) |
