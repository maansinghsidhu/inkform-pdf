# Design Identity — InkForm: Offline PDF Fill & Sign

**Package**: `io.appfactory.inkform`  
**Slug**: `inkform-pdf`  
**Tagline**: Fill, sign, and auto-detect paper or PDF forms 100% offline — zero watermarks, zero subscriptions.

---

## 1. Archetype
**Drafting Desk & Fountain Ink** *(Editorial Ink + Tactile Drafting Folio)*  
*(Deliberately distinct from Wave 1 apps: ChromaTrue's 18% middle-grey Optical Precision Instrument, LabelRay's Botanical Apothecary grocery HUD, and SplitLedger's Swiss Utility thermal receipt tape. InkForm feels like a calm, tactile architect's drafting table with warm cotton vellum sheets, Prussian fountain ink, and solid brass stationery tools.)*

---

## 2. Brand Mood & Core Visual Principle
Paperwork should feel serene, trustworthy, and unmistakably private—never like a hostile subscription trap or cramped desktop toolbar.
InkForm opens straight onto the user's **Drafting Desk** (zero login wall, zero multi-page onboarding carousel) with crisp paper-folio cards, deep Prussian fountain-ink call-to-actions, and tactile brass accents for signature seals and Vision Auto-Fill highlights.

- **Light Mode ("Warm Vellum Folio")**: Unbleached cotton vellum (`#FBF9F4`) and stationery stock (`#F4F0E6`), crisp white active document sheets (`#FFFFFF`), 1dp drafting-lead hairlines (`#DBD3C2`), and deep fountain-ink typography (`#161B22`).
- **Dark Mode ("Drafting Slate & Brass Lamp")**: Deep architectural slate (`#12161D`) and midnight folio surfaces (`#1D2430`) lit by luminous Prussian ink (`#8EB4E6`), warm desk-lamp brass nib (`#E5B45B`), and archival verdigris seals (`#6EE7B7`).

---

## 3. Color System (`ui/theme/Color.kt`)
### Signature Brand Palette (Default)
| Token | Light Mode | Dark Mode | Role |
| :--- | :--- | :--- | :--- |
| `background` | `#FBF9F4` | `#12161D` | Warm vellum paper / drafting slate desk |
| `surface` | `#F4F0E6` | `#171C24` | Stationery surface & bottom navigation |
| `surfaceContainerLow` | `#FFFFFF` | `#1D2430` | Active PDF/form folio cards & document stage |
| `surfaceContainer` | `#EFEAD9` | `#232B39` | Profile quick bar, tool trays, audit strips |
| `surfaceContainerHigh` | `#E4DEC8` | `#2C3647` | Pressed ink wells, nib thickness chips |
| `primary` | `#1D3557` | `#8EB4E6` | Prussian Ink Blue — primary buttons, ink strokes, focus rings |
| `onPrimary` | `#FFFFFF` | `#0A1D36` | High-contrast label on primary |
| `primaryContainer` | `#D7E2F1` | `#1B365D` | Active tool selection & filled field wash |
| `onPrimaryContainer` | `#0E1F38` | `#DCE8FA` | Text & icon on primary container |
| `secondary` | `#2B5B4E` | `#6EE7B7` | Archival Verdigris — signed state, SHA-256 verified badge |
| `secondaryContainer` | `#D4EBE3` | `#133A2E` | Signed / Verified status container |
| `onSecondaryContainer` | `#0E2B22` | `#C7F9E5` | Text on secondary container |
| `tertiary` | `#B5832A` | `#E5B45B` | Brass Nib Accent — Pro Auto-Field Vision, seals & stamps |
| `tertiaryContainer` | `#F7E8C8` | `#4A3309` | Detected Auto-Field highlight & Pro preview strip |
| `onTertiaryContainer` | `#3D2703` | `#FCE8BC` | Text on brass nib container |
| `error` | `#B42318` | `#F87171` | Wax Seal Crimson — delete, overwrite, checksum warning |
| `errorContainer` | `#FEE4E2` | `#4C1111` | Error & removal confirmation container |
| `onErrorContainer` | `#55160C` | `#FFDAD8` | Text on error container |
| `outline` | `#8C8474` | `#667080` | Input borders & field bounding frames |
| `outlineVariant` | `#DBD3C2` | `#2B3342` | 1dp drafting rule lines & sheet dividers |
| `onSurface` | `#161B22` | `#F2EFE9` | >= 13:1 high-contrast ink typography |
| `onSurfaceVariant` | `#4E5561` | `#B7BFC9` | >= 5.4:1 field metadata, page counts, secondary labels |

