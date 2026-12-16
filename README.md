<p align="right">
  <strong>简体中文</strong>
  <span> | </span>
  <a href="/docs/README/en.md">
  English
  </a>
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
  <img src="docs/images/launcher_icon.svg" width="160" alt="EhViewer MIUIX">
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
    <a href="#项目定位">项目定位</a>
    <span> | </span>
    <a href="#核心特性">核心特性</a>
    <span> | </span>
    <a href="#下载与安装">下载安装</a>
    <span> | </span>
    <a href="#系统要求">系统要求</a>
    <span> | </span>
    <a href="#常见问题解答-faq">常见问题</a>
    <span> | </span>
    <a href="#历史渊源与致谢">致谢名单</a>
    <span> | </span>
    <a href="#许可证">许可证</a>
  </h3>
</div>

---

## 重要声明与防伪警示

> [!IMPORTANT]
> **官方唯一发布渠道**：
> 本应用为纯粹的技术交流与兴趣开源项目，**有且仅在 GitHub Releases 页面发布更新**。
> 互联网上所有自称“EhViewer 官网”、兜售 VIP 会员、付费购买应用、或在第三方下载站上架的所谓“破解版 / 去广告版”均属虚假欺诈行为，可能存在恶意后门注入与账号盗取风险。请广大用户认准官方开源仓库，切勿在非官方渠道下载任何安装包。

---

## 项目定位

**EhViewer MIUIX** 致力于为 Xiaomi HyperOS / MIUI 生态及现代 Android 平台提供极致视觉表现与丝滑交互体验的高性能 EhViewer 客户端。

本项目以 Kotlin Multiplatform 与 Jetpack Compose 为架构基础，深度融合 `top.yukonga.miuix.kmp` 组件生态与底层物理着色器渲染管线，重构了全应用视觉语言与交互组件，呈现纯粹的 HyperOS 设计美学。

---

## 核心特性

- **MIUIX 设计体系全面重构**：全量接入原生 MIUIX 设计规范，深度重构顶栏、卡片容器、分组设置项、弹窗对话框与底部抽屉面板，与 HyperOS 系统风格完美融为一体。
- **液态玻璃悬浮底栏 (Floating Bottom Bar)**：
  - **SDF 物理透镜折射**：基于距离场方程计算物理透镜屈光与边缘折射率。
  - **色散彩虹光晕**：模拟真实光学色散（Chromatic Dispersion）与高光反射边缘。
  - **双重背景实时采样**：多图层 backdrop 实时采样与高斯模糊合成。
  - **物理阻尼手感**：内置微交互回弹力学模型，支持阻尼滑动切换与重力感应高光倾斜。
- **沉浸式渐进模糊顶栏 (BlurredBar)**：
  - 采用 Xiaomi HyperOS 标准渐进式纹理模糊算法，状态栏满额模糊向下自然衰减至像素级清晰，杜绝生硬切割线条。
  - 协同滚动驱动大标题与小标题平滑转换，滚动位移自适应淡入淡出。
- **平滑超椭圆曲率 (Squircle Shape)**：
  - 全局卡片、图片缩略图与控件统一采用平滑曲率超椭圆几何算法，消除传统圆角的折角生硬感。
- **响应式大屏与折叠屏适配**：
  - 针对平板、折叠屏大屏设备提供自适应响应式布局。
  - 在横屏与宽屏场景下，底栏自动流转切换至左侧垂直导航栏（NavigationRail），画廊与列表自适应切换为多列流式排版。
- **硬件着色器兼容层 (RuntimeShaderCompat)**：
  - 在 Android 13+ (API 33+) 自动启用硬件级 AGSL 着色器执行物理折射与复杂模糊。
  - 在低版本系统环境自动平滑降级至高性能原生备用管线，兼顾前沿视觉冲击与极宽的设备兼容性。
- **完整的画廊与阅读体验**：
  - 支持多线程异步预加载与平滑缩放。
  - 包含垂直滚动、从左到右、从右到左、条漫模式以及双页阅读等多种模式。
  - 支持高级标签多维搜索、分类筛选、以图搜图与快速历史归档。
- **稳定健全的下载与导出系统**：
  - 支持多任务并发下载、断点续传、下载任务智能重试、自定义存储目录与 ZIP / CBZ 归档导出。
