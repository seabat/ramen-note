# RamenNote

ラーメン店の情報を記録・管理するための Kotlin Multiplatform アプリケーションです。

## 概要

RamenNote は、ラーメン店の情報をエリア別に管理し、訪問予定や食レポを記録できるアプリです。Android と iOS の両方のプラットフォームで動作します。

## スクリーンショット

<div align="center">
  <img src="docs/AppMockUpStudio/home.png" width="200" alt="スクリーンショット1">
  <img src="docs/AppMockUpStudio/schedule.png" width="200" alt="スクリーンショット2">
  <img src="docs/AppMockUpStudio/shop.png" width="200" alt="スクリーンショット3">
  <img src="docs/AppMockUpStudio/history.png" width="200" alt="スクリーンショット4">
</div>

## ダウンロード

このアプリは以下のストアからダウンロードできます。

<div align="center">
  <a href="https://play.google.com/store/apps/details?id=jp.seabatlab.ramennote">
    <img src="https://play.google.com/intl/en_us/badges/static/images/badges/ja_badge_web_generic.png" alt="Google Play で手に入れよう" style="height: 60px; vertical-align: bottom;">
  </a>
  <a href="https://apps.apple.com/jp/app/%E3%83%A9%E3%83%BC%E3%83%A1%E3%83%B3note/id6754216932">
    <img src="https://tools.applemediaservices.com/api/badges/download-on-the-app-store/black/ja-jp?size=250x83&releaseDate=1276560000" alt="App Store からダウンロード" style="height: 60px; vertical-align: bottom;">
  </a>
</div>

## 主な機能

- **ホーム画面**: 最近の食レポやお気に入り店を一覧表示
- **予定管理**: ラーメンを食べに行く予定を管理
- **ノート**: エリア別に店舗情報を登録・編集・管理
- **食レポ**: 訪問した店のレビューと写真を記録
- **設定**: アプリの各種設定

## 技術スタック

### フレームワーク・ライブラリ

- **Kotlin Multiplatform**: クロスプラットフォーム開発
- **Compose Multiplatform**: UI フレームワーク
- **Room**: ローカルデータベース
- **Koin**: 依存性注入
- **Ktor**: HTTP クライアント
- **Coil**: 画像読み込み
- **Navigation Compose**: 画面遷移
- **Google Maps Compose**: 店舗位置の地図表示（Android。iOS は UIKitView + MapKit）。座標変換は Geocoding API（Ktor 経由）
- **SKIE**: Kotlin/Swift 連携（iOS）
- **compose-nav-graph**: IDE の NavGraph Graph ビュー（ナビゲーション構造の可視化）
- **Firebase**: Analytics・Crashlytics・AI・App Check（Android: Play Integrity / Debug、iOS: DeviceCheck / Debug）
- **Gemini AI**: AI 機能（Android）

### 開発環境

- Kotlin: 2.3.21
- Compose Multiplatform: 1.12.0
- Android Gradle Plugin: 9.3.2
- Gradle: 9.7.1（AGP 9.3 以降は Gradle 9.5 以上が必須）
- Android SDK: minSdk 24, targetSdk 37, compileSdk 37
- AGP 9 の新 DSL を採用（`android.newDsl` / `android.builtInKotlin` を有効化）。
  Kotlin のコンパイルは AGP 組み込みのものを使うため、`org.jetbrains.kotlin.android`
  プラグインは適用していません

## プロジェクト構造

```
ramen-note/
├── sharedLogic/             # KMP ライブラリ: data / domain / config 層
│   └── src/
│       ├── commonMain/      # 共通コード（Room・Repository・UseCase・API クライアント）
│       ├── androidMain/     # Android 固有実装
│       └── iosMain/         # iOS 固有実装
├── sharedUI/                # Compose Multiplatform ライブラリ: ui / di 層（commonMain 中心）
├── androidApp/              # Android アプリのエントリーポイント
├── iosApp/                  # iOS アプリ（Swift / Xcode）
└── gradle/                  # バージョンカタログ（libs.versions.toml）
```

### 主要なパッケージ構成

- `sharedLogic` の `data/`: データソース、リポジトリ、Room データベース
- `sharedLogic` の `domain/`: ドメインモデル、ユースケース
- `sharedUI` の `ui/`: 画面、コンポーネント、ナビゲーション
- `sharedUI` / `sharedLogic` の `di/`: 依存性注入（Koin）の設定

## AI 支援開発

