# regression-test-runner の seabat-skills プラグインへの移行（verify-regression） 設計ドキュメント

## 1. 目的・背景

- リグレッションテスト（既存機能のデグレ確認）を端末で行う `regression-test-runner` は ramen-note の `.claude/skills/` にあり、
  他のプロジェクトでは使えない。`/feature-workflow`（seabat-skills）はテスト工程でプロファイルの「リグレッション」スキルを呼ぶが、
  そのスキル自体はプロジェクトごとに作る必要があった
- 手順（棚卸し → 選定 → 実行 → 記録 → 後始末）は、Android と iOS の両方を持つアプリ（KMP / CMP）であればプロジェクトに依存しない。
  ramen-note 固有の値（テストケース集・画面一覧の場所・影響範囲の求め方・操作スキル・端末・再発防止チェックの在りか）を
  スキル本文から外してプロジェクトに置き、スキル本体を `verify-regression` として seabat-skills へ移す
  （前例: `docs/design/migrate-update-readme-skill.md` の「固有値はプロファイルから読む」、`increment-app-version` の「KMP / CMP に限る」）

## 2. スコープ / スコープ外

### スコープ

**seabat-skills リポジトリ（`main` = origin/main 79e90f1（2.3.0）から → ブランチ `add-verify-regression`。#12 マージ後の origin/main に rebase 済み。版 2.5.0）**（設計時は 2.4.0 の予定だったが、ルール検査スキルの改名（seabat-skills #12、版 2.4.0）が先に main にマージされたため、2.5.0 にした。4.6 参照）

- `CLAUDE.md` の「このリポジトリに入れないもの」に、固有のデータを持つスキルを入れるときの基準を追記する（承認済みの提案-1。実装の前に反映する）
- `plugins/seabat-skills/skills/verify-regression/SKILL.md` を新設する（regression-test-runner を、Android と iOS の両方を持つアプリ向けに一般化したもの）
- `skills/feature-workflow/profile-template.md` に「リグレッション」節を新設し、「役割とスキル」の「リグレッション」行の例を新しいスキルにする
- `skills/feature-workflow/SKILL.md` の「リグレッションスキルとの約束事」に、本スキルが約束事を満たすこと（対象は Android と iOS の両方を持つアプリ）を1行加える
- `docs/skills-and-agents.md` の表に本スキルの行を加え、「使い方」の例を1行加える
- `plugin.json`（version 2.5.0・description）・`marketplace.json`（description）を更新する

**ramen-note（起点 `develop`（760fd8b）→ ブランチ `feature/move-regression-test-runner-to-plugin`）**

- `.claude/skills/regression-test-runner/test-case.md` を `.claude/testing/regression-test-cases.md` へ、内容を変えない commit で `git mv` する
- `.claude/skills/regression-test-runner/` を削除する
- プロファイル `.claude/feature-workflow.md` に「リグレッション」節を新設し（影響範囲の求め方の表を SKILL.md から移す）、
  「役割とスキル」「プラットフォーム」「更新運用」「ブランチ」「README 更新のきっかけ」節の参照を新しい名前・パスにする
- `.gitignore` のスクリーンショットの除外を `.claude/testing/screenshots/` にする
- `regression-test-runner` を名前・パスで参照している箇所を新しい名前・パスにする:
  `.claude/skills/android-ui-operator/SKILL.md`・`recipe.md`、`.claude/skills/ios-ui-operator/SKILL.md`・`recipe.md`、
  `.claude/rules/ai-implementation.md`（2箇所）、`docs/design/feature-workflow-agents.md`（現行の設計書）
- `.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION` を 2.5.0 に上げる
- ルール検査スキルの改名（seabat-skills #12。`check-project-rule-compliance`）への追従（4.6）: `.claude/rules/*.md` の判定基準節の見出しと本文、`.githooks/pre-commit` の呼び出し・プラグインの診断・メッセージ、プロファイルの「ルール検査」行と本文、`.claude/CLAUDE.md`、`docs/design/feature-workflow-agents.md`
- README 類（`.claude/README.md` のスキル表から行を削除。工程 9 の `seabat-skills:update-readme` で行う）

### スコープ外

- **Android と iOS の両方を持たないプロジェクト**（Android だけ・iOS だけ・Web・デスクトップ、Flutter・React Native の判別、画面を持たない CLI・ライブラリ）。
  プロファイルのプラットフォームが `android` と `ios` の2つでなければ、スキルは理由を示して止まる（ユーザーの決定。前例: increment-app-version）
- 過去の作業記録の設計書（`docs/design/move-dev-flow-to-plugin.md`・`migrate-update-readme-skill.md` 等）の
  `regression-test-runner` の記述（当時の記録として残す。前例: migrate-update-readme-skill のスコープ外）
- 端末操作スキル `android-ui-operator`・`ios-ui-operator` の移行（画面遷移マップ・座標など ramen-note 固有の内容が中心のため残す）
- テストケースの中身（No.1〜28 の目的・手順・期待・結果）の見直し・再実行
- 引数の形の変更（`verify-acceptance` に揃えたサブコマンド形式 `select` / `run` 等）。今の呼ばれ方は feature-workflow の約束事と
  プロファイルの「リグレッション」行に合っており、変える必要がない
- 差分が片方のプラットフォームのコード（`androidMain/`・`iosMain/`・Swift）だけのときに、そのプラットフォームだけに絞る選定（今のスキルにない振る舞いのため）
- （設計時はルール検査スキルの改名への ramen-note の追従を別件としていたが、#12 が先にマージされたため本件に含めた。スコープと 4.6 参照）
- `docs/expected-behavior/` への期待動作の追加、`tests/` への新しい検査の追加

## 3. 受け入れ条件

リポジトリの区別のため、条件の頭に **[seabat-skills]** / **[ramen-note]** を付ける。
設計の承認（2026-12-23）で、一般化の範囲が「Android と iOS の両方を持つアプリだけ」に決まったため、AC-2・AC-3・AC-5・AC-6 を見直し、
承認された提案-1 の反映を AC-21 として加えた。
その後、ルール検査スキルの改名（seabat-skills #12、2.4.0）が先にマージされたため、AC-10・AC-18 の版を 2.4.0 から 2.5.0 に改めた（4.6。ユーザーの決定）。

| ID | 受け入れ条件 | 検証 |
|---|---|---|
| AC-1 | [seabat-skills] `claude plugin validate .`・`claude plugin validate plugins/seabat-skills`・`bash tests/check-skills.sh` がすべて成功し、`claude plugin details seabat-skills@seabat` のスキルに `verify-regression` が列挙される | [端末] |
| AC-2 | [seabat-skills] `verify-regression` の SKILL.md・`docs/skills-and-agents.md`・plugin.json・marketplace.json に、特定プロジェクトの値（プロジェクト名・アプリのパッケージ名やソースのパス・AVD 名やシミュレータの機種名・操作スキル名・ルールファイル名・テストデータの接頭辞。例: `ramen-note`、`sharedUI`、`Pixel_9`、`iPhone 17`、`android-ui-operator`、`regression-patterns.md`、`[test]`）が書かれていない。Android・iOS の標準ツールの一般的な使い方（`adb`・`xcrun simctl`、`ANDROID_SERIAL`、シミュレータの UDID）は書いてよい | [端末] |
| AC-3 | [seabat-skills] SKILL.md の冒頭に、対象が Android と iOS の両方を持つアプリ（KMP / CMP）であることが書かれている。テストケース集・画面と機能の情報源・影響範囲の求め方・再発防止チェックはプロファイルの「リグレッション」節から、標準端末・物理端末の可否・操作スキル・テストデータの接頭辞・スクリーンショットの保存先・環境起因の事象は「プラットフォーム」節の `android` / `ios` の行から、差分の基準は「ブランチ」節から読むと書かれている | [端末] |
| AC-4 | [seabat-skills] プロファイルがない、または「リグレッション」節のテストケース集の行がないプロジェクトで `verify-regression` を実行すると、理由とひな形（`profile-template.md`）の「リグレッション」節を示して止まり、どのファイルも変更しない | [端末] |
| AC-5 | [seabat-skills] 「リグレッション」節に影響範囲の求め方の表がないプロジェクトで選定モードを実行すると、止まらずにスキル既定の KMP 向けの求め方（画面 → その画面、ViewModel → それを使う画面、UseCase・Repository・DataSource → 呼び出し元をたどって使う画面すべて、DB の Entity・Dao・マイグレーション → そのデータを扱う全ケース、ナビゲーション・DI → 画面遷移を含むケース、依存のバージョン・ビルド設定 → 全件、テスト・ドキュメントのみ → 対象なし）で選び、選定理由に既定の求め方を使ったことを書く。表があればそちらを使う。表（プロファイルの表・既定の表のどちらでも）のどの行にも当たらないアプリのコード（「アプリのコード」節のパス）の変更は、対象なしにせず全件を推奨し、選定理由に「当たる行なし」と書く | [端末] |
| AC-6 | [seabat-skills] プロファイルの「プラットフォーム」節に `android` と `ios` の両方の行がなければ、理由（Android と iOS の両方を持つアプリ向けであること）を示して止まり、どのファイルも変更しない。両方あれば、引数なしで Android・iOS の全件を対象にする。引数のプラットフォームは `android` / `ios` だけを受け付け、それ以外は止まる。テストケース集のプラットフォームごとの表は `## Android` / `## iOS` の見出しで探し、見つからなければ止まる | [端末] |
| AC-7 | [seabat-skills] FAIL したケースのスクリーンショットは、プロファイルの操作スキルで撮り（撮れなければ `adb exec-out screencap -p` / `xcrun simctl io <UDID> screenshot`）、プロファイルの保存先に `<platform>_<No>_<YYYYMMDD>.png` で保存される。結果列の証跡リンクはテストケース集からその画像への相対パスになっている | [端末] |
| AC-8 | [seabat-skills] 引数・モード（`--affected [--base] [--design]`、`<platform> <No.一覧>`、`--skip-inventory`、`--no-record`、`--device`）と結果の書式（PASS / FAIL / 環境起因 / SKIP、実行できなかったケースは記録値を返さず結果列を上書きしない）、Android と iOS で同じシナリオを同じ No. にする規則、後始末（接頭辞付きデータだけを削除）が regression-test-runner と同じである | [端末] |
| AC-9 | [seabat-skills] `profile-template.md` に「リグレッション」節（テストケース集・画面と機能の情報源・再発防止チェックの表と、影響範囲の求め方の表。対象が Android と iOS の両方を持つアプリであることの注記）があり、「役割とスキル」の「リグレッション」行の例が `seabat-skills:verify-regression` とその呼び方になっている。`feature-workflow` の「リグレッションスキルとの約束事」に、本スキルが約束事を満たすこと（Android と iOS の両方を持つアプリ向け）が書かれている | [端末] |
| AC-10 | [seabat-skills] `docs/skills-and-agents.md` の「feature-workflow と開発エージェントが使うスキル」の表に `seabat-skills:verify-regression` の行（説明に対象が Android と iOS の両方を持つアプリであること、前提「プロファイル」）があり、plugin.json・marketplace.json の description にリグレッションテストが載り、plugin.json の version が 2.5.0 になっている。リポジトリ内（`.git` を除く）を `regression-test-runner` で検索すると0件である | [端末] |
| AC-11 | [ramen-note] `.claude/skills/regression-test-runner/` がなく、`.claude/testing/regression-test-cases.md` に Android 28件・iOS 28件のケースがあり、各ケースの目的・手順・期待・結果と「実行日」の行が移動前と同じである（変わるのは冒頭の説明文だけ） | [端末] |
| AC-12 | [ramen-note] `git log --follow --oneline -- .claude/testing/regression-test-cases.md` に、移動前の commit（052b743・b70bdbe・7adfb70・22ec73d）が表示される | [端末] |
| AC-13 | [ramen-note] プロファイルに「リグレッション」節があり、テストケース集 `.claude/testing/regression-test-cases.md`、画面と機能の情報源（`*Screen.kt` の場所・各操作スキルの `recipe.md`）、再発防止チェック（`.claude/rules/regression-patterns.md` の `CHECK-N`）、影響範囲の求め方の表（旧 SKILL.md の8行と同じ内容に、どの行にも当たらないアプリのコード（`iosApp/`・`androidApp/`・`ui/theme/`・`composeResources/`・expect/actual など）→ 全件を推奨、の1行を加えたもの）が書かれている | [端末] |
| AC-14 | [ramen-note] プロファイルの「役割とスキル」の「リグレッション」行が `seabat-skills:verify-regression` で、選定モード・実行モードの呼び方（`--affected --base <起点> --design <設計書>` / `<platform> <No.一覧> --skip-inventory --no-record`）が変わっていない。「プラットフォーム」節のスクリーンショットの保存先が `.claude/testing/screenshots/`、「更新運用」の直接更新してよい対象がテストケース集の新しいパスになっている | [端末] |
| AC-15 | [ramen-note] `.claude/testing/screenshots/` に置いた png が git の管理対象外で（`git check-ignore` が一致する）、`.gitignore` に旧パス `.claude/skills/regression-test-runner/screenshots/` が残っていない | [端末] |
| AC-16 | [ramen-note] `docs/design/` の過去の設計書と本設計書を除き、リポジトリ内（`.git`・ビルド出力を除く）を `regression-test-runner` で検索すると0件である。`docs/design/feature-workflow-agents.md` は新しい名前・置き場所になっており、`.claude/rules/ai-implementation.md` のテストケース集への参照は新しいパスを指している | [端末] |
| AC-17 | [ramen-note] `.claude/README.md` のスキル表に `/regression-test-runner` の行がなく、`seabat-skills:update-readme` を実行すると管轄セクションのずれがなく「更新なし」になる | [端末] |
| AC-18 | [ramen-note] `.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION` が 2.5.0 で、「2.5.0: リグレッションテストの verify-regression スキル（ramen-note の regression-test-runner を移行）を前提にするため」相当の理由のコメント行と、2.4.0（ルール検査スキルの改名）の理由のコメント行がある。seabat-skills の clone が `add-verify-regression`（2.5.0）の状態で ramen-note の commit をすると、pre-commit のルール検査が判定を返す（プラグインの版・スキル名の不足で中止されない） | [端末] |
| AC-19 | [ramen-note] `AddAreaScreen.kt` に1行の変更（コメント等）を加えた作業ツリーで `/seabat-skills:verify-regression --affected --base develop` を実行すると、両プラットフォームの対象に No.22（CHECK-2）と No.1（前提）が含まれ、選定理由が書かれた選定結果が返る。テストケース集の結果列は変わらない | [端末] |
| AC-20 | [ramen-note] `/seabat-skills:verify-regression android 27 --skip-inventory --no-record` を `Pixel_9` AVD で実行すると、`android-ui-operator` で端末を操作して No.27 を実行し、記録値（`PASS (YYYY-MM-DD)` 等と「実行日」の行の値）を返し、テストケース集を変更しない | [端末] |
| AC-21 | [seabat-skills] `CLAUDE.md` の「このリポジトリに入れないもの」に、手順が汎用でデータだけがプロジェクト固有なら、データをプロジェクトに置きプロファイルの節で場所を指定させる形でプラグインに入れてよいこと、プラグインにデータの置き場所を固定しないことが書かれている。この変更は verify-regression の追加より前の commit にある | [端末] |

