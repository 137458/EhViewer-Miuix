# EhViewer-Miuix

<img src="docs/images/launcher_icon.png" width="96" height="96" alt="EhViewer-Miuix 应用图标">

简体中文 | [English](docs/README/en.md) | [正體中文](docs/README/zh-tw.md) | [日本語](docs/README/ja.md)

采用 Miuix / HyperOS 风格界面的非官方 E-Hentai / ExHentai 客户端。Android 版提供浏览、阅读与下载功能；仓库同时包含复用共享核心的 Compose Desktop 实现。

## 下载与安装

从本仓库的 [GitHub Releases](https://github.com/137458/EhViewer-Miuix/releases) 下载 APK，以对应发布的说明和附件为准。

| Android 变体 | 最低系统 | CPU 架构 | 应用 ID |
| --- | --- | --- | --- |
| `default` | Android 8.0（API 26） | ARM64（`arm64-v8a`） | `moe.tarsin.ehviewer.miuix` |
| `marshmallow` | Android 7.0（API 24） | ARM64（`arm64-v8a`） | `moe.tarsin.ehviewer.m` |

优先选择 `default`；Android 7.x 设备选择 `marshmallow`。两种变体使用不同应用 ID，分别安装和保存数据。当前 Release 构建仅包含 ARM64 原生库，不支持 32 位 ARM 或 x86 设备。混淆映射文件不是安装包。

下载后打开 APK，按系统提示允许当前安装来源。覆盖更新需要相同应用 ID 和签名；遇到签名不匹配时，先备份数据并核对安装来源。普通用户无需配置开发环境。

## 主要功能

- 画廊浏览与搜索：关键词、标签、分类筛选、以图搜图、历史记录与收藏。
- 阅读器：从左到右、从右到左、垂直翻页、条漫与连续垂直滚动，支持缩放和预加载。
- 下载管理：下载队列、暂停与恢复、自定义下载目录，以及已完成画廊的 CBZ 导出。
- 界面设置：浅色与深色主题、Miuix 组件、导航项显隐与排序、宽屏布局和导航样式选择。
- 更新：检查新版本、下载进度、取消与后台下载；安装前检查包名与签名，发布提供摘要时核对文件摘要。

部分模糊和折射效果依赖 Android 13 及以上的图形能力，旧版系统使用降级显示。应用不要求 Xiaomi 设备，功能范围以所用版本和设置为准。

## 使用说明

首次打开后选择登录方式，也可使用游客模式。账号能访问的站点和画廊由服务端权限决定；客户端不会授予额外权限。

在画廊详情页进入阅读或添加下载。修改保存位置时，前往「设置 → 下载 → 下载路径」，通过系统目录选择器重新授权。导出前确认画廊已下载完成，并为目标位置预留空间。

后台下载中断时，检查网络、通知权限和系统对应用的后台运行限制。HyperOS / MIUI 的相关设置名称随系统版本变化，允许后台运行也不保证系统永不终止进程。

## Windows 桌面端

桌面端提供历史、收藏、在线搜索、画廊详情、评论、阅读器和设置，支持键盘操作、窗口状态保存与托盘。下载页提供持久化队列、并发数设置、暂停/恢复、失败重试和移除；已完整下载的画廊可离线打开，阅读位置会跨会话恢复。它与 Android 端复用部分数据、网络和解析实现；两端本地数据分别保存，不会因此自动同步。

从源码运行需要 JDK 21 和单独准备的 Rust JNI DLL。仅构建 JAR 不会生成该 DLL，缺失时相关解析功能不可用。运行、打包、数据目录及快捷键见[开发指南](docs/development.md#windows-桌面端)。

## 常见问题

### 无法登录或出现 Sad Panda

先确认浏览器中能否使用同一账号访问目标站点，再检查应用的登录状态、Cookie 和网络设置。不要在问题报告中公开 Cookie、账号凭据或包含令牌的私人链接。

### 出现 HTTP 509 或图片配额提示

图片服务可能限制当前请求的额度。查看站点返回的信息，等待额度恢复或使用站点提供的额度管理方式；反复重试不能保证恢复。

### 连接失败或超时

检查网络连接、代理、DNS 和应用内网络设置。反馈时区分无法访问站点、列表解析失败与图片加载失败，并记录错误提示。

### 下载目录不可用

确认目录仍存在、存储空间充足且授权有效，再在下载设置中重新选择目录。系统更新、移动文件或更换存储设备后可能需要重新授权。

## 问题反馈

通过本仓库的 [Issues](https://github.com/137458/EhViewer-Miuix/issues) 提交可复现的问题。提供完整应用版本、变体、系统版本、设备型号、复现步骤、预期与实际结果；桌面端还应说明 DLL 的准备方式。

Android 日志从「设置 → 高级 → 导出日志」获取。桌面日志路径可在「关于」中查看。上传前检查并遮盖 Cookie、账号信息、私人链接和本机路径。无需为提交问题而卸载应用或清空数据。

## 开发与贡献

模块、环境、Android Release 构建、签名、原生库、桌面运行和验证命令统一放在[开发指南](docs/development.md)。自动化代理另需遵守 [AGENTS.md](AGENTS.md)。版本变化见 [CHANGELOG.md](CHANGELOG.md)，文档翻译应与本页保持一致。

## 致谢

- EhViewer 的原作者与贡献者：[seven332](https://github.com/seven332)、[NekoInverter](https://github.com/NekoInverter)、[Tarsin Norbin](https://github.com/TarsinNorbin)。
- 上游与相关分支：[FooIbar/EhViewer](https://github.com/FooIbar/EhViewer)、[xiaojieonly/Ehviewer_CN_SXJ](https://github.com/xiaojieonly/Ehviewer_CN_SXJ)。
- 界面与交互参考：[Miuix](https://github.com/miuix-kotlin-multiplatform/miuix)、[AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)、[InstallerX-Revived](https://github.com/rosan/InstallerX-Revived)。
- Kotlin、AndroidX、Compose Multiplatform、Ktor、Coil、Arrow、Telephoto、libarchive 及其他开源依赖的维护者。依赖版本以[版本目录](gradle/libs.versions.toml)和各模块配置为准。

## 许可

本项目采用 GNU GPLv3，完整条款见 [LICENSE](LICENSE)，原始版权声明见 [NOTICE](NOTICE)。软件按许可证规定提供，不附带担保。本项目是第三方客户端，与 E-Hentai / ExHentai 的运营方无从属关系；访问权限和内容可用性由相应服务决定。
