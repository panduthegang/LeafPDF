<p align="center">
  <img src="docs/leafpdf_banner.jpg" alt="LeafPDF — Offline PDF & Image Studio" width="100%" />
</p>

<h1 align="center">LeafPDF</h1>

<p align="center">
  <strong>100% Offline Android PDF Maker &amp; Image Utility Studio</strong><br />
  Crafted with Jetpack Compose, Material 3, and a calm sage-mint editorial design system.
</p>

<p align="center">
  <a href="https://github.com/panduthegang/LeafPDF/actions/workflows/build-apk.yml">
    <img src="https://github.com/panduthegang/LeafPDF/actions/workflows/build-apk.yml/badge.svg" alt="Build Android APK" />
  </a>
  <a href="https://panduthegang.github.io/LeafPDF/">
    <img src="https://img.shields.io/badge/Website-Download%20APK-1B5E3A" alt="Download Website" />
  </a>
  <a href="https://github.com/panduthegang/LeafPDF/releases">
    <img src="https://img.shields.io/github/v/release/panduthegang/LeafPDF?color=1B3C2B&label=Latest%20Release" alt="Download APK" />
  </a>
  <img src="https://img.shields.io/badge/Min%20SDK-24%20(Android%207.0)-6C727A" alt="Min SDK 24" />
  <img src="https://img.shields.io/badge/Offline-100%25%20On--Device-2E7D52" alt="100% Offline" />
</p>

---

## Overview

**LeafPDF** lets you create multi-page PDFs from photos or camera captures, convert between image formats (`JPG`, `PNG`, `WEBP`), extract PDF pages to images, compress/resize photos, shrink large PDFs down to 1–2 MB, merge multiple PDFs, and lock/unlock PDFs with passwords — **completely offline** with zero cloud uploads, zero ads, and zero broad storage permissions.

All created files are stored cleanly in your in-app **Library** and can also be auto-exported to your device's `Documents/LeafPDF` and `Pictures/LeafPDF` folders, shared via system sharesheet, or saved anywhere with **Save Copy As**.

---

## Features

- **Images to PDF (Multi-Page PDF Maker)**
  - Pick 1 or multiple images via the zero-permission Android Photo Picker (`PickMultipleVisualMedia`) or capture documents live with the **Camera**.
  - Reorder pages up/down, rotate individual photos by 90°, and automatically normalize EXIF camera orientation.
  - Customize output filename, page size (**A4**, **US Letter**, **Fit Image**), margins (**None**, **Compact**, **Standard**), and image quality.
- **Format Converter (`JPG` / `PNG` / `WEBP`)**
  - Batch convert photos offline with adjustable output quality and instant switching across image tools (`PDF Maker`, `Convert`, `Compress`).
  - Choose background fill (**Pure White**, **Soft Sage**, or **Charcoal**) when flattening transparent PNGs to JPG.
- **PDF to Images (Page Extractor)**
  - Pick any PDF from device storage or directly from your LeafPDF Library.
  - Render every page cleanly into **PNG** or **JPG** images at **Standard** or **Crisp High DPI**.
- **Compress & Resize Image**
  - Scale image dimensions (`100%`, `75%`, `50%`) and tune compression quality (`25%–95%`) with live before-and-after savings (`MB → KB • % saved`).
- **Merge PDFs**
  - Select 2+ PDFs, reorder them, view total combined page count, and merge into a single PDF document offline.
- **Split PDF**
  - Split any multi-page PDF into your chosen number of output PDFs using custom page ranges (`From – To`), single-page extraction, or one-tap **1 Page Each** / **Auto-Fill Evenly** helpers while preserving lossless text and layout.
- **Compress PDF (50+ MB → 1–2 MB Offline Shrinker)**
  - Choose between **Balanced** (recompresses embedded images via `pdfbox-android` while keeping selectable PDF text intact), **Under 2 MB**, or **Under 1 MB** targets for strict portal/form uploads.
  - Uses memory-safe single-page streaming and adaptive JPEG byte-budget optimization when heavy scanned or vector PDFs must hit a strict `1 MB` or `2 MB` cap.
- **Lock / Unlock PDF (Offline Password Security)**
  - Encrypt any PDF with 128-bit password protection and optional printing restrictions using on-device **Apache PDFBox Android**.
  - Unlock password-protected PDFs locally when you provide the password.
- **Quick Share-Sheet Target (`Send to LeafPDF`)**
  - Share single or multiple photos or PDFs directly from Android Gallery, Files, or messaging apps into LeafPDF.
  - Shared photos open straight into the image studio with quick-switching between PDF Maker, Converter, and Compressor; shared PDFs open a quick router for Compress, Lock/Unlock, Extract, or Merge.
- **Offline Library & Draggable Preview Sheet**
  - Search by filename, filter by `All Files`, `PDFs`, or `Images`, and sort by Newest, Largest, or Name A–Z.
  - Tap any PDF to preview rendered pages inside a smooth Material 3 bottom sheet, or rename, share, extract, compress, lock/unlock, convert, and delete files.
- **Theme & Persistent Preferences**
  - Switch between **System** (default), crisp **Light**, or OLED **Dark** (`White & Black`) theme right from Preferences, alongside default PDF page size, margins, quality, and auto-export via Jetpack DataStore.

