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
| `/regression-test-runner`   | ramen-note のリグレッションテスト（既存機能のデグレ確認）を Android・iOS のエミュレータ/シミュレータ上で実際に操作して実行する。`test-case.md` のテストケースを現在のコードと照合して追加・更新（棚卸し）し、結果（PASS/FAIL/環境起因/SKIP）を記録する。差分から影響しうるケースだけを選ぶ選定モード（`--affected --base <起点>`）と、棚卸しを省いて指定ケースを実行するモード（`<platform> <No.> --skip-inventory`。`--no-record` で記録せず記録値を返す）を持ち、開発フローの `seabat-skills:tester` からも呼ばれる |
| `/release-prep`             | リリース前の準備作業。最初に `seabat-skills:increment-app-version` が使えるか（スキル一覧にあるか）を確かめ、なければプラグインの更新を案内して止まる。現在ブランチと origin/main の versionCode の比較 → 前回リリース差分の把握 → ストア向けリリースノートの作成・保存。versionCode が origin/main と同じ（未更新）なら、`seabat-skills:increment-app-version`（seabat-skills プラグイン）を呼び出して更新し、更新後の値でリリースノートを作る（書き換えと書き換え前の確認は increment-app-version が行う） |

### review-rules の判定基準

各ルールファイルの末尾に「判定基準（review-rules）」節があり、チェック対象ファイルと ID 付きのチェック項目（必須 = FAIL / 推奨 = WARN）を定義しています。`seabat-skills:review-rules`（seabat-skills プラグイン）は差分がチェック対象ファイルに当たるルールだけを判定します。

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

`/android-ui-operator` と `/ios-ui-operator` は実機・シミュレータを直接操作して動作確認を行うスキルのため、他のスキルにはない追加のセットアップが必要です（Claude Code 自体はインストール済みの前提）。

**`/android-ui-operator`**
- Android SDK が導入済みで、Android CLI（`android` コマンド）が PATH に通っていること
- `adb`（Android SDK platform-tools に含まれる）
- 操作対象の Android エミュレータ（AVD）または実機が起動し、`adb devices` で認識されていること

`android layout` / `android screen` / `adb shell input` を Bash 経由で直接実行して UI を操作する。

