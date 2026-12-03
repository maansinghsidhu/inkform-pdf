# InkForm — Compila e Firma PDF e Moduli Cartacei Offline

**Compila, firma e rileva automaticamente i campi di PDF o moduli cartacei al 100% offline — zero filigrane, zero pubblicità, zero account obbligatori.**

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9335)-1D3557?style=flat-square)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20%2B%20M3-2B5B4E?style=flat-square)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-B5832A?style=flat-square)](../../app/src/foss)

> Progettato con un'identità Material 3 calma **Scrivania da Disegno e Inchiostro Stilografico** (*Folio Pergamena Calda* in modalità chiara, *Ardesia da Disegno e Lampada in Ottone* in modalità scura), InkForm si apre direttamente sui tuoi documenti senza alcuna schermata di login obbligatoria. Vedi [docs/DESIGN_IDENTITY.md](../DESIGN_IDENTITY.md).

---

## Riepilogo Gratis vs. Pro

InkForm integra un `EntitlementRepository` unificato (`BuildConfig.BILLING_ENABLED = false`) con una vista comparativa **Piani InkForm** e un selettore **Opzioni Sviluppatore e Anteprima** nelle Impostazioni per testare entrambi i livelli offline.

| Funzionalità | Piano Gratis | Piano Pro |
| :--- | :--- | :--- |
| **Studio PDF & Moduli Tocca-e-Compila** | Testo, segni di spunta (`✓`), croci (`✕`), date, iniziali | Tutto il piano Gratis |
| **Taccuino Firma Stilografica** | Tratti Bézier sensibili alla velocità, 3 calamai, cursore pennino | Tutto di Gratis + Blocco biometrico |
| **Scanner Moduli Cartacei** | Acquisizione CameraX + Pulizia Pergamena / B/N Alto Contrasto / Originale | Tutto di Gratis |
| **Profili Identità (AES-256-GCM)** | 1 profilo locale cifrato | Profili illimitati Personali, Aziendali e Famiglia |
| **Visione IA Locale dei Campi** | Banco demo interattivo (3 modelli) | Rilevamento live di linee, caselle & AcroForm + autocompilazione in 1 tocco |
| **Timbri, Lotti & Audit** | Esportazione PDF pulita senza filigrane | Timbri ufficiali aziendali, pacchetti batch e sigilli SHA-256 |

---

## Garanzia di Privacy

| Garanzia | Build FOSS (`foss`) | Build Play (`play`) |
| :--- | :--- | :--- |
| **Compilazione, Firma e Scansione** | 100% sul dispositivo / Offline | 100% sul dispositivo / Offline |
| **Pubblicità e Tracker** | Nessuno (Zero) | Nessuno (Zero) |
| **Filigrane o limiti di pagine** | Nessuno (Zero) | Nessuno (Zero) |
| **Permesso `INTERNET`** | Non richiesto | Solo per sincronizzazione o diagnostica opzionale |
| **Google Play Services / Firebase** | Totalmente escluso in compilazione | Isolato in `src/play/` (opzionale) |
| **Controllo ed Eliminazione Account** | Non necessario (100% locale) | Google + Email opzionali; uscita in 1 tocco ed eliminazione in 2 fasi |
| **Cifratura Profili** | AES-256-GCM (`AndroidKeyStore`) | AES-256-GCM (`AndroidKeyStore`) |

---

## Architettura Doppia (`foss` vs `play`)

Modelli di dominio, persistenza Room, `ProfileCryptoEngine` AES-256-GCM, `AcroFormParser`, `FormGeometryDetector`, `PaperFormImageProcessor`, `BezierSignatureSmoother`, `AuditDigest` e UI Compose risiedono in `app/src/main/`:

- **`FormOcrEngine`**:
  - `foss`: Tesseract 5 open source Apache-2.0 (`tesseract4android`) + rilevamento geometrico in Kotlin puro.
  - `play`: Google ML Kit Text Recognition v2 (`com.google.mlkit:text-recognition`).
- **`AccountAuthRepository` & `CloudBackupRepository`**:
  - `foss`: Cassaforte locale offline ed esportazione JSON portatile (`context.filesDir/backups`) senza chiamate di rete.
  - `play`: Credential Manager (Accesso Google) + Firebase Auth opzionale (tenant `inkform-pdf-jpsxt`) + backup cifrato Firestore (`inkform-pdf`), Remote Config e Crashlytics.
- **Superfici Android Native**:
  - Visualizzatore PDF predefinito e destinazione di condivisione (`ACTION_VIEW`, `ACTION_SEND`, `ACTION_SEND_MULTIPLE`).
  - Scorciatoie app (`Scansiona e Firma`, `Firma Ultimo PDF`, `Profili`).
  - Widget Glance su schermata Home (`InkFormGlanceWidget`).

---

## Compilazione dai Sorgenti

Richiede JDK 17 e Android SDK 35 (`compileSdk = 35`, `minSdk = 26`):

```bash
./gradlew assembleFossDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest
```

---

## Privacy, Supporto e Licenza

- **Repository e Supporto**: [https://github.com/maansinghsidhu/inkform-pdf](https://github.com/maansinghsidhu/inkform-pdf)
- **Informativa sulla Privacy**: Vedi [PRIVACY_POLICY.it.md](PRIVACY_POLICY.it.md).
- **Codice Sorgente**: Rilasciato sotto [Apache License 2.0](../../LICENSE).