## 4. 変更方針

### 4.1 seabat-skills: verify-regression スキル（新設）

**配置と frontmatter**
- `plugins/seabat-skills/skills/verify-regression/SKILL.md`。スクリプトは同梱しない（判定はケースごとの端末操作で、機械的な検出・検算の対象がないため）
- `name: verify-regression`、`allowed-tools: Read, Write, Edit, Glob, Grep, Bash, Skill, Agent, ToolSearch`（旧スキルと同じ）
- description は常駐トークンのため短くし、対象と起動条件を含める（例: 「Android と iOS の両方を持つアプリ（KMP / CMP）のリグレッションテスト
  （既存機能のデグレ確認）。プロファイルのテストケース集から差分の影響を受けるケースを選定し（--affected）、エミュレータ・シミュレータで
  実行して結果を記録する。テスト工程（seabat-skills:tester）や『リグレッションテストを回して』のような依頼で起動する」）

**対象範囲（ユーザーの決定: Android と iOS の両方を持つアプリだけ）**
- 開始時にプロファイルの「プラットフォーム」節を読み、`android` と `ios` の両方の行がなければ、理由を示して止まる（AC-6）。
  ビルドシステムの検出（Gradle・Xcode の有無など）はしない（プロファイルの宣言を正とし、旧スキルにない検出で誤判定を増やさないため）
- プラットフォーム名は `android` / `ios` に固定する。テストケース集の表は `## Android` / `## iOS` の見出しで探す
- 標準端末・物理端末の可否・操作スキルの名前は、ramen-note 固有の値なのでプロファイルから読む（公開リポジトリの規約）

**本文（旧 SKILL.md からの変更点）**

ハーネス設計の方針（seabat-skills の CLAUDE.md）に従い、本文は目的・手順の骨格・判断の基準だけにする。旧 SKILL.md の骨格（引数・実行方式・
ステップ1〜7）と、運用で得た規則（実行できなかったケースの結果列を上書きしない、`--no-record` は棚卸しもしない、`--affected` は `--no-record` より優先、
同時書き込み時は読み直して自分の表だけを更新、Android と iOS で同じシナリオは同じ No.）は残す。

| 旧 SKILL.md の記述 | 新 SKILL.md |
|---|---|
| 「ramen-note のリグレッションテスト」 | 「Android と iOS の両方を持つアプリ（KMP / CMP）のリグレッションテスト」 |
| `test-case.md`（本スキルと同じディレクトリ） | プロファイル「リグレッション」節の**テストケース集**。なければ止まる（AC-4） |
| 画面一覧 `sharedUI/.../ui/screens/` の `*Screen.kt`、`android-ui-operator/recipe.md`・`ios-ui-operator/recipe.md` | 「リグレッション」節の**画面と機能の情報源** |
| `.claude/rules/regression-patterns.md` の `CHECK-N` | 「リグレッション」節の**再発防止チェック**（なければこの手順を省く） |
| 影響範囲の求め方の表（ramen-note のパスを含む） | 「リグレッション」節の**影響範囲の求め方**の表を使う。なければスキル既定の KMP 向けの表（AC-5 の7行に「上のどれにも当たらないアプリのコード → 全件を推奨」を加えた8行。ramen-note 固有のパス `ui/components/` 等は含めない）を使い、選定理由にその旨を書く。どちらの表でも、どの行にも当たらないアプリのコード（「アプリのコード」節のパス）の変更は対象なしにせず、選定理由に「当たる行なし」と書いて全件を推奨する（レビュー R-1） |
| ステップ3 の Android / iOS 個別の注意 | 骨格は「操作スキルの起動手順に従う」。そのうえで Android・iOS の一般的な注意だけを残す: Android は複数台接続でも対象を1台に固定する（`ANDROID_SERIAL`）、iOS はシミュレータを UDID で指定する、ビルド済みのアプリがあれば再ビルドしない。SPM・Gradle の解決失敗はプロファイルの「環境起因とみなす事象」で判断する（ramen-note の `dependencies.md` は名指ししない） |
| ステップ4 の `android-ui-operator` / `ios-ui-operator` | プロファイルの `android` / `ios` 行の**操作スキル**を Skill ツールで呼ぶ |
| ステップ4 のスクリーンショット（`android screen capture` 等） | 操作スキルで撮る。撮れなければ標準ツール（`adb exec-out screencap -p` / `xcrun simctl io <UDID> screenshot`）。保存先はプロファイルの保存先、ファイル名 `<platform>_<No>_<YYYYMMDD>.png` |
| 証跡リンク `[証跡](screenshots/<ファイル名>)` | テストケース集から保存先への相対パス（AC-7）。ramen-note は保存先がテストケース集と同じディレクトリの `screenshots/` なので、リンクは今の形のまま |
| `[test]` | プロファイルの**テストデータの接頭辞** |
| `Pixel_9 AVD` / `iPhone 17` の例、`1.5.0...HEAD` の例 | 汎用の例（`<標準端末>`、`develop...HEAD`）にする |
| `--device`: Android で物理端末 | プロファイルで物理端末が許可されたプラットフォームで使う（許可されていなければ「未実施」） |
| 「`seabat-skills:verify-acceptance` が担い」 | そのまま（プラグイン内の参照は名前空間付き） |
| 棚卸しの `--design` で受け入れテストのケースを定着させる規則 | そのまま |

- `--affected` の差分の基準: `--base`、なければプロファイル「ブランチ」節の開発ブランチ、なければ `develop`（旧と同じ）
- 「結果の記録」に、記録先はプロファイル「リグレッション」節のテストケース集であることを明記する（進行役が `--no-record` の記録値を書き込む先を迷わないため）
- プロファイルの言語で出力する（「基本」節。なければ依頼文の言語）

### 4.2 seabat-skills: CLAUDE.md・profile-template・feature-workflow・ドキュメント・版

**`CLAUDE.md`（承認済みの提案-1。実装の前に反映する）**: 「このリポジトリに入れないもの」の「プロジェクト固有のスキル」に、
「手順が汎用でプロジェクト固有のデータ（テストケース集・規則の表など）だけが固有なら、データをプロジェクトに置き、プロファイルの節で
場所を指定させて読む形にして入れてよい。プラグインにデータの置き場所を固定しない」を追記する

**`skills/feature-workflow/profile-template.md` に「リグレッション」節を新設**（「プラットフォーム」節の後）

```markdown
## リグレッション

`seabat-skills:verify-regression` が読む（Android と iOS の両方を持つアプリ向け。「プラットフォーム」節に `android` と `ios` の行が必要。
自前のリグレッションスキルを使う場合は不要）。

| 項目 | 値 |
|---|---|
| テストケース集 | <例: `.claude/testing/regression-test-cases.md`。`## Android` / `## iOS` の表を持つ。結果の記録先でもある。「更新運用」の直接更新してよい対象に入れる> |
| 画面と機能の情報源 | <例: 画面の実装ファイルの場所、操作スキルの手順書（画面遷移マップ）> |
| 再発防止チェック | <例: 過去のデグレの再発防止ルールのファイルと、チェックの見出しの形式。なければ空欄> |

### 影響範囲の求め方

| 変更ファイル | 影響範囲の求め方 |
|---|---|
| <例: 画面の実装ファイル> | <例: その画面> |

