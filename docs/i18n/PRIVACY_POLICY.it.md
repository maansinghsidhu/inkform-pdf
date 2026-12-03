# InkForm — Informativa sulla Privacy

**Ultimo aggiornamento:** 2026-12-02 · **ID pacchetto:** `io.appfactory.inkform`

> **Lingue:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | **Italiano** | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Elaborazione dei Documenti sul Dispositivo Prima di Tutto
La compilazione di PDF, l'acquisizione di firme autografe, la pulizia prospettica di moduli cartacei, l'analisi AcroForm e il rilevamento campi OCR su dispositivo (Tesseract 5 in `foss`, Google ML Kit in `play`) vengono eseguiti **al 100% sul tuo dispositivo**. I tuoi PDF, scansioni, firme e profili identità non lasciano mai il telefono a meno che tu non avvii esplicitamente un'esportazione di backup o la sincronizzazione cloud opzionale.

## 2. Zero Pubblicità e Zero Tracker
InkForm non include **SDK pubblicitari**, **analisi comportamentale** né **librerie di tracciamento di terze parti**. I PDF esportati non presentano mai filigrane promozionali o limiti di pagine.

## 3. Modalità Offline Open Source (Variante `foss`)
La build open source `foss` (distribuita su F-Droid, IzzyOnDroid e GitHub Releases) dichiara **zero permessi `INTERNET`**. I profili di identità sono cifrati a riposo con AES-256-GCM supportato da Android Keystore e i backup JSON portatili vengono salvati esclusivamente in locale (`context.filesDir/backups`).

## 4. Sincronizzazione Cloud Opzionale (Variante `play`)
L'accesso all'account è strettamente facoltativo. Se scegli di accedere con Google (Credential Manager) o Email/Password nella build Google Play, l'autenticazione utilizza il tenant isolato `inkform-pdf-jpsxt` di Firebase Auth e i backup cifrati vengono sincronizzati esclusivamente nel database Cloud Firestore isolato `inkform-pdf`. Puoi uscire con un tocco o eliminare definitivamente il tuo account cloud e i relativi dati in qualsiasi momento da **Impostazioni**.

## 5. Controllo Archiviazione Locale e Portabilità dei Dati
Mantieni il pieno controllo sui tuoi documenti e sul caveau identità in ogni momento:
- Esporta snapshot JSON portatili di profili e area di lavoro direttamente da **Impostazioni**.
- Svuota le cache temporanee di scansione e rendering con un tocco.
- Proteggi firme e timbri ufficiali salvati con la biometria Android.
- Elimina definitivamente il tuo account locale o cloud direttamente dall'app.

## 6. Avviso Legale e di Verifica Documentale
InkForm ti aiuta a compilare, firmare, appiattire e allegare impronte di audit SHA-256 a PDF e moduli cartacei. Salvo espresso accordo tra le parti ai sensi delle leggi applicabili sulla firma elettronica, una firma elettronica o un checksum SHA-256 generato localmente non costituisce autenticazione notarile né certificazione PKI governativa. Verifica sempre i PDF appiattiti prima dell'invio.
