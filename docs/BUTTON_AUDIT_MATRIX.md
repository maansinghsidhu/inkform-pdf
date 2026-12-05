# InkForm PDF — Complete Button, Control & Feature Audit Matrix

**App**: InkForm PDF (`io.appfactory.inkform` FOSS / `com.inkformpdf` Play)  
**Audit Scope**: Every screen, navigation tab, dialog, bottom sheet, switch, chip, native widget, and app shortcut.  
**Status Legend**: `PASS` (verified real implementation), `FIXED` (defect or i18n gap fixed in this audit).

---

## 1. Root Navigation & Global Controls (`AppRoot.kt`)

| # | Screen / Host | Control / Button | Expected Real Function | Status |
|---|---|---|---|---|
| 1 | `MainTabScaffold` | Bottom Bar / Rail: `Desk` (`AppTab.DESK`) | Switches root tab to Drafting Desk (`DeskScreen`) and persists in `SavedStateHandle`. | PASS |
| 2 | `MainTabScaffold` | Bottom Bar / Rail: `Scan Form` (`AppTab.SCANNER`) | Switches root tab to Paper Form Scanner (`ScannerScreen`). | PASS |
| 3 | `MainTabScaffold` | Bottom Bar / Rail: `Vault` (`AppTab.VAULT`) | Switches root tab to Identity & Signature Vault (`VaultScreen`). | PASS |
| 4 | `MainTabScaffold` | Bottom Bar / Rail: `Settings` (`AppTab.SETTINGS`) | Switches root tab to Settings (`SettingsScreen`). | PASS |
| 5 | `AppRoot` | System Back (`BackHandler`) | Returns from Auth / Subscription / Editor back to main tabs cleanly. | PASS |

---

## 2. Drafting Desk Screen (`DeskScreen.kt`)

| # | Section / Dialog | Control / Button | Expected Real Function | Status |
|---|---|---|---|---|
| 6 | `DeskTopHeader` | `FREE TIER` / `PRO VISION` (`TierStampBadge`) | Opens `ProFeaturePreviewSheet` to inspect Pro features or toggle preview tier. | FIXED (added 8.dp spacing guard against long titles) |
| 7 | `DeskActionFolio` | `Open PDF` | Launches system `OpenDocument("application/pdf")`, validates PDF magic header & page count, persists to Room, opens Editor. | PASS |
| 8 | `DeskActionFolio` | `Snap Paper` | Navigates to `ScannerScreen` (`AppTab.SCANNER`). | PASS |
| 9 | `BatchPacketBanner` | `Pro: Batch Multi-Form Packet Auto-Fill` / `Batch Auto-Fill 3-Form Packet` | Free tier: opens `ProFeaturePreviewSheet`. Pro tier: auto-fills all 3 demo templates with active profile + signature + SHA-256 seals, exports flattened PDFs, opens `BatchPacketResultDialog`. | PASS |
| 10 | `BatchPacketResultDialog` | `Done` | Dismisses batch packet summary dialog. | PASS |
| 11 | `ActiveProfileStrip` | Profile `FilterChip`s (`Personal`, `Business`, `Family Member`, custom) | Selects active auto-fill identity profile & persists `isDefault` in `VaultRepository`. | FIXED (starter profile labels now localize across all 13 locales) |
| 12 | `DemoFormsStarterSection` | 3 Demo Form Cards (`Lease Renewal`, `Medical Release`, `Contractor W-9`) | Generates offline demo PDF in `filesDir/forms/`, stores in Room, opens `EditorScreen`. | FIXED (demo document titles now localize in Recent Desk & Editor) |
| 13 | `EmptyDeskCard` | `Try Sample Lease Form` (when desk is empty) | Creates and opens the first demo template (`lease_addendum`). | PASS |
| 14 | `DocumentFolioCard` | `Fill & Sign` | Opens the document in `EditorScreen`. | PASS |
| 15 | `DocumentFolioCard` | Export PDF icon (`Icons.Outlined.IosShare`) | Flattens annotations/signatures/stamps + optional SHA-256 footer into PDF and opens `ExportedPdfDialog`. | PASS |
| 16 | `DocumentFolioCard` | Delete icon (`Icons.Outlined.DeleteOutline`) | Opens `DeleteDocumentDialog` confirmation modal. | PASS |
| 17 | `DeleteDocumentDialog` | `Delete` / `Cancel` | `Delete` deletes DB record, annotations, local PDF/PNG, and exported PDF; `Cancel` aborts cleanly. | FIXED (dialog body localizes demo form title) |