### Material You Dynamic Color Strategy
- **Default**: `false` — ships with InkForm's Prussian Ink, Brass Nib, and Warm Vellum identity so the drafting-desk aesthetic is unmistakable on first launch.
- **Settings Toggle**: `"Material You Dynamic Palette"` opt-in toggle in Settings applies Android 12+ dynamic wallpaper chrome while signature fountain-ink strokes remain selectable (`Prussian Blue`, `Archival Black`, `Crimson Seal`).

---

## 4. Typography Pairing (`res/font/` + `ui/theme/Type.kt`)
- **Display, Form Titles & Editorial Stamps**: **Newsreader** (`newsreader_regular.ttf`, `newsreader_semibold.ttf`, `newsreader_bold.ttf`, `newsreader_italic.ttf`) — classic high-contrast editorial serif for app headlines, document titles, signature prompts, and certification captions.
- **UI Labels, Controls & Field Inputs**: **Plus Jakarta Sans** (`plus_jakarta_sans_regular.ttf`, `plus_jakarta_sans_medium.ttf`, `plus_jakarta_sans_semibold.ttf`, `plus_jakarta_sans_bold.ttf`) — humanist clarity that scales cleanly up to `1.5x` without clipping.
- **Page Numbers, Dates, Coordinates & SHA-256 Checksums**: **JetBrains Mono** (`jetbrains_mono_regular.ttf`, `jetbrains_mono_medium.ttf`) with `fontFeatureSettings = "tnum"` on ALL page counters (`01 / 04`), field counts, dates, dimensions, and SHA-256 audit digests.

---

## 5. Signature Micro-Interactions & Haptics
1. **Velocity-Sensitive Bézier Fountain-Pen Signature Pad**:
   - Captures pointer paths on a ruled vellum card (`Canvas`) using quadratic midpoint Bézier interpolation and velocity-modulated stroke thickness (authentic fountain-nib feel), plus 3 ink wells (Prussian Blue, Archival Black, Crimson Seal) and nib weight slider.
2. **Tactile Stamp & Auto-Field Haptics**:
   - Crisp `HapticFeedbackType.LongPress` / `TextHandleMove` when stamping a signature, snapping a checkmark (`✓`) or cross (`✕`), locking a Pro Vision auto-filled field onto an underline/box, or sealing an exported PDF with a SHA-256 audit stamp.
3. **1-Tap Auto-Field Vision Cascade**:
   - Pro Auto-Field Vision highlights detected blank underlines, boxes, and checkboxes in Brass Nib gold (`#B5832A`) with inferred semantic labels (`Full Name`, `DOB`, `Address`, `ZIP`, `[ ] Yes`, `Signature`) and animates profile values into place cleanly.

---

## 6. Native Android Superpowers (Multi-Surface Integration)
1. **Default PDF Handler & System Share Target (`ACTION_VIEW` / `ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**:
   - Opens PDFs (`application/pdf`) and form photos (`image/*`) shared from Gmail, WhatsApp, or Files directly into InkForm's tap-to-fill studio in under 2 seconds.
2. **Pinned App Shortcuts (`res/xml/shortcuts.xml`)**:
   - `Snap & Sign Form` (launches Paper Form Scanner + Demo Bench)
   - `Sign Last PDF` (jumps directly to the most recent document in the editor)
   - `Identity Profiles` (opens encrypted profile manager)
3. **Jetpack Glance Home-Screen Widget (`InkForm Desk Widget`)**:
   - Shows active document status & signed count with 1-tap `Snap Form` and `Resume Last` actions directly from the home screen.

---

## 7. Non-Negotiable UX, Accessibility & Dual-Flavor Rules
- **Edge-to-Edge**: `enableEdgeToEdge()` with `safeDrawing` / `statusBarsPadding()` / `navigationBarsPadding()` / `imePadding()` across every screen, bottom sheet, and floating toolbar.
- **Adaptive Layout**: `WindowWidthSizeClass` switches cleanly between bottom `NavigationBar` on compact phones (`< 600dp`) and `NavigationRail` + two-pane Desk/Editor inspection on tablets and landscape screens.
- **Touch Targets & Contrast**: Minimum `48.dp` interactive targets on all icon buttons, checkmarks, field pins, and stamp controls; semantic `contentDescription` on every icon; `>= 4.5:1` contrast everywhere; tested up to `1.5x` font scale.
- **Zero Login Wall & Strict Flavor Isolation**:
  - `foss`: Zero Google Play Services, zero Firebase, zero `INTERNET` permission, zero trackers; uses open-source Tesseract 5 OCR + pure-Kotlin underline/box/checkbox geometry detection and local encrypted backups.
  - `play`: Adds optional Google Sign-In (`CredentialManager` + `googleid` + `FirebaseAuth` + optional `FirebaseConfig` / `FirebaseCrashlytics` guarded gracefully when unprovisioned) and bundled `ML Kit Text Recognition v2` behind `src/main/` interfaces.
