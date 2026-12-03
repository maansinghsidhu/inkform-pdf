# InkForm — ऑफ़लाइन PDF और पेपर फ़ॉर्म भरने व साइन करने का स्टूडियो

**PDF और पेपर फ़ॉर्म को 100% ऑफ़लाइन भरें, साइन करें और फ़ील्ड स्वतः पहचानें — बिना वॉटरमार्क, बिना विज्ञापन और बिना अनिवार्य लॉगिन।**

> **भाषाएँ:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | **हिन्दी** | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9335)-1D3557?style=flat-square)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20%2B%20M3-2B5B4E?style=flat-square)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-B5832A?style=flat-square)](../../app/src/foss)

> शांत **ड्राफ्टिंग डेस्क और फ़ाउंटेन इंक** Material 3 डिज़ाइन (लाइट मोड में *गर्म वेलम फ़ोलियो* और डार्क मोड में *ड्राफ्टिंग स्लेट और पीतल लैंप*) के साथ बनाया गया InkForm बिना किसी लॉगिन दीवार के सीधे आपके दस्तावेज़ों में खुलता है। देखें [docs/DESIGN_IDENTITY.md](../DESIGN_IDENTITY.md)।

---

## मुफ़्त बनाम Pro सारांश

InkForm में एकीकृत `EntitlementRepository` (`BuildConfig.BILLING_ENABLED = false`) है, जिसमें **InkForm प्लान** तुलना दृश्य और सेटिंग्स में **डेवलपर और प्रीव्यू स्विच** शामिल है ताकि दोनों टियर ऑफ़लाइन परखे जा सकें।

| क्षमता | मुफ़्त टियर | Pro टियर |
| :--- | :--- | :--- |
| **टैप-टू-फ़िल PDF और फ़ॉर्म स्टूडियो** | टेक्स्ट, चेकमार्क (`✓`), क्रॉस (`✕`), तारीखें, आद्याक्षर | मुफ़्त की सभी सुविधाएँ |
| **फ़ाउंटेन-पेन हस्ताक्षर पैड** | वेग-संवेदनशील बेज़ियर स्ट्रोक, 3 स्याही दवात, निब स्लाइडर | मुफ़्त + बायोमेट्रिक वॉल्ट लॉक |
| **पेपर फ़ॉर्म स्कैनर** | CameraX कैप्चर + वेलम क्लीन / हाई-कंट्रास्ट B&W / मूल | मुफ़्त की सभी सुविधाएँ |
| **पहचान प्रोफ़ाइल (AES-256-GCM)** | 1 एन्क्रिप्टेड स्थानीय प्रोफ़ाइल | असीमित व्यक्तिगत, व्यावसायिक व पारिवारिक प्रोफ़ाइल |
| **ऑन-डिवाइस AI फ़ील्ड विज़न** | इंटरैक्टिव डेमो फ़ॉर्म बेंच (3 टेम्पलेट) | लाइव अंडरलाइन/बॉक्स/चेकबॉक्स/AcroForm पहचान और 1-टैप ऑटो-फ़िल |
| **मोहरें, बैच और ऑडिट** | बिना वॉटरमार्क साफ़ PDF निर्यात | आधिकारिक कंपनी मोहरें, बैच पैकेट और SHA-256 ऑडिट सील |

---

## गोपनीयता गारंटी

| गारंटी | FOSS बिल्ड (`foss`) | Play बिल्ड (`play`) |
| :--- | :--- | :--- |
| **मुख्य भरना, साइन और स्कैन** | 100% डिवाइस पर / ऑफ़लाइन | 100% डिवाइस पर / ऑफ़लाइन |
| **विज्ञापन और ट्रैकर** | कोई नहीं (शून्य) | कोई नहीं (शून्य) |
| **वॉटरमार्क या पृष्ठ सीमा** | कोई नहीं (शून्य) | कोई नहीं (शून्य) |
| **`INTERNET` अनुमति** | अनुरोधित नहीं | केवल वैकल्पिक सिंक या डायग्नॉस्टिक्स हेतु |
| **Google Play Services / Firebase** | कंपाइल के समय पूर्णतः बाहर | `src/play/` में अलग-थलग (केवल वैकल्पिक) |
| **खाता नियंत्रण और विलोपन** | आवश्यक नहीं (100% स्थानीय) | वैकल्पिक Google/ईमेल लॉगिन; 1-टैप लॉगआउट व 2-चरणीय विलोपन |
| **रेस्ट पर एन्क्रिप्शन** | AES-256-GCM (`AndroidKeyStore`) | AES-256-GCM (`AndroidKeyStore`) |

---

## दोहरी फ्लेवर संरचना (`foss` बनाम `play`)

सभी डोमेन मॉडल, Room पर्सिस्टेंस, AES-256-GCM `ProfileCryptoEngine`, `AcroFormParser`, `FormGeometryDetector`, `PaperFormImageProcessor`, `BezierSignatureSmoother`, `AuditDigest` और Compose UI `app/src/main/` में हैं:

- **`FormOcrEngine`**:
  - `foss`: ओपन-सोर्स Apache-2.0 Tesseract 5 (`tesseract4android`) + शुद्ध Kotlin ज्यामिति पहचान।
  - `play`: Google ML Kit Text Recognition v2 (`com.google.mlkit:text-recognition`)।
- **`AccountAuthRepository` और `CloudBackupRepository`**:
  - `foss`: बिना किसी नेटवर्क कॉल के ऑफ़लाइन स्थानीय वॉल्ट और पोर्टेबल JSON निर्यात (`context.filesDir/backups`)।
  - `play`: Credential Manager (Google Sign-In) + वैकल्पिक Firebase Auth (`inkform-pdf-jpsxt`) + एन्क्रिप्टेड Firestore बैकअप (`inkform-pdf`), Remote Config और Crashlytics।
- **नेटिव Android क्षमताएँ**:
  - डिफ़ॉल्ट PDF व्यूअर और शेयर टारगेट (`ACTION_VIEW`, `ACTION_SEND`, `ACTION_SEND_MULTIPLE`)।
  - ऐप शॉर्टकट (`स्कैन और साइन`, `अंतिम PDF साइन करें`, `प्रोफ़ाइल`)।
  - Glance होम-स्क्रीन विजेट (`InkFormGlanceWidget`)।

---

## स्रोत से बिल्ड करें

JDK 17 और Android SDK 35 (`compileSdk = 35`, `minSdk = 26`) आवश्यक हैं:

```bash
./gradlew assembleFossDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest
```

---

## गोपनीयता, सहायता और लाइसेंस

- **रिपॉजिटरी और सहायता**: [https://github.com/maansinghsidhu/inkform-pdf](https://github.com/maansinghsidhu/inkform-pdf)
- **गोपनीयता नीति**: [PRIVACY_POLICY.hi.md](PRIVACY_POLICY.hi.md) देखें।
- **स्रोत कोड लाइसेंस**: [Apache License 2.0](../../LICENSE)
