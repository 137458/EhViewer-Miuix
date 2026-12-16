<p align="right">
  <a href="/README.md">
  简体中文
  </a>
  <span> | </span>
  <a href="/docs/README/en.md">
  English
  </a>
  <span> | </span>
  <a href="/docs/README/zh-tw.md">
  正體中文
  </a>
  <span> | </span>
  <strong>日本語</strong>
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
    <a href="#プロジェクト概要">概要</a>
    <span> | </span>
    <a href="#主な機能">機能</a>
    <span> | </span>
    <a href="#ダウンロードとインストール">ダウンロード</a>
    <span> | </span>
    <a href="#システム要件">要件</a>
    <span> | </span>
    <a href="#よくある質問-faq">FAQ</a>
    <span> | </span>
    <a href="#謝辞と沿革">謝辞</a>
    <span> | </span>
    <a href="#ライセンス">ライセンス</a>
  </h3>
</div>

---

## 重要なお知らせ・偽造防止に関する警告

> [!IMPORTANT]
> **公式唯一の配布チャネル**：
> 本アプリは純粋な技術交流と趣味によるオープンソースプロジェクトであり、**更新は GitHub Releases ページでのみ配布されています**。
> インターネット上で「EhViewer 公式サイト」を騙り、VIP 会員の販売、有料ダウンロード、またはサードパーティ製配布サイトでの「クラック版 / 広告削除版」の配布はすべて詐欺行為であり、悪意あるバックドアやアカウント盗難のリスクがあります。必ず公式オープンソースリポジトリを確認し、非公式のチャネルからインストールパッケージをダウンロードしないでください。

---

## プロジェクト概要

**EhViewer MIUIX** は、Xiaomi HyperOS / MIUI エコシステムおよびモダンな Android プラットフォーム向けに、極上の視覚表現と滑らかな操作体験を提供することを目指した高性能 EhViewer クライアントです。

Kotlin Multiplatform と Jetpack Compose を基盤とし、`top.yukonga.miuix.kmp` コンポーネントエコシステムと物理シェーダーレンダリングパイプラインを深く統合。アプリ全体のビジュアル言語とインタラクションコンポーネントを再構築し、純粋な HyperOS デザイン美学を体現しています。

---

## 主な機能

- **MIUIX デザインシステムの全面再構築**：ネイティブな MIUIX デザインガイドラインに完全準拠し、トップバー、カードコンテナ、グループ化された設定項目、ダイアログ、ボトムシートを刷新。HyperOS システムのスタイルとシームレスに調和します。
- **リキッドガラス浮動ボトムバー (Floating Bottom Bar)**：
  - **SDF 物理レンズ屈折**：符号付き距離場（SDF）方程式に基づき、物理レンズの屈折率とエッジの光学的歪みをリアルタイム計算。
  - **色散（分散）レインボーハロー**：実際の色分散（Chromatic Dispersion）とハイライト反射エッジを忠実にシミュレート。
  - **デュアルバックドロップサンプリング**：マルチレイヤーの背景リアルタイムサンプリングとガウスブラーの高度な合成。
  - **物理ダンピング操作感**：マイクロインタラクションのスプリング力学モデルを内蔵し、減衰ドラッグ切り替えとジャイロ傾きによるハイライト反射に対応。
- **没入型プログレッシブブラートップバー (BlurredBar)**：
  - Xiaomi HyperOS 標準のプログレッシブテクスチャブラーアルゴリズムを採用し、ステータスバーの完全なぼかしから下方のピクセルクリアなコンテンツへと自然にグラデーション減衰。
  - スクロールに連動したタイトルヘッダーのスムーズな拡大縮小とフェードイン・フェードアウト。
- **超楕円曲率 (Squircle Shape)**：
  - アプリ全体のカード、画像サムネイル、UI コントロールに連続曲率超楕円アルゴリズムを採用し、従来の角丸の不自然な折れ目を排除。
- **タブレット・折りたたみ端末へのレスポンシブ適応**：
  - 大画面デバイス向けの適応型レスポンシブレイアウト。
  - 横向き画面や大画面では、ボトムバーが自動的に左側の垂直ナビゲーションレール（NavigationRail）に移行し、ギャラリーやリストもマルチカラムグリッドへ最適化。
