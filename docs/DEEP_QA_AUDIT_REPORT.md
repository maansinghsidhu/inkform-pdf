# InkForm PDF — Deep QA, Button Functionality & 13-Language Visual Audit Report

**App**: InkForm PDF (`io.appfactory.inkform` FOSS / `com.inkformpdf` Play)  
**Branch / PR**: `feat/deep-qa-button-i18n-audit` ([PR #3](https://github.com/maansinghsidhu/inkform-pdf/pull/3))  
**Final Green CI Run**: [`47524072227`](https://github.com/maansinghsidhu/inkform-pdf/actions/runs/47524072227) (commit `f180832`)  
**Verification Environment**: GitHub Actions 2-Stage CI (`spotlessCheck`, `detekt`, `lintFossDebug`, `testFossDebugUnitTest`, `testPlayDebugUnitTest`, dual-flavor R8 release APKs, `dexdump` FOSS binary purity audit, and KVM Android API 33 emulator with Maestro E2E + 13-locale screenshot capture).

---

## 1. Executive Summary

- **Stage 1 (Compile, Static Analysis, Lint & Dual-Flavor Unit/Robolectric Tests)**: **PASSED** (`3m56s`, run `47524072227`).
- **Stage 2 (Dual-Flavor R8 APKs, FOSS Binary Purity & KVM Maestro E2E)**: **PASSED** (`17m51s`, run `47524072227`):
  - `PASS: Zero proprietary, GMS, Firebase, or Play Billing classes in FOSS release APK.`
  - `01-desk-and-editor`: **PASSED** (`1m43s`)
  - `03-settings-subscription-and-offline`: **PASSED** (`1m41s`)
  - `02-scanner-and-vault`: **PASSED** (`1m09s`)
  - **13-Language Real Emulator Sweep**: **PASSED** (`26` locale screenshots across all 13 locales + `i18n_contact_sheet.png`, `0` `FATAL EXCEPTION`, `0` `ANR`).
- **Button Screenshot Evidence**: `36` individual full-resolution PNGs (`maestro-artifacts/buttons/01..36`) + `buttons_contact_sheet.png` (`2258x5102`), visually inspected end-to-end.
- **Locale Screenshot Evidence**: `26` individual full-resolution PNGs (`maestro-artifacts/i18n/<locale>_01_home.png` and `<locale>_02_settings.png`) + `i18n_contact_sheet.png` (`2258x4254`), visually inspected end-to-end.

---

## 2. Real Bugs, UX Defects & i18n Gaps Discovered & Fixed

Every issue below was discovered during code inspection, real CI KVM execution, or visual inspection of the captured PNGs and fixed at the root cause:

1. **Coroutine `CancellationException` Surfaced as Error Snackbar (`"StandaloneCoroutine was cancelled"`)**:
   - *Visual Evidence*: Observed in `20_vault_profiles.png` during CI run `47519814657` right after closing the PDF editor back to main tabs.
   - *Root Cause*: `EditorViewModel.closeDocument()` cancelled `activeDocJob`, `activeAnnotationsJob`, and `renderPageJob`, whose `runCatching { ... }.onFailure { ... }` handlers caught `CancellationException` and emitted `"StandaloneCoroutine was cancelled"` to `statusMessage`. Same pattern existed across `EditorViewModel`, `VaultViewModel`, `DeskAndScannerViewModel`, and `SettingsViewModel`.
   - *Fix*: Added `Result<T>.onSuspendFailure` in [`CoroutineHelpers.kt`](../app/src/main/java/io/appfactory/inkform/ui/CoroutineHelpers.kt) to rethrow `CancellationException` before handling failures, migrated ViewModel failure handlers, and added a Robolectric regression check in [`ViewModelAndLifecycleTest.kt`](../app/src/test/java/io/appfactory/inkform/ui/ViewModelAndLifecycleTest.kt). Verified clean in `20_vault_profiles.png` of run `47524072227`.

2. **Auto-Field Vision Bottom Sheet Clipped Action Row Below Fold (`DetectedFieldsReviewSheet`)**:
   - *Visual Evidence*: Observed in `32_editor_pro_autofill_sheet.png` during CI run `47519814657` — `ModalBottomSheet` opened partially expanded, cutting off the bottom `"Cancel"` and `"Auto-Fill N Fields"` (`apply_detected_fields_btn`) buttons off-screen.
   - *Fix*: Added `rememberModalBottomSheetState(skipPartiallyExpanded = true)` in [`EditorDialogs.kt`](../app/src/main/java/io/appfactory/inkform/ui/components/EditorDialogs.kt). Verified in `32_editor_pro_autofill_sheet.png` of run `47524072227` that both action buttons render cleanly above the navigation bar.

3. **Recent Document Cards Non-Clickable Outside Small Button (`DocumentFolioCard`)**:
   - *Root Cause*: In [`DeskScreen.kt`](../app/src/main/java/io/appfactory/inkform/ui/screens/DeskScreen.kt), `DocumentFolioCard`'s outer `Surface` had no `onClick` handler, forcing users to tap the inner `"Fill & Sign"` button rather than anywhere on the document card.
   - *Fix*: Wired `onClick = onOpen` on `DocumentFolioCard`'s `Surface` while keeping child `Export` and `Delete` icon buttons independently clickable.

4. **German Bottom Navigation Tab Truncation (`"Einstellung..."`)**:
   - *Visual Evidence*: Observed in `de_01_home.png` and `de_02_settings.png` from CI run `47514690093` — `<string name="nav_settings">Einstellungen</string>` overflowed the 4-tab bottom navigation bar.
   - *Fix*: Shortened German `nav_settings` in [`values-de/strings.xml`](../app/src/main/res/values-de/strings.xml) to `"Optionen"` (verified unclipped in `de_01_home.png` and `de_02_settings.png` of run `47524072227`).

5. **Untranslated / Hardcoded English Strings Across FOSS & Play Modes, Demo Titles, Starter Vault & ViewModel Status Messages**:
   - *Root Cause*: `AccountAuthCapabilities` mode title/description (`PlatformAccountAuthRepository.kt`), `SyncSnapshotResult` summary (`PlatformCloudBackupRepository.kt`), demo form titles, starter profile/signature labels (`Personal`, `Business`, `Family Member`, `Elena Vance (Sample)`), and ~40 ViewModel status messages were hardcoded English strings or missing translations across non-English locales.
   - *Fix*: Extracted `@StringRes` fields and `AppLocaleManager.wrapContext` localized helpers across [`AccountAuthRepository.kt`](../app/src/main/java/io/appfactory/inkform/platform/AccountAuthRepository.kt), [`FolioComponents.kt`](../app/src/main/java/io/appfactory/inkform/ui/components/FolioComponents.kt), [`AppLocaleManager.kt`](../app/src/main/java/io/appfactory/inkform/platform/AppLocaleManager.kt), all ViewModels, and all 13 `values*/strings.xml` files. Expanded [`LocalizationTest.kt`](../app/src/test/java/io/appfactory/inkform/LocalizationTest.kt) assertions. Verified with `python scripts/validate_i18n.py inkform-pdf`.

6. **Minor UI Layout & Accessibility Guards**:
   - Added `8.dp` spacing guard in `DeskTopHeader` ([`DeskScreen.kt`](../app/src/main/java/io/appfactory/inkform/ui/screens/DeskScreen.kt)) and `12.dp` spacing guard in [`LanguagePickerSection.kt`](../app/src/main/java/io/appfactory/inkform/ui/screens/LanguagePickerSection.kt).
   - Reset `showDemoBench` automatically when a preview bitmap arrives in [`ScannerScreen.kt`](../app/src/main/java/io/appfactory/inkform/ui/screens/ScannerScreen.kt).
   - Added `testTagsAsResourceId = true` on `ModalBottomSheet` / `AlertDialog` roots (`EditorDialogs.kt`, `SettingsLegalDialogs.kt`) so resource ID selectors work cleanly inside Compose modal windows.

---

## 3. Button E2E Verification (`36` Real KVM Emulator Screenshots)

Every interactive button/flow in [`BUTTON_AUDIT_MATRIX.md`](./BUTTON_AUDIT_MATRIX.md) was exercised against `app-foss-debug.apk` on KVM API 33 in run `47524072227` (contact sheet: `buttons_contact_sheet.png`):

| Screenshot | Flow | Control(s) Exercised & Visual/Functional Verdict |
|---|---|---|
| `01_desk_home.png` | `01` | Desk launch state (`FREE TIER`, `Open PDF`, `Snap Paper`, `Batch` banner, profile chips, demo cards, `Try Sample Lease Form`). **PASS** |
| `02_desk_pro_sheet.png` | `01` | Tapping `FREE TIER` badge (`desk_tier_badge`) opens `InkForm Pro Vision` preview sheet cleanly. **PASS** |
| `03_desk_profile_switch.png` | `01` | Tapping `Business (Elena Vance)` switches active autofill profile chip cleanly. **PASS** |
| `04_editor_loaded.png` | `01` | Tapping `Try Sample Lease Form` generates/opens 2-page Lease PDF (`Page 1 / 2`) with bottom `EditorToolDock`. **PASS** |
| `05_editor_page2.png` | `01` | Tapping `Next page` renders `Page 2 / 2` (`Form page 2`); `Previous page` returns to page 1. **PASS** |
| `06_editor_zoom.png` | `01` | Swiping `EditorToolDock` and tapping zoom button cycles `1.0x -> 1.5x -> 1.9x -> 1.0x`. **PASS** |
| `07_editor_text_dialog.png` | `01` | Tapping `Text` + canvas opens `Place Form Text`; 1-tap `Name` chip fills `Elena Vance`. **PASS** |
| `08_editor_text_placed.png` | `01` | Tapping `Place` commits `Text field: Elena Vance` directly onto Page 1. **PASS** |
| `09_editor_undo_bar.png` | `01` | Tapping placed annotation -> `Remove` deletes it and shows `Undo` bar; `Undo` restores it. **PASS** |
| `10_editor_check_placed.png` | `01` | Selecting `Check` and tapping canvas places `Checkmark` icon cleanly. **PASS** |
| `11_editor_date_placed.png` | `01` | Selecting `Date` and tapping canvas places formatted date `2026-12-05`. **PASS** |
| `12_editor_signature_placed.png` | `01` | Swiping dock to `Sign` and tapping `45%, 65%` places vector calligraphy signature cleanly. **PASS** |
| `13_editor_stamp_pro_gate.png` | `01` | Tapping `Stamp (Pro)` in Free tier opens `InkForm Pro Vision` upsell sheet (`Close` returns). **PASS** |
| `14_editor_export_dialog.png` | `01` | Tapping `Export PDF` flattens PDF and opens `Flattened PDF Ready` dialog with SHA-256 hash & `Share PDF`. **PASS** |
| `15_desk_recent_signed.png` | `01` | Returning `Back to Desk` shows Lease document under `Recent Drafting Desk` with `SIGNED` badge + SHA-256 banner. **PASS** |
| `16_desk_delete_dialog.png` | `01` | Tapping `Delete document` opens `Delete Document?` confirmation dialog; `Delete` restores empty Desk state. **PASS** |
| `17_scanner_camera_ready.png` | `02` | `Scan Form` tab (`nav_tab_scanner`) displays `Camera & Photo` stage with viewfinder, `Gallery`, and `Snap & Clean`. **PASS** |
| `18_scanner_cleanup_modes.png` | `02` | Switching `High-Contrast B&W` / `Vellum Clean` updates paper cleanup filter selection. **PASS** |
| `19_scanner_demo_bench.png` | `02` | Tapping `Demo Form Bench` shows all 3 offline templates; tapping Medical Release opens & returns cleanly. **PASS** |
| `20_vault_profiles.png` | `02` | `Vault` tab (`nav_tab_vault`) displays `Identity Profiles` & AES-256 banner cleanly with zero snackbar errors. **PASS** |
| `21_vault_profile_created.png` | `02` | `Add Identity Profile` -> entering `"QA Studio"` / `"Ada Lovelace"` -> `Encrypt & Save` persists & shows new profile. **PASS** |
| `22_vault_signatures.png` | `02` | `Signatures & Stamps` tab lists vector signature cards, `New Signature`, `New Initials`, and Free-tier `Company Stamps (Pro)`. **PASS** |
| `23_vault_signature_saved.png` | `02` | `New Signature` -> swipe ink stroke -> `Save` creates `"Primary Signature"` in Vault list (`Preview Pro` verified after). **PASS** |
| `24_settings_hub.png` | `03` | `Settings` tab (`nav_tab_settings`) renders FOSS offline vault card, plan card, Language picker card, Preferences. **PASS** |
| `25_settings_backup_dialog.png` | `03` | `Export Device Backup` writes `inkform-local-backup.json` and displays `Backup Complete` summary dialog. **PASS** |
| `26_settings_language_dialog.png` | `03` | `Change` language opens `Choose Language` dialog listing System Default + all 13 target locales cleanly. **PASS** |
| `27_settings_dark_theme.png` | `03` | Selecting `Drafting Slate` theme switch renders dark slate palette across cards, switches, and navigation bar cleanly. **PASS** |
| `28_subscription_free.png` | `03` | `View Plans & Compare Features` opens `InkForm Plans` in Free Plan state with full Free vs. Pro comparison table. **PASS** |
| `29_subscription_pro.png` | `03` | `Enable Pro Vision (Local Edition)` switches tier live to `InkForm Pro Vision Active`. **PASS** |
| `30_settings_privacy_dialog.png` | `03` | Navigating to Privacy Policy opens full scrollable legal modal (`Close` returns; Developer Switch confirms `Pro Vision`). **PASS** |
| `31_desk_pro_batch_complete.png` | `03` | Pro `Batch Auto-Fill 3-Form Packet` fills 52 fields across 3 forms and shows `Batch Packet Complete` + SHA-256 seal. **PASS** |
| `32_editor_pro_autofill_sheet.png` | `03` | Opening `Contractor W-9 & Direct Deposit` -> `Auto-Fill Vision` renders full `Auto-Field Vision Results` sheet with visible bottom CTA row. **PASS** |
| `33_editor_pro_autofilled.png` | `03` | Tapping `apply_detected_fields_btn` applies 8 detected fields onto Page 1 with confirmation snackbar. **PASS** |
| `34_editor_pro_stamp_placed.png` | `03` | Swiping dock to `Stamp` (unlocked in Pro) and tapping lower-right W-9 canvas places `VANCE ARCHITECTURE` stamp cleanly. **PASS** |
| `35_vault_pro_stamp_dialog.png` | `03` | Vault -> `Signatures & Stamps` -> `New Stamp` opens `New Official Stamp` customization dialog (`CERTIFIED COPY`). **PASS** |
| `36_vault_pro_stamp_created.png` | `03` | Tapping `Create Stamp` persists and renders `"CERTIFIED COPY / VERIFIED OFFLINE"` stamp card with snackbar confirmation. **PASS** |

*Play-flavor specific controls (`AuthScreen`, `LogoutConfirmDialog`, `DeleteAccountStageDialogs`) are additionally verified in Robolectric tests ([`PlayFirebaseIsolationTest.kt`](../app/src/testPlay/java/io/appfactory/inkform/platform/PlayFirebaseIsolationTest.kt)) and `ViewModelAndLifecycleTest.kt`.*

---

## 4. 13-Language Visual & RTL Audit (`26` Real KVM Emulator Screenshots)

Verified via [`scripts/maestro/capture_locale.yaml`](../scripts/maestro/capture_locale.yaml) + `adb shell cmd locale set-app-locales` on Android API 33 across all 13 target locales (`i18n_contact_sheet.png`, `0` crashes in `*_logcat.txt`):

| Locale | Android Res Dir | Screenshots Inspected | Translation Completeness | Layout, Font & RTL Verdict |
|---|---|---|---|---|
| `en` | `values` | `en_01_home.png`, `en_02_settings.png` | 100% (base) | **PASS** — Crisp serif display headers, clean chip spacing, bottom nav (`Desk / Scan Form / Vault / Settings`). |
| `es` | `values-es` | `es_01_home.png`, `es_02_settings.png` | 100% localized | **PASS** — No clipped buttons or banners; nav tabs (`Mesa / Escanear / Bóveda / Ajustes`) fit cleanly. |
| `pt-BR` | `values-pt-rBR` | `pt-BR_01_home.png`, `pt-BR_02_settings.png` | 100% localized | **PASS** — Proper Portuguese strings; nav tabs (`Mesa / Escanear / Cofre / Ajustes`) fit cleanly. |
| `fr` | `values-fr` | `fr_01_home.png`, `fr_02_settings.png` | 100% localized | **PASS** — Longer French copy wraps cleanly in cards; nav tabs (`Bureau / Scanner / Coffre / Paramètres`) fit cleanly. |
| `de` | `values-de` | `de_01_home.png`, `de_02_settings.png` | 100% localized | **PASS** — Shortened `nav_settings` to `"Optionen"` after catching `"Einstellung..."` truncation; now `Tisch / Scannen / Tresor / Optionen` renders unclipped. |
| `it` | `values-it` | `it_01_home.png`, `it_02_settings.png` | 100% localized | **PASS** — Cards and Settings switches render crisply; `Scrivania / Scansiona / Cassaforte / Impostazioni` fits cleanly. |
| `ja` | `values-ja` | `ja_01_home.png`, `ja_02_settings.png` | 100% localized | **PASS** — Brand & UI labels localized cleanly (`インクフォーム`); CJK glyphs and spacing crisp (`デスク / スキャン / 保管庫 / 設定`). |
| `ko` | `values-ko` | `ko_01_home.png`, `ko_02_settings.png` | 100% localized | **PASS** — Hangul script crisp; zero wrapping defects (`데스크 / 스캔 / 보관함 / 설정`). |
| `zh-CN` | `values-zh-rCN` | `zh-CN_01_home.png`, `zh-CN_02_settings.png` | 100% localized | **PASS** — Simplified Chinese characters crisp (`墨印表单`); nav tabs (`工作台 / 扫描 / 保险箱 / 设置`) well-proportioned. |
| `hi` | `values-hi` | `hi_01_home.png`, `hi_02_settings.png` | 100% localized | **PASS** — Devanagari matras/conjuncts render cleanly (`इंकफ़ॉर्म`, `डेस्क / स्कैन करें / वॉल्ट / सेटिंग्स`) without top/bottom clipping. |
| `id` | `values-in` | `id_01_home.png`, `id_02_settings.png` | 100% localized | **PASS** — Proper `values-in` mapping verified on API 33; nav tabs (`Meja / Pindai / Brankas / Setelan`) fit cleanly. |
| `tr` | `values-tr` | `tr_01_home.png`, `tr_02_settings.png` | 100% localized | **PASS** — Turkish diacritics (`İ`, `ş`, `ç`, `ğ`, `ü`) crisp; nav tabs (`Masa / Tara / Kasa / Ayarlar`) fit cleanly. |
| `ar` | `values-ar` | `ar_01_home.png`, `ar_02_settings.png` | 100% localized | **PASS (RTL)** — Full RTL mirroring across Desk header, action buttons, chips, Settings cards, switches, and bottom bar (`المكتب / مسح نموذج / الخزنة / الإعدادات`); proper Arabic numerals and diacritics. |
