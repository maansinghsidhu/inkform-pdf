# InkForm — Offline PDF & Paper Form Fill & Sign

![InkForm Feature Graphic](fastlane/metadata/android/en-US/images/featureGraphic.png)

<!-- SCREENSHOTS:START -->
## Screenshots

| Screen 1 | Screen 2 | Screen 3 | Screen 4 |
| :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="210" alt="inkform-pdf screenshot 1" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="210" alt="inkform-pdf screenshot 2" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="210" alt="inkform-pdf screenshot 3" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="210" alt="inkform-pdf screenshot 4" /> |
<!-- SCREENSHOTS:END -->

**Fill, sign, and auto-detect PDF or paper forms 100% offline — zero watermarks, zero ads, zero mandatory accounts.**

- **Website & App Page**: [InkForm on Northfield Software](https://maansinghsidhu.github.io/northfield-software-ltd/apps/inkform-pdf.html)
- **Download FOSS APK**: [GitHub Releases](https://github.com/maansinghsidhu/inkform-pdf/releases)

> **Languages:** English | [Español](docs/i18n/README.es.md) | [Português (Brasil)](docs/i18n/README.pt-BR.md) | [Français](docs/i18n/README.fr.md) | [Deutsch](docs/i18n/README.de.md) | [Italiano](docs/i18n/README.it.md) | [日本語](docs/i18n/README.ja.md) | [한국어](docs/i18n/README.ko.md) | [简体中文](docs/i18n/README.zh-CN.md) | [हिन्दी](docs/i18n/README.hi.md) | [Bahasa Indonesia](docs/i18n/README.id.md) | [Türkçe](docs/i18n/README.tr.md) | [العربية](docs/i18n/README.ar.md)

[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9335)-1D3557?style=flat-square)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20%2B%20M3-2B5B4E?style=flat-square)](app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-B5832A?style=flat-square)](app/src/foss)

> Designed with a calm **Drafting Desk & Fountain Ink** Material 3 identity (*Warm Vellum Folio* in light mode, *Drafting Slate & Brass Lamp* in dark mode), InkForm opens straight into your documents with zero login wall. See [docs/DESIGN_IDENTITY.md](docs/DESIGN_IDENTITY.md).

---

## Free vs. Pro Summary

InkForm ships a unified `EntitlementRepository` (`BuildConfig.BILLING_ENABLED = false`) with a dedicated **InkForm Plans** comparison view and a collapsible **Developer & Preview Options** switch in Settings so both tiers are testable offline before Play Billing launches.

| Capability | Free Tier | Pro Tier |
| :--- | :--- | :--- |
| **Tap-to-Fill PDF & Form Studio** | Text, checkmarks (`✓`), crosses (`✕`), dates, initials | Everything in Free |
| **Fountain-Pen Signature Pad** | Velocity-sensitive Bézier strokes, 3 ink wells, nib slider | Everything in Free + Biometric Vault lock |
| **Paper Form Scanner** | CameraX capture + Vellum Clean / High-Contrast B&W / Original | Everything in Free |
| **Identity Profiles (AES-256-GCM)** | 1 encrypted local profile | Unlimited Personal, Business & Family profiles |
| **On-Device AI Auto-Field Vision** | Interactive Demo Form Bench (3 templates) | Live blank underline/box/checkbox/AcroForm detection & 1-tap auto-fill |
| **Stamps, Batch & Audit** | Clean, zero-watermark PDF export | Official Company Stamps, multi-document Batch Packets & SHA-256 Audit Seals |

---

## Privacy Guarantee

