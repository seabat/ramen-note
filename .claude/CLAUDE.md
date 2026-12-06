# ramen-note プロジェクト

## 概要
KMP（Kotlin Multiplatform）のラーメン店管理アプリ。Android / iOS 対応、Compose Multiplatform を使用。

## 言語・コミュニケーション
- コード内コメント・PR・ドキュメントは日本語で記述する
- commit メッセージの規約 → `.claude/rules/commit.md`

## 技術スタック
Compose Multiplatform（UI）/ Room（DB）/ Koin（DI）/ Ktor（HTTP）/ Coil（画像）/
Navigation Compose（画面遷移）/ SKIE（iOS 連携）/ compose-nav-graph（NavGraph Graph ビュー）/
Firebase（Analytics・Crashlytics・AI Logic・App Check）/ Gemini AI（Android のみ）

- **バージョンは `gradle/libs.versions.toml` が唯一の正**。本ファイルには転記しない
  （同期されず陳腐化するため）。必要時にカタログを読むこと
- **Android SDK**: compileSdk 37, minSdk 24, targetSdk 37
  （`minSdk 24` は API ガードの要否を左右するため、ここに記載する）
- **上げられないバージョンとその理由** → `.claude/rules/dependencies.md`

## 実行コマンド
```bash
./gradlew :androidApp:assembleDebug              # ビルド
./gradlew ktlintCheck                            # lint チェック
./gradlew ktlintFormat                           # lint 自動修正
./gradlew :sharedLogic:allTests :sharedUI:allTests  # テスト（123件）
./gradlew :sharedUI:generatePreviewGallery       # NavGraph Previews 生成（68件）
```

## プロジェクト構造

```
ramen-note/
├── sharedLogic/   # KMP ライブラリ: data / domain / config 層
│   └── src/
│       ├── commonMain/   # DB(Room), Repository, UseCase, API クライアント
│       ├── androidMain/  # Android 固有実装
│       └── iosMain/      # iOS 固有実装
├── sharedUI/      # Compose Multiplatform ライブラリ: ui / di 層
│   └── src/commonMain/   # 全画面・コンポーネント・ナビゲーション
├── androidApp/    # Android アプリエントリーポイント（Application クラス等）
├── iosApp/        # iOS アプリ（Swift / Xcode プロジェクト）
└── gradle/        # バージョンカタログ（libs.versions.toml）
```

- `sharedLogic` / `sharedUI` 間の依存: `sharedUI` → `sharedLogic`

## アーキテクチャ
クリーンアーキテクチャ + MVVM の3層構造: `UI → Domain → Data`

- 各層は **Contract（インターフェース）** を介して依存する（実装クラスを直接参照しない）

## 詳細ルール（必要時に参照）
以下は状況に応じて該当ファイルを読むこと（コンテキスト節約のため本ファイルには自動展開しない）。

- **コーディング規約 / ファイル命名規則** → `.claude/rules/coding-conventions.md`
  （ViewModel / UseCase / Repository / DataSource / Room の実装規約、命名パターン）
- **@Preview / NavGraph アノテーション規約** → `.claude/rules/navgraph-preview.md`
  （Composable の Preview import・`@NavDestination` / `@NavPreview` 付与ルール）
- **DI（Koin）登録ルール** → `.claude/rules/di-koin.md`
  （各モジュールの登録先ファイルと登録方法）
- **プラットフォーム固有 API** → `.claude/rules/platform-specific.md`
  （expect/actual、Contract + Swift の2パターン。片方変更時の同期）
- **機密情報（API キー等）の管理** → `.claude/rules/secrets.md`
  （local.properties / BuildSecrets 生成 / 編集ブロック対象）
- **ktlint 設定** → `.claude/rules/ktlint.md`
  （無効化ルール、lint 対象外の範囲）
- **AI 実装（Firebase AI Logic / Gemini）** → `.claude/rules/ai-implementation.md`
  （Agent Platform バックエンド・モデル/ロケーション・思考OFF/出力上限・キャッシュ・App Check）
