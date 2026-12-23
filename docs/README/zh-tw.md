# EhViewer-Miuix

<img src="../images/launcher_icon.png" width="96" height="96" alt="EhViewer-Miuix 應用程式圖示">

[简体中文](../../README.md) | [English](en.md) | 正體中文 | [日本語](ja.md)

採用 Miuix / HyperOS 風格介面的非官方 E-Hentai / ExHentai 用戶端。Android 版提供瀏覽、閱讀與下載功能；儲存庫也包含重用共用核心的 Compose Desktop 實作。

## 下載與安裝

從本儲存庫的 [GitHub Releases](https://github.com/137458/EhViewer-Miuix/releases) 下載 APK，以對應版本的說明和附件為準。

| Android 變體 | 最低系統 | CPU 架構 | 應用程式 ID |
| --- | --- | --- | --- |
| `default` | Android 8.0（API 26） | ARM64（`arm64-v8a`） | `moe.tarsin.ehviewer.miuix` |
| `marshmallow` | Android 7.0（API 24） | ARM64（`arm64-v8a`） | `moe.tarsin.ehviewer.m` |

優先選擇 `default`；Android 7.x 裝置選擇 `marshmallow`。兩種變體使用不同的應用程式 ID，分別安裝和儲存資料。目前 Release 建置僅包含 ARM64 原生函式庫，不支援 32 位元 ARM 或 x86 裝置。混淆對應檔不是安裝包。

下載後開啟 APK，依系統提示允許目前的安裝來源。覆蓋更新需要相同的應用程式 ID 和簽章；遇到簽章不符時，先備份資料並確認安裝來源。一般使用者無需設定開發環境。

## 主要功能

- 畫廊瀏覽與搜尋：關鍵字、標籤、分類篩選、以圖搜圖、歷史紀錄與收藏。
- 閱讀器：從左到右、從右到左、垂直翻頁、條漫與連續垂直捲動，支援縮放和預先載入。
- 下載管理：下載佇列、暫停與繼續、自訂下載目錄，以及已完成畫廊的 CBZ 匯出。
- 介面設定：淺色與深色主題、Miuix 元件、導覽項目的顯示與排序、寬螢幕版面和導覽樣式選擇。
- 更新：檢查新版本、下載進度、取消與背景下載；安裝前檢查套件名稱與簽章，發布版本提供摘要時核對檔案摘要。

部分模糊和折射效果依賴 Android 13 及以上的圖形能力，舊版系統採用降級顯示。應用程式不要求 Xiaomi 裝置，功能範圍以使用的版本和設定為準。

## 使用說明

首次開啟後選擇登入方式，也可使用訪客模式。帳號可存取的站點和畫廊由伺服器權限決定；用戶端不會授予額外權限。

在畫廊詳細資訊頁進入閱讀或新增下載。修改儲存位置時，前往「設定 → 下載 → 下載路徑」，透過系統目錄選擇器重新授權。匯出前確認畫廊已下載完成，並為目標位置預留空間。

背景下載中斷時，檢查網路、通知權限和系統對應用程式背景執行的限制。HyperOS / MIUI 的相關設定名稱會隨系統版本變動，允許背景執行也不保證系統永不終止處理程序。

## Windows 桌面版

桌面版提供歷史紀錄、收藏、線上搜尋、畫廊詳細資訊、評論、閱讀器和設定，支援鍵盤操作、視窗狀態儲存與系統匣。下載頁提供持久化佇列、可調整並發數、暫停/繼續、失敗重試與移除；已完整下載的畫廊可離線開啟，閱讀位置會跨工作階段恢復。它與 Android 版重用部分資料、網路和解析實作；兩端的本機資料分別儲存，不會因此自動同步。

從原始碼執行需要 JDK 21 和另外準備的 Rust JNI DLL。僅建置 JAR 不會產生該 DLL，缺少時相關解析功能無法使用。執行、封裝、資料目錄及快速鍵見[開發指南](../development.md#windows-桌面端)。

## 常見問題

### 無法登入或出現 Sad Panda

先確認能否在瀏覽器中使用同一帳號存取目標站點，再檢查應用程式的登入狀態、Cookie 和網路設定。不要在問題回報中公開 Cookie、帳號憑證或含有權杖的私人連結。

### 出現 HTTP 509 或圖片配額提示

圖片服務可能限制目前請求的額度。查看站點回傳的資訊，等待額度恢復或使用站點提供的額度管理方式；反覆重試不保證恢復。

### 連線失敗或逾時

檢查網路連線、代理、DNS 和應用程式內的網路設定。回報時區分無法存取站點、清單解析失敗與圖片載入失敗，並記錄錯誤提示。

### 下載目錄無法使用

確認目錄仍存在、儲存空間充足且授權有效，再於下載設定中重新選擇目錄。系統更新、移動檔案或更換儲存裝置後可能需要重新授權。

## 問題回報

透過本儲存庫的 [Issues](https://github.com/137458/EhViewer-Miuix/issues) 提交可重現的問題。提供完整應用程式版本、變體、系統版本、裝置型號、重現步驟、預期與實際結果；桌面版另需說明 DLL 的準備方式。

Android 日誌可從「設定 → 進階 → 傾印記錄檔」取得。桌面版日誌路徑可在「關於」中查看。上傳前檢查並遮蔽 Cookie、帳號資訊、私人連結和本機路徑。無需為了提交問題而解除安裝應用程式或清除資料。

## 開發與貢獻

模組、環境、Android Release 建置、簽章、原生函式庫、桌面版執行和驗證命令統一放在[開發指南](../development.md)。自動化代理另需遵守 [AGENTS.md](../../AGENTS.md)。版本變化見 [CHANGELOG.md](../../CHANGELOG.md)，文件翻譯應與[簡體中文首頁](../../README.md)保持一致。

## 致謝

- EhViewer 的原作者與貢獻者：[seven332](https://github.com/seven332)、[NekoInverter](https://github.com/NekoInverter)、[Tarsin Norbin](https://github.com/TarsinNorbin)。
- 上游與相關分支：[FooIbar/EhViewer](https://github.com/FooIbar/EhViewer)、[xiaojieonly/Ehviewer_CN_SXJ](https://github.com/xiaojieonly/Ehviewer_CN_SXJ)。
- 介面與互動參考：[Miuix](https://github.com/miuix-kotlin-multiplatform/miuix)、[AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)、[InstallerX-Revived](https://github.com/rosan/InstallerX-Revived)。
- Kotlin、AndroidX、Compose Multiplatform、Ktor、Coil、Arrow、Telephoto、libarchive 及其他開源相依套件的維護者。相依套件版本以[版本目錄](../../gradle/libs.versions.toml)和各模組設定為準。

## 授權

本專案採用 GNU GPLv3，完整條款見 [LICENSE](../../LICENSE)，原始著作權聲明見 [NOTICE](../../NOTICE)。軟體依授權條款提供，不附帶擔保。本專案為第三方用戶端，與 E-Hentai / ExHentai 的營運方無從屬關係；存取權限和內容可用性由相應服務決定。