- **Windows 桌面端（Kotlin Multiplatform 共享核心）**：
  - 与移动端共享同一套数据层（Room / DataStore / Cookie / 网络栈）与解析核心（列表、详情、图片页、MPV pToken、登录页等解析器已下沉共享层）。
  - 单窗口页面导航：全部页面（主库 历史 / 收藏 / 在线三源、画廊详情、阅读、设置）收敛到一个原生窗口内以页面栈推入与返回（Esc / Ctrl+W 返回上一层、Ctrl+Q 退出应用），窗口标题跟随栈顶页面；窗口位置与尺寸跨会话记忆，单实例锁防止多开写坏数据。
  - 在线浏览与搜索：在线画廊列表、关键词远程搜索与双向游标分页；网络支持设置项代理与环境变量两级解析；详情页点击标签可驱动主库搜索并自动返回主库页；详情面板含横向滚动预览条（V1 直链与 V2 雪碧图裁切）与评论区。
  - 画廊详情：官方 gdata 元数据回填、收藏状态联动、封面大图预览与评论区展示（上传者置顶、折叠展开、链接点击直达浏览器）。
  - 阅读器：按详情页提取全部图片页链接并全屏显示；←/→ 与 PageUp/PageDown/空格翻页（RTL 阅读方向反转）、Home/End 跳首末页、滚轮翻页、双指捏合与 Ctrl+=/-/0 键盘缩放（百分比角标）、缩放态方向键平移、页码直接跳转、F5 重载当前页、图片右键菜单（复制地址 / 浏览器打开 / 保存到下载目录）、F11 全屏、加载失败点击重试与下一页预取。
  - 快捷键体系：Ctrl+O 快捷打开（链接 / GID+Token）、Ctrl+R/F5 刷新、Ctrl+Q 退出、F11 全屏、F1 快捷键指南（含阅读页分组）；托盘常驻与关闭防误触策略。
  - 数据安全：历史与收藏删除通知可一键撤销、清空历史需确认，会话恢复窗口上限可调，Cookie 经 DPAPI 加密落盘。
  - 系统：关于对话框（版本与发布页）与启动更新检查。

---

## 下载与安装