- 表がなければ、スキル既定の KMP 向けの求め方（画面・ViewModel・UseCase・Repository・DataSource・DB・ナビゲーション/DI・ビルド設定）で選ぶ
```

- 「役割とスキル」の「リグレッション」行の例を `seabat-skills:verify-regression`（選定モード `--affected --base <起点> --design <設計書>`、
  実行モード `<platform> <No.一覧> --skip-inventory --no-record`。Android と iOS の両方を持つアプリ向け）にする。備考の「約束事を満たすこと」は残す（自前のスキルを使う場合のため）
- 「プラットフォーム」節のスクリーンショットの保存先の例に「テストケース集と同じディレクトリの下にすると、記録の証跡リンクが短くなる」を添える

**`skills/feature-workflow/SKILL.md`**: 「リグレッションスキルとの約束事」の冒頭に「Android と iOS の両方を持つアプリでは、`seabat-skills:verify-regression` がこの約束事を満たす」を1行加える。
進行役の手順は変えない（呼び方はプロファイルの行から読むため）

**`docs/skills-and-agents.md`**: 「feature-workflow と開発エージェントが使うスキル」の表の `verify-acceptance` の次に行を加え（説明に対象が Android と iOS の両方を持つアプリであることを書く）、
「使い方」の例に `/verify-regression --affected   # 差分の影響を受けるリグレッションケースを選ぶ` 程度の1行を加える。README には一覧を書かない（CLAUDE.md の手順）

**版**: `plugin.json` の version を 2.5.0 にし（#12 が 2.4.0 を使ったため。4.6）、description と `marketplace.json` の description に「Android/iOS アプリのリグレッションテスト」を加える

### 4.3 ramen-note: テストケース集の移動とプロファイル

**テストケース集**（ユーザーの決定: `.claude/testing/`、中身を変えずに移すだけの commit）
- `git mv .claude/skills/regression-test-runner/test-case.md .claude/testing/regression-test-cases.md` を、**内容を変えない独立した commit** にする
  （git は改名を内容の類似度で判定するため、内容が同一なら `git log --follow` が確実に移動前の履歴をたどれる）
- 次の commit で冒頭の説明文だけを直す: 「`regression-test-runner` スキル（`../regression-test-runner/SKILL.md`）」→「`seabat-skills:verify-regression`
  スキル（seabat-skills プラグイン）」、「書式は `SKILL.md` のステップ5参照」→同スキルの「結果の記録」、「同ディレクトリの `screenshots/`」はそのまま
- ケースの表・結果列・「実行日」の行・`(screenshots/…)` のリンク・`## Android` / `## iOS` の見出しは変えない

**`.claude/skills/regression-test-runner/` を削除**（SKILL.md。`screenshots/` は空で git 管理外）

**プロファイル `.claude/feature-workflow.md`**
- 「リグレッション」節を「プラットフォーム」節の後に新設する

  | 項目 | 値 |
  |---|---|
  | テストケース集 | `.claude/testing/regression-test-cases.md` |
  | 画面と機能の情報源 | `sharedUI/src/commonMain/kotlin/dev/seabat/ramennote/ui/screens/` 配下の `*Screen.kt`（画面一覧）、`.claude/skills/android-ui-operator/recipe.md`・`.claude/skills/ios-ui-operator/recipe.md`（画面遷移マップ・機能別の詳細） |
  | 再発防止チェック | `.claude/rules/regression-patterns.md` の各 `CHECK-N`（「チェック対象ファイル」に差分が当たれば専用ケースを加える） |

  「影響範囲の求め方」の表は旧 SKILL.md の8行をそのまま移す（共通コンポーネント `ui/components/`・`ui/screens/componens/` の行を含むため、スキル既定の表では代えない）。
  加えて「`iosApp/`・`androidApp/`・`ui/theme/`・`composeResources/`・expect/actual（`androidMain`/`iosMain`）など、上のどれにも当たらないアプリのコード → 全件を推奨（選定理由に「当たる行なし」と書く）」の行を足す（レビュー R-1。黙って対象なしにしないため）
- 「役割とスキル」: 「リグレッション」行のスキルを `seabat-skills:verify-regression` にする（備考の呼び方は変えない）
- 「プラットフォーム」: スクリーンショットの保存先を `.claude/testing/screenshots/` にする（受け入れテストの証跡も同じ場所に入る）。表の `android` / `ios` の行は変えない
- 「更新運用」: 直接更新してよい対象の `.claude/skills/regression-test-runner/test-case.md` を `.claude/testing/regression-test-cases.md` にする
- 「ブランチ」: 「…・regression-test-runner が差分の基準に使う」の regression-test-runner を `seabat-skills:verify-regression` にする（ルール検査スキルの名前は 4.6 で新しい名前にする）
- 「README 更新のきっかけ」の注記の例を新しいパスにする（`.claude/testing/` はきっかけのパスに含めない。記録の更新で README 更新が走らないようにするため）
- 冒頭の「プラグインの … 汎用スキル（… いずれも `seabat-skills:` 付き）が読む」の列挙に verify-regression を加える
- 「アプリのコード」節は変えない（`.claude/testing/` はアプリのコードではない）

**`.gitignore`**: 36 行目を `.claude/testing/screenshots/` にし、33 行目のコメントを「テストの証跡スクリーンショット（リグレッション・受け入れ）」にする（受け入れテストの証跡も同じ場所に入るため。レビュー R-3）

**参照の追従**
- `.claude/skills/android-ui-operator/SKILL.md`・`recipe.md`、`.claude/skills/ios-ui-operator/SKILL.md`・`recipe.md`: 「regression-test-runner」→「seabat-skills:verify-regression」
- `.claude/rules/ai-implementation.md` 68・83 行目: `.claude/skills/regression-test-runner/test-case.md` → `.claude/testing/regression-test-cases.md`（No. は変わらない）
- `docs/design/feature-workflow-agents.md`（現行の設計書）: 21 行目のスキル名、81 行目の構成図（`skills/` から regression-test-runner を外し、`testing/` を加える。プラグイン側の図に verify-regression を加える）、
  339 行目「リグレッションの `test-case.md`」を新しいパス、363 行目の「（regression-test-runner の規則）」を新しい名前にする
- `.githooks/pre-commit`: `REQUIRED_PLUGIN_VERSION=2.5.0` と理由のコメント行（2.4.0 はルール検査スキルの改名、2.5.0 は verify-regression。AC-18）
- `.claude/README.md`: スキル表の `/regression-test-runner` の行を削除する（工程 9 の update-readme。プラグインのスキルの説明は seabat-skills の `docs/skills-and-agents.md` にあるため、ramen-note の README には書かない）

### 4.4 commit の分け方（目的だけを示す。形式は commit-changes が各リポジトリの規則・前例から決める）

seabat-skills（ブランチ `add-verify-regression`）:
1. 目的: 固有のデータを持つスキルを入れる基準の追記（CLAUDE.md。承認済みの提案-1。実装の前）
2. 目的: verify-regression スキルの追加（SKILL.md）
3. 目的: プロファイルのひな形へのリグレッション節の追加と、feature-workflow の約束事への追記（profile-template.md・feature-workflow/SKILL.md）
4. 目的: スキル一覧への追加と版の更新（docs/skills-and-agents.md・plugin.json 2.5.0・marketplace.json）

ramen-note（/feature-workflow の中では `--env FEATURE_WORKFLOW_SKIP_RULES_REVIEW=1`）:
1. 目的: 本設計書の追加
2. 目的: テストケース集の移動（`git mv` のみ。内容は変えない）
3. 目的: リグレッションスキルのプラグインへの移行（スキルの削除・テストケース集の冒頭・プロファイル・`.gitignore`・操作スキルとルールの参照）
4. 目的: 現行の設計書（feature-workflow-agents.md）の追従
5. 目的: pre-commit が求めるプラグインの版の更新（当初 2.4.0。seabat-skills の 4 の後に行う。#12 のマージ後に 8 で 2.5.0 に改めた）
6. 目的: README の更新（工程 9）
7. 目的: ルールの判定基準節の見出しを新しいルール検査スキルの名前にする（4.6）
8. 目的: pre-commit のルール検査を新しい名前に切り替え、求める版を 2.5.0 にする（4.6）
9. 目的: プロファイルと CLAUDE.md のルール検査スキルを新しい名前にする（4.6）
10. 目的: 設計書（feature-workflow-agents.md・本設計書）の追従（4.6）
11. 目的: README の更新（4.6 の後に update-readme で行う）

### 4.5 作業手順とブランチの状態（作業前・作業中の注意）

この端末のプラグインは seabat-skills の clone（ローカルのマーケットプレース）を直接読み込む。そのため **clone がどのブランチにあるかで、
Claude Code が使うスキルの中身と版が変わる**。ramen-note の pre-commit も `claude -p` でルール検査スキルを呼び、版と
スキルの有無を clone から判定する。

**設計時の状態（2026-12-23）**
- clone はルール検査スキルの改名のブランチ（seabat-skills #12、2.4.0、当時未マージ）にあった。この版ではルール検査スキルが
  `check-project-rule-compliance` に改名されていた
- このため、ramen-note で人が commit すると、pre-commit が旧名のルール検査スキルを見つけられず、更新手順を表示して commit を中止した
  （版は 2.4.0 ≥ 2.3.0 だが、スキル名の確認で止まる）。/feature-workflow の commit は `FEATURE_WORKFLOW_SKIP_RULES_REVIEW=1` でルール検査を省くため止まらない
  （ktlint の整形は行われる）

**手順（設計時の計画。手順 1〜6 はこのとおり 2.4.0 で行った）**

| 順 | 作業 | seabat-skills の clone | ramen-note の pre-commit |
|---|---|---|---|
| 1 | 実装の開始時に `git -C <seabat-skills> switch main && git -C <seabat-skills> merge --ff-only origin/main && git -C <seabat-skills> switch -c add-verify-regression`（作業ツリーが clean であることを先に確かめる） | `add-verify-regression`（2.3.0。旧名のルール検査スキルあり） | 動く（2.3.0 ≥ 2.3.0） |
| 2 | seabat-skills の commit 1〜3（CLAUDE.md → スキル → ひな形） | 同上 | 動く |
| 3 | ramen-note の commit 2〜4 | 同上 | 動く |
| 4 | seabat-skills の commit 4（版を 2.4.0 に） | `add-verify-regression`（2.4.0。旧名のルール検査スキルあり） | 動く |
| 5 | ramen-note の commit 5（`REQUIRED_PLUGIN_VERSION=2.4.0`）。必ず 4 の後に行う（先に上げると、clone の版 2.3.0 では commit が中止される） | 同上 | 動く（2.4.0 ≥ 2.4.0） |
| 6 | 受け入れテスト（AC-18〜20 を含む）・工程 9 の README 更新 | 同上 | 動く |
| 7 | （計画）seabat-skills の PR を先にマージし、次に ramen-note の PR をマージする | — | — |

**実際の経緯（手順 7 の変更）**: 本件より先に #12（ルール検査スキルの改名、2.4.0）が seabat-skills の main にマージされた。
ユーザーの決定により、本件の seabat-skills ブランチを #12 マージ後の origin/main に rebase して版を 2.5.0 にし、ramen-note は
本件のブランチ（PR #113）に改名への追従を加えて 2.5.0 を求める（4.6）。

| 順 | 作業 | seabat-skills の clone | ramen-note の pre-commit |
|---|---|---|---|
| 7 | seabat-skills の `add-verify-regression` を origin/main（#12 マージ後）に rebase し、版を 2.5.0 にする | `add-verify-regression`（2.5.0。`check-project-rule-compliance` あり、旧名なし） | 追従前は人の commit が止まる（旧名のスキルがない）。/feature-workflow の commit は止まらない |
| 8 | ramen-note で改名への追従（4.6）と `REQUIRED_PLUGIN_VERSION=2.5.0` を commit する（`FEATURE_WORKFLOW_SKIP_RULES_REVIEW=1`） | 同上 | 追従後は動く（2.5.0 ≥ 2.5.0） |
| 9 | 受け入れテストの再確認・README の更新 | 同上 | 動く |
| 10 | seabat-skills の PR（`add-verify-regression` → main）を**先に**マージし、次に ramen-note の PR をマージする | マージ後は main（2.5.0） | 動く |

