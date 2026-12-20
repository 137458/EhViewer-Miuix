# 开发与贡献指南

[返回 README](../README.md) | [更新日志](../CHANGELOG.md) | [Agent 约束](../AGENTS.md)

本文面向源码构建与贡献者。Android 安装方式和应用功能见 README。所有命令均从仓库根目录执行；Windows 示例使用 PowerShell，Linux / macOS 示例使用 Bash。首次构建需要下载 Gradle 和项目依赖。

## 模块与事实来源

| 模块或目录 | 职责 |
| --- | --- |
| `:app` | Android 应用，包含 `default`、`marshmallow` 两个变体 |
| `:core:common` | 共享文件、模型与工具 |
| `:core:data` | 数据库、网络、偏好、账号与解析实现 |
| `:core:i18n` | 基于 moko-resources 的多语言资源 |
| `:core:shell` | 共享页面壳与导航抽象 |
| `:core:ui` | Compose 主题、组件、图标与视觉效果 |
| `:desktop` | Compose Desktop 应用，入口为 `com.ehviewer.desktop.MainKt` |
| `:benchmark` | 面向 `:app` 的 Macrobenchmark 与 Baseline Profile |
| `build-logic` | 通过复合构建提供 `ehviewer.*` 约定插件 |
| `app/src/main/rust/`、`app/src/main/cpp/` | Rust、C/C++ 原生实现与构建入口 |

模块与 Android SDK 配置以 [settings.gradle.kts](../settings.gradle.kts) 为准，依赖和工具链版本见[版本目录](../gradle/libs.versions.toml)，Gradle 版本见 [Wrapper 配置](../gradle/wrapper/gradle-wrapper.properties)。业务行为以对应源码和测试为准。

## 构建环境

| 工具 | 仓库配置 | 适用范围 |
| --- | --- | --- |
| JDK | 21 编译工具链 | Android 与桌面端 |
| Gradle | 9.9.3，使用仓库 Wrapper | 所有 Gradle 命令 |
| Android Gradle Plugin | 9.5.3 | Android 构建 |
| Kotlin | 2.5.0 | Kotlin 与 Compose 编译 |
| Compose Multiplatform | 1.13.0 | Android、桌面与共享 UI |
| Android SDK | API 37.2，Build-tools 37.0.0 | `compileSdk` 为 37.2，`targetSdk` 为 37 |
| Android NDK | 29.0.14206865 | 使用 `-PbuildNative` 重编 Android 原生库 |
| Rust | `nightly-2026-08-22` | 重编 Rust 原生库 |

各模块使用 `jvmToolchain(21)`。[.java-version](../.java-version) 的值为 `25`，它影响读取该文件的版本管理器选择运行 Gradle 的 JVM，并不会将编译工具链改为 25。使用 JDK 21 时，将当前终端的 `JAVA_HOME` 指向该 JDK；Android Studio 的 Gradle JDK 也需单独核对。

SDK 可在未入库的根目录 `local.properties` 中设置，例如 `sdk.dir=C:/Android/Sdk`；确认它与 `ANDROID_HOME` 指向同一 SDK。SDK、签名材料和构建缓存不入库。普通 Android 构建使用入库的 `.so`，不需要先运行 Cargo 或启用 CMake。

## Miuix 组件接入

Miuix 版本只在 `gradle/libs.versions.toml` 的 `miuix` 项维护；所有 `top.yukonga.miuix.kmp` 工件必须使用同一个 `version.ref = "miuix"`。`core:ui` 负责共享主题、图标适配、Backdrop 材质和组件；共享页面壳通过 `core:ui` 提供的导航图标模型消费矢量图与 Miuix 可变符号。模块若直接引用未由 `core:ui` 公开的 Miuix 工件，必须声明自己的直接依赖，不能依靠其他模块的 `implementation` 传递到编译 classpath。

Backdrop 模糊和液态玻璃效果依赖 RuntimeShader。Android API 33 以下或当前平台不支持 RuntimeShader 时，界面必须降级到纯色材质；不能把 Miuix shader blur 当作无 shader 环境的 fallback。Backdrop 创建统一经过 `rememberBlurBackdrop()`，能力不满足时返回 `null`。

