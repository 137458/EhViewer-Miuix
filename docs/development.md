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
| `:benchmark` | 面向 `:app` 的 Macrobenchmark 与 Baseline Profile |
| `build-logic` | 通过复合构建提供 `ehviewer.*` 约定插件 |
| `app/src/main/rust/`、`app/src/main/cpp/` | Rust、C/C++ 原生实现与构建入口 |

模块与 Android SDK 配置以 [settings.gradle.kts](../settings.gradle.kts) 为准，依赖和工具链版本见[版本目录](../gradle/libs.versions.toml)，Gradle 版本见 [Wrapper 配置](../gradle/wrapper/gradle-wrapper.properties)。业务行为以对应源码和测试为准。

## 构建环境

| 工具 | 仓库配置 | 适用范围 |
| --- | --- | --- |
| JDK | 21 编译工具链 | Android 与共享模块 |
| Gradle | 9.9.3，使用仓库 Wrapper | 所有 Gradle 命令 |
| Android Gradle Plugin | 9.5.3 | Android 构建 |
| Kotlin | 2.5.0 | Kotlin 与 Compose 编译 |
| Compose Multiplatform | 1.13.0 | Android 与共享 UI |
| Android SDK | API 37.2，Build-tools 37.0.0 | `compileSdk` 为 37.2，`targetSdk` 为 37 |
| Android NDK | 29.0.14206865 | 使用 `-PbuildNative` 重编 Android 原生库 |
| Rust | `nightly-2026-08-22` | 重编 Rust 原生库 |

各模块使用 `jvmToolchain(21)`。[.java-version](../.java-version) 的值为 `25`，它影响读取该文件的版本管理器选择运行 Gradle 的 JVM，并不会将编译工具链改为 25。使用 JDK 21 时，将当前终端的 `JAVA_HOME` 指向该 JDK；Android Studio 的 Gradle JDK 也需单独核对。

SDK 可在未入库的根目录 `local.properties` 中设置，例如 `sdk.dir=C:/Android/Sdk`；确认它与 `ANDROID_HOME` 指向同一 SDK。SDK、签名材料和构建缓存不入库。普通 Android 构建使用入库的 `.so`，不需要先运行 Cargo 或启用 CMake。

## Miuix 组件接入

Miuix 版本只在 `gradle/libs.versions.toml` 的 `miuix` 项维护；所有 `top.yukonga.miuix.kmp` 工件必须使用同一个 `version.ref = "miuix"`。`core:ui` 负责共享主题、图标适配、Backdrop 材质和组件；共享页面壳通过 `core:ui` 提供的导航图标模型消费矢量图与 Miuix 可变符号。模块若直接引用未由 `core:ui` 公开的 Miuix 工件，必须声明自己的直接依赖，不能依靠其他模块的 `implementation` 传递到编译 classpath。

Backdrop 模糊和液态玻璃效果依赖 RuntimeShader。设备不支持 RuntimeShader 时，界面必须降级到纯色材质；不能把 Miuix shader blur 当作无 shader 环境的 fallback。Backdrop 创建统一经过 `rememberBlurBackdrop()`，能力不满足时返回 `null`。

修改 Miuix 版本或调用 API 后，从仓库根目录运行集成扫描与 Android 编译检查：

```powershell
py -3 .github/scripts/test_verify_miuix_integration.py
py -3 .github/scripts/verify-miuix-integration.py
.\gradlew.bat :core:ui:testAndroidHostTest :core:shell:testAndroidHostTest :app:compileDefaultDebugKotlin
```

扫描器会检查 Miuix 工件是否共用版本目录、Android 模块中的实际组件消费、已淘汰的导入命名空间是否回流，以及符号图标是否误作普通矢量图渲染。Android host 测试不能替代实机效果验证；修改 shader、窗口材质或无障碍交互后，还需在相应设备验证视觉、触控和无障碍行为。

## COUI 组件试点

COUI 仅由 `:app` 在 Android 层直接依赖，并通过高级设置中的开关控制独立预览入口；共享 `:core:*` 模块不依赖 COUI。版本唯一来源为 `gradle/libs.versions.toml` 中的 `coui` 项，JitPack 仓库通过 `content` 限定到 `com.github.itoseo.coui-kit` 组件组。

`EhCouiTheme` 将当前 Miuix 色板映射到 COUI 主题；预览页面使用 COUI 控件，不与 Miuix 或 Material 控件混用。修改依赖、主题桥接或预览页后运行：

```powershell
.\gradlew.bat :app:testDefaultDebugUnitTest :app:compileDefaultDebugKotlin
```