---

## 3. PDF & Paper Editor Screen (`EditorScreen.kt` & `EditorDialogs.kt`)

| # | Section / Dialog | Control / Button | Expected Real Function | Status |
|---|---|---|---|---|
| 18 | `EditorTopBar` | Back arrow (`Back to Desk`) | Closes active document (`closeDocument()`) and returns to `DeskScreen`. | PASS |
| 19 | `EditorTopBar` | `Previous page` / `Next page` arrows (multi-page PDFs) | Decrements/increments `currentPageIndex` within bounds and re-renders page bitmap. | PASS |
| 20 | `EditorTopActionRow` | `Auto-Fill (Pro)` / `Auto-Fill Vision` | Free: opens `ProFeaturePreviewSheet`. Pro: runs OCR + Geometry + AcroForm fusion and opens `DetectedFieldsReviewSheet`. | PASS |
| 21 | `EditorTopActionRow` | `Export PDF` | Flattens all annotations/signatures/stamps + optional SHA-256 footer to PDF, updates document status to `SIGNED`, opens `ExportedPdfDialog`. | PASS |
| 22 | `DocumentPageCanvas` | Tap page canvas | Deselects active annotation if selected; with `TEXT` opens `TextPlacementDialog`; with `CHECKMARK`/`CROSS`/`DATE`/`SIGNATURE`/`INITIALS`/`STAMP` immediately places annotation at normalized coordinates. | PASS |
| 23 | `DocumentPageCanvas` | Tap / Drag annotation | First tap selects annotation (reveals `EditorSelectionActionBar`); second tap on `TEXT`/`DATE` opens `TextPlacementDialog` to edit; drag moves & persists normalized position. | PASS |
| 24 | `EditorSelectionActionBar` | `Edit`, `Remove`, `Deselect` (`X`) | `Edit` opens `TextPlacementDialog`; `Remove` deletes annotation and shows `EditorUndoDeleteBar`; `Deselect` clears selection. | PASS |
| 25 | `EditorUndoDeleteBar` | `Undo`, `Dismiss` (`X`) | `Undo` restores deleted annotation to Room & canvas; `Dismiss` clears undo state. | PASS |
| 26 | `EditorToolDock` | Tool chips: `Text`, `Check`, `Cross`, `Date`, `Sign`, `Initials`, `Stamp (Pro)` | Selects active editor tool (`Stamp` opens `ProFeaturePreviewSheet` in Free tier, selects Stamp tool in Pro tier). | PASS |
| 27 | `EditorToolDock` | `Draw Sig` | Opens `SignaturePadDialog` directly from the Editor. | PASS |
| 28 | `EditorToolDock` | Zoom button (`1.0x` / `1.5x` / `1.9x`) | Cycles canvas zoom (`1.0f -> 1.45f -> 1.9f -> 1.0f`). | PASS |
| 29 | `TextPlacementDialog` | Input field, 1-Tap Quick Chips (`Name`..`Today`), Ink swatches, Delete icon, `Cancel`, `Place` | Populates text from profile/date chips, sets ink color, edits/deletes/commits annotation to Room. | PASS |
| 30 | `DetectedFieldsReviewSheet` | Field checkboxes, editable value fields, `Cancel`, `Auto-Fill N Fields` | Toggles/edits inferred fields and applies selected annotations onto the form. | PASS |
| 31 | `ExportedPdfDialog` | `Done`, `Share PDF` | `Done` dismisses; `Share PDF` creates `FileProvider` URI and opens Android `ACTION_SEND` chooser. | PASS |

---

## 4. Paper Form Scanner Screen (`ScannerScreen.kt`)

