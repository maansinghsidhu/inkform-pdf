# InkForm — Privacy Policy

**Last Updated:** 2026-12-02 · **Package IDs:** `com.inkformpdf` (Google Play) · `io.appfactory.inkform` (FOSS)

> **Languages:** English | [Español](docs/i18n/PRIVACY_POLICY.es.md) | [Português (Brasil)](docs/i18n/PRIVACY_POLICY.pt-BR.md) | [Français](docs/i18n/PRIVACY_POLICY.fr.md) | [Deutsch](docs/i18n/PRIVACY_POLICY.de.md) | [Italiano](docs/i18n/PRIVACY_POLICY.it.md) | [日本語](docs/i18n/PRIVACY_POLICY.ja.md) | [한국어](docs/i18n/PRIVACY_POLICY.ko.md) | [简体中文](docs/i18n/PRIVACY_POLICY.zh-CN.md) | [हिन्दी](docs/i18n/PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](docs/i18n/PRIVACY_POLICY.id.md) | [Türkçe](docs/i18n/PRIVACY_POLICY.tr.md) | [العربية](docs/i18n/PRIVACY_POLICY.ar.md)

## 1. On-Device Document Processing First
PDF filling, handwritten signature capture, paper-form perspective cleanup, AcroForm parsing, and on-device OCR field detection (Tesseract5 in `foss`, Google ML Kit Text Recognition in `play`) run **100% on your device**. Your PDFs, paper scans, signatures, and identity profiles never leave your device unless you explicitly initiate a backup export or optional cloud sync.

## 2. Zero Ads & Zero Trackers
InkForm contains **no advertising SDKs**, **no behavioral analytics**, and **no third-party tracking libraries**. Exported PDFs never carry promotional watermarks or page caps.

## 3. Open-Source Offline Mode (`foss` Flavor)
The open-source `foss` build (distributed on F-Droid, IzzyOnDroid, and GitHub Releases) declares **zero `INTERNET` permission**. Identity profiles are encrypted at rest with AES-256-GCM backed by Android Keystore, and portable JSON backups are written solely to local device storage (`context.filesDir/backups`).

## 4. Optional Cloud Sync & Diagnostics (`play` Flavor)
Account sign-in is strictly optional. If you choose to sign in with Google (Credential Manager) or Email/Password in the Google Play build, authentication uses the isolated `inkform-pdf-jpsxt` Firebase Auth tenant and workspace backups (protected in transit via TLS and encrypted at rest by Google Cloud Firestore) sync only to the isolated `inkform-pdf` named Cloud Firestore database. The `play` flavor may also use Firebase Crashlytics (non-fatal crash diagnostics) and Firebase Remote Config for feature/config delivery. You can log out with one tap or permanently delete your cloud account and synced data anytime from **Settings** (with two-step re-authentication) or via our [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#inkform-pdf). See also the unified [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#inkform-pdf).

## 5. Local Storage Control & Data Portability
You retain full control over your documents and identity vault at all times:
- Export encrypted/portable profile and workspace snapshots as JSON directly from **Settings**.
- Clear temporary scan and render caches with one tap.
- Lock saved signatures and official stamps behind Android Biometrics (fingerprint/face/device credential).
- Permanently delete your local or cloud account directly inside the app.

## 6. Legal & Document Verification Notice
InkForm helps you fill, sign, flatten, and attach SHA-256 audit digests to PDF and paper forms. Unless expressly agreed by the receiving party under applicable electronic-signature laws, an electronic signature or SHA-256 checksum generated locally does not constitute notarization or government-issued cryptographic PKI certification. Always review flattened PDFs before submission.