---

## Design System

LeafPDF supports both **Sage-Mint Light** and **Pure Black & White Dark** Material 3 themes (following System by default):
- **Light & Dark Palettes**: Atmospheric sage canvas (`#F5F7F4` → `#C8E2CA`) with crisp `#FFFFFF` cards and **Forest Emerald** (`#1B3C2B`) primary buttons in Light mode, and pure OLED Black (`#000000`) & crisp White (`#FFFFFF`) monochrome styling (zero green) in Dark mode.
- **Typography**: Bundled local **Plus Jakarta Sans** (`res/font/plus_jakarta_sans.ttf`).
- **Navigation**: Floating pill bottom bar with spring scale transitions and radial mint active halo.
- **Adaptive & Edge-to-Edge**: Dynamic `enableEdgeToEdge()` status/nav bar contrast across themes, `48.dp` accessible touch targets, and `FlowRow` responsive badges across compact phones and tablets.

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| **Language** | Kotlin |
| **UI Framework** | Jetpack Compose + Material Design 3 |
| **Architecture** | MVVM (`AndroidViewModel` + `StateFlow` / `collectAsStateWithLifecycle`) |
| **PDF Engine** | Android `PdfDocument` / `PdfRenderer` + `pdfbox-android` (`2.0.27.0`) for offline encryption/unlocking |
| **Image Processing** | `BitmapFactory`, `Bitmap.compress`, `android.media.ExifInterface` |
| **Media & Storage** | Android Photo Picker, Camera (`TakePicture`), Storage Access Framework, Share Sheet (`ACTION_SEND`), `MediaStore`, `FileProvider` |
| **Image Loading** | Coil Compose (`2.7.0`) with downsampled `ImageRequest` |
| **Preferences** | Jetpack DataStore (`androidx.datastore:datastore-preferences`) |
| **Concurrency** | Kotlin Coroutines (`Dispatchers.IO`) |
| **CI / CD** | GitHub Actions (`ubuntu-latest`, JDK 21, R8 Release APK artifact & GitHub Release) |

---

## Getting Started

### Option 1: Download Pre-built APK
1. Visit the **[LeafPDF Download Website](https://panduthegang.github.io/LeafPDF/)** (or go to **[Releases](https://github.com/panduthegang/LeafPDF/releases)**).
2. Tap **Download Latest APK** to get the newest `LeafPDF-v1.0.x.apk` automatically.
3. Install it on any Android 7.0+ (API 24+) device.

### Option 2: Build Locally from Source

#### Prerequisites
- **Android Studio** (Ladybug or newer) with **JDK 21**
- **Android SDK** (Compile SDK 36, Min SDK 24)

#### Setup & Run
```bash
# 1. Clone the repository
git clone https://github.com/panduthegang/LeafPDF.git
cd LeafPDF

# 2. Make the Gradle wrapper executable (macOS / Linux)
chmod +x gradlew

# 3. Build the debug APK
./gradlew assembleDebug
```

The compiled APK will be generated at:
```
app/build/outputs/apk/debug/app-debug.apk
```

To install directly onto a connected device via ADB:
```bash
./gradlew installDebug
```

---

## Project Structure

```text
LeafPDF/
├── .github/workflows/
│   └── build-apk.yml                # GitHub Actions CI to build & release signed R8 APK
├── docs/
│   ├── index.html                   # Sage-Mint GitHub Pages download website
│   └── leafpdf_banner.jpg           # Repository & website showcase banner
├── app/src/main/
│   ├── AndroidManifest.xml          # FileProvider & zero-storage-permission manifest
│   ├── java/com/example/
│   │   ├── MainActivity.kt          # Edge-to-edge host, splash, floating pill nav & overlays
│   │   ├── data/
│   │   │   ├── Models.kt            # Immutable state, enums & tool models
│   │   │   └── PreferencesRepository.kt
│   │   ├── engine/
│   │   │   └── OfflineMediaEngine.kt # Offline PDF/image conversion, merge & extraction
│   │   └── ui/
│   │       ├── LeafPdfViewModel.kt
│   │       ├── Formatting.kt
│   │       ├── components/DesignSystem.kt
│   │       ├── screens/
│   │       │   ├── StudioScreen.kt
│   │       │   ├── ToolWorkspaceScreen.kt
│   │       │   ├── ToolSharedComponents.kt
│   │       │   ├── LibraryScreen.kt
│   │       │   ├── DetailViewerSheet.kt
│   │       │   └── SettingsScreen.kt
│   │       └── theme/
│   │           ├── Color.kt
│   │           ├── Theme.kt
│   │           └── Type.kt
│   └── res/
│       ├── font/plus_jakarta_sans.ttf
│       └── xml/file_paths.xml
└── README.md
```

---

## Privacy & Permissions

LeafPDF is designed with privacy-first offline principles:
- **Zero Storage Permissions**: Uses the system Android Photo Picker and Storage Access Framework (`OpenDocument` / `CreateDocument`) rather than requesting `READ_EXTERNAL_STORAGE` or `READ_MEDIA_IMAGES`.
- **Zero Network Calls**: Every PDF and image operation executes locally on your device.
