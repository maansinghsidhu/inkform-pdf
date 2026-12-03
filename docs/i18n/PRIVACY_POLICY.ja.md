# InkForm — プライバシーポリシー

**最終更新日:** 2026-12-02 · **パッケージ ID:** `io.appfactory.inkform`

> **言語:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | **日本語** | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 端末内ドキュメント処理ファースト
PDF 記入、手書き署名の取得、紙フォームの台形・明るさ補正、AcroForm 解析、および端末内 OCR フィールド検出（`foss` では Tesseract 5、`play` では Google ML Kit）は **100% お使いの端末上で実行** されます。明示的にバックアップ出力や任意のクラウド同期を開始しない限り、PDF・スキャン画像・署名・ID プロフィールが端末外へ送信されることはありません。

## 2. 広告ゼロ・トラッカーゼロ
InkForm には **広告 SDK**、**行動分析**、**第三者トラッキングライブラリ** が一切含まれていません。書き出した PDF に宣伝用の透かしやページ数制限が入ることもありません。

## 3. オープンソース・オフラインモード（`foss` 版）
F-Droid、IzzyOnDroid、GitHub Releases で配布されるオープンソースの `foss` ビルドは **`INTERNET` 権限を一切宣言しません**。ID プロフィールは Android Keystore 連携の AES-256-GCM で暗号化され、ポータブル JSON バックアップもローカルストレージ（`context.filesDir/backups`）のみに保存されます。

## 4. 任意のクラウド同期（`play` 版）
アカウントへのログインは完全に任意です。Google Play 版で Google（Credential Manager）またはメール/パスワードでログインした場合、認証は分離された Firebase Auth テナント `inkform-pdf-jpsxt` を使用し、暗号化バックアップは分離された Cloud Firestore データベース `inkform-pdf` にのみ同期されます。**設定**からいつでもワンタップでログアウト、または2段階確認のうえクラウドアカウントと同期データを完全削除できます。

## 5. ローカルストレージ管理とデータポータビリティ
ドキュメントと ID 保管庫は常にユーザー自身が完全に管理できます：
- **設定**からプロフィールやワークスペースのポータブル JSON スナップショットをいつでも書き出し可能。
- スキャンや描画の一時キャッシュをワンタップで消去可能。
- 保存済みの署名と公印を Android 生体認証（指紋・顔・端末ロック）で保護可能。
- アプリ内からローカルまたはクラウドアカウントを完全削除可能。

## 6. 法的および文書検証に関する注記
InkForm は PDF や紙フォームの記入、署名、フラット化、SHA-256 監査ダイジェストの付与を支援します。適用される電子署名法のもとで受領側の明示的な合意がある場合を除き、端末内で生成された電子署名や SHA-256 チェックサムは公証や公的 PKI 電子証明書と同等の効力を持つものではありません。提出前には必ずフラット化後の PDF 内容をご確認ください。