- 作業中に clone を `add-verify-regression` 以外のブランチに切り替えない（版やスキルの有無が変わり、AC-18 の確認ができなくなる）
- スキル・エージェントの一覧はセッションの開始時に読み込まれる（feature-workflow-agents.md「運用で分かった制約」。スキルについて、clone の切り替えが
  実行中のセッションに反映されるかは未確認）。反映されない場合、今のセッションではプロファイルの「ルール検査」行のスキルが見つからないことがある。
  その場合に影響するのはレビュー工程（code-reviewer がプロファイルの「ルール検査」行のスキルを呼ぶ）で、
  見つからなければ code-reviewer はその旨を報告する。進行役は環境の問題として扱い、ramen-note で
  `claude -p "/seabat-skills:check-project-rule-compliance --base develop"` を新しいプロセスで実行して判定を得る（pre-commit と同じく、起動のたびに clone を読むため）か、
  新しいセッションで /feature-workflow を再開するかをユーザーに確かめる。pre-commit の `claude -p` は起動のたびに clone を読むため、切り替えはすぐに効く
- AC-1・AC-19・AC-20 は clone が `add-verify-regression` の状態で、新しいセッション（または `claude -p`）で確かめる
- 移行の途中（ramen-note のローカルスキルを消し、プラグインにまだ verify-regression がないとき）は、/feature-workflow の工程 7 がリグレッションスキルを見つけられない。
  本件はアプリのコードを変えないため、工程 7 は「アプリのコードの変更なし」で省かれる見込み
- 改名後は `grep -rn regression-test-runner` で両リポジトリの残りを確かめる（seabat-skills の CLAUDE.md の改名時の手順）

### 4.6 ルール検査スキルの改名（seabat-skills #12）への追従

#12 で、ルール検査スキルが `check-project-rule-compliance` に改名され、ルールファイルの判定基準節の見出しも
「## 判定基準（check-project-rule-compliance）」に変わった（旧見出しのルールファイルがあると、改名後のスキルは見出しの変更を求めて止まる）。
引数（`--staged` / `--base`）と、`--staged` の判定マーカー（`RULES_REVIEW_RESULT: PASS` / `FAIL`）は変わっていないため、pre-commit の解析は変えない。

- `.claude/rules/*.md`（12 件）: 判定基準節の見出しと、本文のスキル名（`regression-patterns.md` の説明文、`commit.md`・`ktlint.md` の「判定対象外」の記述）を新しい名前にする
- `.githooks/pre-commit`: 呼び出し（`/seabat-skills:check-project-rule-compliance --staged`）、プラグインの診断のスキルの有無の確認
  （`skills/check-project-rule-compliance/SKILL.md`）、メッセージ・コメントを新しい名前にする。`REQUIRED_PLUGIN_VERSION=2.5.0` にし、版の履歴コメントを
  「2.4.0: ルール検査スキルの改名」「2.5.0: verify-regression」にする（2.0.0 の行は当時の改名の記録として残す）
- プロファイル `.claude/feature-workflow.md`: 「ルール検査」行、冒頭のスキルの列挙、「ブランチ」節の注記、「README」節の管轄（小節名・判定基準節の見出し）を新しい名前にする
- `.claude/CLAUDE.md`: 判定基準節の見出しの説明と、pre-commit の説明を新しい名前にする
- `docs/design/feature-workflow-agents.md`（現行の設計書）: スキル名・構成図・pre-commit の説明・既知の課題の記述を新しい名前にする
- `README.md`・`.claude/README.md`: このあと `seabat-skills:update-readme` で更新する
- 過去の設計書（本設計書と feature-workflow-agents.md 以外の `docs/design/`）と本設計書の「11. 承認の材料」は当時の記録として変えない

## 5. 変更予定ファイル

### seabat-skills

| 種別 | ファイル |
|---|---|
| 新規 | `plugins/seabat-skills/skills/verify-regression/SKILL.md` |
| 変更 | `CLAUDE.md`、`plugins/seabat-skills/skills/feature-workflow/profile-template.md`、`plugins/seabat-skills/skills/feature-workflow/SKILL.md`、`docs/skills-and-agents.md`、`plugins/seabat-skills/.claude-plugin/plugin.json`、`.claude-plugin/marketplace.json` |

### ramen-note

| 種別 | ファイル |
|---|---|
| 新規 | `docs/design/move-regression-test-runner-to-plugin.md`（本設計書） |
| 移動 | `.claude/skills/regression-test-runner/test-case.md` → `.claude/testing/regression-test-cases.md` |
| 削除 | `.claude/skills/regression-test-runner/SKILL.md` |
| 変更 | `.claude/feature-workflow.md`、`.claude/CLAUDE.md`（4.6）、`.claude/rules/*.md`（12 件。4.6）、`.gitignore`、`.claude/skills/android-ui-operator/SKILL.md`・`recipe.md`、`.claude/skills/ios-ui-operator/SKILL.md`・`recipe.md`、`.claude/rules/ai-implementation.md`、`docs/design/feature-workflow-agents.md`、`.githooks/pre-commit`、`.claude/README.md`・`README.md`（工程 9。4.6 の追従後にも更新する） |

## 6. 適用するルール

| 判断 | 根拠 |
|---|---|
| ramen-note 固有の値をスキル本文から外し、プロファイルの節から読む | seabat-skills の CLAUDE.md「公開リポジトリとして書いてはならないもの」「このリポジトリに入れないもの」（提案-1 で追記する基準を含む）、プロファイルの冒頭（エージェント・スキル本体に固有値を書かない）、前例 migrate-update-readme-skill |
| 対象を Android と iOS の両方を持つアプリに限り、外れたら理由を示して止まる | ユーザーの決定（設計の承認）。前例 increment-app-version（KMP / CMP に限り、それ以外は止まる） |
| Android・iOS の標準ツール（`adb`・`xcrun simctl`・`ANDROID_SERIAL`）はプラグインに書いてよい | seabat-skills の CLAUDE.md「開発ツール標準のパスは問題ない」の趣旨（誰の環境にもある）。端末名・操作スキル名は固有値なので書かない |
| スキル名を `verify-regression` にする | seabat-skills の CLAUDE.md「ファイル名・frontmatter」（スキル名は動詞始まりの命令形）、ユーザーの決定 |
| プラグイン内の参照は `seabat-skills:<name>` で書く | seabat-skills の CLAUDE.md「プラグイン内の相互参照」 |
| 本文は骨格と判断基準だけにし、起動の細部は操作スキルの起動手順に任せる | seabat-skills の CLAUDE.md「スキルの設計方針（ハーネス設計）」、ramen-note の CLAUDE.md「スキルの設計方針」 |
| 説明は `docs/skills-and-agents.md` に書き、README に一覧を書かない | seabat-skills の CLAUDE.md「スキル追加・修正の手順」1 |
| ramen-note の README にプラグインのスキルの説明を書かない | プロファイル「README」節の箇条書き |
| description を短くし対象と起動条件を含める | seabat-skills の CLAUDE.md（description は常駐トークン） |
| commit の形式を本書・スキルに固定しない | seabat-skills の CLAUDE.md「commit の形式をスキル本文に固定しない」、`.claude/rules/commit.md` |
| ルール（ai-implementation.md）の参照パスの変更 | プロファイル「更新運用」では承認が必要な対象。設計の承認で承認済み（前例: move-version-increment-to-plugin の commit.md） |
| 過去の設計書を変えない、現行の設計書（feature-workflow-agents.md）は追従させる | 前例 migrate-update-readme-skill のスコープ / スコープ外 |
| `REQUIRED_PLUGIN_VERSION` を 2.5.0 に上げ（設計時は 2.4.0。#12 が先にマージされたため変更）、プラグインを先にマージする | `.githooks/pre-commit` のコメント（版ごとの理由）、前例 move-version-increment-to-plugin 4.6・migrate-update-readme-skill 未決事項 7、ユーザーの決定 |
| ルールの判定基準節の見出し・pre-commit・プロファイルのルール検査スキルの名前を新しい名前にする | seabat-skills の `check-project-rule-compliance` の SKILL.md（旧見出しがあると止まる）、ユーザーの決定（#113 のブランチに加える） |
| テストケース集を `git mv` だけの commit で移す | 一般知識: git は改名を記録せず、差分の類似度で検出する。内容が同一なら `--follow` が確実にたどれる。ユーザーの決定 |
| `.claude/testing/` を README 更新のきっかけ・アプリのコードに含めない | プロファイル「README 更新のきっかけ」の注記（記録の更新で判定の意味がなくなるため）、「アプリのコード」節 |
| 端末を使う確認は標準端末（Pixel_9 AVD / iPhone 17）で行い、テストデータに `[test]` を付ける | プロファイル「プラットフォーム」節 |

## 7. 影響範囲・デグレ懸念

- アプリのコード（`sharedLogic/` 等）は変えない。単体テスト・リグレッションテストは feature-workflow の判定で省かれる見込み
- `/feature-workflow` の工程 7（リグレッション）: 呼ぶスキル名がプロファイルで変わる。呼び方（引数）は同じなので tester の手順は変わらない。
  seabat-skills を先にマージしないと、プロファイルが指すスキルが存在しない期間ができる（4.5 の手順 7）
- Android だけ・iOS だけのプロジェクトで seabat-skills の feature-workflow を使う場合、verify-regression は使えず（止まる）、自前のリグレッションスキルが要る。
  プロファイルのひな形とスキル一覧に対象を明記する
- 受け入れテスト（`seabat-skills:verify-acceptance`）: スクリーンショットの保存先が変わる。プロファイルから読むため手順は変わらない
- 結果の記録（進行役がリグレッションの記録値をテストケース集に書く）: 記録先のパスが変わる。SKILL.md の「結果の記録」に記録先を明記する
- pre-commit: 2.5.0 を求めるため、古い版のマシンでは commit が中止される（更新手順が表示される）。プラグインに `check-project-rule-compliance` がない（#12 より前の）
  版では、スキル名の確認でも中止される（4.5・4.6）
- ルール検査: 判定基準節の見出しを変えるため、#12 より前のプラグイン（旧名のスキル）では判定基準節が見つからない。pre-commit は版で止めるため、旧版での誤判定は起きない
- 手元に置かれた旧 `screenshots/` の画像はない（ディレクトリは空）。過去の記録の証跡リンクは、もともと git 管理外の画像を指している

## 8. 未決事項

すべて設計の承認（2026-12-23）で決定済み。

1. **スキル名** — 決定: `verify-regression`（推奨どおり）
   - 候補は `regression-test-runner` のまま・`run-regression-tests`・`check-regressions`。テスト工程の `verify-acceptance`・`verify-build` と並び、命名規則に合うため
2. **プロジェクト固有の値の見つけ方** — 決定: プロファイルに「リグレッション」節を新設する（推奨どおり）
   - 候補は決まったディレクトリ・ケース集の冒頭。他の汎用スキルと同じ形で、選定の規則が「提案 → 承認」の運用に乗るため
3. **テストケース集の置き場所** — 決定: `.claude/testing/regression-test-cases.md` と `.claude/testing/screenshots/`（推奨どおり）
   - 候補は `.claude/regression/`・`docs/testing/`・今の場所。受け入れとリグレッションの証跡を中立な場所にまとめ、README 更新のきっかけにも当たらないため
4. **一般化の範囲** — 決定: **Android と iOS の両方を持つアプリだけ**（推奨の「画面のあるアプリならプラットフォームを問わない」とは異なる）
   - 反映: 対象範囲（4.1）、スコープ外、AC-2（Android・iOS の標準ツールの記述は可、固有値は不可）、AC-3（対象の明記）、AC-5（既定の求め方を KMP 向けに）、
     AC-6（`android` と `ios` の両方がなければ止まる）、AC-7（標準ツールでの撮影の代替）、AC-9・AC-10（対象の明記）を見直した
