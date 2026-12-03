# InkForm — Kebijakan Privasi

**Pembaruan Terakhir:** 2026-12-02 · **ID Paket:** `io.appfactory.inkform`

> **Bahasa:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | **Bahasa Indonesia** | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Pemrosesan Dokumen di Perangkat Lebih Dulu
Pengisian PDF, perekaman tanda tangan tulisan tangan, perapian perspektif formulir kertas, penguraian AcroForm, dan deteksi kolom OCR di perangkat (Tesseract 5 di `foss`, Google ML Kit di `play`) berjalan **100% di perangkat Anda**. PDF, hasil pindaian, tanda tangan, dan profil identitas Anda tidak pernah meninggalkan ponsel kecuali Anda secara eksplisit memulai ekspor cadangan atau sinkronisasi cloud opsional.

## 2. Nol Iklan & Nol Pelacak
InkForm tidak mengandung **SDK iklan**, **analitik perilaku**, maupun **pustaka pelacakan pihak ketiga**. PDF yang diekspor tidak pernah menyertakan watermark promosi atau batas halaman.

## 3. Mode Offline Sumber Terbuka (Varian `foss`)
Build sumber terbuka `foss` (didistribusikan di F-Droid, IzzyOnDroid, dan GitHub Releases) menyatakan **nol izin `INTERNET`**. Profil identitas dienkripsi saat disimpan dengan AES-256-GCM melalui Android Keystore, dan cadangan JSON portabel hanya ditulis ke penyimpanan lokal perangkat (`context.filesDir/backups`).

## 4. Sinkronisasi Cloud Opsional (Varian `play`)
Masuk akun bersifat opsional sepenuhnya. Jika Anda memilih masuk dengan Google (Credential Manager) atau Email/Kata Sandi di build Google Play, autentikasi menggunakan tenant Firebase Auth terisolasi `inkform-pdf-jpsxt` dan cadangan terenkripsi hanya disinkronkan ke basis data Cloud Firestore terisolasi `inkform-pdf`. Anda dapat keluar dengan satu ketukan atau menghapus permanen akun cloud dan data tersinkronisasi kapan saja dari **Setelan**.

## 5. Kontrol Penyimpanan Lokal & Portabilitas Data
Anda tetap memegang kendali penuh atas dokumen dan brankas identitas Anda setiap saat:
- Ekspor snapshot JSON portabel dari profil dan ruang kerja langsung dari **Setelan**.
- Hapus cache pemindaian dan render sementara dengan satu ketukan.
- Kunci tanda tangan dan stempel resmi tersimpan di balik Biometrik Android.
- Hapus permanen akun lokal atau cloud Anda langsung di dalam aplikasi.

## 6. Pemberitahuan Hukum & Verifikasi Dokumen
InkForm membantu Anda mengisi, menandatangani, meratakan (flatten), dan melampirkan ringkasan audit SHA-256 ke PDF dan formulir kertas. Kecuali disetujui secara tegas oleh pihak penerima berdasarkan hukum tanda tangan elektronik yang berlaku, tanda tangan elektronik atau checksum SHA-256 yang dibuat secara lokal tidak menggantikan legalisasi notaris atau sertifikasi PKI kriptografis pemerintah. Selalu periksa PDF yang telah diratakan sebelum mengirimkannya.