请前往 [GitHub Releases](https://github.com/137458/EhViewer-Miuix/releases) 页面下载最新构建安装包：

| 产物文件 | 适用系统 | 架构类型 | 说明与选择建议 |
|:---|:---|:---|:---|
| `EhViewer-*-default-arm64-v8a.apk` | Android 8.0+ (API 26+) | 64 位 ARM | **主流机型推荐**。完整包名 `moe.tarsin.ehviewer.miuix`，原生优化无冗余兼容垫片 |
| `EhViewer-*-marshmallow-arm64-v8a.apk` | Android 7.0 ~ 7.1 (API 24+) | 64 位 ARM | **老旧机型兼容版**。完整包名 `moe.tarsin.ehviewer.m`，内建脱糖支持与向后兼容层 |
| `EhViewer-*-mapping.txt` | 全平台通用 | 符号表 | **非安装包**。R8 混淆映射表，仅供开发者排查崩溃堆栈，用户无需下载 |

> 上表为 GitHub Release 页面上的资产命名；本地构建产物直接生成在 `app/build/outputs/apk/<变体>/release/`。

### Windows 桌面端（源码运行）

暂未发布预构建桌面产物，可用 JDK 21 从源码构建运行：

```bash
./gradlew :desktop:run            # 直接运行
./gradlew :desktop:desktopFatJar  # 构建单个可执行胖 jar
java -jar desktop/build/libs/desktop-all.jar
```

桌面端解析画廊列表和详情需要 Rust JNI 库 `ehviewer_rust`。Windows x64 构建使用 `app/src/main/rust` 的 `jvm` 特性和 `x86_64-pc-windows-gnu` 目标。DLL 未入库。

`:desktop:run` 和 `:desktop:desktopFatJar` 会自动执行 `:desktop:copyRustDll`，优先打包 `app/src/main/rust/target-desk/x86_64-pc-windows-gnu/release/ehviewer_rust.dll`，找不到时使用手工放置的 `desktop/src/desktopMain/resources/native/ehviewer_rust.dll`。复制结果位于 `desktop/build/generated/rustDll/`，不会覆盖手工文件。运行时可以用系统属性或环境变量 `EHVIEWER_RUST_DLL` 指定 DLL 的绝对路径。

### 安装与配置建议

1. 下载对应变体的 `.apk` 安装文件并在设备上完成安装。
2. **后台下载保活建议（HyperOS / MIUI 设备）**：
   - 前往系统「设置」-「应用设置」-「应用管理」-「EhViewer」。
   - 将「省电策略」从「智能限制」修改为「无限制」，并开启「自启动」权限，避免系统在锁屏后休眠网络导致批量下载中断。
3. **视觉效果建议**：
   - 建议在 Android 13 及以上系统使用，即可开启完整的实时物理透镜折射与渐进式模糊效果。

---

## 系统要求

- **最低运行要求**：
  - `default` 变体：Android 8.0 (API 26) 及以上（`minSdk = 26`）。
  - `marshmallow` 变体：Android 7.0 (API 24) 及以上（`minSdk = 24`）。
- **推荐运行环境**：
  - Android 13 (API 33) 或更高版本。
  - Xiaomi HyperOS / MIUI 运行环境。
  - 支持 RuntimeShader 硬件级图形渲染的现代移动芯片。

---

## 常见问题解答 (FAQ)

### 1. 为什么提示“没有权限”、“Sad Panda”或无法正常进入画廊？
- 请检查是否已正确登录账号。
- 部分画廊与里站（ExHentai）资源需要账号满足相应访问权限条件。可通过应用内的 WebView 网页登录，或手动导入具备有效身份验证凭证的 Cookie。

### 2. 为什么浏览时出现 HTTP 509 错误？
- HTTP 509 代表图像配额耗尽（Image limit exceeded）。
- 这是服务端对单个 IP 或账号在固定时间周期内的配额限制，并非客户端缺陷。可通过更换网络节点、重置网络分配、或稍作等待以恢复每日配额。

### 3. 网络无法正常连接或超时如何处理？
- 请检查系统代理或网络分流规则，确保 EhViewer 未被代理软件误拦截或设置错误。
- 若处于特定网络限制环境中，请使用合规的网络代理接入，并在应用设置中确认内置 Hosts 与网络解析配置。

### 4. 存储与下载画廊读取失败？
- 在 Android 11 及以上系统，因系统存储沙盒限制，请进入系统设置授予应用必要的文件访问管理权限。
- 若需修改下载保存路径，建议使用系统文件选择器指定公共 Documents 或 Download 目录。

---

## 历史渊源与致谢

EhViewer 的发展凝结了开源社区众多先驱与贡献者的心血，特此向以下项目与开发者致以崇高的敬意：

### 项目先驱与分支贡献
- [seven332 (Hippo)](https://github.com/seven332) — EhViewer 项目奠基人与最初缔造者。
- [NekoInverter](https://github.com/NekoInverter) — 早期架构现代化维护与演进贡献。
- [Tarsin Norbin](https://github.com/TarsinNorbin) — 现代 EhViewer 演进关键维护者。
- [FooIbar](https://github.com/FooIbar/EhViewer) — 高性能 Compose 架构重塑与演进分支。
- [xiaojieonly (SXJ)](https://github.com/xiaojieonly/Ehviewer_CN_SXJ) — 国内分支长线维护与丰富功能特性贡献。

### UI 框架与物理着色器核心项目
- [top.yukonga.miuix.kmp](https://github.com/miuix-kotlin-multiplatform/miuix) — 卓越的 Kotlin Multiplatform MIUIX / HyperOS 设计规范组件库。
- [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) — 令人惊艳的液态玻璃物理透镜与 AGSL 距离场着色器管线实现。
- [InstallerX-Revived](https://github.com/rosan/InstallerX-Revived) (Rosan) — 悬浮底栏弹性微交互与阻尼力学设计参考。

### 开源依赖项目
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

## 免责声明

1. **技术交流与非商业性质**：本项目属于个人非盈利性开源技术探索项目，仅供 Android Jetpack Compose 现代化组件化架构、MIUIX 界面系统规范及底层渲染动效技术的学习与研究之用，严禁将本项目及其衍生构建版本用于任何商业牟利或非法经营行为。
2. **纯客户端定位与无内容托管**：本软件仅作为通用的网络数据解析与展示客户端工具，项目本身及其维护者不拥有、不运营任何内容服务器，亦不内置、不提供、不分发、不上载任何受版权保护的媒体资源或第三方商业数据。软件运行过程中产生的所有数据检索、内容解析与文件下载，均由终端使用者在本地设备自主配置并直连第三方公开网络服务发起。
3. **无官方关联声明**：本项目与 E-Hentai.org、ExHentai.org 及其运营团队不存在任何官方合作、授权认可、商业推广或从属关联。
4. **法律合规与使用者完全责任自负**：使用者在下载、安装及使用本软件时，必须严格遵守所在国家与地区的现行法律法规与公序良俗。因使用者自行检索、浏览、下载、传播违规或敏感内容，或以任何不符合当地法律法规的方式使用本软件而导致的一切法律责任、行政处罚、民事纠纷或财产损失，均由使用者本人完全自行承担。本项目开发者与开源贡献者概不承担任何直接、间接、附带、特殊、衍生或连带法律责任。
5. **按“现状”提供与无明示/默示担保（AS-IS）**：根据 GNU General Public License v3.0 协议规定，本软件按“现状”（AS-IS）分发，不提供任何明示或暗示的担保（包括但不限于对适销性、特定用途适用性、系统兼容性及无侵权之担保）。开发者不对软件运行的持续性、稳定性、数据完整性及第三方接口的可用性作任何承诺。
6. **知识产权与商标**：项目中涉及或引用的第三方名称、商标、服务标记及接口规范，其权利均归属于各自合法的权利人所有。

---

## 许可证

本项目基于 GPLv3 许可证衍生开发，遵循 **GNU General Public License v3.0 (GPLv3)** 开源许可证分发：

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

完整协议内容请参阅仓库根目录下的 [LICENSE](LICENSE) 文件。

---

## 源码构建（面向开发者）

如果你是一名 Android 开发者并希望从源码编译构建本项目，请遵循以下流程：

### 前置环境要求
- **JDK**：21（各模块统一 `jvmToolchain(21)`）；仓库根 `.java-version` 为 25，仅决定版本管理器运行 Gradle 所用的 JVM，编译目标仍为 21
- **Android SDK**：API Level 37（`compileSdk = 37`、`targetSdk = 37`、Build-tools 37.0.0）
- **NDK**：29.0.14206865（仅 `-PbuildNative` 触发原生构建时需要）
- **构建工具**：Gradle 9.7.1 + Android Gradle Plugin 9.4.1
- **推荐 IDE**：支持 AGP 9.x 的 Android Studio，或直接使用命令行构建

### 模块结构

| 模块 | 类型 | 职责 |
|---|---|---|
| `:app` | Android 应用 | `namespace` 为 `com.hippo.ehviewer`，含 `default` 与 `marshmallow` 两个变体 |
| `:core:common` | 多平台库 | 通用基础设施：`files`、`model`、`util` |
| `:core:data` | 多平台库 | 数据层：`data`、`database`、`mainthread`、`network`、`preferences` |
| `:core:i18n` | 多平台库 | `moko-resources` 多语言字符串资源（12 个语言目录） |
| `:core:shell` | 多平台库 | 页面壳与导航抽象：`list`、`nav` |
| `:core:ui` | 多平台库 | Compose 主题与通用组件：`animation`、`component`、`effect`、`icons`、`liquid`、`theme`、`util` |
| `:desktop` | Compose Desktop（JVM） | 桌面端入口 `com.ehviewer.desktop.MainKt` |
| `:benchmark` | `com.android.test` | Macrobenchmark 与 Baseline Profile，`targetProjectPath = ":app"` |
| `build-logic` | 复合构建 | `includeBuild` 引入的约定插件，统一 toolchain 与静态检查 |

### 编译步骤

```bash
# 1. 克隆代码仓库
git clone https://github.com/137458/EhViewer-Miuix.git
cd EhViewer-Miuix

# 2. 编译 Default Release 生产包
./gradlew assembleDefaultRelease

# 3. 产物输出位置位于
# app/build/outputs/apk/default/release/app-default-*-release.apk
```

- 原生库已预置：`app/src/main/jniLibs/arm64-v8a/libehviewer.so` 已入库，标准命令可直接产出可运行包。修改 `app/src/main/rust/` 或 `app/src/main/cpp/` 后需带 `-PbuildNative` 重新构建原生库（Windows 主机需 WSL），否则仓库二进制与源码脱钩。`checkNativeLibs` 会解析该 `.so` 的动态符号表，核对 Kotlin 侧声明的每个 `external fun` 是否真有对应 `Java_*` 导出：缺符号即 assemble 失败（仅编译验证可加 `-PskipNativeCheck` 跳过）。
- 版本号唯一来源是仓库根 `gradle.properties` 的 `ehviewer.versionName` / `ehviewer.versionCode`：`:app` 的 `versionName`/`versionCode` 与 `:desktop` 的 `packageVersion`、生成的 `BuildVersion.kt` 都从这里取。不带 `-Prelease` 时 `:app` 版本名追加 `-SNAPSHOT`。`BuildConfig.RAW_VERSION_NAME` 记录的是 DSL 期版本名，**不含**后续叠加的 flavor 后缀（`default` 加 `-miuix`、`marshmallow` 加 `-M`）；需要展示给用户的完整版本请用 `BuildConfig.VERSION_NAME`。
- 发布签名只从 Gradle 属性或同名环境变量读取（`RELEASE_STORE_FILE`、`RELEASE_STORE_PASSWORD`、`RELEASE_KEY_ALIAS`、`RELEASE_KEY_PASSWORD`），四项全缺时 release 产出未签名 APK，仓库内不再保存任何密钥库。