修改 Miuix 版本或调用 API 后，从仓库根目录运行集成扫描与共享 UI、桌面、Android 编译检查：

```powershell
py -3 .github/scripts/test_verify_miuix_integration.py
py -3 .github/scripts/verify-miuix-integration.py
.\gradlew.bat :core:ui:desktopTest :desktop:desktopTest :desktop:compileKotlinDesktop :app:compileDefaultDebugKotlin
```

扫描器会检查 Miuix 工件是否共用版本目录、已淘汰的导入命名空间是否回流，以及符号图标是否误作普通矢量图渲染。桌面 JVM 测试不能替代 Android 实机效果验证；修改 shader、窗口材质或无障碍交互后，还需在相应设备与窗口形态验证视觉、触控和键盘行为。

## Android Release

Windows PowerShell：

```powershell
.\gradlew.bat assembleDefaultRelease
.\gradlew.bat assembleMarshmallowRelease
```

Linux / macOS Bash：

```bash
./gradlew assembleDefaultRelease
./gradlew assembleMarshmallowRelease
```

两个命令分别构建对应变体，不要求每次都构建两种。产物目录为 `app/build/outputs/apk/default/release/` 或 `app/build/outputs/apk/marshmallow/release/`。实际文件名以构建输出为准；本地名称不等同于发布时的附件名称。

| 变体 | 最低 Android 版本 | 应用 ID | 版本名后缀 |
| --- | --- | --- | --- |
| `default` | 8.0 / API 26 | `moe.tarsin.ehviewer.miuix` | `-miuix` |
| `marshmallow` | 7.0 / API 24 | `moe.tarsin.ehviewer.m` | `-M` |

`marshmallow` 启用 core library desugaring。当前 Release 仅生成 `arm64-v8a` 拆分包，不生成 universal APK。Release 开启代码混淆和资源收缩；向设备安装时使用 Release 包。

### 版本与签名

[gradle.properties](../gradle.properties) 中的 `ehviewer.versionName` 和 `ehviewer.versionCode` 是唯一版本来源，当前分别为 `1.16.0` 和 `180065`。Android 版本、桌面 `packageVersion` 和生成的 `BuildVersion.kt` 均由此派生，不要分别修改或编辑生成文件。

未指定 `-Prelease` 时，Android 版本名附加 `-SNAPSHOT`；正式版本构建示例为：

```powershell
.\gradlew.bat assembleDefaultRelease -Prelease
```

`-Prelease` 只影响版本标识，不提供签名，也不会上传产物。`BuildConfig.RAW_VERSION_NAME` 不含变体后缀，界面应展示完整的 `BuildConfig.VERSION_NAME`。

签名读取以下 Gradle 属性或同名环境变量，Gradle 属性优先：

| 名称 | 用途 |
| --- | --- |
| `RELEASE_STORE_FILE` | 密钥库文件路径 |
| `RELEASE_STORE_PASSWORD` | 密钥库密码 |
| `RELEASE_KEY_ALIAS` | 签名密钥别名 |
| `RELEASE_KEY_PASSWORD` | 密钥密码 |

四项全部缺省时生成未签名 APK，不能直接安装；只提供部分配置会在配置阶段失败。正式更新应使用原有发布签名。不要将密码写入命令记录、仓库配置或日志，也不要提交密钥库。

### Android 原生库

仓库包含 `app/src/main/jniLibs/arm64-v8a/libehviewer.so`。默认关闭 `externalNativeBuild`；普通 assemble 使用该文件，并通过 `:app:checkNativeLibs` 检查文件存在性及配置清单中的 JNI 动态导出。该检查不会自动扫描所有 Kotlin 原生声明，新增原生接口时还需维护检查清单和 CI 校验脚本。

已知构建限制：当前入库二进制缺少 `archiveWriteOpen`、`archiveWriteEntry`、`archiveWriteClose` 和 `copyBitmapToAHB` 对应的四个 JNI 导出，标准 Release 构建会被该检查阻断。需先重编并同步原生库；跳过检查不能修复这些运行时接口。

