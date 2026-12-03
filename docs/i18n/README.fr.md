# InkForm — Remplir et Signer des Formulaires PDF & Papier Hors Ligne

**Remplissez, signez et détectez automatiquement des formulaires PDF ou papier 100 % hors ligne — sans filigrane, sans publicité et sans compte obligatoire.**

> **Langues :** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9335)-1D3557?style=flat-square)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20%2B%20M3-2B5B4E?style=flat-square)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-B5832A?style=flat-square)](../../app/src/foss)

> Conçu avec une identité Material 3 apaisante **Table à Dessin & Encre de Plume** (*Folio Vélin Chaud* en mode clair, *Ardoise de Dessin & Lampe en Laiton* en mode sombre), InkForm ouvre directement vos documents sans écran de connexion obligatoire. Voir [docs/DESIGN_IDENTITY.md](../DESIGN_IDENTITY.md).

---

## Résumé Gratuit vs. Pro

InkForm inclut un `EntitlementRepository` unifié (`BuildConfig.BILLING_ENABLED = false`) avec une vue comparative des **Offres InkForm** et un sélecteur **Options Développeur et Aperçu** dans les Paramètres pour tester les deux niveaux hors ligne.

| Capacité | Offre Gratuite | Offre Pro |
| :--- | :--- | :--- |
| **Studio PDF & Formulaires au Doigt** | Texte, coches (`✓`), croix (`✕`), dates, initiales | Tout l'essentiel de Gratuit |
| **Pad de Signature Plume** | Tracés Bézier sensibles à la vitesse, 3 encriers, curseur de plume | Tout de Gratuit + Verrouillage biométrique |
| **Scanner de Formulaires Papier** | Capture CameraX + Vélin Propre / N&B Contraste Élevé / Original | Tout de Gratuit |
| **Profils d'Identité (AES-256-GCM)** | 1 profil local chiffré | Profils illimités Personnel, Pro & Famille |
| **Vision IA Locale des Champs** | Banc de démonstration interactif (3 modèles) | Détection en direct des lignes, cases & AcroForm + remplissage en 1 geste |
| **Tampons, Lots & Audit** | Export PDF propre sans filigrane | Tampons officiels d'entreprise, dossiers en lot et sceaux SHA-256 |

---

## Garantie de Confidentialité

| Garantie | Version FOSS (`foss`) | Version Play (`play`) |
| :--- | :--- | :--- |
| **Remplissage, Signature & Scan** | 100 % sur l'appareil / Hors ligne | 100 % sur l'appareil / Hors ligne |
| **Publicités & Traceurs** | Aucun (Zéro) | Aucun (Zéro) |
| **Filigranes ou limite de pages** | Aucun (Zéro) | Aucun (Zéro) |
| **Permission `INTERNET`** | Non demandée | Uniquement pour synchronisation ou diagnostics optionnels |
| **Google Play Services / Firebase** | Totalement exclu à la compilation | Strictement isolé dans `src/play/` (optionnel) |
| **Contrôle & Suppression de Compte** | Inutile (100 % local) | Google + E-mail optionnels ; déconnexion en 1 clic et suppression définitive en 2 étapes |
| **Chiffrement des Profils** | AES-256-GCM (`AndroidKeyStore`) | AES-256-GCM (`AndroidKeyStore`) |

---

## Architecture Double (`foss` vs `play`)

Les modèles de domaine, Room, `ProfileCryptoEngine` AES-256-GCM, `AcroFormParser`, `FormGeometryDetector`, `PaperFormImageProcessor`, `BezierSignatureSmoother`, `AuditDigest` et l'interface Compose se trouvent dans `app/src/main/` :

- **`FormOcrEngine`** :
  - `foss` : Tesseract 5 open source Apache-2.0 (`tesseract4android`) + détection géométrique en Kotlin pur.
  - `play` : Google ML Kit Text Recognition v2 (`com.google.mlkit:text-recognition`).
- **`AccountAuthRepository` & `CloudBackupRepository`** :
  - `foss` : Coffre local hors ligne et export JSON portable (`context.filesDir/backups`) sans aucun appel réseau.
  - `play` : Credential Manager (Connexion Google) + Firebase Auth optionnel (locataire `inkform-pdf-jpsxt`) + sauvegarde chiffrée Firestore (`inkform-pdf`), Remote Config et Crashlytics.
- **Intégrations Android Natives** :
  - Visionneuse PDF par défaut et cible de partage (`ACTION_VIEW`, `ACTION_SEND`, `ACTION_SEND_MULTIPLE`).
  - Raccourcis d'application (`Scanner et Signer`, `Signer Dernier PDF`, `Profils`).
  - Widget d'écran d'accueil Glance (`InkFormGlanceWidget`).

---

## Compiler depuis les Sources

Requiert JDK 17 et Android SDK 35 (`compileSdk = 35`, `minSdk = 26`) :

```bash
./gradlew assembleFossDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest
```

---

## Confidentialité, Support et Licence

- **Dépôt et Support** : [https://github.com/maansinghsidhu/inkform-pdf](https://github.com/maansinghsidhu/inkform-pdf)
- **Politique de Confidentialité** : Voir [PRIVACY_POLICY.fr.md](PRIVACY_POLICY.fr.md).
- **Code Source** : Sous licence [Apache License 2.0](../../LICENSE).