- **依存バージョン管理** → `.claude/rules/dependencies.md`
  （固定中のバージョンと理由、更新手順、iOS を含む検証コマンド）
- **過去のデグレ再発防止パターン** → `.claude/rules/regression-patterns.md`
  （HistoryScreen 自動スクロール、RunStatus.Success 完了コールバックの LaunchedEffect ラップ等。
  該当箇所を実装する前に読むこと）
- **UI/UX（Material Design 3・ユーザビリティ・アクセシビリティ）** → `.claude/rules/ui-ux.md`
  （画面・コンポーネントの実装・レビュー時。BasicTextField 構造の維持など固有事項を含む）
- **Compose / KMP の落とし穴** → `.claude/rules/compose-kmp.md`
  （副作用の LaunchedEffect 化、LaunchedEffect のキー、コルーチンスコープ、状態の購読）
- **commit メッセージ規約** → `.claude/rules/commit.md`
  （形式・type・バージョン更新の例外・トレーラー）

各ルールファイル末尾の「判定基準（review-rules）」節に、チェック対象ファイルと
チェック項目（必須 = FAIL / 推奨 = WARN）を定義している。`seabat-skills:review-rules` スキル（seabat-skills プラグイン）はこの節を読んで
判定するため、ルールを追加する際は同じ形式の節を設けること。

## 開発エージェント（/feature-workflow）
`/seabat-skills:feature-workflow [--quick] [--device <platform>] <要件>`（同名のスキルがなければ `/feature-workflow` でも可）で、
設計（`seabat-skills:feature-designer`）・実装（`seabat-skills:feature-implementer`）・レビュー（`seabat-skills:code-reviewer`）・
テスト（`seabat-skills:tester`）の各工程をエージェントに任せて進める
（承認は設計後と結果確認の2回。commit は各工程で変更のまとまりごとに作られる）。エージェント・汎用スキルは
seabat-skills プラグインにあり（ramen-note の `.claude/skills/`・`.claude/agents/` にはない）、ramen-note 固有の
値（コマンド・端末・ブランチ規則・役割ごとのスキル）は `.claude/feature-workflow.md`（プロファイル）にまとめている。
設計は `docs/design/feature-workflow-agents.md` を参照。

## スキルの設計方針
`.claude/skills/` のスキルは、本文に目的・手順の骨格・判断の基準だけを書き、例外を列挙しない。確実さはスクリプトの
検出・検算・巻き戻しで担保し、想定外では理由を示して止まる。取り消しにくい操作（書き換え・commit）は実行前の確認を
手順に置く。詳細は seabat-skills リポジトリの `CLAUDE.md`「スキルの設計方針（ハーネス設計）」を参照。

## 自動起動するスキル
- **`.claude/` 配下（skills / settings.json 等）または `build.gradle.kts` を変更したら** → `readme-updater` スキルで README を最新化（PostToolUse Hook でも該当時にリマインダが出る）

## Hooks
自動動作の詳細は @.claude/settings.json を参照。
PostToolUse: Edit/Write 後に変更ファイルを判定し、README 更新を促すリマインダを注入する。

git の pre-commit フック（`.githooks/pre-commit`）が commit 時に ktlint 整形 → `seabat-skills:review-rules` を
自動実行し、整形差分や FAIL があれば commit をブロックする（Claude Code の Hooks とは別物）。
seabat-skills プラグインが前提で、レビューが判定を返さなかったときにプラグインの状態を調べ、未導入・無効なら導入手順を、古い版（`.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION` 未満、または `seabat-skills:review-rules` がない）なら更新手順を表示して commit を中止する（導入・更新コマンドは README の「Git Hooks の設定」）。
`seabat-skills:review-rules` は `.claude/rules/` 配下の全ルール（`regression-patterns.md` を含む）を、
各ルールの判定基準節に従って差分の追加・変更行に対して判定する。
詳細は README の「Git Hooks の設定」を参照。

## 注意事項
- Room の KSP 生成タスクと Compose Resource 生成タスクに依存関係がある（build.gradle.kts 参照）
- iOS ビルドは Xcode から実行（`iosApp/` ディレクトリ）