| # | Stage | Control / Button | Expected Real Function | Status |
|---|---|---|---|---|
| 32 | Header | `Camera & Photo` / `Demo Form Bench` chips | Switches between camera/gallery scanner and offline demo form bench. | PASS |
| 33 | `CleanupModeSelector` | `Vellum Clean`, `High-Contrast B&W`, `Original` chips | Updates cleanup mode and re-processes preview bitmap if present. | PASS |
| 34 | `CameraFallbackCard` | `Enable Camera Scanner` | Requests runtime `CAMERA` permission via `ActivityResultContracts.RequestPermission`. | PASS |
| 35 | `CameraFallbackCard` | `Gallery Photo` | Launches `ActivityResultContracts.GetContent("image/*")`, decodes & shadow-cleans image into `CLEANED_PREVIEW`. | FIXED (ensures `showDemoBench` resets when preview image loads) |
| 36 | `CameraFallbackCard` | `Demo Bench` | Switches stage to `DEMO_BENCH`. | PASS |
| 37 | `CameraCaptureView` | Torch toggle icon (`Flash`) | Enables/disables CameraX torch. | PASS |
| 38 | `CameraCaptureView` | `Gallery` / `Snap & Clean` | `Gallery` opens image picker; `Snap & Clean` captures CameraX photo and runs `PaperFormImageProcessor.cleanPaperScan`. | PASS |
| 39 | `CleanedScanPreviewCard` | Form Title field, `Retake`, `Fill & Sign Form` | `Retake` discards preview & temp cache; `Fill & Sign Form` saves PDF + PNG to Room and opens Editor. | PASS |
| 40 | `DemoFormBenchList` | 3 Demo Form Cards | Creates/opens selected demo form in Editor. | PASS |

---

## 5. Identity & Signature Vault Screen (`VaultScreen.kt`)

| # | Sub-Tab / Dialog | Control / Button | Expected Real Function | Status |
|---|---|---|---|---|
| 41 | Header | `Identity Profiles` / `Signatures & Stamps` chips | Switches between encrypted profiles and signatures/stamps vault. | PASS |
| 42 | `ProfilesVaultList` | `ProfileCard` radio selection | Sets active profile & persists `isDefault` in encrypted Room DB. | PASS |
| 43 | `ProfilesVaultList` | Edit icon, Delete icon, `Add Identity Profile`, `Create First Profile` | Opens `ProfileEditorDialog` for create/edit, or deletes profile from Room. | PASS |
| 44 | `ProfileEditorDialog` | Category chips, 11 encrypted fields, `Cancel`, `Encrypt & Save` | Encrypts PII via AES-256-GCM (`ProfileCryptoEngine`) and saves to Room. | PASS |
| 45 | `LockedSignatureVaultCard` | `Unlock Signature Vault` (Pro + Biometric Lock enabled) | Prompts `BiometricPrompt` (or cleanly unlocks if device has no enrolled lock). | PASS |
| 46 | `SignaturesAndStampsList` | `New Signature`, `New Initials`, `Draw Signature` | Opens `SignaturePadDialog` in signature or initials mode. | PASS |
| 47 | `SignaturePadDialog` | Mode chips (`Signature`/`Initials`), Label, 3 Ink wells, Nib slider, Draw pad, `Undo`, `Clear`, `Cancel`, `Save` | Captures pressure-smoothed Bézier strokes and saves vector signature to Room. | PASS |
| 48 | `SignatureVaultCard` | Card tap, Delete icon | Selects active signature or deletes signature from Room. | PASS |
| 49 | `StampsSectionHeader` / `StampVaultCard` | `Preview Pro` (Free) / `New Stamp` (Pro), card tap, Delete icon | Free opens `ProFeaturePreviewSheet`; Pro opens `StampEditorDialog` (`Title`, `Subtitle`, 4 styles, 4 inks, `Create Stamp`), selects or deletes stamp. | PASS |

---

## 6. Settings, Subscription & Auth Screens (`SettingsScreen.kt`, `SubscriptionScreen.kt`, `AuthScreen.kt`)

