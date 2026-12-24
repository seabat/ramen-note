# Claude Code の設定

ramen-note の [Claude Code](https://claude.ai/code) 向け設定（プロジェクト設定・スキル・サブエージェント・Hooks）の説明です。
プロジェクト全体の説明はリポジトリ直下の [README.md](../README.md) を参照してください。

## プロジェクト設定（CLAUDE.md）

`.claude/CLAUDE.md` にアーキテクチャ・コーディング規約・DI 登録ルール・PR フォーマットなどのプロジェクト固有の指示を記載しています。Claude Code はこのファイルを自動的に読み込み、プロジェクトのルールに従った提案・実装を行います。詳細なルールは `.claude/rules/` にあり、commit メッセージの規約（形式・type・バージョン更新の例外・トレーラー）は `.claude/rules/commit.md` です。

## スキル（Skills）

Claude Code のカスタムスキルを `.claude/skills/` に定義しています。

| スキル                       | 説明                                                                                                                                         |
|-----------------------------|----------------------------------------------------------------------------------------------------------------------------------------------|
| `/android-ui-operator`      | ramen-note の Android アプリを実機・エミュレータで操作し、動作確認や実装後の結合テストを行う。起動手順（端末の決定 → ビルド・インストール → アプリ起動。標準は `Pixel_9` AVD、`ANDROID_SERIAL` で端末を固定）・画面遷移マップ・機能別の動作確認レシピは `recipe.md` に記載。UI 要素のレイアウト取得・座標特定、タップ・テキスト入力・スワイプ・キーイベント送出を Android CLI と adb 経由で実行する |
| `/ios-ui-operator`          | ramen-note の iOS アプリをシミュレータ・実機で操作し、動作確認や実装後の結合テストを行う。起動手順（標準は `iPhone 17` シミュレータ、UDID で指定）・画面遷移マップ・機能別の動作確認レシピは `recipe.md` に記載。UI 階層取得・タップ・テキスト入力は Maestro MCP（`maestro mcp`）経由で実行する（詳細は後述） |

### ルールの判定基準

各ルールファイルの末尾に「## 判定基準」節があり、チェック対象ファイルと ID 付きのチェック項目（必須 = FAIL / 推奨 = WARN）を定義しています。ルール検査（下記のプラグインのスキル）は差分がチェック対象ファイルに当たるルールだけを判定します。

| ルール | ID | 主な確認内容 |
|-------|----|------------|
| `coding-conventions` | CC-1〜8 | ViewModel の3点セット・StateFlow 公開、UseCase の `invoke()` と `RunStatus`、Contract 経由の依存、命名規則、DB スキーマ変更時のマイグレーション |
| `di-koin` | DI-1〜2 | 新規クラスの DI 登録と登録方法 |
| `navgraph-preview` | NAV-1〜2 | `@Preview` の import、`@NavDestination` / `@NavPreview` |
| `platform-specific` | PS-1 | Android / iOS の片方だけの変更（推奨） |
| `ai-implementation` | AI-1〜8 | バックエンドとロケーション、Android / iOS のモデル・設定の一致、構造化出力、キャッシュ順序、多重実行ガード |
| `secrets` | SEC-1〜3 | キーの直書き禁止、`BuildSecrets` 経由、機密ファイルの混入 |
| `dependencies` | DEP-1〜4 | 固定バージョン（kotlin / ksp / coil）の上限、AGP と Gradle、`newDsl` / `builtInKotlin` の連動 |
| `ui-ux` | UX-1〜9 | タッチターゲット 48dp、`contentDescription`、`stringResource`、BasicTextField 構造の維持、色・文字スタイル（推奨） |
| `compose-kmp` | CK-1〜7 | 副作用の `LaunchedEffect` 化、`LaunchedEffect` のキー、`GlobalScope` / `runBlocking` の禁止、`collectAsStateWithLifecycle`（推奨） |
| `regression-patterns` | CHECK-1〜2 | HistoryScreen 自動スクロール、RunStatus.Success 完了コールバックの LaunchedEffect ラップ（過去のデグレの再発防止） |

> **チェック項目の追加方法**: ルールファイルの判定基準節に項目を追記する（プラグイン側の `SKILL.md` の変更は不要）。新しいルールファイルを作る場合も同じ形式の判定基準節を設ける。新たなデグレが発生した際は `regression-patterns.md` に `CHECK-N` セクションを追記する。

### UI 操作系スキルの前提条件

`seabat-skills:operate-android-app` と `seabat-skills:operate-ios-app` は実機・シミュレータを直接操作して動作確認を行うスキルのため、他のスキルにはない追加のセットアップが必要です（Claude Code 自体はインストール済みの前提）。

**`seabat-skills:operate-android-app`**
- Android SDK が導入済みで、Android CLI（`android` コマンド）が PATH に通っていること
- `adb`（Android SDK platform-tools に含まれる）
- 操作対象の Android エミュレータ（AVD）または実機が起動し、`adb devices` で認識されていること

`android layout` / `android screen` / `adb shell input` を Bash 経由で直接実行して UI を操作する。

**`seabat-skills:operate-ios-app`**
- Xcode（Xcode Command Line Tools を含む）
- [Maestro CLI](https://maestro.dev/)（`brew tap mobile-dev-inc/tap && brew install mobile-dev-inc/tap/maestro`）
- Maestro MCP サーバーの登録（開発者ごとに1回、このMac上で実行）: `claude mcp add -s user maestro -- maestro mcp`
- 操作対象の iOS シミュレータが起動していること（`xcrun simctl boot "<device name>"`）

**UI 操作の仕組み**: iOS には Android CLI に相当する単発実行コマンドが無いため、[Maestro](https://maestro.dev/) の MCP サーバー（`maestro mcp`）を経由して操作する。Maestro は内部的に iOS 標準の XCUITest ベースの自前ドライバ（テスト実行中に常駐する HTTP サーバーを介して UI 階層取得・タップ命令をやり取りする方式）でシミュレータ・実機を制御しており、以前使われていた idb（Facebook製）は信頼性の問題により Maestro 自身によって置き換えられた経緯がある。MCP から提供される `list_devices` → `inspect_screen`（UI階層取得）→ `run`（その場で組み立てた1行の inline YAML を実行）というワークフローにより、Android 版と同様に「画面を見る → 判断する → 操作する → 再度画面を見る」という対話的な操作が可能。

制御パスを Android と比較した図: [docs/ios-ui-control-path.png](../docs/ios-ui-control-path.png)

**セキュリティについて**: Maestro MCP はこの Mac 上で `maestro` CLI をローカル起動するだけであり、実際に使用する `list_devices` / `inspect_screen` / `take_screenshot` / `run` は外部と通信しない（Claude Code ↔ `maestro mcp` は標準入出力、`maestro mcp` ↔ シミュレータはローカルの XCUITest HTTP サーバー経由）。そのため、これらの操作でアプリの画面内容やデータが外部に漏れることはない。なお Maestro CLI 自体には匿名の利用状況分析（コマンド名・成否・実行時間などのメタデータのみで、アプリの実データやスクリーンショットは含まれない）がデフォルトで有効になっており、無効化したい場合は環境変数 `MAESTRO_CLI_NO_ANALYTICS` を設定する。

## サブエージェント（Agents）

ramen-note 固有のサブエージェントはありません（`.claude/agents/` はない）。開発エージェントは次の seabat-skills プラグインにあります。

## seabat-skills プラグイン

`/feature-workflow` 一式（進行役・開発エージェント・汎用スキル）、ルール検査の `check-project-rule-compliance`、リリース準備の
`create-pr-to-release` などは [seabat-skills](https://github.com/seabat/seabat-skills) プラグインにあります
（名前は `seabat-skills:<name>`）。各スキル・エージェントの説明とテストの種類は、seabat-skills の
[docs/skills-and-agents.md](https://github.com/seabat/seabat-skills/blob/main/docs/skills-and-agents.md) を参照してください。

- **導入**: pre-commit のルール検査もこのプラグインを使うため、**開発するマシンごとに**インストールしてください。
  導入の手順は README の [seabat-skills プラグインの導入](../README.md#seabat-skills-プラグインの導入) を参照してください
- **必要な版**: `.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION`（pre-commit は、レビューが判定を返さず、
  プラグインが古い版だった場合に中止します）
- **有効化**: `.claude/settings.json` の `enabledPlugins` で、このプロジェクトでの `seabat-skills@seabat` の有効化を宣言しています
  （インストールは上記のとおり各マシンで必要です）
- **ramen-note 固有の値**: コマンド・端末・ブランチ規則・役割ごとのスキル・`/code-review` のレベルは、プロファイル
  `.claude/feature-workflow.md` にまとめており、プラグインのスキル・エージェントはここから読みます
- **リグレッションテスト**: `seabat-skills:verify-regression` が使うテストケース集は `.claude/testing/regression-test-cases.md`、
  失敗時のスクリーンショットは `.claude/testing/screenshots/`（git の管理対象外）です。固有の設定はプロファイルの「リグレッション」節にあります
- **設計の経緯**: [docs/design/feature-workflow-agents.md](../docs/design/feature-workflow-agents.md)
- UI/UX の規約は、旧 `ui-ux-designer` エージェントを廃止して `.claude/rules/ui-ux.md` に移しました。他のルールと同じく、
  実装時の指針になり、ルール検査で判定されます

## Hooks

`.claude/settings.json` に以下の自動処理を設定しています（Claude Code 経由の操作にのみ働く）。

| タイミング                | 処理                                                                                          |
|--------------------------|-----------------------------------------------------------------------------------------------|
| `Edit` / `Write` 前      | `local.properties`・`google-services.json`・`.env` への変更をブロック |
| `Bash` 前（危険コマンド）| `push --force`・`reset --hard`・`clean -fd`・`rm -rf /` をブロック                           |
| `Edit` / `Write` 後      | プロファイル（`.claude/feature-workflow.md`）の「README 更新のきっかけ」節のパス（`.claude/CLAUDE.md`・`.claude/rules/`・`settings.json`・`gradle.properties`・`build.gradle.kts` など）のファイルを変更したとき、`seabat-skills:update-readme` スキルで README を更新するよう促すリマインダを表示（`/feature-workflow` の中では工程 9 の `seabat-skills:doc-updater` が行うため不要と添える） |
| 応答完了時（Stop）       | macOS 通知で「応答が必要です」を表示                                                          |

### pre-commit フック

`git commit` のたびに `.githooks/pre-commit` が動きます（Claude Code を介さない commit にも効く。有効化は README の
[Git Hooks の設定](../README.md#git-hooks-の設定)）。

| 順 | 処理 | 中止する場合 |
|---|---|---|
| 1 | ステージに `*.kt` があれば `ktlintFormat` で整形する | 整形の差分が出た（そのファイルだけを再ステージして中止。ステージしていない変更は含めない） |
| 2 | ステージにドキュメント・画像（`*.md` / `*.png` 等）以外があれば、`claude -p "/seabat-skills:check-project-rule-compliance --staged"` でルール検査を1回行う。`.claude/rules/` の全ルール（`regression-patterns.md` を含む）の「判定基準」節に従い、追加・変更行を判定する | 必須項目の FAIL。検査が判定を返さなかった（安全側に倒す） |

- 検査が判定を返さなかったときは、原因（プラグインが未導入・無効 / `REQUIRED_PLUGIN_VERSION` より古い・ルール検査のスキルがない）を調べて、導入・更新のコマンドを表示する。
  必要な版の値は `.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION` だけに書く
- 開発フローのエージェントが作る commit は、`FEATURE_WORKFLOW_SKIP_RULES_REVIEW=1` で 2 を省く（小さな commit を多数作るため、
  トークンを節約する。同じ検査は開発フローのレビュー担当がブランチの差分全体に対して必ず行う）
- 緊急時にフック全体を飛ばすときは `git commit --no-verify`