**`/ios-ui-operator`**
- Xcode（Xcode Command Line Tools を含む）
- [Maestro CLI](https://maestro.dev/)（`brew tap mobile-dev-inc/tap && brew install mobile-dev-inc/tap/maestro`）
- Maestro MCP サーバーの登録（開発者ごとに1回、このMac上で実行）: `claude mcp add -s user maestro -- maestro mcp`
- 操作対象の iOS シミュレータが起動していること（`xcrun simctl boot "<device name>"`）

**UI 操作の仕組み**: iOS には Android CLI に相当する単発実行コマンドが無いため、[Maestro](https://maestro.dev/) の MCP サーバー（`maestro mcp`）を経由して操作する。Maestro は内部的に iOS 標準の XCUITest ベースの自前ドライバ（テスト実行中に常駐する HTTP サーバーを介して UI 階層取得・タップ命令をやり取りする方式）でシミュレータ・実機を制御しており、以前使われていた idb（Facebook製）は信頼性の問題により Maestro 自身によって置き換えられた経緯がある。MCP から提供される `list_devices` → `inspect_screen`（UI階層取得）→ `run`（その場で組み立てた1行の inline YAML を実行）というワークフローにより、Android 版と同様に「画面を見る → 判断する → 操作する → 再度画面を見る」という対話的な操作が可能。

制御パスを Android と比較した図: [docs/ios-ui-control-path.png](../docs/ios-ui-control-path.png)

**セキュリティについて**: Maestro MCP はこの Mac 上で `maestro` CLI をローカル起動するだけであり、実際に使用する `list_devices` / `inspect_screen` / `take_screenshot` / `run` は外部と通信しない（Claude Code ↔ `maestro mcp` は標準入出力、`maestro mcp` ↔ シミュレータはローカルの XCUITest HTTP サーバー経由）。そのため、これらの操作でアプリの画面内容やデータが外部に漏れることはない。なお Maestro CLI 自体には匿名の利用状況分析（コマンド名・成否・実行時間などのメタデータのみで、アプリの実データやスクリーンショットは含まれない）がデフォルトで有効になっており、無効化したい場合は環境変数 `MAESTRO_CLI_NO_ANALYTICS` を設定する。

## サブエージェント（Agents）

ramen-note 固有のサブエージェントはありません（`.claude/agents/` はない）。開発エージェントは次の seabat-skills プラグインにあります。

## seabat-skills プラグインのスキル・エージェント

`/feature-workflow` 一式（進行役・開発エージェント・汎用スキル）と、ルール検査の `review-rules` は
[seabat-skills](https://github.com/seabat/seabat-skills) プラグインにあります（どのプロジェクトでも使えるよう ramen-note から移行）。
名前は `seabat-skills:<name>` になります。ramen-note 固有の値（コマンド・端末・ブランチ規則・役割ごとのスキル・
`/code-review` のレベル）はプロファイル `.claude/feature-workflow.md` にまとめており、プラグインのスキル・エージェントはここから読みます。
pre-commit のルール検査もこのプラグインを使うため、**開発するマシンごとに**インストールしてください。
導入・更新のコマンドは README の [Git Hooks の設定](../README.md#git-hooks-の設定) を参照してください。
必要な版は `.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION` です（pre-commit は、レビューが判定を返さず、プラグインが古い版だった場合に中止します）。
`.claude/settings.json` の `enabledPlugins` で、このプロジェクトでの `seabat-skills@seabat` の有効化を宣言しています（インストールは上記のとおり各マシンで必要です）。

**スキル**

| スキル | 説明 |
|---|---|
| `/seabat-skills:feature-workflow` | 要件を受け取り、設計・実装・レビュー・テストの各工程を開発エージェントに任せて進める進行役（承認は設計後と結果確認の2回。commit は各工程で変更のまとまりごとに作られる）。使い方: `/seabat-skills:feature-workflow [--quick] [--device <platform>] <要件>`（同名のスキルがなければ `/feature-workflow` でも起動する）。`--quick` は設計書を作らず作業メモで進め、リグレッションテストも省略する軽量モード。差戻しは必須指摘・テスト失敗のみ最大3周。モデルからは自動起動しない |
| `seabat-skills:write-design-doc` | 設計書（`docs/design/<機能名>.md`、10節構成）または作業メモを、受け入れ条件（`AC-n`・検証タグ `[単体]`/`[端末]`）中心の決まった形式で作成する |
| `seabat-skills:gather-project-context` | 作業内容に関係するルール・スキル・プロファイル設定を CLAUDE.md の索引とルールの判定基準から動的に選び、要点を返す。開発エージェントが作業開始時に呼ぶ |
| `seabat-skills:verify-build` | プロファイルに定義された整形・lint・単体テスト・ビルドのコマンドを実行し、ログを要約して失敗原因を分類する（`quick`: 実装者の引き渡し前 / `full`: テスト工程） |
| `seabat-skills:write-unit-tests` | 既存テストの書き方を読み取って合わせ、受け入れ条件（`[単体]`）と差分から単体テストを追加し、受け入れ条件との対応表を作る |
| `seabat-skills:verify-acceptance` | 受け入れ条件から受け入れテストケース（目的・手順・期待）を作成し（`create`）、操作スキルを使って端末で実行・記録する（`run`）。テストデータには `[test]` 接頭辞を付け、終了時にそれだけを削除する |
| `seabat-skills:update-rules` | 開発中に得た知見をルール・スキルへの更新提案としてまとめ（`propose`）、承認された提案を既存の書式に合わせて反映し、別 commit にする（`apply`）。プラグインのスキル・エージェントへの提案は反映せず、seabat-skills 側で別途対応する |
| `seabat-skills:update-readme` | プロファイルの「README」節に定義された README ごとの管轄セクションと情報源（ramen-note では `README.md` の技術スタック・開発環境・AI 支援開発、`.claude/README.md` の設定の説明）を読み、ずれている箇所だけを直す。プロファイルの「README 更新のきっかけ」節のパスのファイルを変えたとき（PostToolUse Hook のリマインダ）や依頼されたときに使う。`/feature-workflow` の中では工程 9 の `seabat-skills:doc-updater` が `--no-confirm` で呼ぶ（ramen-note のローカルの README 更新スキルを一般化して移行） |
| `seabat-skills:review-rules` | `.claude/rules/` 配下の全ルールに現在の差分が準拠しているかを、各ルールの「判定基準」節に従ってレビューする（判定は差分の追加・変更行のみ。必須は FAIL、推奨は WARN）。指摘・修正案の提示のみ行う。`git commit` 時は pre-commit フックから自動実行され、`seabat-skills:code-reviewer` からも呼ばれる（判定基準は前述） |
| `seabat-skills:create-feature-branch`・`commit-changes`・`create-pr` | feature ブランチの作成・変更のまとまりごとの commit・PR 作成（`/feature-workflow` から使う）。commit メッセージの形式は `commit-changes` が `.claude/rules/commit.md`（commit ルール）から決め、ルールにない事項はリポジトリの前例に合わせる |
| `/seabat-skills:increment-app-version` | Android・iOS のアプリバージョンを同じ値に更新し、対象ファイルだけを commit する（必要なプラグインの版は `.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION`。ramen-note の `.claude/skills/version-increment` を一般化して移行）。対象（`androidApp/build.gradle.kts` の `versionCode` / `versionName`、`project.pbxproj` の `CURRENT_PROJECT_VERSION` / `MARKETING_VERSION`）はプロジェクトから自動検出し、対象ファイルにあるバージョンの記載はすべて同じ値に揃える。引数なしならマイナー +1 案を提示。commit は `.claude/rules/commit.md` の例外に従い件名1行の「バージョンを X.Y.Z (N) に更新」になる。push・PR は行わない。バージョン更新の依頼か `/release-prep` から起動する（バージョン更新を求められていない作業の途中では起動しない） |

**エージェント**

| エージェント | 説明 |
|---|---|
| `seabat-skills:feature-designer` | 要件から、受け入れ条件（`AC-n`）を中心とした設計書を作る設計担当。軽量モードでは作業メモ（ファイルにせず返答で返す）を作る。未決事項は勝手に決めずに列挙する。書き込めるのは設計書1ファイルだけ |
| `seabat-skills:feature-implementer` | 承認済みの設計書（または作業メモ）に沿って実装する実装担当。差戻し時は必須の指摘だけを直す。引き渡し前に `seabat-skills:verify-build quick` を通し、変更のまとまりごとに commit する。差戻しの修正は原因の commit に統合する |
| `seabat-skills:code-reviewer` | 差分を ①設計書との照合 ②プロジェクトルール（`seabat-skills:review-rules`）③言語・フレームワーク特有の落とし穴とセキュリティ ④正しさ（組み込みの `/code-review`）の観点でレビューし、必須 / 推奨と根拠付きの1つの指摘リストを返す。コードは編集しない |
| `seabat-skills:tester` | 単体テスト・受け入れテスト・リグレッションテストを担うテスト担当。受け入れテストとリグレッションテストは、ケース作成・対象選定を1体で行ったあと、端末での実行をプラットフォームごとに並列で行う。プロダクションコードは直さずに差し戻す |
| `seabat-skills:doc-updater` | 承認済みのルール・スキル・エージェント定義の更新提案を `update-rules apply` で反映（ルール再検査つき）し、README をプロファイルの「README 更新」スキル（`seabat-skills:update-readme`）で更新して、それぞれ実装とは別の commit にするドキュメント更新担当。README の更新は工程 9 でブランチの最終状態に対して1回だけ行う（提案がなくても起動される）。書き込めるのは提案の対象ファイルと README だけ（model: sonnet） |

`seabat-skills:tester` が行うテストは次の3種類で、`/feature-workflow` はこの順に1種類ずつ実行します（前のテストで差戻し対象が出たら次に進まない）。受け入れテストは、開発チームが要件単位で受け入れ条件（`AC-n`）を満たすかを確かめるテスト（アジャイルの Acceptance Test。ユーザーが行う UAT とは別物）で、そのうち今後もデグレを確認すべきものはリグレッションテストのケース（`test-case.md`）に追加して定着させます。

| 種類 | 確かめること | どこで |
|-----|-------------|-------|
| 単体テスト | 変更したクラスの振る舞い | Gradle（`commonTest`） |
| 受け入れテスト | 今回の要件が受け入れ条件どおりに動くか | 端末（エミュレータ / シミュレータ） |
| リグレッションテスト | 既存の機能を壊していないか | 端末（`test-case.md` から影響するケースを選定） |

これらは `/feature-workflow` が進行役となって順に起動します（サブエージェントは別のサブエージェントを起動できず、ユーザーにも質問できないため、並列化と承認は `/feature-workflow` が行います）。設計の詳細は [docs/design/feature-workflow-agents.md](../docs/design/feature-workflow-agents.md) を参照してください。

UI/UX の規約は、旧 `ui-ux-designer` エージェントを廃止して `.claude/rules/ui-ux.md` に移しました。他のルールと同じく、実装時の指針になり、`seabat-skills:review-rules` で判定されます。

## Hooks

`.claude/settings.json` に以下の自動処理を設定しています（Claude Code 経由の操作にのみ働く）。

| タイミング                | 処理                                                                                          |
|--------------------------|-----------------------------------------------------------------------------------------------|
| `Edit` / `Write` 前      | `local.properties`・`google-services.json`・`.env` への変更をブロック |
| `Bash` 前（危険コマンド）| `push --force`・`reset --hard`・`clean -fd`・`rm -rf /` をブロック                           |
| `Edit` / `Write` 後      | プロファイル（`.claude/feature-workflow.md`）の「README 更新のきっかけ」節のパス（`.claude/CLAUDE.md`・`.claude/rules/`・`settings.json`・`gradle.properties`・`build.gradle.kts` など）のファイルを変更したとき、`seabat-skills:update-readme` スキルで README を更新するよう促すリマインダを表示（`/feature-workflow` の中では工程 9 の `seabat-skills:doc-updater` が行うため不要と添える） |
| 応答完了時（Stop）       | macOS 通知で「応答が必要です」を表示                                                          |

これとは別に、`git commit` 実行時には git 標準の pre-commit フックが ktlint 整形と
`seabat-skills:review-rules` レビューを行います（Claude Code を介さない commit にも効く。seabat-skills プラグインの導入が前提。ルール検査が必要な commit（ドキュメント・画像以外を含み、`FEATURE_WORKFLOW_SKIP_RULES_REVIEW` なし）で、レビューが判定を返さず、プラグインが未導入・無効・古い場合に commit を中止する）。
詳細は「セットアップ」の [Git Hooks の設定](../README.md#git-hooks-の設定) を参照してください。
