# InkForm — PDF- & Papierformulare Offline Ausfüllen und Unterschreiben

**PDFs und Papierformulare zu 100 % offline ausfüllen, unterschreiben und Felder automatisch erkennen — ohne Wasserzeichen, ohne Werbung, ohne Kontozwang.**

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9335)-1D3557?style=flat-square)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20%2B%20M3-2B5B4E?style=flat-square)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-B5832A?style=flat-square)](../../app/src/foss)

> Gestaltet in einer ruhigen **Zeichentisch-&-Füllfederhalter-Ästhetik** mit Material 3 (*Warmes Velin-Folio* im hellen Modus, *Zeichenschiefer & Messinglampe* im dunklen Modus), öffnet InkForm direkt in Ihren Dokumenten ohne Anmeldeschranke. Siehe [docs/DESIGN_IDENTITY.md](../DESIGN_IDENTITY.md).

---

## Kostenlos vs. Pro im Überblick

InkForm enthält ein einheitliches `EntitlementRepository` (`BuildConfig.BILLING_ENABLED = false`) mit einem **InkForm-Tarifvergleich** und einem **Entwickler- & Vorschau-Schalter** in den Einstellungen, sodass beide Stufen offline getestet werden können.

| Funktion | Kostenlos | Pro-Stufe |
| :--- | :--- | :--- |
| **Tippen-zum-Ausfüllen PDF-Studio** | Text, Häkchen (`✓`), Kreuze (`✕`), Daten, Initialen | Alles aus Kostenlos |
| **Füllfederhalter-Signaturfeld** | Geschwindigkeitsabhängige Bézier-Linien, 3 Tinten, Federregler | Alles aus Kostenlos + Biometrische Sperre |
| **Papierformular-Scanner** | CameraX-Aufnahme + Velin-Bereinigung / S/W-Kontrast / Original | Alles aus Kostenlos |
| **Identitätsprofile (AES-256-GCM)** | 1 verschlüsseltes lokales Profil | Unbegrenzte Privat-, Firmen- & Familienprofile |
| **Lokale KI-Felderkennung** | Interaktive Demo-Werkbank (3 Vorlagen) | Live-Erkennung von Linien, Kästchen & AcroForm + 1-Tipp-Autofill |
| **Stempel, Stapel & Audit** | Sauberer PDF-Export ohne Wasserzeichen | Offizielle Firmenstempel, Stapel-Pakete & SHA-256-Prüfsiegel |

---

## Datenschutzgarantie

| Garantie | FOSS-Build (`foss`) | Play-Build (`play`) |
| :--- | :--- | :--- |
| **Ausfüllen, Signieren & Scannen** | 100 % auf dem Gerät / Offline | 100 % auf dem Gerät / Offline |
| **Werbung & Tracker** | Keine (Null) | Keine (Null) |
| **Wasserzeichen oder Seitenlimits** | Keine (Null) | Keine (Null) |
| **`INTERNET`-Berechtigung** | Nicht angefordert | Nur für optionale Synchronisierung / Diagnose |
| **Google Play Services / Firebase** | Beim Kompilieren vollständig ausgeschlossen | Strikt unter `src/play/` isoliert (Opt-in) |
| **Kontokontrolle & Löschung** | Nicht erforderlich (100 % lokal) | Optionale Google-/E-Mail-Anmeldung; 1-Tipp-Abmeldung & 2-Stufen-Löschung |
| **Profilverschlüsselung** | AES-256-GCM (`AndroidKeyStore`) | AES-256-GCM (`AndroidKeyStore`) |

---

## Dual-Flavor-Architektur (`foss` vs `play`)

Alle Domänenmodelle, Room-Persistenz, `ProfileCryptoEngine` (AES-256-GCM), `AcroFormParser`, `FormGeometryDetector`, `PaperFormImageProcessor`, `BezierSignatureSmoother`, `AuditDigest` und Compose-UI befinden sich in `app/src/main/`:

- **`FormOcrEngine`**:
  - `foss`: Open-Source Tesseract 5 Apache-2.0 (`tesseract4android`) + reine Kotlin-Geometrieerkennung.
  - `play`: Google ML Kit Text Recognition v2 (`com.google.mlkit:text-recognition`).
- **`AccountAuthRepository` & `CloudBackupRepository`**:
  - `foss`: Lokaler Offline-Tresor & portabler JSON-Export (`context.filesDir/backups`) ohne Netzwerkzugriffe.
  - `play`: Credential Manager (Google-Anmeldung) + optionales Firebase Auth (`inkform-pdf-jpsxt`) + verschlüsseltes Firestore-Backup (`inkform-pdf`), Remote Config & Crashlytics.
- **Native Android-Integrationen**:
  - Standard-PDF-Viewer & Teilen-Ziel (`ACTION_VIEW`, `ACTION_SEND`, `ACTION_SEND_MULTIPLE`).
  - App-Verknüpfungen (`Scannen & Signieren`, `Letztes PDF signieren`, `Profile`).
  - Glance-Startbildschirm-Widget (`InkFormGlanceWidget`).

---

## Aus dem Quellcode bauen

Erfordert JDK 17 und Android SDK 35 (`compileSdk = 35`, `minSdk = 26`):

```bash
./gradlew assembleFossDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest
```

---

## Datenschutz, Support & Lizenz

- **Repository & Support**: [https://github.com/maansinghsidhu/inkform-pdf](https://github.com/maansinghsidhu/inkform-pdf)
- **Datenschutzerklärung**: Siehe [PRIVACY_POLICY.de.md](PRIVACY_POLICY.de.md).
- **Quellcode**: Lizenziert unter der [Apache License 2.0](../../LICENSE).
