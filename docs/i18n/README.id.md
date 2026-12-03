# InkForm — Isi & Tanda Tangani Formulir PDF & Kertas Secara Offline

**Isi, tanda tangani, dan deteksi otomatis kolom PDF atau formulir kertas 100% offline — tanpa watermark, tanpa iklan, tanpa akun wajib.**

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9335)-1D3557?style=flat-square)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20%2B%20M3-2B5B4E?style=flat-square)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-B5832A?style=flat-square)](../../app/src/foss)

> Dirancang dengan identitas Material 3 **Meja Gambar & Tinta Pena** yang tenang (*Folio Vellum Hangat* pada mode terang, *Batu Tulis Gambar & Lampu Kuningan* pada mode gelap), InkForm langsung membuka dokumen Anda tanpa layar login wajib. Lihat [docs/DESIGN_IDENTITY.md](../DESIGN_IDENTITY.md).

---

## Ringkasan Gratis vs. Pro

InkForm menyertakan `EntitlementRepository` terpadu (`BuildConfig.BILLING_ENABLED = false`) dengan tampilan perbandingan **Paket InkForm** dan pengalih **Opsi Pengembang & Pratinjau** di Setelan agar kedua tingkatan dapat diuji secara offline.

| Kemampuan | Tingkat Gratis | Tingkat Pro |
| :--- | :--- | :--- |
| **Studio PDF & Formulir Ketuk-untuk-Isi** | Teks, centang (`✓`), silang (`✕`), tanggal, inisial | Semua fitur Gratis |
| **Pad Tanda Tangan Pena Air Mancur** | Goresan Bézier peka kecepatan, 3 tinta, penggeser mata pena | Semua Gratis + Kunci biometrik |
| **Pemindai Formulir Kertas** | Kamera CameraX + Bersih Vellum / Hitam Putih Kontras / Asli | Semua fitur Gratis |
| **Profil Identitas (AES-256-GCM)** | 1 profil lokal terenkripsi | Profil Pribadi, Bisnis & Keluarga tanpa batas |
| **Visi AI Kolom di Perangkat** | Meja demo interaktif (3 templat) | Deteksi langsung garis, kotak, kotak centang & AcroForm + isi otomatis 1 ketuk |
| **Stempel, Batch & Audit** | Ekspor PDF bersih tanpa watermark | Stempel perusahaan resmi, paket batch & segel audit SHA-256 |

---

## Jaminan Privasi

| Jaminan | Build FOSS (`foss`) | Build Play (`play`) |
| :--- | :--- | :--- |
| **Isi, Tanda Tangan & Pindai Inti** | 100% di Perangkat / Offline | 100% di Perangkat / Offline |
| **Iklan & Pelacak Perilaku** | Tidak ada (Nol) | Tidak ada (Nol) |
| **Watermark atau Batas Halaman** | Tidak ada (Nol) | Tidak ada (Nol) |
| **Izin `INTERNET`** | Tidak diminta | Hanya untuk sinkronisasi atau diagnostik opsional |
| **Google Play Services / Firebase** | Dihapus total saat kompilasi | Terisolasi ketat di `src/play/` (opsional) |
| **Kontrol & Penghapusan Akun** | Tidak diperlukan (100% lokal) | Google + Email opsional; keluar 1 ketuk & hapus permanen 2 langkah |
| **Enkripsi Profil Saat Disimpan** | AES-256-GCM (`AndroidKeyStore`) | AES-256-GCM (`AndroidKeyStore`) |

---

## Arsitektur Ganda (`foss` vs `play`)

Model domain inti, Room, `ProfileCryptoEngine` AES-256-GCM, `AcroFormParser`, `FormGeometryDetector`, `PaperFormImageProcessor`, `BezierSignatureSmoother`, `AuditDigest`, dan UI Compose berada di `app/src/main/`:

- **`FormOcrEngine`**:
  - `foss`: Tesseract 5 sumber terbuka Apache-2.0 (`tesseract4android`) + deteksi geometris Kotlin murni.
  - `play`: Google ML Kit Text Recognition v2 (`com.google.mlkit:text-recognition`).
- **`AccountAuthRepository` & `CloudBackupRepository`**:
  - `foss`: Brankas lokal offline & ekspor JSON portabel (`context.filesDir/backups`) tanpa panggilan jaringan.
  - `play`: Credential Manager (Login Google) + Firebase Auth opsional (tenant `inkform-pdf-jpsxt`) + cadangan Firestore terenkripsi (`inkform-pdf`), Remote Config, dan Crashlytics.
- **Integrasi Android Bawaan**:
  - Penampil PDF bawaan & target Berbagi (`ACTION_VIEW`, `ACTION_SEND`, `ACTION_SEND_MULTIPLE`).
  - Pintasan Aplikasi (`Pindai & Tanda Tangan`, `Tanda Tangani PDF Terakhir`, `Profil`).
  - Widget layar utama Glance (`InkFormGlanceWidget`).

---

## Bangun dari Sumber

Memerlukan JDK 17 dan Android SDK 35 (`compileSdk = 35`, `minSdk = 26`):

```bash
./gradlew assembleFossDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest
```

---

## Privasi, Dukungan & Lisensi

- **Repositori & Dukungan**: [https://github.com/maansinghsidhu/inkform-pdf](https://github.com/maansinghsidhu/inkform-pdf)
- **Kebijakan Privasi**: Lihat [PRIVACY_POLICY.id.md](PRIVACY_POLICY.id.md).
- **Lisensi Kode Sumber**: [Apache License 2.0](../../LICENSE)