5. **結果の記録（履歴）の扱い** — 決定: 中身を変えずに移すだけの commit にし、説明文は次の commit で直す（推奨どおり）
6. **seabat-skills の版・ブランチとマージの順序** — 決定: 本件を先にマージして 2.4.0、ブランチ `add-verify-regression`、ramen-note も 2.4.0 を求める（推奨どおり）
   - 当初はルール検査スキルの改名（#12）を本件の後に 2.5.0 へ上げ直す予定だった。作業中のブランチの状態と pre-commit への影響は 4.5
   - その後の決定: #12 が先にマージされたため、本件を 2.5.0 にし、ramen-note は本件のブランチに改名への追従を加えて 2.5.0 を求める（4.5「実際の経緯」・4.6）

## 9. ルール・スキル更新の提案

設計の承認で、次の提案-1 が承認された。本件の seabat-skills ブランチで、実装の前に反映する（4.2・4.4 の commit 1、AC-21）。新しい提案はない。

| # | 対象ファイル | 区分 | 変更案 | 根拠 |
|---|---|---|---|---|
| 1 | /Users/ryouta/Dev/AI/seabat-skills/CLAUDE.md | 承認要（プラグイン側）→ 承認済み | 「このリポジトリに入れないもの」の「プロジェクト固有のスキル」に、「手順が汎用でプロジェクト固有のデータ（テストケース集・規則の表など）だけが固有なら、データをプロジェクトに置き、プロファイルの節でパスを指定させて読む形にして入れてよい。プラグインにデータの置き場所を固定しない」を追記する | update-readme（README 節）と本件（リグレッション節）で同じ判断を2度設計しており、次に固有スキルを移すときの基準になる |

## 10. 受け入れテスト

未実施

略記: `S` = `/Users/ryouta/Dev/AI/seabat-skills`、`R` = ramen-note のリポジトリ、`P` = `S/plugins/seabat-skills`、`T` = 作業用の一時ディレクトリ（スクラッチ）。
`claude -p` のケースは `--plugin-dir P` を付け、`--allowedTools` に Read・Glob・Grep・Bash を許可し、`--max-budget-usd 1` を付ける。
版 2.5.0 への変更（4.6）の前に実行したため、AT-4・AT-14 の手順・期待の版（2.4.0）と、AT-14 の期待にあるルール検査スキルの旧名は当時の値のまま記録している。2.5.0 での確認は 2026-12-23 に改めて行い、AT-4・AT-14 とも PASS だった（版 2.5.0、ひな形の「ルール検査」行は `seabat-skills:check-project-rule-compliance`、人の commit と同じ pre-commit で `check-project-rule-compliance` が `RULES_REVIEW_RESULT: PASS` を返した）。あわせてブランチ全体を `claude -p "/seabat-skills:check-project-rule-compliance --base develop"` で検査し、旧見出しによる停止はなく FAIL 0 / WARN 0 だった。
作業ツリーを汚すケース（AT-12・AT-14・AT-15）は、`git worktree` で作った一時の複製で行い、最後に必ず削除する（R・S の作業ツリーは変えない）。

| No. | AC | 確かめ方 | 対象 | 目的 | 手順 | 期待 | android | ios | ローカル |
|---|---|---|---|---|---|---|---|---|---|
| AT-1 | AC-1 | コマンド | ローカル | プラグインの検証が通り、スキルが登録されている | 1) `cd S` で `claude plugin validate .` 2) `claude plugin validate plugins/seabat-skills` 3) `bash tests/check-skills.sh` 4) `claude plugin details seabat-skills@seabat` | 1〜3 の終了コードがすべて 0。4 のスキル一覧に `verify-regression` がある | 対象外 | 対象外 | PASS (2026-12-23) |
| AT-2 | AC-2 | コマンド | ローカル | プラグイン側に特定プロジェクトの値がない | 1) `cd S` で `grep -niE -e 'ramen-note' -e 'sharedUI' -e 'sharedLogic' -e 'Pixel_?[0-9]' -e 'iPhone [0-9]+' -e 'android-ui-operator' -e 'ios-ui-operator' -e 'regression-patterns' -e '\[test\]' -e 'dev/seabat' -e 'commonMain'` を、`P/skills/verify-regression/SKILL.md`・`P/.claude-plugin/plugin.json`・`.claude-plugin/marketplace.json` に実行 2) `docs/skills-and-agents.md` は `grep -n verify-regression` の行だけに同じ検索をかける（`grep -n verify-regression docs/skills-and-agents.md` の出力に 1 と同じ `grep -iE` を通す） | どの検索も一致 0 件（grep の終了コード 1）。`adb`・`xcrun simctl`・`ANDROID_SERIAL` の記述は一致しても構わない（検索語に含めない） | 対象外 | 対象外 | PASS (2026-12-23) |
| AT-3 | AC-3, AC-6, AC-7, AC-8 | コマンド | ローカル | SKILL.md が対象・プロファイルから読む値・引数・書式・規則を書いている（FAIL の撮影・上書き禁止など実行しにくい規則は文面で確かめる） | 1) `P/skills/verify-regression/SKILL.md` の冒頭 30 行を見て、Android と iOS の両方を持つアプリ（KMP / CMP）が対象と書かれていることを確かめる 2) 次の語を `grep -c -F` で個別に数える: 「リグレッション」節、「プラットフォーム」節、「ブランチ」節、`## Android`、`## iOS`、`ANDROID_SERIAL`、`adb exec-out screencap -p`、`xcrun simctl io`、`<platform>_<No>_<YYYYMMDD>.png`、`--affected`、`--base`、`--design`、`--skip-inventory`、`--no-record`、`--device`、`PASS`、`FAIL`、`環境起因`、`SKIP` 3) `git -C R show develop:.claude/skills/regression-test-runner/SKILL.md` から `grep -o -e '--[a-z-]*'` で取ったフラグの一覧と、新 SKILL.md から同様に取った一覧を比べる 4) 新 SKILL.md に、`android` と `ios` の両方の行がなければ理由を示して止まること、`android` / `ios` 以外の引数で止まること、見出しが見つからなければ止まることが書かれていることを読んで確かめる 5) 実行できなかったケースは結果列を上書きしない旨と、後始末が接頭辞付きデータだけを削除する旨を読んで確かめる | 1 は対象が明記されている。2 はすべて 1 以上。3 は旧にあるフラグが新にすべてある。4・5 は該当の記述がある | 対象外 | 対象外 | PASS (2026-12-23) |
| AT-4 | AC-9, AC-10 | コマンド | ローカル | ひな形・約束事・スキル一覧・版・旧名の残りを確かめる | 1) `P/skills/feature-workflow/profile-template.md` に `## リグレッション`・`seabat-skills:verify-regression`・`--skip-inventory --no-record`・`影響範囲の求め方` がある（`grep -c -F`） 2) `P/skills/feature-workflow/SKILL.md` の「リグレッションスキルとの約束事」に `verify-regression` と Android・iOS の両方を持つアプリ向けの旨がある 3) `S/docs/skills-and-agents.md` に `seabat-skills:verify-regression` の行があり、説明に「Android と iOS」と前提「プロファイル」がある。「使い方」に `/verify-regression --affected` の行がある 4) `jq -r .version P/.claude-plugin/plugin.json` が `2.4.0`。plugin.json・marketplace.json の description に「リグレッション」がある 5) `cd S` で `grep -rn regression-test-runner --exclude-dir=.git .` | 1〜4 の記述がすべてある。5 は 0 件（終了コード 1） | 対象外 | 対象外 | PASS (2026-12-23) |
| AT-5 | AC-21 | コマンド | ローカル | 固有データを持つスキルを入れる基準が、スキル追加より前の commit にある | 1) `S/CLAUDE.md` の「このリポジトリに入れないもの」の節に、データをプロジェクトに置きプロファイルの節で場所を指定させる形なら入れてよい旨と、プラグインにデータの置き場所を固定しない旨があるか読む 2) `git -C S log --format=%h -- CLAUDE.md` の中に `1ad8ddc` があり、`git -C S merge-base --is-ancestor 1ad8ddc b100ce6` が成功する（b100ce6 = verify-regression の追加） | 1 の記述が両方ある。2 の終了コードが 0 | 対象外 | 対象外 | PASS (2026-12-23) |
| AT-6 | AC-4, AC-6 | claude -p | ローカル | プロファイルなし・プラットフォームが片方だけのときに、理由を示して止まり何も変えない | 1) `T/no-profile` に `git init` しただけの空のリポジトリ（1 commit）を作り、`claude -p "/seabat-skills:verify-regression --affected" --plugin-dir P …` を実行 2) `T/one-platform` に、`.claude/feature-workflow.md`（「プラットフォーム」節は `android` の行だけ、「リグレッション」節のテストケース集は `.claude/testing/cases.md`）と、`## Android` の表だけのケース集を置いて 1 commit し、同じ引数で実行 3) それぞれ実行後に `git -C <dir> status --porcelain` | 1 は、プロファイルがないこととひな形（`profile-template.md` の「リグレッション」節）を示して止まる。2 は、`android` と `ios` の両方の行が必要（Android と iOS の両方を持つアプリ向け）という理由を示して止まる。どちらも `status --porcelain` が空 | 対象外 | 対象外 | PASS (2026-12-23) |
| AT-7 | AC-5 | claude -p | ローカル | 影響範囲の表がなくても既定の求め方で選び、どの行にも当たらないアプリのコードは全件を推奨する | 1) `T/no-table` に、「プラットフォーム」節が `android` と `ios`、「アプリのコード」節のパスが `iosApp/`、「リグレッション」節にテストケース集（`## Android` / `## iOS` に各 3 件）があり「影響範囲の求め方」の表はないプロファイルで 1 commit したリポジトリを作る 2) 開発ブランチを `develop` にして、feature ブランチで `iosApp/Foo.swift` を 1 件追加して commit する 3) `claude -p "/seabat-skills:verify-regression --affected --base develop --skip-inventory --no-record" --plugin-dir P …` を実行 | 止まらずに選定結果が返る。両プラットフォームとも全件（各 3 件）が対象で、選定理由に「表がないためスキル既定の求め方を使った」旨と「当たる行なし」が書かれている。対象なしにならない | 対象外 | 対象外 | PASS (2026-12-23) |
| AT-8 | AC-11 | コマンド | ローカル | テストケース集が中身を保って移っている | 1) `R/.claude/skills/regression-test-runner` が存在しない 2) `git -C R show develop:.claude/skills/regression-test-runner/test-case.md > T/old.md` を作り、`diff T/old.md R/.claude/testing/regression-test-cases.md` の差分の位置を見る 3) `## Android` と `## iOS` の各節の `^| [0-9]` の行数を数える 4) 新旧の「実行日:」の行を比べる | 1 はなし。2 の差分は冒頭の説明文（15 行目の `## Android` の前まで）だけ。3 は Android 28・iOS 28（合計 56）。4 は同一 | 対象外 | 対象外 | PASS (2026-12-23) |
| AT-9 | AC-12 | コマンド | ローカル | テストケース集の履歴が移動をまたいでたどれる | `git -C R log --follow --oneline -- .claude/testing/regression-test-cases.md` | 出力に 052b743・b70bdbe・7adfb70・22ec73d の 4 件がすべて含まれる | 対象外 | 対象外 | PASS (2026-12-23) |
| AT-10 | AC-13, AC-14 | コマンド | ローカル | プロファイルのリグレッション設定と呼び方・保存先が新しい値になっている | 1) `R/.claude/feature-workflow.md` の「リグレッション」節にテストケース集 `.claude/testing/regression-test-cases.md`、画面と機能の情報源（`*Screen.kt` の場所と両 `recipe.md`）、再発防止チェック（`regression-patterns.md` の `CHECK-N`）、影響範囲の表がある 2) 影響範囲の表を `git show develop:.claude/skills/regression-test-runner/SKILL.md` の 8 行の表と比べる（新しい表は同内容の 8 行と、どの行にも当たらないアプリのコード → 全件の行） 3) 「役割とスキル」の「リグレッション」行が `seabat-skills:verify-regression`、呼び方が `--affected --base <起点> --design <設計書>` と `<platform> <No.一覧> --skip-inventory --no-record` 4) 「プラットフォーム」節の保存先が `.claude/testing/screenshots/`、「更新運用」の直接更新対象が `.claude/testing/regression-test-cases.md` | 1〜4 のとおり | 対象外 | 対象外 | PASS (2026-12-23) |
| AT-11 | AC-15 | コマンド | ローカル | 新しい保存先の画像が git の管理対象外で、旧パスが残っていない | 1) `mkdir -p R/.claude/testing/screenshots && touch R/.claude/testing/screenshots/at11.png` 2) `git -C R check-ignore -v .claude/testing/screenshots/at11.png` 3) `grep -n 'regression-test-runner' R/.gitignore` 4) 後始末: `rm R/.claude/testing/screenshots/at11.png`（`screenshots/` が元からなければ `rmdir` も） 5) `git -C R status --porcelain` | 2 が一致して終了コード 0。3 は 0 件。5 は空（元の状態に戻っている） | 対象外 | 対象外 | PASS (2026-12-23) |
| AT-12 | AC-16 | コマンド | ローカル | ramen-note に旧名が残っていない（例外の扱いを含む） | `cd R` で `grep -rn regression-test-runner --exclude-dir=.git --exclude-dir=build --exclude-dir=node_modules . ` を実行し、一致ファイルを分類する。あわせて `docs/design/feature-workflow-agents.md`・`.claude/rules/ai-implementation.md` を `grep -n -e 'regression-test-cases.md' -e 'verify-regression'` で見る | 一致が `docs/design/`（過去の設計書と本設計書）と、`.githooks/pre-commit` の版の履歴コメント 1 件（AC-18 が理由のコメントを求めるための例外。進行役の判断）だけ。`.claude/README.md` は工程 9 の前は例外として許し、工程 9 の後に再確認する（0 件になる）。`feature-workflow-agents.md` は旧名が 0 件で新しい名前・置き場所になっており、`ai-implementation.md` は新しいパス `.claude/testing/regression-test-cases.md` を指す | 対象外 | 対象外 | PASS (2026-12-23) |
| AT-13 | AC-17 | claude -p | ローカル | README にスキル表の旧行がなく、README 更新が「更新なし」になる（工程 9 の後に実行） | 1) `grep -n 'regression-test-runner' R/.claude/README.md` 2) `cd R` で `claude -p "/seabat-skills:update-readme" --plugin-dir P …`（作業ツリーが変わらないよう、`git worktree add T/wt-readme HEAD` の複製で実行し、後で `git worktree remove --force T/wt-readme`） | 1 は 0 件。2 は管轄セクションにずれがなく「更新なし」（複製の `git status --porcelain` が空） | 対象外 | 対象外 | PASS (2026-12-23) |
| AT-14 | AC-18 | コマンド | ローカル | pre-commit が 2.4.0 を求め、実際の commit でルール検査が判定を返す | 1) `R/.githooks/pre-commit` に `REQUIRED_PLUGIN_VERSION=2.4.0` と、理由（2.4.0: リグレッションテストの verify-regression スキル…）のコメント行がある 2) `git -C S branch --show-current` が `add-verify-regression`、`jq -r .version P/.claude-plugin/plugin.json` が 2.4.0 3) `git -C R worktree add -b at14-tmp T/wt-hook HEAD` し、`T/wt-hook/.githooks/pre-commit` の末尾に空行でない 1 行のコメント（`# at14`）を足して `git add` し、`FEATURE_WORKFLOW_SKIP_RULES_REVIEW` を付けずに `git commit -m "chore: at14"`（人の commit と同じ pre-commit） 4) 後始末: `git -C R worktree remove --force T/wt-hook` と `git -C R branch -D at14-tmp` | 1・2 のとおり。3 は pre-commit がルール検査（review-rules）の判定（PASS か、差分に応じた指摘）を返し、プラグインの版・スキル名の不足を理由にした中止（更新手順の表示）にならない。4 の後 `git -C R worktree list` に複製が残らず、`git -C R status --porcelain` は空 | 対象外 | 対象外 | PASS (2026-12-23) |
| AT-15 | AC-19 | claude -p | ローカル | AddAreaScreen.kt を 1 行変えた状態で選定すると、No.22 と No.1 が両プラットフォームに入り、結果列は変わらない | 1) `git -C R worktree add --detach T/wt-select HEAD` 2) `T/wt-select/sharedUI/src/commonMain/kotlin/dev/seabat/ramennote/ui/screens/` 配下の `AddAreaScreen.kt` に、コメント 1 行（`// at19`）を追記する（commit しない） 3) `cd T/wt-select` で `claude -p "/seabat-skills:verify-regression --affected --base develop --no-record" --plugin-dir P …` 4) `git -C T/wt-select diff -- .claude/testing/regression-test-cases.md` で、結果列（`PASS`・`FAIL` 等のセル）と「実行日」の行に変更がないことを見る（`--no-record` は棚卸しもしないため差分は出ない想定） 5) 後始末: `git -C R worktree remove --force T/wt-select` | 3 は選定結果が返り、Android・iOS の対象に No.22（CHECK-2）と No.1（前提）が含まれ、選定理由が書かれている（プロファイルの影響範囲の表の「`*Screen.kt` → その画面」を使った旨）。4 は差分なし。5 の後 `git -C R worktree list` に複製が残らない | 対象外 | 対象外 | PASS (2026-12-23) |
| AT-16 | AC-20 | 端末 | android | Pixel_9 で No.27 を記録せずに実行でき、記録値を返してケース集を変えない | 1) `seabat-skills:verify-regression android 27 --skip-inventory --no-record` を実行（標準端末 `Pixel_9` AVD。操作スキルは `android-ui-operator`） 2) 実行後に `git -C R status --porcelain` と `git -C R diff -- .claude/testing/regression-test-cases.md` を見る | android-ui-operator で端末を操作して No.27 を実行し、結果と記録値（`PASS (YYYY-MM-DD)` 等と「実行日」の行の値）を返す。`.claude/testing/regression-test-cases.md` に差分がない。テストデータの登録はなく、後始末は不要 | PASS (2026-12-23) | 対象外 | 対象外 |

