# InkForm — 离线 PDF 与纸质表单填写及签名工作室

**100% 离线填写、签名并自动识别 PDF 或纸质表单字段 — 无水印、无广告、无需强制登录。**

> **语言：** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9335)-1D3557?style=flat-square)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20%2B%20M3-2B5B4E?style=flat-square)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-B5832A?style=flat-square)](../../app/src/foss)

> 采用沉静的 **绘图桌与钢笔墨水** Material 3 设计风格（浅色模式为*温润牛皮纸对开本*，深色模式为*制图石板与黄铜台灯*），InkForm 无需登录门槛即可直接进入文档处理。详见 [docs/DESIGN_IDENTITY.md](../DESIGN_IDENTITY.md)。

---

## 免费版与专业版概览

InkForm 内置统一的 `EntitlementRepository`（`BuildConfig.BILLING_ENABLED = false`），并在设置中提供 **InkForm 方案**对比页面及**开发者与预览选项**开关，可在离线状态下完整测试两档功能。

| 功能 | 免费版 | 专业版 (Pro) |
| :--- | :--- | :--- |
| **轻点即填 PDF 与表单工作室** | 文本、勾选 (`✓`)、叉号 (`✕`)、日期、姓名首字母 | 包含免费版全部功能 |
| **钢笔手写签名板** | 速度响应贝塞尔曲线、3 种墨水瓶、笔尖粗细滑块 | 包含免费版全部 + 生物识别保险箱锁定 |
| **纸质表单扫描仪** | CameraX 拍摄 + 羊皮纸净化 / 高对比度黑白 / 原图 | 包含免费版全部功能 |
| **身份档案库 (AES-256-GCM)** | 1 个本地加密身份档案 | 无限个人、商务与家庭身份档案 |
| **端侧 AI 字段识别** | 交互式演示台（3 套模板） | 实时识别下划线、方框、复选框与 AcroForm + 一键自动填充 |
| **印章、批处理与审计** | 纯净无水印 PDF 导出 | 官方公司印章、多文档批处理套件与 SHA-256 审计印记 |

---

## 隐私保障

| 保障项 | FOSS 开源版 (`foss`) | Play 版 (`play`) |
| :--- | :--- | :--- |
| **核心填写、签名与扫描** | 100% 端侧 / 离线 | 100% 端侧 / 离线 |
| **广告与行为追踪器** | 无（零） | 无（零） |
| **水印或页数限制** | 无（零） | 无（零） |
| **`INTERNET` 网络权限** | 不申请 | 仅用于用户主动触发的同步或诊断 |
| **Google Play Services / Firebase** | 编译期彻底排除 | 严格隔离在 `src/play/`（仅限自愿启用） |
| **账户控制与注销** | 无需账户（100% 本地） | 可选 Google / 邮箱登录；一键退出及两步永久注销 |
| **静态加密存储** | AES-256-GCM (`AndroidKeyStore`) | AES-256-GCM (`AndroidKeyStore`) |

---

## 双变体架构 (`foss` 与 `play`)

核心领域模型、Room 持久化、AES-256-GCM `ProfileCryptoEngine`、`AcroFormParser`、`FormGeometryDetector`、`PaperFormImageProcessor`、`BezierSignatureSmoother`、`AuditDigest` 和 Compose UI 均位于 `app/src/main/`：

- **`FormOcrEngine`**：
  - `foss`：开源 Apache-2.0 Tesseract 5 (`tesseract4android`) + 纯 Kotlin 几何线条/方框识别。
  - `play`：Google ML Kit Text Recognition v2 (`com.google.mlkit:text-recognition`)。
- **`AccountAuthRepository` 与 `CloudBackupRepository`**：
  - `foss`：离线本地保险箱与便携 JSON 导出 (`context.filesDir/backups`)，零网络请求。
  - `play`：Credential Manager (Google 登录) + 可选 Firebase Auth（独立租户 `inkform-pdf-jpsxt`）+ 加密 Firestore 备份 (`inkform-pdf`)、Remote Config 与 Crashlytics。
- **Android 原生能力**：
  - 默认 PDF 查看器与分享接收端 (`ACTION_VIEW`, `ACTION_SEND`, `ACTION_SEND_MULTIPLE`)。
  - 应用快捷方式（拍摄并签名、签署上一份 PDF、身份档案）。
  - Glance 桌面小组件 (`InkFormGlanceWidget`)。

---

## 从源码构建

需要 JDK 17 与 Android SDK 35 (`compileSdk = 35`, `minSdk = 26`)：

```bash
./gradlew assembleFossDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest
```

---

## 隐私、支持与许可证

- **代码仓库与支持**：[https://github.com/maansinghsidhu/inkform-pdf](https://github.com/maansinghsidhu/inkform-pdf)
- **隐私政策**：请参阅 [PRIVACY_POLICY.zh-CN.md](PRIVACY_POLICY.zh-CN.md)。
- **源码许可证**：[Apache License 2.0](../../LICENSE)
