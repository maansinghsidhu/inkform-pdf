# InkForm — تعبئة وتوقيع ملفات PDF والنماذج الورقية دون إنترنت

**عبّئ ووقّع واكتشف حقول ملفات PDF أو النماذج الورقية 100% دون اتصال بالإنترنت — دون علامات مائية، دون إعلانات، ودون حساب إلزامي.**

> **اللغات:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | **العربية**

[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9335)-1D3557?style=flat-square)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20%2B%20M3-2B5B4E?style=flat-square)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-B5832A?style=flat-square)](../../app/src/foss)

> صُمّم بهوية Material 3 هادئة مستوحاة من **طاولة الرسم وحبر قلم الحبر** (*رقّ دافئ* في الوضع الفاتح و*لوح أردواز ومصباح نحاسي* في الوضع الداكن)، ليفتح InkForm مباشرة على مستنداتك دون أي جدار لتسجيل الدخول. راجع [docs/DESIGN_IDENTITY.md](../DESIGN_IDENTITY.md).

---

## ملخص المجاني مقابل الاحترافي (Pro)

يضم InkForm مستودعًا موحدًا للصلاحيات `EntitlementRepository` (`BuildConfig.BILLING_ENABLED = false`) مع شاشة مقارنة **خطط InkForm** ومفتاح **خيارات المطور والمعاينة** في الإعدادات لاختبار كلا المستويين دون اتصال بالإنترنت.

| القدرة | الخطة المجانية | خطة Pro |
| :--- | :--- | :--- |
| **استوديو PDF والنماذج باللمس** | نصوص، علامات صح (`✓`)، علامات خطأ (`✕`)، تواريخ، أحرف أولى | كل ما في المجانية |
| **لوحة توقيع قلم الحبر** | منحنيات بيزييه حساسة للسرعة، 3 محابر، منزلق سُمك السن | كل المجانية + قفل الخزنة بالبصمة |
| **ماسح النماذج الورقية** | التقاط CameraX + تنظيف الرق / أبيض وأسود عالي التباين / الأصل | كل ما في المجانية |
| **ملفات الهوية (AES-256-GCM)** | ملف محلي واحد مشفر | ملفات شخصية وتجارية وعائلية غير محدودة |
| **رؤية الذكاء الاصطناعي للحقول** | منصة تجريبية تفاعلية (3 قوالب) | اكتشاف فوري للخطوط والمربعات وAcroForm + تعبئة بنقرة واحدة |
| **الأختام، الدُفعات والتدقيق** | تصدير PDF نظيف دون علامات مائية | أختام شركات رسمية، حزم دُفعات وأختام تدقيق SHA-256 |

---

## ضمان الخصوصية

| الضمان | نسخة FOSS (`foss`) | نسخة Play (`play`) |
| :--- | :--- | :--- |
| **التعبئة والتوقيع والمسح** | 100% على الجهاز / دون إنترنت | 100% على الجهاز / دون إنترنت |
| **الإعلانات والمتتبعات** | لا يوجد (صفر) | لا يوجد (صفر) |
| **العلامات المائية أو حد الصفحات** | لا يوجد (صفر) | لا يوجد (صفر) |
| **إذن `INTERNET`** | غير مطلوب إطلاقًا | للمزامنة أو التشخيص الاختياري فقط |
| **Google Play Services / Firebase** | مستبعد كليًا عند البناء | معزول تمامًا في `src/play/` (اختياري) |
| **التحكم بالحساب وحذفه** | غير مطلوب (محلي 100%) | دخول اختياري عبر Google/البريد؛ خروج بنقرة وحذف دائم بخطوتين |
| **تشفير البيانات المخزنة** | AES-256-GCM (`AndroidKeyStore`) | AES-256-GCM (`AndroidKeyStore`) |

---

## البنية المزدوجة (`foss` مقابل `play`)

تقع نماذج المجال وقاعدة بيانات Room ومحرك التشفير AES-256-GCM `ProfileCryptoEngine` و`AcroFormParser` و`FormGeometryDetector` و`PaperFormImageProcessor` و`BezierSignatureSmoother` و`AuditDigest` وواجهة Compose في `app/src/main/`:

- **`FormOcrEngine`**:
  - `foss`: محرك Tesseract 5 مفتوح المصدر برخصة Apache-2.0 (`tesseract4android`) + اكتشاف هندسي خالص بلغة Kotlin.
  - `play`: Google ML Kit Text Recognition v2 (`com.google.mlkit:text-recognition`).
- **`AccountAuthRepository` و`CloudBackupRepository`**:
  - `foss`: خزنة محلية دون اتصال وتصدير JSON محمول (`context.filesDir/backups`) دون أي اتصالات شبكية.
  - `play`: Credential Manager (تسجيل الدخول بحساب Google) + Firebase Auth اختياري (`inkform-pdf-jpsxt`) + نسخ احتياطي مشفر في Firestore (`inkform-pdf`) وRemote Config وCrashlytics.
- **تكامل Android الأصلي**:
  - عارض PDF افتراضي وهدف مشاركة (`ACTION_VIEW`، `ACTION_SEND`، `ACTION_SEND_MULTIPLE`).
  - اختصارات التطبيق (`مسح وتوقيع`، `توقيع آخر PDF`، `الملفات الشخصية`).
  - أداة الشاشة الرئيسية Glance (`InkFormGlanceWidget`).

---

## البناء من المصدر

يتطلب JDK 17 وحزمة Android SDK 35 (`compileSdk = 35`، `minSdk = 26`):

```bash
./gradlew assembleFossDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest
```

---

## الخصوصية والدعم والترخيص

- **المستودع والدعم**: [https://github.com/maansinghsidhu/inkform-pdf](https://github.com/maansinghsidhu/inkform-pdf)
- **سياسة الخصوصية**: راجع [PRIVACY_POLICY.ar.md](PRIVACY_POLICY.ar.md).
- **رخصة الشيفرة المصدرية**: [Apache License 2.0](../../LICENSE)