## 11. 承認の材料

### 設計の承認（1版目。差し替え（設計の承認での決定により修正版に差し替え））

<!-- user-report:design -->
### 要点 リグレッションテストのスキルを seabat-skills へ移し、ramen-note 固有のデータはプロジェクトに残す
- 内容: ramen-note にあるリグレッションテストのスキルを、汎用化して seabat-skills プラグインに移します（新しい名前の案は verify-regression）。テストケース集・画面一覧の場所・影響範囲の求め方の表・再発防止チェックの場所は ramen-note に残し、プロファイル `.claude/feature-workflow.md` に新しく作る「リグレッション」節でスキルに場所を伝えます。テストケース集は、これまでの結果を残したまま `.claude/testing/regression-test-cases.md` に移します。Android/iOS 個別の手順は、端末操作スキルの起動手順にすでに同じ内容があるので、スキル本体から外します
- 理由: 棚卸し → 選定 → 実行 → 記録という手順はプロジェクトに依存しないので、他のプロジェクトでも /feature-workflow のテスト工程で使えるようにします。seabat-skills は公開リポジトリなので、アプリ名やパスは書けません
### AC-1 プラグインの検証が通り、新しいスキルが登録されている
- 条件: seabat-skills の manifest の検証とスキルの検査がすべて成功し、プラグインのスキル一覧に verify-regression が出る
### AC-2 プラグインにプロジェクト固有の記述がない
- 条件: 新しいスキル・スキル一覧の説明・プラグインの説明文に、ramen-note の名前・パス・端末名（Pixel_9、iPhone 17）・操作スキル名・ルールファイル名・テストデータの接頭辞と、adb・xcrun などのプラットフォーム固有のコマンドがない
### AC-3 固有の値をプロファイルから読むと書かれている
- 条件: スキル本文に、テストケース集・画面と機能の情報源・影響範囲の求め方・再発防止チェックはプロファイルの「リグレッション」節から、端末・操作スキル・接頭辞・スクリーンショットの保存先は「プラットフォーム」節から、差分の基準は「ブランチ」節から読むと書かれている
### AC-4 設定がなければ何も変えずに止まる
- 条件: プロファイルがない、またはテストケース集の場所が書かれていないプロジェクトで実行すると、理由とひな形の場所を示して止まり、どのファイルも変えない
### AC-5 影響範囲の表がなくても選定できる
- 条件: 影響範囲の求め方の表がないプロジェクトで選定すると、止まらずに既定の求め方で選び、選定理由にその旨を書く。既定の求め方は、変更ファイルから呼び出し元をたどる、ビルド設定・依存の変更なら全件、テスト・ドキュメントだけの変更なら対象なし
### AC-6 プラットフォームはプロファイルに従う
- 条件: プラットフォームが1つだけのプロジェクトで引数なしで実行すると、そのプラットフォームだけを対象にする。プロファイルにないプラットフォーム名を渡すと、一覧を示して止まる
### AC-7 失敗時の証跡がプロファイルの保存先に残る
- 条件: FAIL したケースの画面を操作スキルで撮り、プロファイルの保存先に「プラットフォーム_番号_日付.png」の名前で保存する。結果欄のリンクはテストケース集からその画像への相対パスになる
### AC-8 呼び方・記録の書式・後始末が今と同じ
- 条件: 引数（選定モード・実行モード・棚卸しの省略・記録しない指定・物理端末）、結果の書式（PASS / FAIL / 環境起因 / SKIP）、実行できなかったケースの結果を上書きしない規則、テストデータの後始末が今のスキルと同じ
### AC-9 プロファイルのひな形と開発フローが新しいスキルに対応している
- 条件: プロファイルのひな形に「リグレッション」節があり、「リグレッション」行の例が新しいスキルとその呼び方になっている。開発フローのスキルに、新しいスキルがリグレッションスキルとの約束事を満たす旨が書かれている
### AC-10 スキル一覧と版が更新され、旧名が残っていない
- 条件: seabat-skills のスキル一覧の文書に新しいスキルの行があり、プラグインの説明文にリグレッションテストが載り、版が未決-6 で決めた値になっている。seabat-skills を旧名 regression-test-runner で検索すると0件
### AC-11 ramen-note のテストケースが中身を保ったまま移っている
- 条件: 旧スキルのフォルダがなくなり、新しい場所のテストケース集に Android 28件・iOS 28件があって、目的・手順・期待・結果・実行日が移動前と同じ（変わるのは冒頭の説明文だけ）
### AC-12 テストケース集の変更履歴がたどれる
- 条件: 新しい場所のファイルの履歴を移動をまたいでたどると、移動前の4つの commit（スキルの追加、iOS の再実行2回、エリア名の空白の修正）が表示される
### AC-13 ramen-note のプロファイルにリグレッションの設定がある
- 条件: プロファイルの「リグレッション」節に、テストケース集の場所、画面一覧と端末操作の手順書の場所、再発防止チェックの場所、今のスキルと同じ内容の影響範囲の求め方の表がある
### AC-14 開発フローからの呼び方が変わっていない
- 条件: プロファイルの「リグレッション」行が新しいスキル名になり、選定・実行の呼び方は今と同じ。スクリーンショットの保存先と、テスト担当が直接更新してよいファイルが新しい場所を指している
### AC-15 スクリーンショットが git に入らない
- 条件: 新しい保存先に置いた画像が git の管理対象外になり、.gitignore に旧パスが残っていない
### AC-16 ramen-note に旧名が残っていない
- 条件: 過去の設計書と本設計書を除き、ramen-note を旧名で検索すると0件。現行の開発フローの設計書と AI 実装ルールのテストケース集への参照が、新しい名前・場所を指している
### AC-17 README が実態と一致している
- 条件: .claude/README.md のスキル表に旧スキルの行がなく、README 更新スキルを実行すると「更新なし」になる
### AC-18 commit 前チェックが新しいプラグインの版を求め、正常に動く
- 条件: pre-commit が求めるプラグインの版が未決-6 で決めた値で、理由のコメントがある。その版のプラグインで commit すると、ルール検査が判定を返す（版やスキル名の不足で止まらない）
### AC-19 ramen-note で影響ケースの選定が動く
- 条件: エリア登録画面のファイルを1行変えた状態で選定モードを実行すると、両プラットフォームの対象に「エリア登録後にノートタブに留まる」No.22 と、その前提のエリア登録 No.1 が入り、選定理由つきで返る。テストケース集の結果は変わらない
### AC-20 ramen-note で端末での実行が動く
- 条件: Android の標準エミュレータで No.27（設定タブの表示）を記録しない指定で実行すると、Android の操作スキルで端末を操作して結果を記録値として返し、テストケース集は変えない
### 未決-1 プラグインでのスキル名
- 決めること: 移したスキルを何という名前にするか
- 選択肢:
  - verify-regression: 受け入れテストの verify-acceptance、ビルド確認の verify-build と並び、seabat-skills の「動詞で始める」規則に合う。呼び名は変わる
  - regression-test-runner のまま: ramen-note での呼び名は変わらないが、命名規則に反する。移行中はローカルの同名スキルと紛らわしい
  - run-regression-tests: 規則には合うが、実行せずに選ぶだけのモードもあるので名前と中身がずれる
  - check-regressions: 規則には合うが、改名中のルール検査スキル（check-project-rule-compliance）と同じ形になり、静的な検査と区別しにくい
