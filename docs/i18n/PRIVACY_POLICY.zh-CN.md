# InkForm — 隐私政策

**最后更新：** 2026-12-02 · **应用包名：** `io.appfactory.inkform`

> **语言：** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | **简体中文** | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 本地端侧文档处理优先
PDF 填写、手写签名采集、纸质表单透视矫正、AcroForm 解析及端侧 OCR 字段检测（`foss` 版为 Tesseract 5，`play` 版为 Google ML Kit）**100% 在您的设备上运行**。除非您主动发起备份导出或可选云同步，否则您的 PDF、扫描件、签名与身份档案绝不会离开您的手机。

## 2. 零广告与零追踪
InkForm 不包含**任何广告 SDK**、**任何行为分析**以及**任何第三方追踪库**。导出的 PDF 绝不会附带推广水印或页数限制。

## 3. 开源离线模式（`foss` 版本）
在 F-Droid、IzzyOnDroid 和 GitHub Releases 发布的开源 `foss` 构建版本**不申请任何 `INTERNET` 权限**。身份档案使用基于 Android Keystore 的 AES-256-GCM 进行静态加密，便携 JSON 备份也仅写入本地存储（`context.filesDir/backups`）。

## 4. 可选云端同步（`play` 版本）
账号登录完全自愿。如果您在 Google Play 版本中选择使用 Google（Credential Manager）或邮箱/密码登录，身份验证通过隔离的 Firebase Auth 租户 `inkform-pdf-jpsxt` 进行，加密备份仅同步至隔离的 Cloud Firestore 数据库 `inkform-pdf`。您随时可以在**设置**中一键退出登录，或经两步验证永久删除云端账号与同步数据。

## 5. 本地存储控制与数据可携性
您始终对文档和身份保险箱拥有完全控制权：
- 可直接从**设置**导出便携式 JSON 档案与工作区快照。
- 一键清除临时扫描与渲染缓存。
- 使用 Android 生物识别（指纹/面容/设备凭据）锁定已保存的签名与公章。
- 可直接在应用内永久删除本地或云端账号。

## 6. 法律与文档核验说明
InkForm 协助您填写、签名、展平并为 PDF 与纸质表单附加 SHA-256 审计摘要。除非接收方依据适用电子签名法律明确认可，否则本地生成的电子签名或 SHA-256 校验和并不等同于公证或政府签发的加密 PKI 数字证书。提交前请务必核对展平后的 PDF 文件。