| Guarantee | FOSS Build (`foss`) | Play Build (`play`) |
| :--- | :--- | :--- |
| **Core Fill, Sign & Scan** | 100% On-Device / Offline | 100% On-Device / Offline |
| **Ads & Behavioral Trackers** | None (Zero) | None (Zero) |
| **Watermarks or Page Caps** | None (Zero) | None (Zero) |
| **`INTERNET` Permission** | Not requested | Used only for optional user-initiated sync/diagnostics |
| **Google Play Services / Firebase** | Completely excluded at compile time | Strictly isolated under `src/play/` (opt-in only) |
| **Account Control & Deletion** | Not needed (100% local) | Optional Google + Email Sign-In; one-tap Log Out & two-step permanent Account + Cloud Data Deletion |
| **Profile Encryption at Rest** | AES-256-GCM (`AndroidKeyStore`) | AES-256-GCM (`AndroidKeyStore`) |

---

## Dual-Flavor Architecture (`foss` vs `play`)

All core domain models, Room persistence, AES-256-GCM `ProfileCryptoEngine`, `AcroFormParser`, `FormGeometryDetector`, `PaperFormImageProcessor`, `BezierSignatureSmoother`, `AuditDigest`, and Compose UI live in `app/src/main/`. Distribution-specific implementations sit behind clean interfaces:

- **`FormOcrEngine`**:
  - `foss`: Open-source Apache-2.0 Tesseract 5 (`tesseract4android`) + pure-Kotlin geometric underline/box/checkbox detection.
  - `play`: Bundled Google ML Kit Text Recognition v2 (`com.google.mlkit:text-recognition`).
- **`AccountAuthRepository` & `CloudBackupRepository`**:
  - `foss`: Offline local vault & portable JSON snapshot export (`context.filesDir/backups`) with zero network calls.
  - `play`: Optional Android Credential Manager (Google Sign-In) + Email/Password Firebase Auth (strictly isolated to tenant `inkform-pdf-jpsxt`) + encrypted cloud backup sync (strictly isolated to Named Firestore Database `inkform-pdf`), Remote Config, Crashlytics, and two-step re-auth + data deletion. Falls back cleanly to Local Preview when `app/src/play/google-services.json` is not provisioned.
- **Native Android Surfaces**:
  - Default PDF viewer & Share Target (`ACTION_VIEW`, `ACTION_SEND`, `ACTION_SEND_MULTIPLE` for `application/pdf` and `image/*`)
  - Pinned App Shortcuts (`Snap & Sign`, `Sign Last PDF`, `Profiles`)
  - Jetpack Glance Home-Screen Widget (`InkFormGlanceWidget`)

---

## Build From Source

Requires JDK 17 and Android SDK Platform 35 (`compileSdk = 35`, `minSdk = 26`).

```bash
# Build the 100% open-source FOSS debug APK (zero Play Services / zero trackers)
./gradlew assembleFossDebug

# Run JVM unit tests (both FOSS & Play isolation suites) + Spotless ktlint + Detekt + Android Lint
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest
```

For reproducible release builds, `dependenciesInfo` is disabled in `app/build.gradle.kts` (`includeInApk = false`, `includeInBundle = false`):

```bash
./gradlew assembleFossRelease
```

---

## Privacy, Support & License

- **Repo & Support**: [https://github.com/maansinghsidhu/inkform-pdf](https://github.com/maansinghsidhu/inkform-pdf)
- **In-App Legal & Account Controls**: Settings includes Privacy Policy, Terms of Service, Open-Source Licenses, Clear Temporary Cache, Log Out, and permanent Delete Account (Play build).
- **App Source Code**: Licensed under the [Apache License 2.0](LICENSE).
- **OCR Language Data**: `app/src/foss/assets/tessdata/eng.traineddata` is Apache-2.0 (`tesseract-ocr/tessdata_fast`).
- **Bundled Typography**: `Newsreader`, `Plus Jakarta Sans`, and `JetBrains Mono` in `app/src/main/res/font/` are licensed under the SIL Open Font License (OFL 1.1).
- **FOSS Manifest Permissions**: `INTERNET` is never requested in `foss`. `ACCESS_NETWORK_STATE` appears only as a transitive WorkManager requirement from `androidx.glance:glance-appwidget`.

