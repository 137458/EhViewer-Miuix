<p align="right">
  <a href="/README.md">
  简体中文
  </a>
  <span> | </span>
  <strong>English</strong>
  <span> | </span>
  <a href="/docs/README/zh-tw.md">
  正體中文
  </a>
  <span> | </span>
  <a href="/docs/README/ja.md">
  日本語
  </a>
</p>

<h1 align="center">
  <img src="../images/launcher_icon.svg" width="160" alt="EhViewer MIUIX">
  <br>EhViewer MIUIX<br>
</h1>

<p align="center">
  <a href="https://github.com/137458/EhViewer-Miuix/releases"><img src="https://img.shields.io/github/v/release/137458/EhViewer-Miuix" alt="Release"></a>
  <a href="/LICENSE"><img src="https://img.shields.io/badge/License-GPLv3-blue.svg" alt="LICENSE"></a>
  <a href="https://github.com/137458/EhViewer-Miuix/issues"><img src="https://img.shields.io/github/issues/137458/EhViewer-Miuix" alt="Issues"></a>
  <img src="https://img.shields.io/badge/Platform-Android%208.0%2B-green.svg" alt="Android">
  <img src="https://img.shields.io/badge/Design-MIUIX%20%2F%20HyperOS-FF6900.svg" alt="Design">
  <img src="https://img.shields.io/badge/Language-Kotlin%202.4-7F52FF.svg" alt="Kotlin">
</p>

<div align="center">
  <h3>
    <a href="#overview">Overview</a>
    <span> | </span>
    <a href="#features">Features</a>
    <span> | </span>
    <a href="#download--installation">Download</a>
    <span> | </span>
    <a href="#system-requirements">Requirements</a>
    <span> | </span>
    <a href="#faq">FAQ</a>
    <span> | </span>
    <a href="#credits--heritage">Credits</a>
    <span> | </span>
    <a href="#license">License</a>
  </h3>
</div>

---

## Important Notice & Anti-Fraud Advisory

> [!IMPORTANT]
> **Official Distribution Channel**:
> This project is a free, non-commercial open-source project. **Official releases are distributed solely via GitHub Releases**.
> Any websites claiming to be the "official EhViewer website", charging subscription fees, selling VIP memberships, or offering repackaged APKs with unauthorized modifications are fraudulent and potentially malicious. Always verify the repository URL and release signatures.

---

## Overview

**EhViewer MIUIX** is a high-performance EhViewer client reimagined for the Xiaomi HyperOS / MIUI ecosystem and modern Android devices.

Powered by Kotlin Multiplatform and Jetpack Compose, the application integrates `top.yukonga.miuix.kmp` and a custom physical shader rendering pipeline to deliver an authentic HyperOS visual aesthetic and fluid micro-interactions.

---

## Features

- **MIUIX Design System**: Complete overhaul incorporating native MIUIX design specifications, including top app bars, card containers, grouped preference settings, window dialogs, and bottom sheets.
- **Liquid Glass Floating Bottom Bar**:
  - **SDF Lens Refraction**: Physics-based refraction and index calculation using signed distance fields.
  - **Chromatic Dispersion**: Realistic optical color dispersion and specular edge reflections.
  - **Dual Backdrop Sampling**: Multi-layer backdrop blur and real-time texture compositing.
  - **Damped Drag Physics**: Dynamic physics spring model with damped drag gestures and device tilt reflections.
- **Progressive Blur Top Bar (BlurredBar)**:
  - Xiaomi HyperOS-compliant progressive texture blur, blending smoothly from full blur in the status bar down to pixel-sharp content.
  - Coordinated scroll expansion and collapse between large and small title headers.
- **Squircle Superellipse Curvature**:
  - Continuous curvature geometry on cards, thumbnails, and interactive surfaces for seamless, modern aesthetics.
- **Adaptive Layout for Tablets and Foldables**:
  - Responsive screen size adaptation.
  - Seamlessly transforms from the floating bottom bar to a vertical NavigationRail in landscape or large-screen modes, with responsive multi-column gallery grids.
- **Hardware Shader Compatibility (RuntimeShaderCompat)**:
  - Utilizes hardware AGSL shaders on Android 13+ (API 33+) for physics refraction and blur.
  - Seamlessly falls back to optimized native graphics pipelines on earlier Android releases.
- **Rich Gallery & Reader Experience**:
  - Multi-threaded asynchronous preloading with smooth pan and zoom.
  - Supports vertical scrolling, left-to-right, right-to-left, webtoon continuous scrolling, and dual-page viewing modes.
  - Comprehensive tag searching, category filtering, image reverse search, and search history.