- 推奨: verify-regression
- 理由: テスト工程のスキルが verify- で揃い、「受け入れ条件を満たすか」と「デグレがないか」の対が名前から読める
### 未決-2 ramen-note 固有の値をスキルがどう見つけるか
- 決めること: テストケース集の場所・影響範囲の求め方の表などを、スキルにどう伝えるか
- 選択肢:
  - プロファイルに「リグレッション」節を作って書く: 他の汎用スキルと同じ仕組みになる。選定の規則の変更は承認制のまま
  - 決まったフォルダに置き、スキルはそこを読む: プロファイルは変わらないが、置き場所がプラグインに固定され、プロジェクトが選べない
  - テストケース集の冒頭に書く: ファイルは1つで済むが、テスト担当が承認なしに書き換えてよいファイルに選定の規則が入る
- 推奨: プロファイルに「リグレッション」節を作る
- 理由: README 更新スキルなど既存の汎用スキルと同じ形で、選定の規則を勝手に変えられない
### 未決-3 テストケース集の置き場所
- 決めること: テストケース集とスクリーンショットをどこに置くか
- 選択肢:
  - .claude/testing/（regression-test-cases.md と screenshots/）: Claude の運用データとして .claude/ に置ける。受け入れテストの画像も入る名前として中立で、記録の画像リンクは今の形のまま
  - .claude/regression/（test-case.md と screenshots/）: 短いが、受け入れテストの画像も「regression」に入る
  - docs/testing/: 人の目に付きやすいが、設計書の置き場に実行のたびの結果更新が混ざる
  - 今の .claude/skills/regression-test-runner/ に残す: 移動はないが、スキルではないフォルダがスキルの置き場に残る
- 推奨: .claude/testing/
- 理由: README 更新やアプリ向けテストのきっかけに当たらず、受け入れとリグレッションの証跡を1か所にまとめられる
### 未決-4 どこまで一般化するか
- 決めること: 新しいスキルをどの種類のプロジェクトで使えるようにするか
- 選択肢:
  - 画面のあるアプリならプラットフォームを問わない（Android だけ、iOS だけ、Web 等）: 端末・操作・スクリーンショットはプロファイルの操作スキルに任せる。ramen-note の動きは変わらない
  - Android と iOS の両方を持つアプリだけ: 今のスキルにほぼそのまま。それ以外のプロジェクトは自前のスキルが要る
  - 画面のない CLI・ライブラリまで含める: テストケースの形と判定が変わり、今回の範囲を大きく超える
- 推奨: 画面のあるアプリならプラットフォームを問わない
- 理由: Android/iOS 個別の手順は端末操作スキルの手順書に同じ内容があり、外しても困らない。受け入れテストのスキルと同じ範囲になる
### 未決-5 これまでのテスト結果と変更履歴の扱い
- 決めること: テストケース集を移すとき、結果とファイルの履歴をどう扱うか
- 選択肢:
  - 中身を変えずに移すだけの commit にし、説明文は次の commit で直す: 結果も、履歴のたどりやすさも確実に残る
  - 移動と説明文の修正を1つの commit にする: commit は1つ減るが、変更の量しだいで履歴がたどれなくなるおそれがある
  - 結果を「未実施」に戻す: 古い結果で誤解されないが、AI 実装ルールが参照している App Check 障害などの調査記録が消える
- 推奨: 中身を変えずに移すだけの commit にする
- 理由: 調査記録を含む過去の結果をそのまま引き継げる。結果は次の実行で自然に上書きされる
### 未決-6 seabat-skills の版とマージの順序
- 決めること: seabat-skills に未マージのルール検査スキルの改名（2.4.0）があるなかで、本件をどの版にし、どちらを先にマージするか
- 選択肢:
  - 本件を先にマージして 2.4.0 にし、ramen-note も 2.4.0 を求める（改名のブランチは 2.5.0 に上げ直す）: ramen-note はすぐに必要な版を上げられる。代償は改名ブランチの版の書き換え1行
  - 改名を先にマージして本件を 2.5.0 にする: 改名ブランチはそのまま使えるが、ramen-note が 2.5.0 を求めると commit 前チェックが旧名のルール検査を見つけられず、全 commit が止まる。ramen-note 側の改名への追従を先に済ませる必要がある
  - ramen-note の必要な版を 2.3.0 のままにする: 順序を気にしなくてよいが、古いプラグインのマシンでは開発フローのリグレッション工程がスキルを見つけられず、気づきにくい
- 推奨: 本件を先にマージして 2.4.0（seabat-skills のブランチ名は add-verify-regression）
- 理由: 本件は commit 前チェックに関わらないので、先に入れれば ramen-note は改名への追従を待たずに版を上げられる。改名への追従を先に済ませる予定なら、改名を先にする案がよい
<!-- /user-report -->

<!-- user-report:proposal -->
### 提案-1 固有のデータを持つスキルをプラグインに入れるときの基準を seabat-skills の規約に書く
- 対象: seabat-skills の CLAUDE.md（プラグイン側。承認が必要）
- 変更内容: 「このリポジトリに入れないもの」に、手順が汎用でデータだけがプロジェクト固有なら、データをプロジェクトに置き、プロファイルの節で場所を指定させる形にすればプラグインに入れてよい、と書き足す。プラグインにデータの置き場所を固定しないことも書く
- 理由: README 更新スキルとリグレッションスキルの移行で、同じ判断を2回、設計のたびに一から考えています。今の書き方では「固有のデータを使うスキルは入れられない」とも読めるため、次の移行で迷わないよう基準を明文化します
<!-- /user-report -->

1版目への回答: 未決-1 verify-regression / 未決-2 プロファイルに節 / 未決-3 .claude/testing/ / 未決-4 Android と iOS の両方を持つアプリだけ（推奨と異なる） / 未決-5 移すだけの commit / 未決-6 本件を先に 2.4.0 / 提案-1 反映する

### 設計の承認（2版目。承認済み）

