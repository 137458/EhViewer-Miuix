# EhViewer-Miuix Agent 约束

本文件补充全局工程约束。项目是采用 Miuix / HyperOS 风格的 EhViewer fork，使用 Kotlin Multiplatform、Compose 和 Rust / C++。操作前核对当前源码、Git 状态与本机环境，不将文档中的配置值视为环境已经就绪。

## 工作入口

1. 检查工作区和暂存区，保留已有改动及未知文件，不清理与任务无关的本地产物。
2. 用 `rg -n` 定位相关源码，再分段阅读；单次读取不超过 150 行，小文件除外。
3. 确认宿主平台和 shell。Windows 使用 PowerShell 与 `.\gradlew.bat`，Linux / macOS 使用 `./gradlew`。
4. 业务逻辑和 Bug 修复遵循测试先行。并行任务预先划分写作用域，不让多个代理同时编辑同一文件。

## 架构与范围

- `:app` 是 Android 应用，`namespace` 为 `com.hippo.ehviewer`；`default` 的应用 ID 为 `moe.tarsin.ehviewer.miuix`、最低 API 26，`marshmallow` 为 `moe.tarsin.ehviewer.m`、最低 API 24 并启用 desugaring。
- 共享模块为 `:core:{common,data,i18n,shell,ui}`，桌面模块为 `:desktop`，基准模块为 `:benchmark`。`build-logic` 通过 `includeBuild` 提供 `ehviewer.*` 约定插件。
- 保持现有模块边界，复用已有组件、导航、数据和网络实现。共享代码不代表 Android 与桌面本地数据自动同步。
- 当前远端为 `origin`（`137458/EhViewer-Miuix`）、`fooibar`（`FooIbar/EhViewer`）和 `sxj`（`xiaojieonly/Ehviewer_CN_SXJ`）。同步或推送前用 `git remote -v` 核对；同步上游时保留 Miuix / HyperOS 定制。

## 构建环境

工具链和 SDK 配置以 `settings.gradle.kts`、`app/build.gradle.kts`、`gradle/libs.versions.toml` 与 Wrapper 为准；具体版本见[开发指南的构建环境](docs/development.md#构建环境)。Android compileSdk 为 API 37.2，targetSdk 与 Build-tools 为 37 / 37.0.0；NDK 29.0.14206865 仅在重编 Android 原生库时需要，Rust 版本见 `rust-toolchain.toml`。

`.java-version` 当前为 25，仅影响读取该文件的版本管理器选择运行 Gradle 的 JVM，不改变 `jvmToolchain(21)`。构建前核对 `JAVA_HOME`、IDE Gradle JDK、`local.properties` 与 SDK 环境变量，勿将本机路径提交到仓库。

## Android 与原生库

生产构建入口为 `assembleDefaultRelease`，兼容变体为 `assembleMarshmallowRelease`。产物分别在 `app/build/outputs/apk/default/release/` 与 `app/build/outputs/apk/marshmallow/release/`。Release 仅生成 ARM64 拆分包，不生成 universal APK；实机安装统一使用 Release 包。

默认使用入库的 `app/src/main/jniLibs/arm64-v8a/libehviewer.so`，不注册 CMake / Rust 构建。`:app:checkNativeLibs` 检查文件与显式配置的 JNI 动态导出清单，不会自动扫描所有 Kotlin `external fun`。新增或删除原生接口时同步维护构建脚本与 `.github/scripts/verify-native-symbols.py`。

修改 `app/src/main/rust/` 或 `app/src/main/cpp/` 后，必须使用 `-PbuildNative` 重编，更新并提交对应 `.so`，再用标准入口验证入库二进制。Windows 原生构建依赖 WSL 及其中可用的 Linux Android 工具链；详见开发指南。

仅在编译排错时使用 `-PskipNativeCheck`。原生运行验证须使用通过符号检查的本次 Release 包并实测相关功能；跳过检查或只确认窗口打开不算通过。

## 版本与签名

- 版本唯一来源为根 `gradle.properties` 的 `ehviewer.versionName` / `ehviewer.versionCode`，当前为 `1.16.0` / `180065`。Android 与桌面版本均由此派生，不修改生成的 `BuildVersion.kt`。
- Android 未指定 `-Prelease` 时附加 `-SNAPSHOT`，变体另附加 `-miuix` 或 `-M`。界面展示用 `BuildConfig.VERSION_NAME`，不要用不含变体后缀的 `RAW_VERSION_NAME`。
- 签名只从 Gradle 属性或同名环境变量读取 `RELEASE_STORE_FILE`、`RELEASE_STORE_PASSWORD`、`RELEASE_KEY_ALIAS`、`RELEASE_KEY_PASSWORD`。四项全缺生成未签名 APK，部分缺失直接失败。不得提交密钥库或输出签名凭据。

## 桌面端

运行入口为 `:desktop:run`，`:desktop:desktopFatJar` 产出 `desktop/build/libs/desktop-all.jar`。Windows 在线解析需要另行构建的 `ehviewer_rust.dll`，它不入库。

`:desktop:copyRustDll` 只复制，不执行 Cargo。优先读取 `app/src/main/rust/target-desk/x86_64-pc-windows-gnu/release/ehviewer_rust.dll`，其次读取手工放置的 `desktop/src/desktopMain/resources/native/ehviewer_rust.dll`，复制到 `desktop/build/generated/rustDll/`。不得覆盖手工源文件。

通过 Gradle 运行或测试时，可用 `EHVIEWER_RUST_DLL` 环境变量指定 DLL 绝对路径。缺库可能导致部分 JNI 测试跳过，必须检查实际结果。修改解析或 DLL 打包后，需要真实 DLL 的验证，不能仅凭普通 JVM 测试推断通过。

## 验证与交付

Windows PowerShell 基础命令：

```powershell
.\gradlew.bat desktopTest :app:testDefaultDebugUnitTest
.\gradlew.bat spotlessCheck
.\gradlew.bat assembleDefaultRelease
```

按修改范围运行有效测试与检查，标准生产构建必须通过。测试失败先定位原因；同一问题连续三次仍未定位时停止并报告。报告区分执行通过、缓存结果、跳过与未执行；构建成功不等于实机验证。

CI 检查 Miuix 接入、`.so` 导出、JVM 单元测试与格式；不负责 Android Release 构建、Windows DLL 和安装器运行验证，也不发布产物。发版采用本地构建后手动上传 GitHub Release。

交付遵循全局约定：验证、更新 CHANGELOG、按逻辑变更提交、经 SSH 推送。提交前明确核对暂存文件，禁止 `git add -A`，不混入构建产物和过程文档。无 remote 或网络不可用时保留本地提交并说明状态；不得擅自改写已推送历史。

## 文档维护

- 文档只陈述可从源码和配置确认的功能，不承诺未经验证的运行效果。
- 四种语言 README 保持同一事实范围，公共构建说明统一维护在开发指南。
- CHANGELOG 用中文，未发布变化放顶部 `## [未发布]`，版本区块不带 `v`，不改写历史版本。
- `LICENSE` 与 `NOTICE` 保留原文。内部调研、PRD、草稿、过程日志和测试报告不得入库或被 README 索引。

| 用途 | 文档 |
| --- | --- |
| 简体中文用户入口 | [README.md](README.md) |
| English / 正體中文 / 日本語 | [en](docs/README/en.md)、[zh-tw](docs/README/zh-tw.md)、[ja](docs/README/ja.md) |
| 环境、构建、原生库、桌面与贡献 | [开发指南](docs/development.md) |
| 用户可见版本变化 | [CHANGELOG.md](CHANGELOG.md) |