- **Robust Download & Archive Management**:
  - Multi-task parallel downloading, automatic retry logic, custom storage paths, and ZIP / CBZ archive export.
- **Windows Desktop App (Kotlin Multiplatform shared core)**:
  - Shares the same data layer (Room / DataStore / Cookie / networking) and parsing core (list, detail, page, MPV pToken and sign-in parsers live in the shared layer) with the mobile app.
  - Single-window page navigation: all pages (library with history / favorites / online tabs, gallery detail, reader and settings) live in one native window as a page stack (Esc / Ctrl+W goes back one level, Ctrl+Q quits the app); the window title follows the top page, position and size are remembered across sessions, and a single-instance lock prevents concurrent launches from corrupting data.
  - Online browsing & search: online gallery list, keyword remote search with bidirectional cursor pagination; proxy via settings or environment variables; clicking a tag on a detail page drives the library search and returns to the library automatically; the detail pane includes a horizontally scrolling preview strip (V1 direct links and V2 sprite-cell clipping) and a comments section.
  - Gallery detail: official gdata metadata hydration, favorite toggle sync, fullscreen cover preview and comment display (uploader first, collapsible, clickable links).
  - Reader: extracts all page links from the detail page and shows real images fullscreen; ←/→ and PageUp/PageDown/Space paging (flips with RTL reading direction), Home/End first/last page, mouse-wheel paging, pinch zoom (1x-5x) plus Ctrl+=/-/0 keyboard zoom with percentage badge, arrow-key panning while zoomed, jump-to-page, F5 reload current page, image context menu (copy URL / open in browser / save to Downloads), F11 fullscreen, tap-to-retry on failure and next-page prefetch.
  - Keyboard & tray: Ctrl+O quick open (URL / GID+Token), Ctrl+R/F5 refresh, Ctrl+Q quit, F11 fullscreen, F1 shortcut guide (with reader section); tray icon with close-to-tray protection.
  - Data safety: history and favorite deletions offer one-click undo in the notification, clearing all history requires confirmation, session-restore window limit is configurable, and cookies persist with DPAPI encryption.
  - System: About dialog (version and releases page) and update check on startup.

---

## Download & Installation