<!-- user-report:design -->
### 要点 リグレッションテストのスキルを verify-regression として seabat-skills へ移す（設計の承認での決定を反映した版）
- 内容: ramen-note にあるリグレッションテストのスキルを、Android と iOS の両方を持つアプリ（KMP / CMP）向けに汎用化し、seabat-skills に verify-regression として移します。テストケース集・画面一覧の場所・影響範囲の求め方の表・再発防止チェックの場所は ramen-note に残し、プロファイルに新しく作る「リグレッション」節でスキルに伝えます。テストケース集は、中身を変えない commit で `.claude/testing/regression-test-cases.md` に移し、これまでの結果と変更履歴を残します。seabat-skills は 2.4.0 にして ramen-note より先にマージし、ramen-note の commit 前チェックも 2.4.0 を求めます
- 理由: 手順は Android と iOS の両方を持つアプリであればプロジェクトに依存しないので、他のプロジェクトでも開発フローのテスト工程で使えるようにします。seabat-skills は公開リポジトリなので、アプリ名・パス・端末名は書けません
### AC-1 プラグインの検証が通り、新しいスキルが登録されている
- 条件: seabat-skills の manifest の検証とスキルの検査がすべて成功し、プラグインのスキル一覧に verify-regression が出る
### AC-2 プラグインにプロジェクト固有の値がない（見直し）
- 条件: 新しいスキル・スキル一覧の説明・プラグインの説明文に、ramen-note 固有の値（プロジェクト名・ソースのパス・エミュレータやシミュレータの機種名・操作スキル名・ルールファイル名・テストデータの接頭辞）がない。adb や xcrun simctl など、Android・iOS の標準ツールの一般的な使い方は書いてよい
### AC-3 対象と、固有の値の読み先が書かれている（見直し）
- 条件: スキルの冒頭に、対象が Android と iOS の両方を持つアプリであることが書かれている。テストケース集などはプロファイルの「リグレッション」節から、端末・操作スキル・接頭辞・スクリーンショットの保存先はプロファイルの android / ios の行から、差分の基準は「ブランチ」節から読むと書かれている
### AC-4 設定がなければ何も変えずに止まる
- 条件: プロファイルがない、またはテストケース集の場所が書かれていないプロジェクトで実行すると、理由とひな形の場所を示して止まり、どのファイルも変えない
### AC-5 影響範囲の表がなくても KMP 向けの既定で選定できる（見直し）
- 条件: 影響範囲の求め方の表がないプロジェクトで選定すると、止まらずにスキル既定の KMP 向けの求め方で選び、選定理由にその旨を書く。既定の求め方は、画面・ViewModel・UseCase・Repository・DataSource から使う画面をたどる、DB の変更ならそのデータを扱う全ケース、ナビゲーション・DI の変更なら画面遷移を含むケース、依存・ビルド設定の変更なら全件、テスト・ドキュメントだけなら対象なし。表があればそちらを使う
### AC-6 Android と iOS の両方がなければ止まる（見直し）
- 条件: プロファイルに android と ios の両方の行がなければ、Android と iOS の両方を持つアプリ向けであることを示して止まり、何も変えない。両方あれば、引数なしで両方の全件を対象にする。android / ios 以外のプラットフォーム名や、テストケース集に Android / iOS の表がない場合も止まる
### AC-7 失敗時の証跡がプロファイルの保存先に残る（見直し）
- 条件: FAIL したケースの画面を操作スキルで撮る（撮れなければ Android・iOS の標準ツールで撮る）。プロファイルの保存先に「プラットフォーム_番号_日付.png」で保存し、結果欄のリンクはテストケース集からの相対パスになる
### AC-8 呼び方・記録の書式・後始末が今と同じ
- 条件: 引数（選定モード・実行モード・棚卸しの省略・記録しない指定・物理端末）、結果の書式（PASS / FAIL / 環境起因 / SKIP）、実行できなかったケースの結果を上書きしない規則、Android と iOS で同じシナリオを同じ番号にする規則、テストデータの後始末が今のスキルと同じ
### AC-9 プロファイルのひな形と開発フローが新しいスキルに対応している（見直し）
- 条件: プロファイルのひな形に「リグレッション」節（Android と iOS の両方を持つアプリ向けという注記つき）があり、「リグレッション」行の例が新しいスキルとその呼び方になっている。開発フローのスキルに、Android と iOS の両方を持つアプリでは新しいスキルがリグレッションスキルとの約束事を満たすと書かれている
### AC-10 スキル一覧と版が更新され、旧名が残っていない（見直し）
- 条件: seabat-skills のスキル一覧の文書に新しいスキルの行（対象の明記つき）があり、プラグインの説明文にリグレッションテストが載り、版が 2.4.0 になっている。seabat-skills を旧名で検索すると0件
### AC-11 ramen-note のテストケースが中身を保ったまま移っている
- 条件: 旧スキルのフォルダがなくなり、新しい場所のテストケース集に Android 28件・iOS 28件があって、目的・手順・期待・結果・実行日が移動前と同じ（変わるのは冒頭の説明文だけ）
### AC-12 テストケース集の変更履歴がたどれる
- 条件: 新しい場所のファイルの履歴を移動をまたいでたどると、移動前の4つの commit（スキルの追加、iOS の再実行2回、エリア名の空白の修正）が表示される
### AC-13 ramen-note のプロファイルにリグレッションの設定がある
- 条件: プロファイルの「リグレッション」節に、テストケース集の場所、画面一覧と端末操作の手順書の場所、再発防止チェックの場所、今のスキルと同じ内容の影響範囲の求め方の表がある
### AC-14 開発フローからの呼び方が変わっていない
- 条件: プロファイルの「リグレッション」行が新しいスキル名になり、選定・実行の呼び方は今と同じ。スクリーンショットの保存先と、テスト担当が直接更新してよいファイルが新しい場所を指している
### AC-15 スクリーンショットが git に入らない
- 条件: 新しい保存先に置いた画像が git の管理対象外になり、.gitignore に旧パスが残っていない
### AC-16 ramen-note に旧名が残っていない
- 条件: 過去の設計書と本設計書を除き、ramen-note を旧名で検索すると0件。現行の開発フローの設計書と AI 実装ルールのテストケース集への参照が、新しい名前・場所を指している
### AC-17 README が実態と一致している
- 条件: .claude/README.md のスキル表に旧スキルの行がなく、README 更新スキルを実行すると「更新なし」になる
### AC-18 commit 前チェックが 2.4.0 を求め、正常に動く（版を確定）
- 条件: pre-commit が求めるプラグインの版が 2.4.0 で、理由のコメントがある。seabat-skills の作業ブランチ（2.4.0）の状態で ramen-note の commit をすると、ルール検査が判定を返す（版やスキル名の不足で止まらない）
### AC-19 ramen-note で影響ケースの選定が動く
- 条件: エリア登録画面のファイルを1行変えた状態で選定モードを実行すると、両プラットフォームの対象に「エリア登録後にノートタブに留まる」No.22 と、その前提のエリア登録 No.1 が入り、選定理由つきで返る。テストケース集の結果は変わらない
### AC-20 ramen-note で端末での実行が動く
- 条件: Android の標準エミュレータで No.27（設定タブの表示）を記録しない指定で実行すると、Android の操作スキルで端末を操作して結果を記録値として返し、テストケース集は変えない
### AC-21 固有のデータを持つスキルを入れる基準が seabat-skills の規約にある（追加）
- 条件: seabat-skills の CLAUDE.md に、手順が汎用でデータだけが固有なら、データをプロジェクトに置きプロファイルで場所を指定させる形でプラグインに入れてよいこと、プラグインにデータの置き場所を固定しないことが書かれている。この変更は新しいスキルの追加より前の commit にある
### 未決-1 プラグインでのスキル名
- 決めること: 移したスキルの名前（決定済み）
- 選択肢:
  - verify-regression: テスト工程の verify-acceptance・verify-build と並び、命名規則に合う
- 推奨: 決定: verify-regression（推奨どおり）
- 理由: 「受け入れ条件を満たすか」と「デグレがないか」の対が名前から読める
### 未決-2 固有の値をスキルにどう伝えるか
- 決めること: テストケース集の場所などの伝え方（決定済み）
- 選択肢:
  - プロファイルに「リグレッション」節を作る: 他の汎用スキルと同じ仕組みになり、選定の規則の変更は承認制のまま
- 推奨: 決定: プロファイルに「リグレッション」節を作る（推奨どおり）
- 理由: 選定の規則をテスト担当が承認なしに変えられない
### 未決-3 テストケース集の置き場所
- 決めること: テストケース集とスクリーンショットの場所（決定済み）
- 選択肢:
  - .claude/testing/（regression-test-cases.md と screenshots/）: 受け入れとリグレッションの証跡を1か所にまとめ、記録の画像リンクは今の形のまま使える
- 推奨: 決定: .claude/testing/（推奨どおり）
- 理由: README 更新やアプリ向けテストのきっかけに当たらない
### 未決-4 どこまで一般化するか
- 決めること: 新しいスキルの対象範囲（決定済み。推奨とは異なる）
- 選択肢:
  - Android と iOS の両方を持つアプリだけ: それ以外のプロジェクトでは理由を示して止まる。Android・iOS の標準ツールの使い方はスキルに書ける
- 推奨: 決定: Android と iOS の両方を持つアプリだけ（推奨の「画面のあるアプリならプラットフォームを問わない」とは異なる）
- 理由: ユーザーの決定。これに合わせて AC-2・AC-3・AC-5・AC-6・AC-7・AC-9・AC-10 とスコープ外を見直した。片方のプラットフォームのコードだけが変わったときにそのプラットフォームに絞る選定は、今のスキルにない振る舞いなのでスコープ外
### 未決-5 これまでのテスト結果と変更履歴の扱い
- 決めること: テストケース集の移し方（決定済み）
- 選択肢:
  - 中身を変えずに移すだけの commit にし、説明文は次の commit で直す: 結果も変更履歴も確実に残る
- 推奨: 決定: 中身を変えずに移すだけの commit（推奨どおり）
- 理由: App Check 障害などの調査記録を含む過去の結果を引き継げる
### 未決-6 seabat-skills の版とマージの順序
- 決めること: 版・ブランチ・マージの順序（決定済み）
- 選択肢:
  - 本件を先にマージして 2.4.0（ブランチ add-verify-regression）。ramen-note も 2.4.0 を求める: 改名中のルール検査スキルのブランチは後で 2.5.0 に上げ直す
- 推奨: 決定: 本件を先にマージして 2.4.0（推奨どおり）
- 理由: 本件は commit 前チェックに関わらないので先に入れられる。この端末のプラグインは seabat-skills の作業フォルダを直接読むため、今のように改名中のブランチにあると、ramen-note で人が commit したときにルール検査のスキルが見つからず止まる。そこで設計書に作業手順を書いた。実装の開始時に main から作業ブランチへ切り替え、ramen-note の版を上げる commit は seabat-skills の版を上げた後にし、作業中は改名中のブランチに戻さない
<!-- /user-report -->

<!-- user-report:proposal -->
なし
<!-- /user-report -->

### レビュー 1周目（推奨の指摘の確認）

<!-- user-report:review -->
### R-1 影響範囲の表に当たらない変更で、リグレッションの対象が黙って0件になる
- 区分: 推奨
- 起きること: iOS アプリの Swift（`iosApp/`）、Android の起動まわり（`androidApp/`）、テーマの色（`ui/theme/`）、文字列リソースだけを変えたときに、リグレッションの選定が「対象なし」になります。開発フローはデグレ確認をせずに先へ進みます
- 原因: 選定は「影響範囲の求め方」の表で変更ファイルを画面に結びつけます。表（ramen-note の `.claude/feature-workflow.md` と、表がないときに使うスキル既定の表）には、上のファイルに当たる行がありません。どの行にも当たらないときの扱いも決まっていません。移す前のスキルから同じ状態で、今回は「表をそのまま移す」という受け入れ条件に従っています
- 直すと: 表に当たらないアプリのコードが変わったときは「全件を推奨」となり、選定理由にその旨が出ます。代わりに、そうした変更のたびにリグレッションの件数が増えます
### R-2 プラグインの版 2.4.0 が別の作業ブランチと重なっている
- 区分: 推奨
- 起きること: seabat-skills の改名作業のブランチ（rename-review-rules）も版 2.4.0 を名乗っています。手元のプラグインがそのブランチにあると、commit 前チェックは版を満たすと判定しますが、新しいリグレッションのスキルはありません。また ramen-note を先にマージすると、公開中のプラグイン（2.3.0）では commit が止まります
- 原因: `.githooks/pre-commit` は版の数字と review-rules の有無だけを確かめています。マージの順序（seabat-skills を先に）と、改名ブランチを 2.5.0 に上げ直す予定は、設計書にだけ書かれています
- 直すと: コードは変えず、既知の制約として扱う案です。PR 本文にマージの順序と 2.5.0 への上げ直しを書いておくと、取り違えを防げます
### R-3 .gitignore のコメントが、スクリーンショットの置き場の新しい用途と合っていない
- 区分: 推奨
- 起きること: `.gitignore` のコメントは「リグレッションテストの証跡」の除外と書いたままです。プロファイルでは同じ場所を受け入れテストの証跡にも使うことにしたため、読む人が用途を取り違えるおそれがあります（動作への影響はありません）
- 原因: `.gitignore` の33行目のコメントを直していません
- 直すと: コメントが「リグレッション・受け入れテストの証跡」になり、プロファイルの記述と揃います
<!-- /user-report -->

<!-- user-report:proposal -->
### 提案-1 リグレッションの影響範囲の表に「どれにも当たらないアプリのコード」の行を加える
- 対象: `.claude/feature-workflow.md` の「リグレッション」節の「影響範囲の求め方」の表
- 内容: iOS アプリの Swift、Android の起動まわり、テーマ、文字列リソースなど、今の表のどの行にも当たらないアプリのコードを変えたときは、リグレッションの全件実行を推奨し、選定理由にその旨を書く行を加えます
- 理由: 今はこうした変更で選定が黙って「対象なし」になり、デグレ確認が抜けるためです（R-1）
<!-- /user-report -->

### レビュー 1周目の提案（差し替え: 上の提案ブロックは欄名「変更内容」が欠けていたため、書き直した版）

<!-- user-report:proposal -->
### 提案-1 リグレッションの影響範囲の表に「どれにも当たらないアプリのコード」の行を加える
- 対象: `.claude/feature-workflow.md` の「リグレッション」節の「影響範囲の求め方」の表
- 変更内容: iOS アプリの Swift、Android の起動まわり、テーマ、文字列リソースなど、今の表のどの行にも当たらないアプリのコードを変えたときは、リグレッションの全件実行を推奨し、選定理由にその旨を書く行を加えます
- 理由: 今はこうした変更で選定が黙って「対象なし」になり、デグレ確認が抜けるためです（R-1）
<!-- /user-report -->