| # | Screen / Card | Control / Button | Expected Real Function | Status |
|---|---|---|---|---|
| 50 | `AccountAndSyncSection` | FOSS: `Export Device Backup` | Writes portable JSON backup to `filesDir/backups/inkform-local-backup.json` and opens `BackupSummaryDialog`. | FIXED (FOSS/Play mode title, description & backup summary fully localized) |
| 51 | `AccountAndSyncSection` | Play: `Sign In / Create Account`, `Log Out`, `Sync Now`, `Delete Account` | Opens `AuthScreen`, opens `LogoutConfirmDialog`, runs cloud/local sync, or runs multi-stage `DeleteAccountStageDialogs`. | PASS |
| 52 | `SubscriptionSummaryCard` | `View Plans & Compare Features` / `Manage Plan` | Opens `SubscriptionScreen`. | PASS |
| 53 | `LanguageSectionCard` | Language card -> `LanguagePickerDialog` (System Default + 13 locales + `Cancel`) | Applies per-app locale via `AppLocaleManager.setApplicationLocale` (`LocaleManager` on API 33+ / `recreate()` on API 26-32). | FIXED (added 12.dp spacing guard) |
| 54 | `AppPreferencesCard` | Theme chips (`System`, `Warm Vellum`, `Drafting Slate`), Dynamic Color switch, Haptics switch, 3 Ink swatches, 3 Date format chips | Persists each preference to DataStore and immediately updates theme/haptics/ink/date formatting. | PASS |
| 55 | `SecurityAndExportCard` | `Biometric Signature Vault Lock` switch, `SHA-256 Audit Seal on Export` switch | Persists to DataStore; enforces vault lock in Pro tier and SHA-256 footer on PDF export. | PASS |
| 56 | `DataAndPrivacyCard` | `Export Device Backup` / `Export Backup Snapshot`, `Clear Temporary Cache`, `Privacy Policy`, `Terms of Service` | Triggers backup export, opens `ClearCacheConfirmDialog` (`Clear Cache` / `Cancel`), or opens `LegalDocumentDialog`. | PASS |
| 57 | `AboutAndGrowthCard` | `Rate InkForm`, `Share InkForm`, `Send Feedback`, `Version • Open-Source Licenses` | Opens GitHub/Play URL, shares app link, launches `mailto:` intent (with localized snackbar fallback), or opens Licenses dialog. | PASS |
| 58 | `DeveloperPreviewSection` | Expand header, `Preview Pro Tier` switch | Expands QA switcher and toggles `AppTier.FREE <-> AppTier.PRO` (`EntitlementRepository`). | PASS |
| 59 | `SubscriptionScreen` | Back button, Plan radio cards (Play), Upgrade/Preview button, `Restore`, `Manage on Play`, `Terms`/`Privacy` links | Navigates back, selects plan, toggles preview/billing, restores entitlements, opens Play subscriptions, opens legal dialogs. | PASS |
| 60 | `AuthScreen` (Play only) | Back button, `Continue with Google`, `Sign In`/`Create Account` tabs, Name/Email/Password + show/hide eye, `Forgot password?`, Submit, `Continue Without Account` | Validates inputs, triggers Credential Manager or Email/Password Auth, opens `ForgotPasswordDialog`, or returns offline. | PASS |
| 61 | `ProFeaturePreviewSheet` | Preview Pro `Switch` (Debug), `Close`, `Compare Plans` | Toggles Pro preview, closes sheet, or navigates to `SubscriptionScreen`. | PASS |

---

## 7. Native Android Superpowers (`InkFormGlanceWidget.kt`, `shortcuts.xml`, `MainActivity.kt`)

| # | Component | Action / Trigger | Expected Real Function | Status |
|---|---|---|---|---|
| 62 | `InkFormGlanceWidget` | `Snap Form` / `Sign Last` widget buttons | Launches `MainActivity` with `ACTION_SNAP_FORM` / `ACTION_SIGN_LAST`, routing straight to Scanner or most recent PDF. | PASS |
| 63 | `shortcuts.xml` | App Shortcuts: `Snap & Sign`, `Sign Last PDF`, `Profiles` | Launches `MainActivity` directly to Scanner, Editor (last PDF), or Vault. | PASS |
| 64 | `MainActivity` | `ACTION_VIEW` (PDF), `ACTION_SEND` / `ACTION_SEND_MULTIPLE` (PDF or Image) | Imports shared/opened PDF into Editor or processes shared image into Scanner cleanup preview. | PASS |