Download the latest distribution package from [GitHub Releases](https://github.com/137458/EhViewer-Miuix/releases) page:

| Artifact File | OS Target | Architecture | Notes & Guidance |
|:---|:---|:---|:---|
| `EhViewer-*-default-arm64-v8a.apk` | Android 8.0+ (API 26+) | 64-bit ARM | **Recommended for modern devices**. Full package name `moe.tarsin.ehviewer.miuix`, streamlined without legacy compat layers |
| `EhViewer-*-default-universal.apk` | Android 8.0+ (API 26+) | Universal | Universal fallback package; this project only bundles arm64-v8a, so its binaries match the arm64-v8a artifact |
| `EhViewer-*-marshmallow-arm64-v8a.apk` | Android 7.0 ~ 7.1 (API 24+) | 64-bit ARM | **Legacy fallback build**. Full package name `moe.tarsin.ehviewer.m`, bundles desugaring and backward compat support |
| `EhViewer-*-marshmallow-universal.apk` | Android 7.0 ~ 7.1 (API 24+) | Universal | Legacy universal fallback package |
| `EhViewer-*-mapping.txt` | Universal | Symbols | **Not an APK**. R8 ProGuard de-obfuscation mapping table for developers to analyze crash stacks |

> Artifact names above are how they are published on GitHub Releases; local builds write to `app/build/outputs/apk/<variant>/release/`.

### Windows Desktop (from source)

No prebuilt desktop artifact is published yet; build and run from source with JDK 21:

```bash
./gradlew :desktop:run          # run directly
./gradlew :desktop:desktopFatJar # build a single runnable fat jar
java -jar desktop/build/libs/desktop-all.jar
```

Desktop gallery lists and details require the Rust JNI library `ehviewer_rust`. On Windows x64, build `app/src/main/rust` with the `jvm` feature for `x86_64-pc-windows-gnu`. The DLL is not checked in.

Both `:desktop:run` and `:desktop:desktopFatJar` run `:desktop:copyRustDll` automatically. Gradle looks for `app/src/main/rust/target-desk/x86_64-pc-windows-gnu/release/ehviewer_rust.dll` first and falls back to a manually placed `desktop/src/desktopMain/resources/native/ehviewer_rust.dll`. It stages the DLL in `desktop/build/generated/rustDll/` and leaves the original file untouched. At runtime, set the `EHVIEWER_RUST_DLL` system property or environment variable to an absolute DLL path to override the bundled copy.

### Installation Tips

1. Download the appropriate `.apk` file and install it on your device.
2. **Background Download Optimization (HyperOS / MIUI)**:
   - Navigate to system Settings -> Apps -> Manage apps -> EhViewer.
   - Change Battery saver to "No restrictions" and enable Autostart to ensure uninterrupted background downloads when the screen is locked.
3. **Display Recommendation**:
   - Android 13 or newer is recommended to enjoy full hardware AGSL lens refraction and progressive blur effects.

---

## System Requirements

- **Minimum Version**:
  - `default` variant: Android 8.0 (API 26) or higher (`minSdk = 26`).
  - `marshmallow` variant: Android 7.0 (API 24) or higher (`minSdk = 24`).
- **Recommended Environment**:
  - Android 13 (API 33) or higher.
  - Xiaomi HyperOS / MIUI platform.
  - Modern mobile chipset supporting RuntimeShader hardware acceleration.

---

## FAQ

### 1. Why do I see "Permission Denied", "Sad Panda", or gallery loading failures?
- Ensure you have successfully logged in to your account.
- Certain galleries and ExHentai content require accounts with specific access privileges. You can log in via the built-in WebView or manually import valid authentication cookies.

### 2. What causes the HTTP 509 error?
- HTTP 509 signifies image quota exhaustion (Image limit exceeded).
- This is a server-side limitation applied per IP address or account over a rolling window. It is not an application defect. Switch network routes, obtain a new IP address, or wait for the quota to reset.

### 3. Connection timeouts or network failures?
- Verify your network proxy and routing configurations. Ensure EhViewer is not inadvertently blocked or misrouted by your proxy client.
- When in restricted network environments, use standard compliant network proxies and verify built-in Hosts and DNS settings in the app.

### 4. Storage or download access errors?
- On Android 11 and later, due to scoped storage requirements, please grant the app all necessary file management permissions in system settings.
- When selecting custom download directories, use the system document picker to select public Documents or Download folders.

---

## Credits & Heritage

The evolution of EhViewer reflects the dedication of many open-source contributors and pioneers across the years:

### Project Founders & Fork Maintainers
- [seven332 (Hippo)](https://github.com/seven332) — Founder and original creator of EhViewer.
- [NekoInverter](https://github.com/NekoInverter) — Early modernization and architectural contributions.
- [Tarsin Norbin](https://github.com/TarsinNorbin) — Key maintainer during modern EhViewer evolution.
- [FooIbar](https://github.com/FooIbar/EhViewer) — High-performance Compose rewrite and evolution fork.
- [xiaojieonly (SXJ)](https://github.com/xiaojieonly/Ehviewer_CN_SXJ) — Long-term maintenance and rich functional feature additions.

### UI Frameworks & Shader Engines
- [top.yukonga.miuix.kmp](https://github.com/miuix-kotlin-multiplatform/miuix) — Kotlin Multiplatform MIUIX / HyperOS component library.
- [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) — Liquid glass physical lens and AGSL distance field shader pipeline.
- [InstallerX-Revived](https://github.com/rosan/InstallerX-Revived) (Rosan) — Floating bottom bar damped drag physics and micro-interaction references.

### Open-Source Dependencies
- [AOSP](https://source.android.com/) & [AndroidX](https://developer.android.com/jetpack/androidx)
- [Jetpack Compose](https://developer.android.com/jetpack/compose) & [Compose Multiplatform](https://www.jetbrains.com/lp/compose-multiplatform/)
- [Kotlin](https://kotlinlang.org/) & [Kotlinx Coroutines](https://github.com/Kotlin/kotlinx.coroutines)
- [Ktor](https://ktor.io/)
- [Coil](https://coil-kt.github.io/coil/)
- [Compose Destinations](https://composedestinations.rafaelcosta.xyz/)
- [Arrow](https://arrow-kt.io/)
- [Telephoto](https://github.com/saket/telephoto)
- [libarchive](https://www.libarchive.org/)

---

## Disclaimer

1. **Academic Research & Non-Commercial Purpose**: This project is a non-commercial, open-source technical exploration intended solely for researching Android Jetpack Compose modern declarative architecture, MIUIX interface standards, and physical shader graphics. It must not be used for commercial profit or unauthorized monetization.
2. **Client-Only Architecture & No Content Hosted**: This software operates strictly as a universal third-party network parser and viewing client. The project and its maintainers do not own, operate, or maintain any content servers, nor do they host, bundle, distribute, or upload copyrighted media resources or third-party commercial data. All data queries, content parsing, and downloads are initiated directly by the end-user on their local device to third-party public network endpoints.
3. **No Official Affiliation**: This project has no official cooperation, authorization, sponsorship, or affiliation with E-Hentai.org, ExHentai.org, or their respective operating entities.
4. **Legal Compliance & Full User Responsibility**: Users must strictly comply with applicable laws, regulations, and public policies in their respective jurisdictions. Any legal liability, administrative penalties, civil disputes, or damages arising from searching, browsing, downloading, or distributing illicit content, or utilizing this software in violation of local laws, shall be borne entirely and exclusively by the user. The project developers and open-source contributors assume no direct, indirect, incidental, special, consequential, or joint liability.
5. **AS-IS Distribution & Disclaimer of Warranties**: In accordance with the GNU General Public License v3.0, this software is provided on an "AS-IS" basis without warranty of any kind, either express or implied, including but not limited to the implied warranties of merchantability, fitness for a particular purpose, and non-infringement. Developers make no commitments regarding software continuity, stability, data integrity, or third-party API availability.
6. **Intellectual Property & Trademarks**: All third-party names, trademarks, service marks, and interface specifications referenced in this repository belong to their respective rightful owners.

---

## License

This project is derivatively developed under and distributed pursuant to the **GNU General Public License v3.0 (GPLv3)**:

```text
EhViewer MIUIX - Modern EhViewer client rebuilt with MIUIX and Jetpack Compose.
Copyright (C) 2024-2026 137458, EhViewer MIUIX contributors
Based on EhViewer:
Copyright (C) 2014-2023 Hippo, EhViewer contributors
Copyright (C) 2023-2024 FooIbar

This program is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU General Public License for more details.
```

For the complete license text, refer to the [LICENSE](/LICENSE) file in the repository root.

---

## Building from Source (Developers)

To compile the application from source, prepare your development environment as follows:

### Prerequisites
- **JDK**: Version 21 (all modules use `jvmToolchain(21)`); the repository-root `.java-version` is 25, which only selects the JVM that version managers use to run Gradle, while compilation still targets 21
- **Android SDK**: API Level 37 (`compileSdk = 37`, `targetSdk = 37`, Build-tools 37.0.0)
- **NDK**: 29.0.14206865 (only needed for native builds behind `-PbuildNative`)
- **Build System**: Gradle 9.7.1 + Android Gradle Plugin 9.4.1
- **Recommended IDE**: Any Android Studio release that supports AGP 9.x, or plain command-line builds

### Module Layout

| Module | Type | Responsibility |
|---|---|---|
| `:app` | Android application | `namespace` is `com.hippo.ehviewer`, with `default` and `marshmallow` variants |
| `:core:common` | Multiplatform library | Shared infrastructure: `files`, `model`, `util` |
| `:core:data` | Multiplatform library | Data layer: `data`, `database`, `mainthread`, `network`, `preferences` |
| `:core:i18n` | Multiplatform library | `moko-resources` translations (12 locale directories) |
| `:core:shell` | Multiplatform library | Page shell and navigation abstractions: `list`, `nav` |
| `:core:ui` | Multiplatform library | Compose theme and shared components: `animation`, `component`, `effect`, `icons`, `liquid`, `theme`, `util` |
| `:desktop` | Compose Desktop (JVM) | Desktop entry point `com.ehviewer.desktop.MainKt` |
| `:benchmark` | `com.android.test` | Macrobenchmark and Baseline Profiles, `targetProjectPath = ":app"` |
| `build-logic` | Composite build | Convention plugins included via `includeBuild`, sharing toolchain and static analysis setup |

### Build Instructions

```bash
# 1. Clone repository
git clone https://github.com/137458/EhViewer-Miuix.git
cd EhViewer-Miuix

# 2. Assemble Default Release APK
./gradlew assembleDefaultRelease

# 3. Output APK location
# app/build/outputs/apk/default/release/app-default-*-release.apk
```

- The native library is prebuilt: `app/src/main/jniLibs/arm64-v8a/libehviewer.so` is committed, so the standard command already yields a runnable APK. After changing `app/src/main/rust/` or `app/src/main/cpp/`, rebuild the native library with `-PbuildNative` (needs WSL on Windows hosts), otherwise the committed binary drifts from the sources.
- Version values live in `app/build.gradle.kts`: `versionName = "1.16.0"`, `versionCode = 180065`; without `-Prelease` the version name gets a `-SNAPSHOT` suffix.