修改 `app/src/main/rust/` 或 `app/src/main/cpp/` 后，必须重编并同步提交新的 `.so`：

```powershell
.\gradlew.bat assembleDefaultRelease -PbuildNative
```

此命令启用 CMake / Rust。需准备指定 NDK、CMake、[Rust 工具链](../rust-toolchain.toml)及原生依赖构建工具。Windows 的 CMake 分支通过 WSL 执行部分依赖构建，还依赖 WSL 中可用的 Linux Android 工具链和路径配置；仅安装 WSL 不足以保证成功。

从本次原生构建输出中取得对应 ARM64 `.so`，更新入库文件，再移除 `-PbuildNative` 执行标准 Release 构建，确认仓库中的二进制通过检查。新增接口时同步核对 [Android 构建脚本](../app/build.gradle.kts)与 [CI 原生符号校验脚本](../.github/scripts/verify-native-symbols.py)。

出现“缺少 JNI 导出符号”意味着二进制与接口清单不匹配，需修复或重编原生库。`-PskipNativeCheck` 仅用于编译排错，生成 APK 不代表相应原生功能可运行，不能作为发布验证通过的依据。

## Windows 桌面端

本节针对 Windows x64。桌面端使用 JDK 21，原生解析库名为 `ehviewer_rust.dll`，与 Android 的 `libehviewer.so` 不同。DLL 不入库；桌面数据与 Android 数据分别存储。

### 准备 Rust DLL

需预先准备 Rust GNU 工具链及目标、MinGW-w64 C 编译器和链接器。以下 PowerShell 命令明确指定仓库固定的 nightly 与 GNU 目标，避免依赖本机默认的 MSVC 工具链：

```powershell
cargo +nightly-2026-08-22-x86_64-pc-windows-gnu build --manifest-path app/src/main/rust/Cargo.toml --release --features jvm --target x86_64-pc-windows-gnu --target-dir app/src/main/rust/target-desk
.\gradlew.bat :desktop:copyRustDll
```

上述命令按 [Cargo 配置](../app/src/main/rust/Cargo.toml)与 [Gradle 桌面配置](../desktop/build.gradle.kts)给出，需要在具备对应工具链的环境中验证。`copyRustDll` 只复制现有文件，不会编译 Rust；源文件均不存在时，复制任务可能无内容可做，不能据此判断原生库已就绪。

Gradle 优先使用 `app/src/main/rust/target-desk/x86_64-pc-windows-gnu/release/ehviewer_rust.dll`，其次使用手工放置的 `desktop/src/desktopMain/resources/native/ehviewer_rust.dll`。复制结果位于 `desktop/build/generated/rustDll/`，随后以 `native/` 资源打包，不会覆盖手工准备的源文件。

运行时加载顺序为 `EHVIEWER_RUST_DLL` 系统属性、同名环境变量、内嵌资源和系统库搜索路径。通过 Gradle 运行时，使用环境变量指定现有 DLL 的绝对路径：

```powershell
$env:EHVIEWER_RUST_DLL = (Resolve-Path 'app/src/main/rust/target-desk/x86_64-pc-windows-gnu/release/ehviewer_rust.dll').Path
.\gradlew.bat :desktop:run
```

### 运行与打包

```powershell
.\gradlew.bat :desktop:run
.\gradlew.bat :desktop:desktopFatJar
java -jar desktop/build/libs/desktop-all.jar
```

`desktopFatJar` 生成可执行 JAR，需要兼容的 Java 运行环境；`run` 与 JAR 打包均会经过 DLL 复制任务。没有可加载的 DLL 时，相关解析调用会报 `Rust bindings unavailable`，构建成功或窗口能打开不等于在线浏览可用。