`CouiArchitectureTest` 检查 COUI 导入边界、版本目录坐标和 JitPack 仓库范围；`EhCouiThemeTest` 覆盖主题映射。通过自动化测试不代表已完成实机视觉、触控或系统回退验证。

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
| `default` | 13 / API 33 | `moe.tarsin.ehviewer.miuix` | `-miuix` |
| `marshmallow` | 13 / API 33 | `moe.tarsin.ehviewer.m` | `-M` |

两个变体统一启用 core library desugaring。当前 Release 仅生成 `arm64-v8a` 拆分包，不生成 universal APK。Release 开启代码混淆和资源收缩；向设备安装时使用 Release 包。

### 版本与签名

[gradle.properties](../gradle.properties) 中的 `ehviewer.versionName` 和 `ehviewer.versionCode` 是唯一版本来源，当前分别为 `1.16.0` 和 `180065`。Android 版本和生成的 `BuildVersion.kt` 均由此派生，不要分别修改或编辑生成文件。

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

仓库包含 `app/src/main/jniLibs/arm64-v8a/libehviewer.so`。默认关闭 `externalNativeBuild`；普通 assemble 使用该文件，并通过 `:app:checkNativeLibs` 检查文件存在性及配置清单中的 JNI 动态导出。该检查不会自动扫描所有 Kotlin 原生声明，新增原生接口时还需维护检查清单和仓库校验脚本。

修改 `app/src/main/rust/` 或 `app/src/main/cpp/` 后，必须重编并同步提交新的 `.so`：

```powershell
.\gradlew.bat assembleDefaultRelease -PbuildNative
```

此命令启用 CMake / Rust。需准备指定 NDK、CMake、[Rust 工具链](../rust-toolchain.toml)及原生依赖构建工具。Windows 的 CMake 分支通过 WSL 执行部分依赖构建，还依赖 WSL 中可用的 Linux Android 工具链和路径配置；仅安装 WSL 不足以保证成功。

从本次原生构建输出中取得对应 ARM64 `.so`，更新入库文件，再移除 `-PbuildNative` 执行标准 Release 构建，确认仓库中的二进制通过检查。新增接口时同步核对 [Android 构建脚本](../app/build.gradle.kts)与[原生符号校验脚本](../.github/scripts/verify-native-symbols.py)。

出现“缺少 JNI 导出符号”意味着二进制与接口清单不匹配，需修复或重编原生库。`-PskipNativeCheck` 仅用于编译排错，生成 APK 不代表相应原生功能可运行，不能作为发布验证通过的依据。

## 验证

Windows PowerShell：

```powershell
py -3 .github/scripts/test_verify_miuix_integration.py
py -3 .github/scripts/verify-miuix-integration.py
.\gradlew.bat :core:common:testAndroidHostTest :core:data:testAndroidHostTest :core:i18n:testAndroidHostTest :core:shell:testAndroidHostTest :core:ui:testAndroidHostTest :app:testDefaultDebugUnitTest
.\gradlew.bat spotlessCheck :app:checkNativeLibs
.\gradlew.bat assembleDefaultRelease
```

Linux / macOS Bash 使用 `python3` 替换 `py -3`、使用 `./gradlew` 替换 `.\gradlew.bat`。Android host tests 不需要安装应用，但不能替代实机视觉、触控和无障碍验证。格式修复可用 `spotlessApply`，执行后检查是否带入无关格式变化。

仓库当前未启用 GitHub Actions 验证 workflow；上述 Python 脚本和 Gradle 命令是本地验证入口。Release 构建和设备验证也需按修改范围在本地执行。

## 贡献与发布

修改前核对实际源码，复用项目已有实现。业务逻辑与 Bug 修复先编写能复现问题的测试；文档、配置和纯样式变更按相应范围验证。原生源码与二进制需保持同步。

公开文档包括 README、使用与开发指南、贡献说明、更新日志和许可证。内部调研、PRD、草稿、测试报告及过程日志不入库。README 的四种语言需同步更新，链接采用相对路径；功能描述须有源码依据，不承诺未经验证的平台、性能或运行效果。

未发布的用户可见变化记入 [CHANGELOG.md](../CHANGELOG.md) 顶部的 `## [未发布]`，使用中文新增、修复、优化分类；版本标题不带 `v`。保留历史记录，版本号遵循 SemVer，仅在发版时调整。

一个逻辑变更一个 Conventional Commit。暂存时明确列出文件，提交前检查 `git diff --cached --name-only` 和 `git diff --cached --check`，排除密钥、缓存、构建产物和过程文档。按仓库约定验证、提交并经 SSH 推送；不要改写已推送的历史。

发布采用本地构建后手动上传 GitHub Release，不由 CI 发布。正式发布需核对版本、原生库、签名和实际运行结果，仅上传经过优化的 Release 产物；未签名或跳过原生检查的产物不能作为可安装正式包交付。
