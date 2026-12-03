# InkForm — Politique de Confidentialité

**Dernière mise à jour :** 2026-12-02 · **ID du paquet :** `io.appfactory.inkform`

> **Langues :** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | **Français** | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Traitement des Documents sur l'Appareil en Priorité
Le remplissage de PDF, la capture de signature manuscrite, le redressement de formulaires papier, l'analyse AcroForm et la détection OCR locale (Tesseract 5 dans `foss`, Google ML Kit dans `play`) s'exécutent **100 % sur votre appareil**. Vos PDF, numérisations, signatures et profils d'identité ne quittent jamais votre téléphone, sauf si vous lancez explicitement une sauvegarde ou une synchronisation cloud optionnelle.

## 2. Zéro Publicité et Zéro Traceur
InkForm ne contient **aucun SDK publicitaire**, **aucune analyse comportementale** et **aucune bibliothèque de suivi tierce**. Les PDF exportés ne comportent jamais de filigrane publicitaire ni de limite de pages.

## 3. Mode Hors Ligne Open Source (Variante `foss`)
La version open source `foss` (distribuée sur F-Droid, IzzyOnDroid et GitHub Releases) ne déclare **aucune permission `INTERNET`**. Les profils d'identité sont chiffrés au repos avec AES-256-GCM via Android Keystore, et les sauvegardes JSON portables sont enregistrées uniquement en local (`context.filesDir/backups`).

## 4. Synchronisation Cloud Optionnelle (Variante `play`)
La connexion est strictement facultative. Si vous choisissez de vous connecter via Google (Credential Manager) ou e-mail/mot de passe dans la version Google Play, l'authentification passe par le locataire isolé `inkform-pdf-jpsxt` de Firebase Auth et vos sauvegardes chiffrées sont stockées uniquement dans la base Cloud Firestore isolée `inkform-pdf`. Vous pouvez vous déconnecter en un geste ou supprimer définitivement votre compte cloud et vos données à tout moment depuis **Paramètres**.

## 5. Contrôle du Stockage Local et Portabilité
Vous gardez un contrôle total sur vos documents et votre coffre d'identité :
- Exportez des sauvegardes JSON portables de vos profils et de l'espace de travail depuis **Paramètres**.
- Effacez les caches temporaires de numérisation et de rendu en un clic.
- Verrouillez vos signatures et tampons officiels derrière la biométrie Android.
- Supprimez définitivement votre compte local ou cloud directement depuis l'application.

## 6. Avis Juridique et Vérification des Documents
InkForm vous aide à remplir, signer, aplatir et joindre des empreintes d'audit SHA-256 à vos formulaires PDF et papier. Sauf accord explicite du destinataire conformément aux lois applicables sur la signature électronique, une signature ou somme SHA-256 générée localement ne remplace pas un acte notarié ni un certificat PKI gouvernemental. Vérifiez toujours vos PDF aplatis avant envoi.
