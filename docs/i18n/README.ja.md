# InkForm — オフライン対応 PDF・紙書類の記入・署名スタジオ

**PDF や紙の申請書を 100% オフラインで記入・署名・自動検出 — 透かしなし、広告なし、強制ログインなし。**

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9335)-1D3557?style=flat-square)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20%2B%20M3-2B5B4E?style=flat-square)](../../app/build.gradle.kts)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-B5832A?style=flat-square)](../../app/src/foss)

> 落ち着いた **製図台＆万年筆インク** の Material 3 デザイン（ライトは *温かなベラムフォリオ*、ダークは *製図スレート＆真鍮ランプ*）を採用し、ログイン画面なしでそのまま書類を開けます。詳細は [docs/DESIGN_IDENTITY.md](../DESIGN_IDENTITY.md) をご覧ください。

---

## 無料版 vs. Pro の概要

InkForm には統合 `EntitlementRepository`（`BuildConfig.BILLING_ENABLED = false`）が組み込まれており、**InkForm プラン**比較画面と設定内の**開発者・プレビュー切替**により、両方の機能をオフラインで確認できます。

| 機能 | 無料プラン | Pro プラン |
| :--- | :--- | :--- |
| **タップ記入 PDF・フォームスタジオ** | テキスト、チェック（`✓`）、バツ（`✕`）、日付、イニシャル | 無料プランのすべて |
| **万年筆署名パッド** | 速度応答ベジェ曲線、3色インク壺、ペン先太さ調整 | 無料のすべて + 生体認証ロック |
| **紙フォームスキャナー** | CameraX 撮影 + ベラム補正 / 高コントラスト白黒 / 原画 | 無料プランのすべて |
| **ID プロフィール（AES-256-GCM）** | 暗号化ローカルプロフィール 1 件 | 個人・ビジネス・家族プロフィール無制限 |
| **端末内 AI 自動入力ビジョン** | インタラクティブデモ台（3 テンプレート） | 下線・枠・チェックボックス・AcroForm のリアルタイム検出＋1タップ入力 |
| **印鑑・一括処理・監査証明** | 透かしなしのクリーン PDF 出力 | 会社公印・一括バインド・SHA-256 監査シール |

---

## プライバシー保証

| 項目 | FOSS ビルド (`foss`) | Play ビルド (`play`) |
| :--- | :--- | :--- |
| **基本の記入・署名・スキャン** | 100% 端末内 / オフライン | 100% 端末内 / オフライン |
| **広告・トラッカー** | なし（ゼロ） | なし（ゼロ） |
| **透かし・ページ上限** | なし（ゼロ） | なし（ゼロ） |
| **`INTERNET` 権限** | 要求しません | 任意の同期・診断時のみ使用 |
| **Google Play Services / Firebase** | コンパイル時に完全除外 | `src/play/` に厳格分離（任意利用） |
| **アカウント管理・削除** | 不要（100% ローカル） | 任意の Google / メール連携；ワンタップログアウト＆2段階完全削除 |
| **保存時暗号化** | AES-256-GCM (`AndroidKeyStore`) | AES-256-GCM (`AndroidKeyStore`) |

---

## デュアルフレーバー構成 (`foss` vs `play`)

ドメインモデル、Room 永続化、AES-256-GCM `ProfileCryptoEngine`、`AcroFormParser`、`FormGeometryDetector`、`PaperFormImageProcessor`、`BezierSignatureSmoother`、`AuditDigest`、Compose UI は `app/src/main/` に集約されています：

- **`FormOcrEngine`**:
  - `foss`: Apache-2.0 オープンソース Tesseract 5 (`tesseract4android`) ＋ 純粋 Kotlin 幾何検出。
  - `play`: Google ML Kit Text Recognition v2 (`com.google.mlkit:text-recognition`)。
- **`AccountAuthRepository` & `CloudBackupRepository`**:
  - `foss`: オフラインローカル保管庫＋ポータブル JSON エクスポート (`context.filesDir/backups`)。通信ゼロ。
  - `play`: Credential Manager (Google ログイン) ＋ 任意 Firebase Auth（テナント `inkform-pdf-jpsxt`）＋ Firestore (`inkform-pdf`) 暗号化バックアップ。
- **Android ネイティブ連携**:
  - 既定の PDF ビューアおよび共有ターゲット (`ACTION_VIEW`, `ACTION_SEND`, `ACTION_SEND_MULTIPLE`)。
  - アプリアイコンショートカット（撮影して署名、直近の PDF に署名、プロフィール）。
  - Glance ホーム画面ウィジェット (`InkFormGlanceWidget`)。

---

## ソースからのビルド

JDK 17 と Android SDK 35 (`compileSdk = 35`, `minSdk = 26`) が必要です：

```bash
./gradlew assembleFossDebug
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest
```

---

## プライバシー・サポート・ライセンス

- **リポジトリ＆サポート**: [https://github.com/maansinghsidhu/inkform-pdf](https://github.com/maansinghsidhu/inkform-pdf)
- **プライバシーポリシー**: [PRIVACY_POLICY.ja.md](PRIVACY_POLICY.ja.md) をご覧ください。
- **ソースコードライセンス**: [Apache License 2.0](../../LICENSE)