桌面安装器配置包含 MSI / EXE。配置了目标格式不等于已经发布或完成安装验证；实际下载产物以 [Releases](https://github.com/137458/EhViewer-Miuix/releases) 为准。

### 数据与网络

Windows 默认数据根目录为 `%APPDATA%\EhViewer`，数据库位于 `databases/`，偏好与 Cookie 位于 `files/`，图片缓存位于 `cache/`。日志为 `files/logs/ehviewer.log`，也可从应用「关于」查看路径。测试或试用源码时可隔离数据，例如：

```powershell
.\gradlew.bat '-Dehviewer.data.dir=C:\Temp\ehviewer-test' :desktop:run
```

应用会在指定路径下追加 `EhViewer` 子目录。反馈日志前先脱敏，不公开 Cookie、账号信息、私人链接和本机个人目录。

代理优先使用应用设置，其次依次读取 `HTTPS_PROXY` / `https_proxy`、`HTTP_PROXY` / `http_proxy`，最后直连；支持 HTTP / HTTPS 代理地址，不支持 SOCKS 代理地址。

### 常用快捷键

| 操作 | 按键 |
| --- | --- |
| 打开画廊 / 聚焦搜索 | `Ctrl+O` / `Ctrl+F` |
| 切换库页 | `Ctrl+1`、`Ctrl+2`、`Ctrl+3` |
| 返回 / 退出 | `Esc` 或 `Ctrl+W` / `Ctrl+Q` |
| 刷新 / 帮助 / 全屏 | `Ctrl+R` 或 `F5` / `F1` / `F11` |
| 阅读翻页 | 方向键、`PageUp`、`PageDown`、空格 |
| 跳到首末页 | `Home` / `End` |
| 阅读缩放 / 重置 | `Ctrl+=`、`Ctrl+-` / `Ctrl+0` |

阅读方向和缩放状态会影响方向键行为，以应用内帮助为准。

## 验证

Windows PowerShell：

```powershell
.\gradlew.bat desktopTest :app:testDefaultDebugUnitTest
.\gradlew.bat spotlessCheck
.\gradlew.bat assembleDefaultRelease
```

Linux / macOS Bash 使用 `./gradlew` 替换 `.\gradlew.bat`。`desktopTest` 汇总桌面与共享模块的 JVM 测试，Android 单元测试不要求安装 Debug 包。格式修复可用 `spotlessApply`，执行后检查是否带入无关格式变化。

涉及桌面解析时，先将 `EHVIEWER_RUST_DLL` 指向实际可加载的 DLL 再运行测试。未准备 DLL 时部分 JNI 测试会跳过；`SKIPPED` 不能报告为通过。指定 DLL 后加载失败应当作为失败处理。

[CI](../.github/workflows/ci.yml) 在 Ubuntu / JDK 21 上检查 Miuix 依赖接入、入库 `.so` 导出、JVM 单元测试和格式。它不构建 Android Release，也不验证 Windows DLL、桌面安装器或实机运行；这些需按修改范围另行验证。

## 贡献与发布

修改前核对实际源码，复用项目已有实现。业务逻辑与 Bug 修复先编写能复现问题的测试；文档、配置和纯样式变更按相应范围验证。原生源码与二进制需保持同步。

公开文档包括 README、使用与开发指南、贡献说明、更新日志和许可证。内部调研、PRD、草稿、测试报告及过程日志不入库。README 的四种语言需同步更新，链接采用相对路径；功能描述须有源码依据，不承诺未经验证的平台、性能或运行效果。

未发布的用户可见变化记入 [CHANGELOG.md](../CHANGELOG.md) 顶部的 `## [未发布]`，使用中文新增、修复、优化分类；版本标题不带 `v`。保留历史记录，版本号遵循 SemVer，仅在发版时调整。

一个逻辑变更一个 Conventional Commit。暂存时明确列出文件，提交前检查 `git diff --cached --name-only` 和 `git diff --cached --check`，排除密钥、缓存、构建产物和过程文档。按仓库约定验证、提交并经 SSH 推送；不要改写已推送的历史。

发布采用本地构建后手动上传 GitHub Release，不由 CI 发布。正式发布需核对版本、原生库、签名和实际运行结果，仅上传经过优化的 Release 产物；未签名或跳过原生检查的产物不能作为可安装正式包交付。