- **ハードウェアシェーダー互換レイヤー (RuntimeShaderCompat)**：
  - Android 13+ (API 33+) ではハードウェアアクセラレーション AGSL シェーダーを自動適用し、物理屈折や高度なぼかしを実現。
  - 以前のバージョンの Android では、最適化されたネイティブグラフィックパイプラインへ自動的かつスムーズにフォールバック。
- **充実したギャラリー＆読書体験**：
  - マルチスレッド非同期プリロードと滑らかな拡大・縮小。
  - 垂直スクロール、左から右、右から左、縦スクロール（Webtoon）モード、見開き表示モードに対応。
  - 高度なタグ検索、カテゴリフィルタリング、画像逆引き検索、検索履歴のクイック管理。
- **堅牢なダウンロードとアーカイブ管理**：
  - マルチタスク並行ダウンロード、レジューム機能、スマートリトライロジック、カスタム保存先、ZIP / CBZ アーカイブ出力に対応。
- **Windows デスクトップ版（Kotlin Multiplatform 共有コア）**：
  - モバイル版と同じデータ層（Room / DataStore / Cookie / ネットワーク）と解析コア（リスト・詳細・ページ・MPV pToken・サインイン解析は共有レイヤーに配置）を共有。
  - 単一ウィンドウのページナビゲーション：全ページ（ライブラリの履歴 / お気に入り / オンライン、ギャラリー詳細、リーダー、設定）を 1 つのネイティブウィンドウ内のページスタックで管理し、Esc / Ctrl+W で前のページへ戻り、Ctrl+Q でアプリを終了。ウィンドウタイトルはスタック最上位のページに追従し、位置とサイズはセッションをまたいで記憶、単一インスタンスロックで多重起動によるデータ破損を防止。
  - オンライン閲覧と検索：オンラインギャラリー一覧、キーワード検索と双方向カーソルページング。プロキシは設定画面または環境変数で指定可能。詳細ページでタグをクリックするとライブラリ検索に連動して自動でライブラリへ戻る。詳細ペインには横スクロールのプレビュー帯（V1 直リンクと V2 スプライトセルのクリッピング）とコメント欄がある。
  - ギャラリー詳細：公式 gdata メタデータの取得、お気に入り状態の同期、カバー大表示、コメント表示（アップローダー優先・折りたたみ・リンククリックでブラウザ起動）。
  - リーダー：詳細ページから全ページリンクを抽出して実際の画像を全画面表示。← / → と PageUp / PageDown / スペースでページ送り（RTL 読書方向で反転）、Home / End で先頭・最終ページ、ホイールページ送り、ピンチズーム（1x-5x）と Ctrl+=/-/0 キーボードズーム（パーセント表示）、ズーム時の矢印キーパン、ページ番号ジャンプ、F5 で現在ページ再読み込み、画像の右クリックメニュー（URL コピー / ブラウザで開く / ダウンロードフォルダへ保存）、F11 フルスクリーン、読み込み失敗時のタップ再試行と次ページ先読みに対応。
  - ショートカットとトレイ：Ctrl+O クイックオープン（URL / GID+Token）、Ctrl+R / F5 更新、Ctrl+Q 終了、F11 フルスクリーン、F1 ショートカットガイド（リーダー部門あり）；トレイ常駐と閉じる誤操作防止。
  - データ保護：履歴とお気に入りの削除は通知からワンクリックで取り消し可能、全履歴削除は確認ダイアログ必須、セッション復元の上限は設定可能、Cookie は DPAPI で暗号化して保存。
  - システム：バージョンとリリースページを表示する「このアプリについて」ダイアログと起動時の更新チェック。

---

## ダウンロードとインストール

