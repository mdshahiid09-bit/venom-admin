# Venom Command (`com.venomai.admin`) — Phase 1 Testing Checklist

## Automated Unit Tests (CI / Local)
- [ ] `PinLockEngineTest`: Salted hash verification, 5-try brute-force 15m lockout, auto-lock timeout evaluation.
- [ ] `SensitiveMaskerTest`: Email, API Key, and 12-digit UTR masking.
- [ ] `LicenseKeyGeneratorTest`: `VNM-XXXX-XXXX-XXXX` format, zero-collision set check, bulk generation bounds (1..50).
- [ ] `FirebaseRtdbPathsTest`: Canonical path sanitization and exact `venom-ai-pro` URL check.

## Device & Live Firebase Verification (After Adding `google-services.json`)
- [ ] Extract SHA-1 & SHA-256 in Termux via `bash scripts/print_fingerprints.sh` and register `com.venomai.admin` in Firebase Console.
- [ ] Paste `docs/FIREBASE_SPARK_SECURITY_RULES.json` in Firebase RTDB Rules and add Owner UID under `admin_allowlist/owners/{uid} = true`.
- [ ] Verify Google Sign-In succeeds for Owner Gmail and rejects non-Owner accounts.
- [ ] Verify Biometric + PIN unlock, 5-try lockout cooldown, `FLAG_SECURE` screenshot block, and background auto-lock.
- [ ] Verify Users & Devices Manager: Search, Masked Email 10s Reveal, Ban/Unban with 2-step confirm, Plan Override, Quota Reset.
- [ ] Verify License Key Vault: Single & Bulk key generation, 1-Tap Copy template, Device Unbind, `+30d` Extend, Pause/Freeze, 2-Step Revoke.
- [ ] Verify Bottom Navigation Bar (5 tabs), Drawer Slider Menu, Nested Mini-Cards, 4 Accent Themes, and 100% SVG Vector Icons (zero emojis, zero `...` ellipsis).
