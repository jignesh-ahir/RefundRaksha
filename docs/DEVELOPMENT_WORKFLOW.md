# RefundRaksha — Secure Development & Release Workflow

**Architecture:** Clean Architecture + MVVM (Kotlin, Jetpack Compose, Material 3)  
**Backend (Free Tier):** Firebase Auth (Google Sign-In via Jetpack Credential Manager) + Cloud Firestore (Spark Free Tier) + Private App-Scoped On-Device Evidence Vault + On-Device A4 PDF Engine

---

## 1. Clean Architecture Layering

```text
app/src/main/java/com/example/
├── core/security/
│   ├── InputSanitizer.kt           # XSS/HTML/control-char stripping, ISO date & BigDecimal paise conversion
│   ├── CurrencyAndFileSecurity.kt  # Exact INR paise formatting, magic-byte MIME verification, SHA-256, 5MB cap
│   ├── RateLimiterAndUrlGuard.kt   # Sliding-window action throttling & HTTPS-only official portal allowlist
│   └── FirestoreErrorHandler.kt    # Structured error logging & safe consumer-facing messages
├── domain/model/
│   ├── Models.kt                   # Firestore models (@Keep, @DocumentId, controlled enums) & Grievance Directory
│   ├── ComplaintDraftGenerator.kt  # Factual template v1.0 generator (no hallucinated facts/legal advice)
│   └── ComplaintPdfExporter.kt     # On-device A4 PdfDocument engine with path confinement & FileProvider URI
├── data/
│   ├── AuthManager.kt              # Credential Manager Google Sign-In & NonCancellable sign-out
│   ├── PrivateVaultStorage.kt      # Private internal filesDir vault, canonical path guard, zero storage permissions
│   └── RefundRakshaRepository.kt   # Named Firestore DB repository, fail-fast auth, audit logs, export & erasure
└── ui/
    ├── theme/                      # Editorial Civic Trust palette + bundled Google Fonts
    ├── components/                 # Accessible status badges, cards, notices, empty/error states
    ├── RefundRakshaViewModel.kt    # Uid-keyed ViewModel with two-tier Flow error unwrapping
    └── screens/                    # Auth, Dashboard, Cases, CaseForm, CaseDetail, Reminders, Portals & Privacy
```

---

## 2. Security Controls Mapping (18-Point Checklist)

| # | Control | Implementation in RefundRaksha |
|---|---------|-------------------------------|
| 1 | **Row-Level Security (RLS)** | `firestore.rules` default-deny catch-all (`/{document=**}`) + `/users/{userId}/...` ownership checks on every collection. |
| 2 | **Auth on every route/call** | Root auth gate (`if (user == null) AuthScreen()`) + repository `requireUserId()` + Firestore `request.auth != null`. |
| 3 | **Never trust frontend** | Server-side `firestore.rules` independently validates types, string bounds, paise limits, MIME allowlist, 5 MB file cap, parent existence, immutable fields, and terminal-state locking. |
| 4 | **Rate limiting** | `SecurityRateLimiter` sliding-window throttler on case creation, timeline writes, evidence uploads, and PDF exports. |
| 5 | **Sanitize input & parameterized queries** | `InputSanitizer` strips control chars/HTML tags/traversal sequences; Firestore SDK uses strictly typed parameterized queries. |
| 6 | **Lock down CORS / network** | Native Android client uses direct TLS gRPC/HTTPS to Firebase; no open web API endpoints or wildcard CORS. |
| 7 | **HTTPS everywhere** | `android:usesCleartextTraffic="false"` + `network_security_config.xml` + `UrlSafetyGuard` HTTPS-only allowlist. |
| 8 | **Stop IDOR bugs** | Path-isolated `/users/{userId}/...`, `isValidId()` regex validation, and Alice-vs-Bob isolation tests in `firestore.test.js`. |
| 9 | **Debug mode off in prod** | Release build config disables debuggable flag; `android:allowBackup="false"` blocks unencrypted ADB backup extraction. |
| 10 | **Abuse / bot protection** | No unauthenticated public write forms; every write requires Google Identity attestation + typed `"DELETE"` confirmation on erasure. |
| 11 | **Log security actions** | Append-only redacted `auditLogs` collection records case/evidence/PDF/export actions with zero PII or file contents. |
| 12 | **Private storage isolation** | Evidence files stay inside app-private `filesDir/private_vault/{uid}/{caseId}/` with canonical path checks — zero public URLs. |
| 13 | **Hide admin pages properly** | No client admin backdoor; per spec §2.1, zero blanket-read rules exist in `firestore.rules`. |
| 14 | **Up-to-date minimal packages** | Unused template libraries commented out in `app/build.gradle.kts` to shrink attack surface and APK size. |
| 15 | **Verify file upload types** | `EvidenceFileValidator` inspects magic bytes (`%PDF-`, JPEG, PNG, WebP), rejects disguised HTML/scripts, enforces 5 MB cap, computes SHA-256. |
| 16 | **Security review** | Automated two-user Firestore rules suite (`firestore.test.js`) + JVM unit security tests (`SecurityValidatorsTest.kt`). |
| 17 | **Safe rendering & headers** | Native Jetpack Compose text rendering (zero WebView/HTML injection) + scoped `FileProvider` grants (`FLAG_GRANT_READ_URI_PERMISSION`). |
| 18 | **Webhook / Free-tier posture** | Zero third-party paid APIs or webhooks in MVP; 100% Firebase Spark free tier + free on-device PDF engine. If webhooks are added post-MVP, verify HMAC-SHA256 signatures server-side with constant-time comparison before processing. |

---

## 3. Milestone-by-Milestone Development Workflow

### Stage 0 — Local Setup & Guardrails
1. Verify `google-services.json`, `firebase_applet_config.xml`, and `.gitignore` (ensure `.env`, `debug.keystore`, and `*-debug.log` are ignored).
2. Never commit API secrets or service-account JSON keys to Git.

### Stage 1 — Schema & Row-Level Security First
1. Update `/firebase-blueprint.json` and `/firestore.rules` before adding any new Firestore field or collection.
2. Run the local Firestore emulator rules test suite:
   ```bash
   FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
   ```
3. Confirm two-user isolation (Alice vs. Bob), unauthenticated denials, shadow-update rejections, and terminal-state locks all pass.
4. Deploy verified rules to Firebase before releasing client changes.

### Stage 2 — Domain Logic & Security Unit Tests
1. Implement business logic and validators in `core/security/` and `domain/model/`.
2. Run fast JVM unit tests:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

### Stage 3 — UI, Accessibility & Play Policy Check
1. Build Compose screens using `MaterialTheme.colorScheme` and bundled fonts.
2. Verify zero broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`) — use SAF `OpenDocument` exclusively.
3. Verify `BackHandler`, 48dp touch targets, `contentDescription`, and adaptive `NavigationBar` / `NavigationRail`.

### Stage 4 — Build & Pre-Release Security Gate
1. Compile and package:
   ```bash
   ./gradlew :app:compileDebugKotlin
   ./gradlew :app:assembleRelease
   ```
2. Complete manual QA with two real Google accounts:
   - Account A creates case, adds timeline, uploads PDF/image evidence, schedules reminder, exports A4 PDF, exports JSON backup.
   - Verify Account B sees zero records from Account A.
   - Verify Account A "Delete Data" erases all Firestore records and local vault files cleanly.
3. Publish Privacy Policy URL and complete Google Play Data Safety & Account Deletion declarations before Play Console submission.
