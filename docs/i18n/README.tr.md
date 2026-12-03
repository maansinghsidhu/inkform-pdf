# InkForm — Çevrimdışı PDF ve Kağıt Form Doldurma & İmzalama Stüdyosu

**PDF veya kağıt formları %100 çevrimdışı doldurun, imzalayın ve alanları otomatik algılayın — filigran yok, reklam yok, zorunlu hesap yok.**

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9335)-1D3557?style=flat-square)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20%2B%20M3-2B5B4E?style=flat-square)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-B5832A?style=flat-square)](../../app/src/foss)

> Sakin bir **Çizim Masası ve Dolma Kalem Mürekkebi** Material 3 kimliğiyle (açık modda *Sıcak Parşömen Folyo*, koyu modda *Çizim Arduvazı ve Pirinç Lamba*) tasarlanan InkForm, zorunlu giriş ekranı olmadan doğrudan belgelerinizi açar. Bkz. [docs/DESIGN_IDENTITY.md](../DESIGN_IDENTITY.md).

---

## Ücretsiz vs. Pro Özeti

InkForm, hem Ücretsiz hem Pro seviyelerinin çevrimdışı test edilebilmesi için birleşik bir `EntitlementRepository` (`BuildConfig.BILLING_ENABLED = false`), **InkForm Planları** karşılaştırma ekranı ve Ayarlar'da **Geliştirici ve Önizleme Seçenekleri** anahtarı sunar.

| Özellik | Ücretsiz Seviye | Pro Seviye |
| :--- | :--- | :--- |
| **Dokunarak Doldur PDF ve Form Stüdyosu** | Metin, onay (`✓`), çarpı (`✕`), tarihler, baş harfler | Ücretsiz'deki her şey |
| **Dolma Kalem İmza Pedi** | Hıza duyarlı Bézier çizgileri, 3 mürekkep hokkası, uç kalınlığı | Ücretsiz'deki her şey + Biyometrik kasa kilidi |
| **Kağıt Form Tarayıcı** | CameraX çekimi + Parşömen Temizleme / Yüksek Kontrast S&B / Orijinal | Ücretsiz'deki her şey |
| **Kimlik Profilleri (AES-256-GCM)** | 1 şifreli yerel profil | Sınırsız Kişisel, İş ve Aile profili |
| **Cihaz Üzerinde Yapay Zeka Alan Algılama** | Etkileşimli Demo Tezgahı (3 şablon) | Canlı alt çizgi/kutu/onay kutusu/AcroForm algılama + 1 dokunuşla doldurma |
| **Mühürler, Toplu İşlem ve Denetim** | Filigransız temiz PDF dışa aktarma | Resmi şirket mühürleri, toplu belge paketleri ve SHA-256 denetim mühürleri |

---

## Gizlilik Garantisi

| Garanti | FOSS Sürümü (`foss`) | Play Sürümü (`play`) |
| :--- | :--- | :--- |
| **Temel Doldurma, İmza ve Tarama** | %100 Cihazda / Çevrimdışı | %100 Cihazda / Çevrimdışı |
| **Reklamlar ve İzleyiciler** | Yok (Sıfır) | Yok (Sıfır) |
| **Filigran veya Sayfa Sınırı** | Yok (Sıfır) | Yok (Sıfır) |
| **`INTERNET` İzni** | İstenmez | Yalnızca isteğe bağlı eşitleme/tanılama için |
| **Google Play Services / Firebase** | Derleme aşamasında tamamen hariç | Yalnızca `src/play/` içinde izole (isteğe bağlı) |
| **Hesap Kontrolü ve Silme** | Gerekmez (%100 yerel) | İsteğe bağlı Google/E-posta; tek dokunuşla çıkış ve 2 adımlı kalıcı silme |
| **Bekleyen Veri Şifrelemesi** | AES-256-GCM (`AndroidKeyStore`) | AES-256-GCM (`AndroidKeyStore`) |

---

## Çift Sürüm Mimarisi (`foss` vs `play`)

Tüm alan modelleri, Room veritabanı, AES-256-GCM `ProfileCryptoEngine`, `AcroFormParser`, `FormGeometryDetector`, `PaperFormImageProcessor`, `BezierSignatureSmoother`, `AuditDigest` ve Compose arayüzü `app/src/main/` altındadır:

- **`FormOcrEngine`**:
  - `foss`: Açık kaynak Apache-2.0 Tesseract 5 (`tesseract4android`) + saf Kotlin geometrik algılama.
  - `play`: Google ML Kit Text Recognition v2 (`com.google.mlkit:text-recognition`).
- **`AccountAuthRepository` & `CloudBackupRepository`**:
  - `foss`: Ağ çağrısı olmadan çevrimdışı yerel kasa ve taşınabilir JSON dışa aktarımı (`context.filesDir/backups`).
  - `play`: Credential Manager (Google ile Giriş) + isteğe bağlı Firebase Auth (`inkform-pdf-jpsxt`) + şifreli Firestore yedeklemesi (`inkform-pdf`), Remote Config ve Crashlytics.
- **Yerel Android Yüzeyleri**:
  - Varsayılan PDF görüntüleyici ve Paylaşım hedefi (`ACTION_VIEW`, `ACTION_SEND`, `ACTION_SEND_MULTIPLE`).
  - Uygulama Kısayolları (`Tara ve İmzala`, `Son PDF'yi İmzala`, `Profiller`).
  - Glance Ana Ekran Widget'ı (`InkFormGlanceWidget`).

---

## Kaynaktan Derleme

JDK 17 ve Android SDK 35 (`compileSdk = 35`, `minSdk = 26`) gerektirir:

```bash
./gradlew assembleFossDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest
```

---

## Gizlilik, Destek ve Lisans

- **Depo ve Destek**: [https://github.com/maansinghsidhu/inkform-pdf](https://github.com/maansinghsidhu/inkform-pdf)
- **Gizlilik Politikası**: Bkz. [PRIVACY_POLICY.tr.md](PRIVACY_POLICY.tr.md).
- **Kaynak Kodu Lisansı**: [Apache License 2.0](../../LICENSE)
