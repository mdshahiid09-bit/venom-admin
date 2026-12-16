# Venom Command (`com.venomai.admin`) — Architecture & Security Specification

## 1. Standalone Isolation & Zero-Cost Backend
- **Package:** `com.venomai.admin` (separate repo `mdshahiid09-bit/venom-admin`, strictly isolated from public user app `com.venomai.free`).
- **Backend:** Firebase Realtime Database Spark Free (`venom-ai-pro`, ₹0/month) + Render Free (`@venom_zbot`).
- **Zero Fake/Dummy Policy:** Every metric, user row, license key, and toggle reads and writes real Firebase RTDB paths. Empty nodes render honest `0` or empty states.

## 2. Phase 1 Modules Implemented
1. **Security & Auth Layer (`com.venomai.admin.security`, `com.venomai.admin.auth`):**
   - Android Keystore AES-256 `EncryptedSharedPreferences` (`AdminSecureVault`).
   - Salted SHA-256 PIN lock + 5-attempt brute-force 15-minute cooldown (`PinLockEngine`).
   - Background/Idle Auto-Lock (`Instant`, `2 min`, `5 min`).
   - `FLAG_SECURE` runtime toggle on `MainActivity`.
   - Root/Tamper/Debuggable detector + Android Device-ID helper (`DeviceIntegrityGuard`).
   - Sensitive data masker with 1-tap Reveal and 10-second auto-hide (`SensitiveMasker`).
   - Strict HTTPS-only `network_security_config.xml` (cleartext & user proxy CAs blocked).
   - Firebase Auth + Credential Manager Google Sign-In (`AdminAuthManager`), auto-activated when `app/google-services.json` is added.
2. **Real-Time RTDB Data Layer (`com.venomai.admin.data`):**
   - Canonical `FirebaseRtdbPaths` matching `venom-ai-pro`.
   - Lazy-load per-screen listeners (`attachUsersListener` / `attachLicensesListener` / `detachAll`).
   - Live connection state pill (`RTDB LIVE` / `SYNCING` / `OFFLINE`) with measured latency.
   - Immutable append-only audit logging (`admin_audit_logs`).
3. **Obsidian-Neon Modular UI (`com.venomai.admin.ui`):**
   - Bottom Navigation Bar (5 tabs) + `ModalNavigationDrawer` Slider Menu (all 20 Blueprint Screens indexed) + Global Omni-Search.
   - Nested Mini-Cards ("Cards ke andar Mini Cards") with zero `...` ellipsis truncation.
   - 100% crisp SVG / Android Vector Drawable icons (zero decorative emojis, zero raster icons).
   - 4 live Neon Accent Themes (`Obsidian Cyan`, `Cyber Purple`, `Emerald Matrix`, `Stealth Gold`).