このプロジェクトは [Claude Code](https://claude.ai/code) による AI 支援開発に対応しています。
Claude Code の設定（プロジェクト設定・スキル・サブエージェント・Hooks）については [.claude/README.md](.claude/README.md) を参照してください。

### feature-workflow スキルによるエージェント開発

[seabat-skills](https://github.com/seabat/seabat-skills) プラグインの `feature-workflow` スキルを `/seabat-skills:feature-workflow <要件>` の形で実行すると、進行役の `feature-workflow` が次のサブエージェント（同プラグイン）を順に動かし、設計・実装・レビュー・テストの各工程をエージェントが担当します。人が判断するのは、設計と結果の2回の承認だけです。

| エージェント | 役割 |
|-------------|------|
| `seabat-skills:feature-designer` | 要件から、受け入れ条件を中心とした設計書（軽量モードでは作業メモ）を作る |
| `seabat-skills:feature-implementer` | 設計書に沿って実装する |
| `seabat-skills:code-reviewer` | 設計との照合・プロジェクトのルール・コードの正しさの観点でレビューする |
| `seabat-skills:tester` | 単体テスト・受け入れテスト・リグレッションテストを行う（端末でのテストは Android / iOS を並列に実行） |
| `seabat-skills:doc-updater` | 承認されたルール・スキルの更新の反映と、README の更新を行う |

```
/seabat-skills:feature-workflow エリアを登録するときに名前の前後の空白を除いて保存する
/seabat-skills:feature-workflow --quick 店舗詳細画面の誤字を直す    # 小さな修正向け（設計書を作らない軽量モード）
```

同名のスキルがなければ `/feature-workflow` でも起動します。プラグインの導入コマンドは「[Git Hooks の設定](#git-hooks-の設定)」を参照してください。
エージェント・スキルの詳細は seabat-skills の [docs/skills-and-agents.md](https://github.com/seabat/seabat-skills/blob/main/docs/skills-and-agents.md) を、ramen-note での導入・設定は [.claude/README.md](.claude/README.md) を参照してください。

## セットアップ

### 必要な環境

- JDK 11 以上
- Android Studio または IntelliJ IDEA
- Xcode (iOS ビルドの場合)

### Git Hooks の設定

**クローン後に一度だけ以下を実行して有効化してください**（事前に Claude Code CLI の `claude` コマンドと `jq` が PATH に通っていること、
および [seabat-skills](https://github.com/seabat/seabat-skills) プラグインが導入・有効化されていることが必要です）。

```bash
git config core.hooksPath .githooks

# seabat-skills プラグインの導入（ルール検査の review-rules スキルがプラグインにあるため。マシンごとに1回）
claude plugin marketplace add seabat/seabat-skills
claude plugin install seabat-skills@seabat
```

プラグインが未導入・無効のマシンでは、ルール検査の対象になる commit（ドキュメント・画像以外を含むもの）が、
導入手順を表示して中止されます。
必要なプラグインの版は `.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION` です（pre-commit は、レビューが判定を返さず、プラグインが古い版だった場合に中止します）。更新は次で行います。

```bash
# seabat-skills プラグインの更新
claude plugin marketplace update seabat
claude plugin update seabat-skills@seabat
```

導入済みの版と有効化の状態は `claude plugin list` で確認できます。

**仕組み**: `git commit` のたびに `.githooks/pre-commit` が自動実行され、ktlint 整形と
seabat-skills プラグインの `seabat-skills:review-rules` によるルール準拠レビューを行います。ステージに `*.kt` が含まれる場合はまず整形し、
ステージ済みのファイルに差分が出れば、そのファイルだけを再ステージした上で commit を中止します（差分がなければそのままレビューへ進みます。ステージしていない別の変更は commit に含めません）。
続いて、ステージにドキュメント・画像（`*.md` / `*.png` 等）以外のファイルが含まれる場合に、現在ログイン中の
セッションで `claude -p "/seabat-skills:review-rules --staged"` を1回実行します。`review-rules` は `.claude/rules/`
配下の全ルール（過去のデグレ再発防止チェック `regression-patterns.md` を含む）を、各ルールの「判定基準」節に
従って差分の追加・変更行に対して判定し、必須項目の FAIL があれば commit を中止します（レビュー自体が
実行できなかった場合も安全側に倒して中止）。なお `/feature-workflow` の開発エージェントが作る commit では、環境変数 `FEATURE_WORKFLOW_SKIP_RULES_REVIEW=1` によりこのルール検査を省きます（本当は commit ごとに検査したいが、小さな commit を多数作るためトークン節約のために省略。同じ検査は `seabat-skills:code-reviewer` がブランチの差分全体に対して必ず行う）。緊急時に全体を飛ばす場合は `git commit --no-verify` を使用してください。

### Unsplash API の設定

**ビルド前に以下を設定してください。**

1. [Unsplash Developers](https://unsplash.com/developers) でアプリケーションを登録し、Access Key を取得
2. プロジェクトルートの `local.properties` に以下を追加

```properties
UNSPLASH_ACCESS_KEY=取得した Access Key
```

**仕組み**: ビルド時に Gradle が `local.properties` から値を読み込み、commonMain 向けに
`BuildSecrets.kt` を自動生成します。アプリコードは `BuildSecrets.UNSPLASH_ACCESS_KEY` 経由で参照します
（エリア画像の表示に使用）。

**注意**: Access Key を設定せずにビルドすると、エリア画像の取得が正常に動作しません。

### Google Maps API の設定

**ビルド前に以下を設定してください。**

1. Google Cloud Console で対象プロジェクトの「Maps SDK for Android」「Geocoding API」を有効化し、API キーを発行
2. プロジェクトルートの `local.properties` に以下を追加

```properties
GOOGLE_MAPS_API_KEY=取得した API キー
```

**仕組み**: Unsplash と同様に、ビルド時に Gradle が `local.properties` から値を読み込み、commonMain
向けに `BuildSecrets.GOOGLE_MAPS_API_KEY` を自動生成するほか、Android の `AndroidManifest.xml` にも
`manifestPlaceholders` 経由で埋め込まれます（店舗位置の地図表示・住所→座標変換に使用）。

**注意**: API キーを設定せずにビルドすると、店舗位置マップ機能が動作しません。

### Firebase App Check の設定

デバッグビルドを実機/エミュレータで動かす場合、**以下の手順でデバッグトークンを登録してください。**

1. アプリを起動し、デバッグトークンを確認する（Android は logcat、iOS は Xcode コンソールに出力される）
2. Firebase コンソール → App Check → デバッグトークン に登録する（デバイスごとに別トークン）

**仕組み**: Firebase App Check が不正クライアントからの API アクセスを防いでおり（本番ビルドは
Android: Play Integrity・iOS: DeviceCheck、デバッグビルドは両OSともDebugプロバイダー）、
ENFORCED（強制）で有効化されているため、上記の登録なしにはデバッグビルドから保護対象 API を
呼び出せません。詳細は [`docs/firebase-api-security.md`](./docs/firebase-api-security.md) を参照してください。

### Firebase AI Logic（Gemini）の設定

店舗情報の自動生成（エリア名と店名から Web サイト・最寄り駅・カテゴリ・紹介文を AI が生成）に
**Firebase AI Logic** を利用しています。**追加のローカル設定は不要です**（上記の Firebase App Check
のデバッグトークン登録が済んでいれば動作します）。

**仕組み**: バックエンドは Vertex AI / Agent Platform（`GenerativeBackend.agentPlatform(location = "global")`）、
モデルは `gemini-3.1-flash-lite`、実装は `sharedLogic` の `ShopAiDataSource`（androidMain）/
`FetchAiShopInfoUseCase` です。課金は Vertex AI の従量課金（Firebase Blaze プランに紐づく Cloud
Billing、利用額上限設定済み）。コスト削減のため思考トークンの無効化・出力トークン上限・Room
キャッシュ（同一 (エリア, 店名) は再生成時に API を叩かない）を実施しています。

> 💡 料金体系・コスト管理の方針は [`docs/vertex-ai-cost-management.md`](./docs/vertex-ai-cost-management.md)、
> バックエンド API の移行経緯は [`docs/firebase-ai-backend-migration.md`](./docs/firebase-ai-backend-migration.md)、
> AI 実装のコーディングルールは [`.claude/rules/ai-implementation.md`](./.claude/rules/ai-implementation.md) を参照してください。

### ビルドと実行

#### Android アプリ

macOS/Linux:
```bash
./gradlew :androidApp:assembleDebug
```

Windows:
```bash
.\gradlew.bat :androidApp:assembleDebug
```

#### iOS アプリ

1. Xcode で `/iosApp` ディレクトリを開く
2. Xcode から実行するか、IDE の実行設定を使用

### ストアへのリリース

`release` ブランチへ PR をマージすると、GitHub Actions が fastlane でリリースビルドを作り、各ストアの内部テストへ配信します。

- Android: リリース AAB を Google Play の内部テストトラックへアップロードします（製品版への昇格は Play Console で手動）
- iOS: リリースビルドを App Store Connect へアップロードし、TestFlight の内部テストグループへ配信します（審査への提出は App Store Connect で手動）

初回の設定（Secrets・Environment・Ruleset・証明書等）と設計の理由は
[`docs/release-automation.md`](./docs/release-automation.md) を参照してください。

### テスト

テストは `sharedLogic` / `sharedUI` の `commonTest` にあります（計 123 件）。

```bash
./gradlew :sharedLogic:allTests :sharedUI:allTests
```

> **注意**: `:androidApp:testDebugUnitTest` は **NO-SOURCE**（実行対象なし）で、
> 何もテストせずに成功します。テストの実行には必ず `allTests` を使用してください。

### コードスタイル (ktlint)

- チェック:  
  ```bash
  ./gradlew ktlintCheck
  ```
- フォーマット:  
  ```bash
  ./gradlew ktlintFormat
  ```

### NavGraph Graph ビュー

compose-nav-graph プラグイン（0.2.1）を導入しており、IDE の **NavGraph Graph** タブでナビゲーション構造を視覚的に確認できます。

プレビューギャラリーの生成:
```bash
./gradlew :sharedUI:generatePreviewGallery
```

> **注意**: `@Preview` アノテーションは `androidx.compose.ui.tooling.preview.Preview` を使用してください。`org.jetbrains` 版は Compose Multiplatform 1.9.0 で deprecated となり、compose-nav-graph の KSP プロセッサが認識しません。

## ライセンス

このプロジェクトのライセンスについては [LICENSE](./LICENSE) ファイルを参照してください。

## 参考リンク

- [Kotlin Multiplatform 公式ドキュメント](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)
- [Compose Multiplatform](https://www.jetbrains.com/lp/compose-multiplatform/)
