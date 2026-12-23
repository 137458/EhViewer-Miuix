# EhViewer-Miuix

<img src="../images/launcher_icon.png" width="96" height="96" alt="EhViewer-Miuix app icon">

[简体中文](../../README.md) | English | [正體中文](zh-tw.md) | [日本語](ja.md)

An unofficial E-Hentai / ExHentai client with a Miuix / HyperOS style interface. The Android app supports browsing, reading, and downloads. The repository also includes a Compose Desktop implementation that reuses the shared core.

## Download and Installation

Download an APK from this repository's [GitHub Releases](https://github.com/137458/EhViewer-Miuix/releases). Refer to the notes and attachments for the release you choose.

| Android Variant | Minimum System | CPU Architecture | Application ID |
| --- | --- | --- | --- |
| `default` | Android 8.0 (API 26) | ARM64 (`arm64-v8a`) | `moe.tarsin.ehviewer.miuix` |
| `marshmallow` | Android 7.0 (API 24) | ARM64 (`arm64-v8a`) | `moe.tarsin.ehviewer.m` |

Choose `default` for most devices, or `marshmallow` for Android 7.x. The variants have different application IDs, install separately, and store their data separately. Release builds currently include only ARM64 native libraries and do not support 32-bit ARM or x86 devices. Obfuscation mapping files are not installation packages.

Open the downloaded APK and follow the system prompts to allow installation from its source. Updating an existing installation requires the same application ID and signing certificate. If the signatures do not match, back up your data and check where the installed app and APK came from. Users do not need a development environment.

## Main Features

- Gallery browsing and search: keywords, tags, category filters, reverse image search, history, and favorites.
- Reader: left-to-right, right-to-left, vertical paging, webtoon, and continuous vertical scrolling, with zoom and preloading.
- Download management: a download queue, pause and resume, a custom download directory, and CBZ export for completed galleries.
- Interface settings: light and dark themes, Miuix components, navigation item visibility and ordering, wide-screen layouts, and navigation styles.
- Updates: version checks, download progress, cancellation, and background downloads. The app checks the application ID and signing certificate before installation, and verifies the file digest when the release provides one.

Some blur and refraction effects depend on graphics capabilities available in Android 13 and later. Earlier systems use fallback rendering. Xiaomi hardware is not required. Available features depend on the installed version and settings.

## Usage

On first launch, choose a sign-in method or use guest mode. The server determines which sites and galleries your account can access; the client does not grant additional access.

Open a gallery's detail page to read it or add a download. To change the save location, go to Settings > Download > Download location and grant access again through the system directory picker. Before exporting, confirm that the gallery has finished downloading and that the destination has enough free space.

If background downloads stop, check the network, notification permission, and the system's background activity restrictions for the app. The names of these settings vary between HyperOS / MIUI versions. Allowing background activity does not guarantee that the system will never terminate the process.

## Windows Desktop

The desktop app provides history, favorites, online search, gallery details, comments, a reader, and settings, with keyboard controls, window state persistence, and a system tray. Its Downloads view has a persistent queue with configurable concurrency, pause/resume, retry, and removal; completed galleries can open offline and restore reading position across sessions. It reuses parts of the Android data, networking, and parsing implementations. Each platform stores its own local data; sharing code does not automatically synchronize it.

Running from source requires JDK 21 and a separately prepared Rust JNI DLL. Building the JAR alone does not produce this DLL. Related parsing features are unavailable without it. See the [development guide (Chinese)](../development.md#windows-桌面端) for running, packaging, data directories, and keyboard shortcuts.

## FAQ

### Sign-in Fails or Sad Panda Appears

First check whether the same account can access the target site in a browser. Then check the app's sign-in state, cookies, and network settings. Do not post cookies, account credentials, or private links containing tokens in issue reports.

### HTTP 509 or an Image Quota Message Appears

The image service may be limiting the quota for the current requests. Check the information returned by the site, wait for the quota to recover, or use the quota management options the site provides. Repeated retries do not guarantee recovery.

### Connections Fail or Time Out

Check your connection, proxy, DNS, and the app's network settings. When reporting a problem, distinguish between an unreachable site, gallery list parsing failure, and image loading failure, and include the error message.

### The Download Directory Is Unavailable

Check that the directory still exists, has enough free space, and remains accessible to the app. Then select it again in the download settings. You may need to grant access again after a system update, moving files, or changing storage devices.

## Reporting Issues

Report reproducible problems through this repository's [Issues](https://github.com/137458/EhViewer-Miuix/issues). Include the full app version, variant, system version, device model, reproduction steps, and expected and actual results. For desktop issues, also explain how you prepared the DLL.

On Android, obtain logs through Settings > Advanced > Dump logcat. On desktop, find the log path in About. Before uploading, review the logs and redact cookies, account information, private links, and local paths. You do not need to uninstall the app or clear its data to report an issue.

## Development and Contributions

The [development guide (Chinese)](../development.md) covers modules, environment requirements, Android Release builds, signing, native libraries, desktop operation, and verification commands. Automated agents must also follow [AGENTS.md (Chinese)](../../AGENTS.md). See [CHANGELOG.md (Chinese)](../../CHANGELOG.md) for changes. Translations should stay consistent with the [Simplified Chinese README](../../README.md).

## Credits

- Original EhViewer authors and contributors: [seven332](https://github.com/seven332), [NekoInverter](https://github.com/NekoInverter), and [Tarsin Norbin](https://github.com/TarsinNorbin).
- Upstream and related forks: [FooIbar/EhViewer](https://github.com/FooIbar/EhViewer) and [xiaojieonly/Ehviewer_CN_SXJ](https://github.com/xiaojieonly/Ehviewer_CN_SXJ).
- Interface and interaction references: [Miuix](https://github.com/miuix-kotlin-multiplatform/miuix), [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass), and [InstallerX-Revived](https://github.com/rosan/InstallerX-Revived).
- Maintainers of Kotlin, AndroidX, Compose Multiplatform, Ktor, Coil, Arrow, Telephoto, libarchive, and other open-source dependencies. Dependency versions are defined in the [version catalog](../../gradle/libs.versions.toml) and module configurations.

## License

This project uses GNU GPLv3. See [LICENSE](../../LICENSE) for the full terms and [NOTICE](../../NOTICE) for the original copyright notice. The software is provided without warranty as specified by the license. This is a third-party client with no affiliation with the operators of E-Hentai / ExHentai. The respective services determine access permissions and content availability.
