# InkForm — Datenschutzerklärung

**Stand:** 2026-12-02 · **Paket-ID:** `io.appfactory.inkform`

> **Sprachen:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | **Deutsch** | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Dokumentenverarbeitung Lokal Zuerst
PDF-Ausfüllung, handschriftliche Signaturerfassung, Perspektivkorrektur für Papierformulare, AcroForm-Analyse und lokale OCR-Felderkennung (Tesseract 5 in `foss`, Google ML Kit in `play`) laufen **zu 100 % auf Ihrem Gerät**. Ihre PDFs, Scans, Signaturen und Identitätsprofile verlassen das Gerät nur, wenn Sie ausdrücklich einen Backup-Export oder eine optionale Cloud-Synchronisierung starten.

## 2. Keine Werbung & Keine Tracker
InkForm enthält **keine Werbe-SDKs**, **keine Verhaltensanalyse** und **keine Tracking-Bibliotheken Dritter**. Exportierte PDFs enthalten niemals Werbe-Wasserzeichen oder Seitenlimits.

## 3. Open-Source-Offline-Modus (`foss`-Variante)
Der Open-Source-Build `foss` (über F-Droid, IzzyOnDroid und GitHub Releases verteilt) fordert **keine `INTERNET`-Berechtigung** an. Identitätsprofile werden ruhend mit AES-256-GCM über den Android Keystore verschlüsselt, und portable JSON-Backups werden ausschließlich lokal gespeichert (`context.filesDir/backups`).

## 4. Optionale Cloud-Synchronisierung (`play`-Variante)
Die Anmeldung ist strikt freiwillig. Wenn Sie sich im Google-Play-Build per Google (Credential Manager) oder E-Mail/Passwort anmelden, erfolgt die Authentifizierung über den isolierten Firebase-Auth-Mandanten `inkform-pdf-jpsxt` und verschlüsselte Backups werden nur in der isolierten Cloud-Firestore-Datenbank `inkform-pdf` gespeichert. Sie können sich jederzeit mit einem Tippen abmelden oder Ihr Cloud-Konto samt synchronisierter Daten in den **Einstellungen** dauerhaft löschen.

## 5. Lokale Speicherkontrolle & Datenportabilität
Sie behalten jederzeit die volle Kontrolle über Ihre Dokumente und Ihren Identitätstresor:
- Exportieren Sie portable JSON-Snapshots von Profilen und Arbeitsbereichen direkt über **Einstellungen**.
- Löschen Sie temporäre Scan- und Render-Caches mit einem Tippen.
- Schützen Sie gespeicherte Signaturen und Stempel mit Android-Biometrie.
- Löschen Sie Ihr lokales oder Cloud-Konto direkt in der App dauerhaft.

## 6. Rechtlicher Hinweis zur Dokumentenprüfung
InkForm unterstützt Sie beim Ausfüllen, Signieren, Reduzieren (Flattening) und Anhängen von SHA-256-Prüfsummen an PDF- und Papierformulare. Sofern vom Empfänger nach geltendem Signaturrecht nicht ausdrücklich anerkannt, ersetzt eine lokal erzeugte elektronische Signatur oder SHA-256-Prüfsumme keine notarielle Beglaubigung oder staatliche PKI-Zertifizierung. Prüfen Sie exportierte PDFs stets vor dem Versand.