[GitHub Releases](https://github.com/137458/EhViewer-Miuix/releases) ページより最新のビルドパッケージをダウンロードしてください：

| 配布ファイル | 対応システム | アーキテクチャ | 説明と推奨 |
|:---|:---|:---|:---|
| `EhViewer-*-default-arm64-v8a.apk` | Android 8.0+ (API 26+) | 64-bit ARM | **主流端末推奨**。パッケージ名 `moe.tarsin.ehviewer.miuix`、不要な互換層を含まない最適化ビルド |
| `EhViewer-*-default-universal.apk` | Android 8.0+ (API 26+) | 汎用アーキテクチャ | 汎用フォールバックパッケージ。本プロジェクトは arm64-v8a のみを同梱するため、バイナリは arm64-v8a 版と同一 |
| `EhViewer-*-marshmallow-arm64-v8a.apk` | Android 7.0 ~ 7.1 (API 24+) | 64-bit ARM | **旧端末互換版**。パッケージ名 `moe.tarsin.ehviewer.m`、脱糖および下位互換ランタイムを同梱 |
| `EhViewer-*-marshmallow-universal.apk` | Android 7.0 ~ 7.1 (API 24+) | 汎用アーキテクチャ | 旧端末用汎用フォールバックパッケージ |
| `EhViewer-*-mapping.txt` | 全環境共通 | シンボル表 | **インストール不可**。クラッシュログ解析用の R8 難読化マッピングファイル |

> 上表は GitHub Releases での配布名です。ローカルビルドの成果物は `app/build/outputs/apk/<variant>/release/` に出力されます。

### Windows デスクトップ版（ソースから実行）

デスクトップのビルド済み成果物はまだ公開されていません。JDK 21 があればソースからビルドして実行できます：

```bash
./gradlew :desktop:run            # 直接実行
./gradlew :desktop:desktopFatJar  # 単一実行可能ファット jar のビルド
java -jar desktop/build/libs/desktop-all.jar
```

デスクトップ版でギャラリー一覧と詳細を解析するには Rust JNI ライブラリ `ehviewer_rust` が必要です。Windows x64 では `app/src/main/rust` を `jvm` feature と `x86_64-pc-windows-gnu` ターゲットでビルドします。DLL はリポジトリに含まれていません。

`:desktop:run` と `:desktop:desktopFatJar` は `:desktop:copyRustDll` を自動で実行します。`app/src/main/rust/target-desk/x86_64-pc-windows-gnu/release/ehviewer_rust.dll` を優先し、見つからない場合は手動で配置した `desktop/src/desktopMain/resources/native/ehviewer_rust.dll` を使用します。コピー先は `desktop/build/generated/rustDll/` で、手動で配置した DLL は上書きしません。実行時にはシステムプロパティまたは環境変数 `EHVIEWER_RUST_DLL` で DLL の絶対パスを指定できます。

### インストールと設定のアドバイス

1. 端末に対応する `.apk` ファイルをダウンロードしてインストールします。
2. **バックグラウンドダウンロードの維持（HyperOS / MIUI 端末）**：
   - 端末の「設定」-「アプリ」-「アプリ管理」-「EhViewer」へ移動します。
   - 「バッテリーセーバー」を「制限なし」に変更し、「自動起動」を有効にすることで、画面ロック時のネットワークスリープによるダウンロード中断を防ぎます。
3. **視覚効果の推奨事項**：
   - フルハードウェア AGSL レンズ屈折およびプログレッシブブラー効果を十分に体感いただくため、Android 13 以上の環境での使用を推奨します。

---

## システム要件

- **最小動作要件**：
  - `default` バリアント：Android 8.0 (API 26) 以上（`minSdk = 26`）。
  - `marshmallow` バリアント：Android 7.0 (API 24) 以上（`minSdk = 24`）。
- **推奨動作環境**：
  - Android 13 (API 33) 以上。
  - Xiaomi HyperOS / MIUI 動作環境。
  - RuntimeShader ハードウェアレンダリングをサポートするモダンなモバイルプロセッサ。

---

## よくある質問 (FAQ)

### 1. 「権限がありません」「Sad Panda」が表示される、またはギャラリーを開けないのはなぜですか？
- アカウントに正しくログインしているか確認してください。
- 一部のギャラリーや ExHentai コンテンツの閲覧には、適切なアクセス権限を持つアカウントが必要です。アプリ内蔵の WebView からログインするか、有効な認証 Cookie を手動でインポートしてください。

### 2. 閲覧中に HTTP 509 エラーが表示される原因は何ですか？
- HTTP 509 は画像クォータ超過（Image limit exceeded）を示しています。
- これはサーバー側が特定の IP アドレスまたはアカウントに対して一定期間内に設けている制限であり、クライアントの不具合ではありません。ネットワークノードの切り替え、IP の再割り当て、またはクォータのリセットをお待ちください。

### 3. ネットワークに正常に接続できない、またはタイムアウトする場合は？
- システムのプロキシやルーティング設定を確認し、EhViewer がプロキシクライアントによって誤ってブロックされたり誤ルーティングされていないか確認してください。
- 規制されたネットワーク環境では、適切なネットワークプロキシを使用し、アプリ設定の内蔵 Hosts および DNS 設定を確認してください。

### 4. ストレージアクセスやダウンロードギャラリーの読み取りに失敗します
- Android 11 以降のストレージ分離制限（Scoped Storage）に対応するため、システム設定でアプリに必要なすべてのファイル管理権限を許可してください。
- ダウンロード保存先を変更する場合は、システムのドキュメントピッカーを使用してパブリックな Documents または Download フォルダを指定することをお勧めします。

---

## 謝辞と沿革

EhViewer の発展は、オープンソースコミュニティの先駆者や貢献者の長年の尽力によるものです。以下のプロジェクトと開発者に深く敬意を表します：

### プロジェクト先駆者および派生版貢献者
- [seven332 (Hippo)](https://github.com/seven332) — EhViewer プロジェクトの創設者・初代開発者。
- [NekoInverter](https://github.com/NekoInverter) — 初期アーキテクチャの近代化および発展への貢献。
- [Tarsin Norbin](https://github.com/TarsinNorbin) — 現代 EhViewer への進化を支えた主要メンテナー。
- [FooIbar](https://github.com/FooIbar/EhViewer) — 高性能 Compose アーキテクチャの再構築および派生版の開発。
- [xiaojieonly (SXJ)](https://github.com/xiaojieonly/Ehviewer_CN_SXJ) — 長期メンテナンスと豊富な新機能の貢献。

### UI フレームワーク＆物理シェーダープロジェクト
- [top.yukonga.miuix.kmp](https://github.com/miuix-kotlin-multiplatform/miuix) — 卓越した Kotlin Multiplatform MIUIX / HyperOS デザインコンポーネントライブラリ。
- [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) — 驚異的なリキッドガラス物理レンズおよび AGSL 距離場シェーダーパイプラインの実装。
- [InstallerX-Revived](https://github.com/rosan/InstallerX-Revived) (Rosan) — 浮動ボトムバーの減衰力学およびマイクロインタラクションの設計参照。

### オープンソース依存プロジェクト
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

## 免責事項

1. **技術交流および非営利目的**：本プロジェクトは個人の非営利オープンソース技術研究プロジェクトであり、Android Jetpack Compose の宣言型 UI アーキテクチャ、MIUIX インターフェース仕様、およびグラフィックシェーダー技術の学習・研究のみを目的としています。営利目的や不正な商用利用は固く禁止します。
2. **純粋なクライアント仕様・コンテンツ非保持**：本ソフトウェアは汎用的なネットワークデータ解析・閲覧クライアントツールとしてのみ動作します。プロジェクトおよびメンテナーはコンテンツサーバーを保有・運用しておらず、著作権で保護されたメディアコンテンツや商用データを一切内包、提供、配布、アップロードしません。データの取得・解析・ダウンロードはすべてエンドユーザー自身の操作により、外部の公開ネットワークサービスに対して直接行われます。
3. **公式との非関連性**：本プロジェクトは、E-Hentai.org、ExHentai.org およびその運営チームとの公式な提携、承認、スポンサーシップ、従属関係は一切ありません。
4. **法令順守およびユーザーの自己責任**：ユーザーは本ソフトウェアの利用にあたり、所在国・地域の関連法令および公序良俗を遵守する全責任を負います。違法またはセンシティブなコンテンツの検索、閲覧、ダウンロード、共有に起因するいかなる法的責任、行政処分、民事紛争、損害についても、ユーザー本人が単独で責任を負うものとします。プロジェクト開発者および貢献者はいかなる直接的・間接的・派生的な法的責任も負いません。
5. **現状有姿（AS-IS）の提供と無保証**：GNU General Public License v3.0 に基づき、本ソフトウェアは「現状有姿」（AS-IS）で提供され、商品性、特定目的への適合性、非侵害性を含む明示・黙示のいかなる保証も行いません。ソフトウェアの稼働継続性、安定性、データ保全性、外部 API の利用可能性について一切の責任を負いません。
6. **知的財産権と商標**：本リポジトリ内で言及されているサードパーティの名称、商標、サービスマーク、インターフェース仕様の権利は、すべて各権利者に帰属します。

---

## ライセンス

本プロジェクトは GPLv3 ライセンスに基づいて開発されており、**GNU General Public License v3.0 (GPLv3)** に基づいて配布されています：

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

完全なライセンステキストは、リポジトリのルートにある [LICENSE](/LICENSE) ファイルをご参照ください。

---

## ソースコードからのビルド（開発者向け）

ソースコードからアプリケーションをコンパイルする場合の手順は以下の通りです：

### 事前環境要件
- **JDK**：21（全モジュールで `jvmToolchain(21)` を使用）。リポジトリ直下の `.java-version` は 25 で、バージョンマネージャが Gradle を実行する JVM の指定にのみ影響し、コンパイル対象は 21 のままです
- **Android SDK**：API Level 37（`compileSdk = 37`、`targetSdk = 37`、Build-tools 37.0.0）
- **NDK**：29.0.14206865（`-PbuildNative` によるネイティブビルド時のみ必要）
- **ビルドツール**：Gradle 9.7.1 + Android Gradle Plugin 9.4.1
- **推奨 IDE**：AGP 9.x に対応した Android Studio、またはコマンドラインでのビルド

### モジュール構成

| モジュール | 種別 | 役割 |
|---|---|---|
| `:app` | Android アプリケーション | `namespace` は `com.hippo.ehviewer`、`default` と `marshmallow` の 2 バリアント |
| `:core:common` | マルチプラットフォームライブラリ | 共通基盤：`files`、`model`、`util` |
| `:core:data` | マルチプラットフォームライブラリ | データ層：`data`、`database`、`mainthread`、`network`、`preferences` |
| `:core:i18n` | マルチプラットフォームライブラリ | `moko-resources` の多言語文字列リソース（12 ロケール） |
| `:core:shell` | マルチプラットフォームライブラリ | ページシェルとナビゲーション抽象：`list`、`nav` |
| `:core:ui` | マルチプラットフォームライブラリ | Compose テーマと共通コンポーネント：`animation`、`component`、`effect`、`icons`、`liquid`、`theme`、`util` |
| `:desktop` | Compose Desktop（JVM） | デスクトップ版エントリ `com.ehviewer.desktop.MainKt` |
| `:benchmark` | `com.android.test` | Macrobenchmark と Baseline Profile、`targetProjectPath = ":app"` |
| `build-logic` | 複合ビルド | `includeBuild` で読み込む規約プラグイン。toolchain と静的解析を統一 |

### コンパイル手順

```bash
# 1. リポジトリのクローン
git clone https://github.com/137458/EhViewer-Miuix.git
cd EhViewer-Miuix

# 2. Default Release APK のビルド
./gradlew assembleDefaultRelease

# 3. ビルド成果物の出力先
# app/build/outputs/apk/default/release/app-default-*-release.apk
```

- ネイティブライブラリは同梱済みです：`app/src/main/jniLibs/arm64-v8a/libehviewer.so` がリポジトリに含まれるため、標準コマンドでそのまま実行可能な APK が生成されます。`app/src/main/rust/` または `app/src/main/cpp/` を変更した場合は `-PbuildNative` 付きで再ビルドが必要です（Windows ホストでは WSL が必要）。そうしないとリポジトリ内のバイナリとソースが乖離します。
- バージョンは `app/build.gradle.kts` で管理します：`versionName = "1.16.0"`、`versionCode = 180065`。`-Prelease` を付けない場合はバージョン名に `-SNAPSHOT` が付与されます。
