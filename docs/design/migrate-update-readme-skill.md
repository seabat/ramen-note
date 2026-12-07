# readme-updater の seabat-skills への移行（update-readme）と rule-updater の doc-updater への改名 設計ドキュメント

## 1. 目的・背景

- README を実態と同期させる `readme-updater` スキルは ramen-note の `.claude/skills/` にあり、他のプロジェクトでは使えない。
  `update-readme` に改名して seabat-skills プラグインへ移し、どのプロジェクトでも使えるようにする
- ramen-note 固有の値（どの README がどのセクションを管轄するか、何を情報源にするか）はスキル本文から外し、
  プロジェクトのプロファイル（`.claude/feature-workflow.md`）に置く（seabat-skills の「固有値はプロファイルから読む」方針）
- `/feature-workflow` の反映担当 `rule-updater` を `doc-updater` に改名し、README の更新を `update-readme` で行う担当にする。
  「ルール・スキル・README といったドキュメントの更新はこのエージェントが行う」と名前から分かるようにする

## 2. スコープ / スコープ外

### スコープ

**seabat-skills リポジトリ（`/Users/ryouta/Dev/AI/seabat-skills`。起点 `main`（e1e705f、clean）→ ブランチ `migrate-update-readme`（案。未決事項 7））**

- `plugins/seabat-skills/skills/update-readme/SKILL.md` を新設する（readme-updater を汎用化したもの）
- `plugins/seabat-skills/agents/rule-updater.md` を `doc-updater.md` に改名し、README 更新を担わせる
- `feature-workflow` の SKILL.md（参照表・全体の流れ・工程 2・工程 9）と `profile-template.md`（README 節の新設、「README 更新」行の例）を更新する
- `update-rules` の SKILL.md（description の担当名、apply の README 更新の扱い）と `feature-implementer` の README 更新の手順を更新する（未決事項 1 の推奨案の場合）
- `README.md`・`plugin.json`（version）・`marketplace.json`（description）を更新する

**ramen-note（起点 `develop` → ブランチ `feature/migrate-update-readme-skill`）**

- `.claude/skills/readme-updater/` を削除する
- プロファイル `.claude/feature-workflow.md` に「README」節を新設し、「役割とスキル」の README 更新行を `seabat-skills:update-readme` にする
- `.claude/CLAUDE.md`「自動起動するスキル」節、`.claude/settings.json` の PostToolUse Hook の文言を更新する
- `README.md`・`.claude/README.md`・`docs/design/feature-workflow-agents.md` の readme-updater / rule-updater の記述を更新する
- `.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION`（未決事項 6）

### スコープ外

- 過去の作業記録の設計書（`docs/design/move-dev-flow-to-plugin.md`・`docs/design/move-version-increment-to-plugin.md`）にある
  readme-updater / rule-updater の記述の書き換え（当時の記録として残す。前例: move-version-increment-to-plugin のスコープ外）
- PostToolUse Hook・「README 更新」の実行条件に `gradle/libs.versions.toml` を加えること（現状の条件は `.claude/` 配下と
  `build.gradle.kts`。バージョンの唯一の正はカタログだが、条件の拡大は本件の要件ではない。必要なら別途）
- README の構成・文面の見直し（`update-readme` は既存の文体を踏襲して差分だけを直す）
- `update-readme` の期待動作（`docs/expected-behavior/`）の追加、`tests/` への新しい検査の追加
- `update-rules` を単独で使ったとき（`/feature-workflow` の外）に README を更新する仕組み（未決事項 1 の推奨案では
  apply から README 更新を外す。ramen-note では PostToolUse Hook のリマインダで補う）

## 3. 受け入れ条件

リポジトリの区別のため、条件の頭に **[seabat-skills]** / **[ramen-note]** を付ける。AC-6・AC-7・AC-12・AC-13・AC-19 は
未決事項の推奨案を前提にしている（別案が選ばれたら書き換える）。

| ID | 受け入れ条件 | 検証 |
|---|---|---|
| AC-1 | [seabat-skills] `claude plugin validate .`・`claude plugin validate plugins/seabat-skills`・`bash tests/check-skills.sh` がすべて成功し、`claude plugin details seabat-skills@seabat` のスキルに `update-readme`、エージェントに `doc-updater` が列挙され、`rule-updater` は列挙されない | [端末] |
| AC-2 | [seabat-skills] リポジトリ内（`.git` を除く）を `rule-updater` と `readme-updater` で検索すると、該当が0件である | [端末] |
| AC-3 | [seabat-skills] `update-readme` の SKILL.md に特定プロジェクトの名前・ファイル構成（ramen-note、`androidApp/`、`sharedUI/` 等）が書かれておらず、管轄する README・セクション・情報源はプロファイルの「README」節から読むと書かれている | [端末] |
| AC-4 | [seabat-skills] プロファイルに「README」節があるプロジェクトで、情報源の変更（例: スキルを1つ追加）後に `update-readme` を実行すると、管轄セクションのその変更に当たる箇所だけが更新され、管轄外のセクションと README 以外のファイルは変更されない | [端末] |
| AC-5 | [seabat-skills] プロファイルがない、または「README」節がないプロジェクトで `update-readme` を実行すると、理由とプロファイルのテンプレートの場所を示して止まり、どのファイルも変更しない | [端末] |
| AC-6 | [seabat-skills] `update-readme` を `--no-confirm` なしで実行すると、更新案（変更前 → 変更後）を示し、承認されるまで README を編集しない。`--no-confirm` 付きでは確認せずに編集し、変更前 → 変更後を報告する | [端末] |
| AC-7 | [seabat-skills] README が情報源と一致しているとき `update-readme` を実行すると、「更新なし」と報告し、README を変更しない | [端末] |
| AC-8 | [seabat-skills] `profile-template.md` に「README」節（README ごとの管轄セクション・情報源の表と、管轄外の扱い）があり、「役割とスキル」の README 更新行の例が `seabat-skills:update-readme` になっている | [端末] |
| AC-9 | [seabat-skills] `feature-workflow` の SKILL.md の参照表・全体の流れ・工程 2・工程 9 で、反映担当が `seabat-skills:doc-updater` になっている | [端末] |
| AC-10 | [seabat-skills] `doc-updater` に、反映する提案がなく README が情報源とずれている状態で起動すると、プロファイルの「README 更新」スキルで README を更新し、README だけを含む commit を1つ作る（README が一致していれば commit を作らない） | [端末] |
| AC-11 | [seabat-skills] `doc-updater` に承認済みの提案を渡して起動すると、提案の反映の commit と README 更新の commit が別々に作られる。プロファイルに「README 更新」行がなければ README 更新は「未実施（プロファイル未定義）」と報告される | [端末] |
| AC-12 | [seabat-skills] `feature-implementer` の手順と出力形式に README 更新が含まれていない（README の更新は doc-updater が工程 9 で行う） | [端末] |
| AC-13 | [seabat-skills] `plugin.json` の version が 2.1.0 で、`README.md` の収録スキルに `update-readme`、収録エージェントに `doc-updater` が載っている | [端末] |
| AC-14 | [ramen-note] `.claude/skills/readme-updater/` が存在せず、ramen-note のセッションのスキル一覧に `readme-updater` が出ない | [端末] |
| AC-15 | [ramen-note] プロファイルの「役割とスキル」の README 更新行が `seabat-skills:update-readme` で、「README」節に `README.md` と `.claude/README.md` の管轄セクション・情報源と、管轄外のセクション（概要・スクリーンショット等）が書かれている | [端末] |
| AC-16 | [ramen-note] 過去の作業記録の設計書2つ（2. スコープ外）と本設計書を除くリポジトリ内を `readme-updater` と `rule-updater` で検索すると、該当が0件である | [端末] |
| AC-17 | [ramen-note] Claude Code でプロファイル（`.claude/feature-workflow.md`）の「README 更新のきっかけ」節の「パス」行に当たるリポジトリ内のファイルを編集すると `seabat-skills:update-readme` での README 更新を促すリマインダが表示され、当たらないファイル・リポジトリ外のファイルの編集では表示されない（表示される例: `.claude/rules/*.md`・`.claude/settings.json`・`.githooks/pre-commit`・`gradle.properties`・`app/build.gradle.kts`。表示されない例: `.claude/skills/regression-test-runner/test-case.md`・`.claude/README.md`・`src/a.kt`・リポジトリ外の `.claude/` 配下）。`.claude/settings.json` は JSON として読める | [端末] |
| AC-18 | [ramen-note] seabat-skills 2.1.0 を導入した状態で `seabat-skills:update-readme` を実行すると、`README.md`・`.claude/README.md` について「更新なし」と報告される（移行後の README が実態と一致し、移行前の readme-updater と同じ範囲を管轄している） | [端末] |
| AC-19 | [ramen-note] `.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION` が 2.1.0 で、その理由のコメント行がある | [端末] |
| AC-20 | [ramen-note] `README.md` の「AI 支援開発」章と `.claude/README.md` のエージェント表に `seabat-skills:doc-updater`（README 更新を含む役割）が載り、`.claude/README.md` のプラグインのスキル表に `seabat-skills:update-readme` が載っている。ローカルのスキル表には readme-updater がない | [端末] |

## 4. 変更方針

### 4.1 seabat-skills: update-readme スキル（新設）

readme-updater の手順の骨格を残し、プロジェクト固有の値をプロファイルへ出す。

- frontmatter
  - `name: update-readme`（動詞始まり。seabat-skills CLAUDE.md の命名規則）
  - `description`: 起動条件を含め短く書く（常駐トークンのため）。例: 「プロジェクトの README を実態と同期させる。プロファイルの『README』節に定義された
    README ごとの管轄セクションと情報源を読み、ずれている箇所だけを直す。情報源（スキル・設定・ビルドファイル等）を変えたとき、
    `seabat-skills:doc-updater` から呼ばれたとき、README の更新を依頼されたときに使う。」
  - `allowed-tools: Read, Glob, Grep, Edit`（readme-updater の Read, Glob, Edit に、情報源の検索用の Grep を加える）
- 引数: `--no-confirm`（呼び出し元で承認済みのとき確認を省く。doc-updater 用。サブエージェントはユーザーに質問できないため）
  - 一般知識: readme-updater は「すぐに更新して」等の依頼文で確認を省いていたが、エージェントから呼ぶ場合は引数で明示したほうが確実
- 手順
  1. プロファイル `.claude/feature-workflow.md` の「README」節を読む。プロファイルまたは節がなければ、理由と
     `seabat-skills:feature-workflow` 同梱のテンプレート（`profile-template.md`）の場所を示して止まる（ハーネス設計: 想定外では理由を示して止まる。
     管轄を推測すると管轄外のセクションを書き換えるおそれがあるため、推定はしない）
  2. 節の表の README と情報源を読む
  3. 管轄セクションだけを情報源と照合し、ずれている箇所を列挙する。なければ「更新なし」と報告して終わる
  4. `--no-confirm` がなければ更新案（変更前 → 変更後）を示して承認を得る
  5. Edit で更新し、変更前 → 変更後を報告する
- 本文に残す汎用の判断基準: 管轄外のセクションは触らない / 既存の文体・表の形式を踏襲し、大幅に書き直さない /
  スキル・エージェント・Hooks 等の説明は情報源（SKILL.md の冒頭、設定ファイル）から要約する
- 本文から外してプロファイルに移すもの: README のファイル名と管轄セクション、情報源のパス、表の書式の細則
  （`/skill-name` 形式など）、管轄外セクションの列挙、「プラグインに移したものはローカルの表に戻さない」等の固有の注意

### 4.2 seabat-skills: プロファイルの「README」節（profile-template.md）

「役割とスキル」の前に次の節を加える。README 更新行の例を `seabat-skills:update-readme` にする。

```markdown
## README

`seabat-skills:update-readme` が読む。README ごとに、管轄するセクションと情報源を書く。表にないセクションは更新しない。

| README | 管轄するセクション | 情報源 |
|---|---|---|
| <例: `README.md`> | <例: 「技術スタック」「開発環境」> | <例: 依存の定義ファイル、ビルド設定> |

- <書式の細則・固有の注意があれば箇条書きで書く>
```

### 4.3 seabat-skills: rule-updater → doc-updater（未決事項 1・2・4 の推奨案で記述）

- `git mv agents/rule-updater.md agents/doc-updater.md`。frontmatter の `name: doc-updater`（役割を表す名詞。命名規則）、
  description を「承認済みのルール・スキル・エージェント定義の更新提案の反映と、README の更新を行い、実装とは別の commit にする
  ドキュメント更新担当」の趣旨に書き換える。model（sonnet）・tools は変えない
- 入力: 承認された提案の一覧（なしでもよい）、比較基準ブランチ、README 更新の要否（工程 2 は「しない」、工程 9 は「する」）
- 進め方
  1. 提案があれば `seabat-skills:update-rules apply` で反映する（反映 → ルール再検査 → 別 commit）
  2. README 更新を「する」場合、プロファイルの「役割とスキル」の「README 更新」スキルを `--no-confirm` で呼ぶ。
     行がなければ「未実施（プロファイル未定義）」。更新があれば `seabat-skills:commit-changes` で別 commit にする（目的: README の更新）
     （プロファイルの「commit」節の環境変数を `--env` で渡す）
- 書き込みの制限: 「承認された提案の対象ファイルと README 更新スキルが更新する README だけ」は維持
- 出力: update-rules apply の出力形式に、README 更新の結果（実施 / 更新なし / 未実施）と README の commit を加える

### 4.4 seabat-skills: README 更新の担当を doc-updater に集約（未決事項 1 の推奨案）

- `feature-workflow` SKILL.md
  - 参照表の「ルール・スキル更新の反映」を「ルール・スキル・README の更新」/ `seabat-skills:doc-updater` にする
  - 全体の流れ 9 を「ルール・スキル・README の更新: seabat-skills:doc-updater（別 commit）」にする
  - 工程 2-3: 反映を `seabat-skills:doc-updater` に任せる（README 更新は「しない」と渡す）
  - 工程 9: 選ばれた提案がなくても、プロファイルに「README 更新」行があれば `seabat-skills:doc-updater` を起動する
    （渡すもの: 選ばれた提案の一覧、起点ブランチ、README 更新「する」）。README の更新はブランチの最終状態に対して1回だけ行う
- `feature-implementer`: 手順 4（README 更新）と出力の「README 更新」行を削除する
- `update-rules`: description の「rule-updater エージェント」を「doc-updater エージェント」に、引数表の apply の説明を
  `seabat-skills:doc-updater` に変える。apply の手順 4（README 更新）を削除し、出力形式の「README 更新」行も削除する
  （README 更新は doc-updater が行うため）

### 4.5 seabat-skills: README・版

- `README.md`: 収録スキル表に `update-readme`（前提: feature-workflow のプロファイルの「README」節）を加え、収録エージェント表の
  `rule-updater` を `doc-updater`（承認されたルール・スキルの更新提案の反映と README の更新を行い、別 commit にする）にする
- `plugin.json` の version を 2.1.0 に上げ（未決事項 5）、`plugin.json`・`marketplace.json` の description に「README 更新」を加える

### 4.6 ramen-note: readme-updater の削除とプロファイル

- `.claude/skills/readme-updater/` を削除する
- プロファイル `.claude/feature-workflow.md`
  - 「役割とスキル」の README 更新行: スキルを `seabat-skills:update-readme` にする（実行条件「`.claude/` 配下または `build.gradle.kts` を変更したとき」は変えない）
  - 「README」節を新設し、readme-updater の固有部分を移す

    | README | 管轄するセクション | 情報源 |
    |---|---|---|
    | `README.md` | 「技術スタック」「開発環境」「AI 支援開発」 | `gradle/libs.versions.toml`・`androidApp/build.gradle.kts`（バージョン・SDK）、`.claude/feature-workflow.md`・セッションに読み込まれた seabat-skills のエージェント（エージェント一覧・使い方） |
    | `.claude/README.md` | 「プロジェクト設定（CLAUDE.md）」「スキル（Skills）」「サブエージェント（Agents）」「seabat-skills プラグインのスキル・エージェント」「Hooks」 | `.claude/CLAUDE.md`、`.claude/skills/*/SKILL.md`、`.claude/feature-workflow.md`・セッションに読み込まれた seabat-skills のスキル・エージェント、`.claude/settings.json` の `hooks` |

    - 管轄外（変更しない）: `README.md` の「概要」「スクリーンショット」「ダウンロード」「主な機能」「プロジェクト構造」「セットアップ」「ライセンス」「参考リンク」、`.claude/README.md` の「review-rules の判定基準」以外の補足（UI 操作系スキルの前提条件 等）は既存の記述を保つ
      （実装時に readme-updater の管轄外の列挙と現行 README の見出しを突き合わせ、readme-updater と同じ範囲になるよう確定する。AC-18）
    - 書式: スキル表は `/skill-name` 形式（プラグインは `seabat-skills:<name>`）、Hooks 表は「タイミング | 処理」で、コマンドを日本語の説明にする
    - プラグインに移したスキル・エージェントは `.claude/README.md` のプラグイン節に書き、ローカルの表に戻さない（ramen-note に `.claude/agents/` はない）
    - 「AI 支援開発」章は「何ができるか（1文）・エージェントの一覧（名前と役割）・コマンドの例・詳細へのリンク」だけを書き、運用の詳細は `.claude/README.md` に書く
  - 冒頭の「汎用スキル（…）」の列挙に `update-readme` を加える
  - 根拠: readme-updater は情報源に `androidApp/build.gradle.kts` だけを挙げていたが、バージョンの唯一の正は `gradle/libs.versions.toml`（`.claude/rules/dependencies.md`）なので情報源に加える

### 4.7 ramen-note: CLAUDE.md・Hook・ドキュメント

- `.claude/CLAUDE.md`「自動起動するスキル」: `readme-updater` スキル → `seabat-skills:update-readme` スキル。
  「/feature-workflow の中では工程 9 の `seabat-skills:doc-updater` が行う」旨を添える（未決事項 3）
- `.claude/settings.json` の PostToolUse Hook: 判定条件は変えず、メッセージを
  「変更ファイル: ${FP} は README に影響しうる変更です。seabat-skills:update-readme スキルで README を最新化してください（/feature-workflow の中では工程 9 の seabat-skills:doc-updater が行うため不要です）。」にする（未決事項 3）。
  実装担当がこのリマインダに従って README を更新し、doc-updater と二重に更新することを避けるため
- `.claude/README.md`: ローカルのスキル表から `/readme-updater` 行を削除、プラグインのスキル表に `seabat-skills:update-readme` を追加、
  エージェント表の `seabat-skills:rule-updater` 行を `seabat-skills:doc-updater` に置き換え、Hooks 表の PostToolUse 行の文言を変える
- `README.md`「AI 支援開発」章のエージェント表: `seabat-skills:rule-updater` → `seabat-skills:doc-updater`（「承認されたルール・スキルの更新と README の更新を行う」）
- `docs/design/feature-workflow-agents.md`（現行の設計書）: 構成図（`rule-updater.md` → `doc-updater.md`、プラグインの skills に `update-readme/`、ramen-note の skills から `readme-updater/` を削除）、
  処理の流れ（工程 2・9）、エージェント表（feature-implementer の使うスキルから README 更新を外す、rule-updater 行）、スキル表（update-rules の利用者）、
  プロファイルの節の表（README 節の追加）、「README 更新は、変更した担当が行う」の段落を doc-updater に集約した内容に改める
- `.githooks/pre-commit`: `REQUIRED_PLUGIN_VERSION=2.1.0` とし、コメントに「2.1.0: README 更新の seabat-skills:update-readme を前提にするため」を加える（未決事項 6）

### 4.8 commit の分け方（目的だけを示す。形式は commit-changes が各リポジトリの規則・前例から決める）

seabat-skills（作業ツリー `/Users/ryouta/Dev/AI/seabat-skills` で commit-changes を使う）:
1. 目的: update-readme スキルの追加（SKILL.md、profile-template の README 節と README 更新行の例）
2. 目的: rule-updater を doc-updater に改名し、README 更新を doc-updater に集約する（agents、feature-workflow、update-rules、feature-implementer）
3. 目的: README・版（2.1.0）の更新

ramen-note（`--env FEATURE_WORKFLOW_SKIP_RULES_REVIEW=1`）:
1. 目的: 設計書の追加（工程 2）
2. 目的: readme-updater を削除し、プロファイルを update-readme に切り替える
3. 目的: CLAUDE.md と PostToolUse Hook の案内を update-readme・doc-updater に合わせる
4. 目的: README・.claude/README・feature-workflow の設計書を doc-updater・update-readme に合わせる
5. 目的: pre-commit が必要とするプラグインの版を 2.1.0 に上げる

### 4.9 作業前・作業中の注意

- seabat-skills の起点 `main` は origin と揃っていることを確かめてからブランチを切る（前例: move-version-increment-to-plugin 4.8）
- seabat-skills の clone はマーケットプレースとして登録されており、作業ツリーの内容がそのまま Claude Code に読み込まれる。
  ただしスキル・エージェントの一覧はセッション開始時に読み込まれるため、**この /feature-workflow のセッションでは doc-updater・update-readme は
  使えず、工程 9 は旧 `rule-updater` の定義（セッション開始時の内容）で動く**可能性がある。実ファイルが消えて起動できない場合は、
  進行役が理由を示して反映を手作業またはセッション再起動後に行う（結果の承認で伝える）
- 本件のブランチ内の README 類の更新は、実装担当が変更予定ファイルとして直接編集する（update-readme はまだ読み込まれていないため）。
  AC-18 の確認は、新しいセッションで行う

## 5. 変更予定ファイル

### seabat-skills

| 区分 | ファイル |
|---|---|
| 新規 | `plugins/seabat-skills/skills/update-readme/SKILL.md` |
| 改名・変更 | `plugins/seabat-skills/agents/rule-updater.md` → `plugins/seabat-skills/agents/doc-updater.md` |
| 変更 | `plugins/seabat-skills/skills/feature-workflow/SKILL.md`、`plugins/seabat-skills/skills/feature-workflow/profile-template.md`、`plugins/seabat-skills/skills/update-rules/SKILL.md`、`plugins/seabat-skills/agents/feature-implementer.md`、`plugins/seabat-skills/.claude-plugin/plugin.json`、`.claude-plugin/marketplace.json`、`README.md` |
| 新規（結果の承認の推奨指摘への対応） | `plugins/seabat-skills/skills/feature-workflow/scripts/detect-readme-change.sh`、`tests/check-detect-readme-change.sh` |
| 変更（結果の承認の推奨指摘への対応） | `plugins/seabat-skills/agents/feature-designer.md`・`code-reviewer.md`・`tester.md`、`plugins/seabat-skills/skills/feature-workflow/scripts/check-user-report.sh`、`tests/check-user-report.sh`、`plugins/seabat-skills/skills/write-design-doc/SKILL.md`、`plugins/seabat-skills/skills/update-readme/SKILL.md`、`.github/workflows/validate.yml`、`CLAUDE.md` |

### ramen-note

| 区分 | ファイル |
|---|---|
| 削除 | `.claude/skills/readme-updater/SKILL.md` |
| 変更 | `.claude/feature-workflow.md`、`.claude/CLAUDE.md`、`.claude/settings.json`、`.claude/README.md`、`README.md`、`docs/design/feature-workflow-agents.md`、`.githooks/pre-commit` |
| 新規 | `docs/design/migrate-update-readme-skill.md`（本書） |

## 6. 適用するルール

| 判断 | 根拠 |
|---|---|
| スキル名 `update-readme`（動詞始まり）、エージェント名 `doc-updater`（役割の名詞）、name とファイル名・ディレクトリ名を一致させる | seabat-skills `CLAUDE.md`「ファイル名・frontmatter」「サブエージェントの frontmatter」 |
| スキル・エージェントからの呼び出しは `seabat-skills:<name>` で書く | seabat-skills `CLAUDE.md`「プラグイン内の相互参照」 |
| update-readme の本文・profile-template の例に ramen-note の名前・構成を書かない | seabat-skills `CLAUDE.md`「公開リポジトリとして書いてはならないもの」「このリポジトリに入れないもの」 |
| README 節がなければ推測せず理由を示して止まる。本文は骨格と判断基準だけにする | seabat-skills `CLAUDE.md`「スキルの設計方針（ハーネス設計）」、ramen-note `.claude/CLAUDE.md`「スキルの設計方針」 |
| description を短くする | seabat-skills `CLAUDE.md`（description は常駐トークン） |
| commit の形式を本文・設計に固定せず、目的だけを書く | seabat-skills `CLAUDE.md`「commit の形式をスキル本文に固定しない」、ramen-note `.claude/rules/commit.md` |
| 変更後に validate・check-skills・plugin details で検証し、plugin.json の version を上げる | seabat-skills `CLAUDE.md`「スキル追加・修正の手順」 |
| 固有値はプロファイルに置き、見出しを変えない（新設の節を追加する） | ramen-note `.claude/feature-workflow.md` 冒頭、seabat-skills の方針 |
| README 更新の情報源に `gradle/libs.versions.toml` を含める | `.claude/rules/dependencies.md`（バージョンの唯一の正） |
| ramen-note の `.claude/` を変えたら README を更新する | ramen-note `.claude/CLAUDE.md`「自動起動するスキル」（本件では README 類を変更予定ファイルとして直接直す） |
| `settings.json` の編集で機密情報を扱わない | `.claude/rules/secrets.md`（SEC-1〜3。本件の変更は該当なし） |
| REQUIRED_PLUGIN_VERSION を「このリポジトリが使うスキルを含む版」にする | 前例: move-version-increment-to-plugin 4.6（1.5.0）、2.0.0 のコメント |
| README 更新を工程 9 に1回だけ集約する、確認省略を引数で明示する | 一般知識（同じ更新の二重実行の回避、サブエージェントは質問できないため指定を明示する） |

ルール検査（`seabat-skills:review-rules`）の対象になるコード・Kotlin の変更はない（`.claude/rules/` の判定基準の対象ファイルに当たる変更は
`settings.json` の SEC-3 確認程度）。

## 7. 影響範囲・デグレ懸念

- `/feature-workflow` の工程 2・3・9（seabat-skills を使う全プロジェクト）: 反映担当の名前が変わり、README 更新が実装担当から doc-updater に移る。
  プロファイルの「README 更新」行が自前のスキルを指しているプロジェクトは、そのまま doc-updater から呼ばれる（`--no-confirm` を
  解釈しないスキルでは確認を求めて止まる可能性がある → 既知の制約として README に書く）
- `update-rules apply` を単独で使った場合に README が更新されなくなる（未決事項 1 の推奨案）
- ramen-note の PostToolUse Hook: 文言のみ変更。条件式・JSON の壊れに注意（AC-17）
- ramen-note の pre-commit: `REQUIRED_PLUGIN_VERSION` を上げると、seabat-skills 2.1.0 未満のマシンでは、レビューが判定を返さなかったときに
  更新案内で中止する（seabat-skills の PR を先にマージしておく必要がある。未決事項 7）
- 現行 README の内容が update-readme（新しい管轄定義）で書き換えられないこと（AC-18）。readme-updater が管轄していた範囲と
  プロファイルの README 節の範囲がずれると、管轄外の節を書き換える・必要な節を更新しなくなる
- アプリのコード（`sharedLogic/` 等）の変更はないため、単体テスト・リグレッションテストは feature-workflow の判定で省かれる見込み

## 8. 未決事項

1. **README 更新の担当をどう分けるか**
   - A（推奨）: doc-updater に集約する。実装担当（feature-implementer）と update-rules apply から README 更新を外し、工程 9 で doc-updater を
     （提案がなくても「README 更新」行があれば）起動して、ブランチの最終状態に対して1回だけ README を更新する。工程 2 では README を更新しない
   - B: 名前の変更と呼び出し先の変更だけ。実装担当（実装時）と doc-updater（反映時）の両方が今どおり README を更新する
   - 推奨理由: 要件の「doc-updater のなかで update-readme を実行」と名前の意味に合う。B では差戻しのたびに実装担当が README を直し、
     doc-updater もまた直すため二重になり、README の commit が実装の commit に混ざる。A の代償は、工程 9 で毎回（sonnet の）エージェントを1体起動することと、
     update-rules を単独で使ったときに README が更新されないこと（ramen-note では Hook のリマインダで補える）
2. **doc-updater から update-readme をどう呼ぶか**
   - A（推奨）: 今どおりプロファイルの「役割とスキル」の「README 更新」行を経由する（ramen-note は `seabat-skills:update-readme` を設定）
   - B: doc-updater の本文に `seabat-skills:update-readme` を直接書く
   - 推奨理由: 実行条件（ramen-note では `.claude/` 配下・`build.gradle.kts`）はプロジェクト固有で、プロファイルに残す必要がある。
     自前の README スキルを持つプロジェクトも使い続けられる。B は README 節を持たないプロジェクトで毎回「止まる」報告になる
3. **ramen-note の PostToolUse Hook の扱い**
   - A（推奨）: 条件はそのままにして文言を `seabat-skills:update-readme` に変え、「/feature-workflow の中では doc-updater が行うため不要」を添える
   - B: Hook をプラグイン（`hooks/hooks.json`）に移す
   - C: Hook を削除する（README 更新は /feature-workflow の doc-updater と手動依頼だけにする）
   - 推奨理由: /feature-workflow の外での手作業の編集にもリマインダが効く。B は判定条件（`.claude/`・`build.gradle.kts`）がプロジェクト固有で、
     プラグインを入れた全プロジェクトに働いてしまう。添え書きは、実装担当がリマインダに従って README を直し doc-updater と二重になるのを防ぐため
4. **旧名（rule-updater・readme-updater）を残すか**
   - A（推奨）: 両方とも完全に削除し、別名・互換のファイルを残さない
   - B: `agents/rule-updater.md` を残し、doc-updater を使うよう案内する内容にする（readme-updater も同様に案内だけ残す）
   - 推奨理由: rule-updater を呼ぶのはプラグイン内の feature-workflow だけで、利用者のプロファイルはエージェント名を参照していない。
     readme-updater は ramen-note のローカルスキルで、参照箇所は本件で同時に直す。B は使われない定義が残り、description が常駐トークンを消費する
5. **seabat-skills の版**
   - A（推奨）: 2.1.0（マイナー）
   - B: 3.0.0（メジャー）
   - 推奨理由: スキルの追加と、プラグイン内部からしか呼ばれないエージェントの改名で、利用者のプロファイル・呼び出し名の変更は要らない
     （README 節は update-readme を使うプロジェクトだけが追加すればよい）。2.0.0 をメジャーにしたのは利用者の設定・呼び出し名が変わったため。
     ただし「README 更新が実装担当から doc-updater に移る」挙動の変化はあるため、README に記載する
6. **ramen-note の `.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION`**
   - A（推奨）: 2.1.0 に上げ、理由のコメントを足す
   - B: 2.0.0 のまま（pre-commit が使う review-rules は変わらないため）
   - 推奨理由: 前例（1.5.0・2.0.0）では「このリポジトリが使うスキルを含む版」に上げており、ramen-note はプロファイルで update-readme を前提にする。
     古い版のまま /feature-workflow を使うと工程 9 で README 更新スキルが見つからない。B の利点は、update-readme を使わない commit が
     古い版のマシンでも中止されないこと
7. **seabat-skills のブランチ名とマージの順序**
   - A（推奨）: seabat-skills はブランチ `migrate-update-readme`（前例 `rename-skills-verb-first`・`version-increment` に合わせ `feature/` を付けない）で作業し、
     seabat-skills の PR を先にマージしてから ramen-note の PR をマージする
   - B: ramen-note と同じ `feature/migrate-update-readme-skill` にする
   - 推奨理由: seabat-skills には Git Flow（develop）がなく、main 向けの短いブランチ名が前例。ramen-note は 2.1.0 の update-readme・REQUIRED_PLUGIN_VERSION を
     前提にするため、プラグインを先に main に入れる必要がある（前例: move-dev-flow-to-plugin 未決事項 2）

## 9. ルール・スキル更新の提案

本件の変更そのもの（プロファイルの README 節の新設・README 更新行の変更）は変更方針に含めたため、提案は次の1件。

| # | 対象ファイル | 区分 | 変更案 | 根拠 |
|---|---|---|---|---|
| 1 | /Users/ryouta/Dev/AI/seabat-skills/CLAUDE.md | 承認要（プラグイン側） | 「サブエージェント（`agents/`）の frontmatter」節に「エージェント・スキルを改名したら、プラグイン内の参照（feature-workflow の参照表・他のスキルの description・README）と、利用者の README の記述が古くなる。`grep -rn '<旧名>'` で残りがないことを確かめる」を追記する | 2.0.0 と本件で改名が続き、参照の残りを grep で確認する手順が毎回設計書に書かれている（AC-2・AC-16）。本件の変更に含めてよいか、承認で判断してほしい |

## 10. 受け入れテスト

アプリのコードの変更がなく端末を使わないため、すべてローカル（`コマンド` / `claude -p`）で確かめる。`S` = `/Users/ryouta/Dev/AI/seabat-skills`（ブランチ `migrate-update-readme`）、`R` = `/Users/ryouta/Dev/KMP/ramen-note`（ブランチ `feature/migrate-update-readme-skill`）。
`claude -p` のケースは、リポジトリを一時ディレクトリに複製して実行し（作業ツリーを汚さない）、`--plugin-dir $S/plugins/seabat-skills` で変更後のプラグインを読み、必要なツールを `--allowedTools` で許可する。AC-18 は新しいセッション（`claude -p`）で確かめる（4.9）。
単体テストは省いた（アプリのコードの変更なし）ため、`[単体]` の受け入れ条件はない。

| No. | AC | 確かめ方 | 対象 | 目的 | 手順 | 期待 | android | ios | ローカル |
|---|---|---|---|---|---|---|---|---|---|
| AT-1 | AC-1 | コマンド | ローカル | プラグインの検証が通り、スキル・エージェント名が反映されている | 1) `cd $S` で `claude plugin validate .` と `claude plugin validate plugins/seabat-skills` と `bash tests/check-skills.sh` を実行 2) `claude plugin details seabat-skills@seabat` を実行し、`update-readme` と `doc-updater` と `rule-updater` を grep | 1) の3つがすべて終了コード 0 2) `update-readme`・`doc-updater` が列挙され、`rule-updater` は出ない | 対象外 | 対象外 | PASS (2026-12-07) |
| AT-2 | AC-2 | コマンド | ローカル | seabat-skills に旧名が残っていない | `cd $S && grep -rnE 'rule-updater\|readme-updater' . --exclude-dir=.git` | 出力なし（該当0件、grep の終了コード 1） | 対象外 | 対象外 | PASS (2026-12-07) |
| AT-3 | AC-3 | コマンド | ローカル | update-readme が汎用で、固有値をプロファイルから読む | 1) `grep -nEi 'ramen-note\|androidApp\|sharedUI' $S/plugins/seabat-skills/skills/update-readme/SKILL.md` 2) 同ファイルで `grep -n 'README' ` のうち「プロファイル」と「README」節に触れる行を確認 | 1) 該当0件 2) 管轄する README・セクション・情報源をプロファイルの「README」節から読むという記述がある | 対象外 | 対象外 | PASS (2026-12-07) |
| AT-4 | AC-8 | コマンド | ローカル | profile-template に README 節と更新行の例がある | `grep -n '^## README' $S/plugins/seabat-skills/skills/feature-workflow/profile-template.md`、同ファイルで `grep -n 'update-readme'` と管轄外の扱いの記述を確認 | 「README」節（README・管轄セクション・情報源の表、管轄外の扱い）があり、「役割とスキル」の README 更新行の例が `seabat-skills:update-readme` | 対象外 | 対象外 | PASS (2026-12-07) |
| AT-5 | AC-9 | コマンド | ローカル | feature-workflow の反映担当が doc-updater | `grep -n 'doc-updater' $S/plugins/seabat-skills/skills/feature-workflow/SKILL.md` で参照表・全体の流れ・工程 2・工程 9 の各記述を確認し、`grep -n 'rule-updater'` も実行 | 4か所すべてに `seabat-skills:doc-updater` があり、`rule-updater` は0件 | 対象外 | 対象外 | PASS (2026-12-07) |
| AT-6 | AC-12 | コマンド | ローカル | feature-implementer に README 更新が含まれない | `grep -nEi 'README\|readme' $S/plugins/seabat-skills/agents/feature-implementer.md` | 手順・出力形式に README を更新する記述がない（あっても「doc-updater が工程 9 で行う」旨の説明のみ） | 対象外 | 対象外 | PASS (2026-12-07) |
| AT-7 | AC-13 | コマンド | ローカル | 版と README の収録が更新されている | 1) `jq -r .version $S/plugins/seabat-skills/.claude-plugin/plugin.json`（パスが違えば `find $S -name plugin.json -not -path '*/.git/*'` で探す） 2) `grep -n 'update-readme\|doc-updater' $S/README.md` | 1) `2.1.0` 2) 収録スキルに `update-readme`、収録エージェントに `doc-updater` が載っている | 対象外 | 対象外 | PASS (2026-12-07) |
| AT-8 | AC-14 | コマンド | ローカル | readme-updater が削除されている | 1) `test ! -e $R/.claude/skills/readme-updater && echo ok` 2) `claude -p --plugin-dir $S/plugins/seabat-skills` を `$R` の複製で起動し「利用できるスキル名を列挙して」と依頼、または `$R/.claude/skills/` の一覧を確認 | 1) `ok` 2) スキル一覧に `readme-updater` が出ない | 対象外 | 対象外 | PASS (2026-12-07) |
| AT-9 | AC-15 | コマンド | ローカル | プロファイルの README 更新行と README 節 | `grep -n 'update-readme' $R/.claude/feature-workflow.md`、「## README」節の表と管轄外の列挙を確認 | README 更新行が `seabat-skills:update-readme`。「README」節に `README.md`・`.claude/README.md` の管轄セクション・情報源があり、管轄外（概要・スクリーンショット等）が書かれている | 対象外 | 対象外 | PASS (2026-12-07) |
| AT-10 | AC-16 | コマンド | ローカル | ramen-note に旧名が残っていない | `cd $R && grep -rnE 'readme-updater\|rule-updater' . --exclude-dir=.git --exclude-dir=build --exclude=migrate-update-readme-skill.md --exclude=move-dev-flow-to-plugin.md --exclude=move-version-increment-to-plugin.md` | 出力なし（該当0件） | 対象外 | 対象外 | PASS (2026-12-07) |
| AT-11 | AC-17 | コマンド | ローカル | PostToolUse Hook が、プロファイルの「README 更新のきっかけ」節の「パス」行に当たるリポジトリ内のファイルでだけリマインダを出し、JSON が正しい | 1) `jq . $R/.claude/settings.json` 2) `.hooks.PostToolUse[0].hooks[0].command` を jq で取り出し、環境変数 `CLAUDE_PROJECT_DIR=$R`（リポジトリのルート）を付けて、`{"tool_input":{"file_path":"<パス>"}}` を標準入力に渡して `bash -c` で実行する。<パス>は、当たる例として `$R/.claude/rules/commit.md`・`$R/.claude/settings.json`・`$R/.githooks/pre-commit`・`$R/gradle.properties`・`$R/app/build.gradle.kts`、当たらない例として `$R/.claude/skills/regression-test-runner/test-case.md`・`$R/.claude/README.md`・`$R/src/a.kt`・リポジトリ外の `/x/.claude/rules/commit.md` | 1) JSON として読める 2) 当たる5例では `seabat-skills:update-readme` を促す `additionalContext`（出力全体が JSON として読める）を出力し、当たらない4例（リポジトリ内の3例とリポジトリ外の1例）では何も出力しない | 対象外 | 対象外 | PASS (2026-12-07) |
| AT-12 | AC-19 | コマンド | ローカル | pre-commit の必要版 | `grep -n 'REQUIRED_PLUGIN_VERSION=' $R/.githooks/pre-commit` と、その直前のコメント行を確認 | `REQUIRED_PLUGIN_VERSION=2.1.0` で、2.1.0 を必要とする理由のコメント行がある | 対象外 | 対象外 | PASS (2026-12-07) |
| AT-13 | AC-20 | コマンド | ローカル | ramen-note の README のエージェント・スキルの記載 | `grep -n 'doc-updater' $R/README.md $R/.claude/README.md`、`grep -n 'update-readme' $R/.claude/README.md`、`grep -n 'readme-updater' $R/.claude/README.md` | `README.md` の「AI 支援開発」章と `.claude/README.md` のエージェント表に `doc-updater`（README 更新を含む役割）、`.claude/README.md` のプラグインのスキル表に `update-readme` があり、ローカルのスキル表に readme-updater はない | 対象外 | 対象外 | PASS (2026-12-07) |
| AT-14 | AC-5 | claude -p | ローカル | プロファイルがないと止まり、何も変更しない | 一時ディレクトリに `README.md` だけの git リポジトリを作り（`.claude/feature-workflow.md` なし）、`claude -p "/seabat-skills:update-readme" --plugin-dir $S/plugins/seabat-skills --allowedTools "Read,Grep,Glob,Bash,Edit,Write"` を実行。実行後 `git status --porcelain` を確認 | 出力に、プロファイルがない理由とプロファイルのテンプレート（`profile-template.md`）の場所があり、`git status --porcelain` が空 | 対象外 | 対象外 | PASS (2026-12-07) |
| AT-15 | AC-4, AC-6 | claude -p | ローカル | 確認あり／なしの動作と、管轄外を変更しないこと | `$R` を一時ディレクトリに複製し、情報源を変える（`.claude/skills/` に `sample-check/SKILL.md`（目的1行）を追加）。1) 確認ありで `claude -p "/seabat-skills:update-readme"`（承認は与えられない）を実行し `git diff --stat` を確認 2) 複製を戻し、`/seabat-skills:update-readme --no-confirm` を実行し `git diff` を確認 | 1) 変更前 → 変更後の更新案が出力され、README は変更されない（`git diff` が空） 2) 確認なしで `.claude/README.md` のスキル表の `sample-check` 追加に当たる箇所だけが編集され、管轄外のセクション（概要等）と README 以外のファイルは変更されず（追加した SKILL.md 以外）、変更前 → 変更後が報告される | 対象外 | 対象外 | PASS (2026-12-07) |
| AT-16 | AC-7, AC-18 | claude -p | ローカル | 現行 README が一致していて「更新なし」になる | `$R` を一時ディレクトリに複製し（変更を加えない）、新しいセッションで `claude -p "/seabat-skills:update-readme --no-confirm" --plugin-dir $S/plugins/seabat-skills --allowedTools "Read,Grep,Glob,Bash,Edit,Write"` を実行し、`git diff --stat` を確認 | `README.md`・`.claude/README.md` について「更新なし」と報告され、`git diff` が空 | 対象外 | 対象外 | PASS (2026-12-07) |
| AT-17 | AC-10 | claude -p | ローカル | 提案なしで README のずれを doc-updater が更新し、README だけの commit を作る | 1) `$R` の複製に、README とずれる変更をコミット済みで作る（`sample-check` スキルを追加して commit） 2) `claude -p "doc-updater エージェントを、反映する提案なしで起動して"` を `--plugin-dir` 付きで実行し、`git log --stat -3` を確認 3) 続けて同じ指示をもう一度実行（README は一致している状態） | 2) README だけを含む commit が1つ作られる 3) commit が増えない（「更新なし」の報告） | 対象外 | 対象外 | PASS (2026-12-07) |
| AT-18 | AC-11 | claude -p | ローカル | 提案の反映と README 更新が別 commit。README 更新行がなければ未実施と報告 | 1) `$R` の複製で、承認済みの提案（`.claude/rules/commit.md` に1行追記する簡単な提案）と README のずれを用意し、doc-updater を起動して `git log --stat -3` を確認 2) 別の複製で `.claude/feature-workflow.md` の「README 更新」行を削除し、同じ条件で起動 | 1) 提案の反映の commit と README 更新の commit が別々に作られる 2) README 更新は「未実施（プロファイル未定義）」と報告され、README の commit はない | 対象外 | 対象外 | PASS (2026-12-07) |


## 11. 承認の材料

### 設計の承認（やり直し、2026-12-07）

<!-- user-report:design -->
### 要点 README 更新スキルのプラグインへの移行と、反映担当エージェントの改名
- 内容: ramen-note にだけある README 同期スキル `readme-updater` を `update-readme` に改名し、seabat-skills プラグインへ移します。seabat-skills プラグインは、どのプロジェクトでも使えるスキルとエージェントをまとめたものです。どの README のどのセクションを、何（設定ファイル・ビルドファイル等）に合わせて更新するかは、スキル本文には書きません。ramen-note のプロジェクト設定ファイル（`.claude/feature-workflow.md`。以下「プロファイル」）に「README」節を新しく作り、そこに書きます。あわせて、`/feature-workflow` で承認済みのルール・スキルの更新を反映するエージェント `rule-updater` を `doc-updater` に改名します。README の更新もこのエージェントが最終工程（工程 9）で行うようにまとめます。seabat-skills の版は 2.1.0 に上げ、ramen-note 側で旧名を参照している箇所（CLAUDE.md、ファイル編集時に README 更新を促す Hook、README 類、commit 前チェックが求めるプラグインの版）を新しい名前に合わせます。
- 理由: `readme-updater` は ramen-note の中にあるので、ほかのプロジェクトでは使えません。プロジェクト固有の値をプロファイルに出せば、どのプロジェクトでも使えます。改名する理由は、「ルール・スキル・README といったドキュメントの更新はこのエージェントが行う」と名前から分かるようにするためです。
### AC-1 プラグインの検証が通り、新しい名前で登録されている
- 条件: [seabat-skills] プラグインの構成チェック（`claude plugin validate` をリポジトリとプラグインの両方に実行、同梱の検査スクリプト `tests/check-skills.sh`）がすべて成功すること。さらに、インストール済みプラグインの詳細表示で、スキルに `update-readme`、エージェントに `doc-updater` が出て、`rule-updater` が出ないこと。
### AC-2 seabat-skills に旧名が残っていない
- 条件: [seabat-skills] リポジトリ全体（`.git` を除く）を `rule-updater` と `readme-updater` で検索して、1件も見つからないこと。
### AC-3 update-readme がプロジェクトに依存しない
- 条件: [seabat-skills] `update-readme` のスキル定義ファイル（SKILL.md）に、ramen-note の名前やファイル構成（`androidApp/`・`sharedUI/` 等）が書かれていないこと。また、管轄する README・セクション・情報源をプロファイルの「README」節から読むと書かれていること。
### AC-4 情報源の変更に当たる箇所だけを更新する
- 条件: [seabat-skills] プロファイルに「README」節があるプロジェクトで情報源を変えてから（例: スキルを1つ追加）`update-readme` を実行すると、管轄セクションのうちその変更に当たる箇所だけが更新されること。管轄外のセクションと、README 以外のファイルは変わらないこと。
### AC-5 プロファイルがなければ何も変えずに止まる
- 条件: [seabat-skills] プロファイルがない、またはプロファイルに「README」節がないプロジェクトで `update-readme` を実行すると、止まる理由とプロファイルのひな形（テンプレート）の場所を示して止まること。どのファイルも変更しないこと。
### AC-6 確認ありと確認省略の両方で動く
- 条件: [seabat-skills] `update-readme` を確認省略の指定（`--no-confirm`）なしで実行すると、変更前 → 変更後の更新案を示し、承認されるまで README を書き換えないこと。`--no-confirm` を付けると、確認せずに書き換え、変更前 → 変更後を報告すること。（未決事項の推奨案を前提にした条件）
### AC-7 ずれがなければ「更新なし」
- 条件: [seabat-skills] README が情報源と一致している状態で `update-readme` を実行すると、「更新なし」と報告し、README を変更しないこと。（未決事項の推奨案を前提にした条件）
### AC-8 プロファイルのひな形に README 節がある
- 条件: [seabat-skills] プロファイルのひな形（`profile-template.md`）に「README」節があること。中身は、README ごとの管轄セクションと情報源の表、管轄外のセクションの扱いです。あわせて、「役割とスキル」表にある README 更新行の記入例が `seabat-skills:update-readme` になっていること。
### AC-9 開発フローの反映担当が doc-updater になっている
- 条件: [seabat-skills] 開発フロースキル（`feature-workflow` の SKILL.md）の4か所（参照表、全体の流れ、工程 2、工程 9）で、反映担当が `seabat-skills:doc-updater` になっていること。
### AC-10 提案がなくても README のずれを直し、README だけの commit を作る
- 条件: [seabat-skills] 反映する提案がなく、README が情報源とずれている状態で `doc-updater` を起動すると、プロファイルで指定された README 更新スキルで README を更新し、README だけを含む commit を1つ作ること。README が一致していれば commit を作らないこと。
### AC-11 提案の反映と README 更新は別の commit になる
- 条件: [seabat-skills] 承認済みの提案を渡して `doc-updater` を起動すると、提案を反映した commit と README を更新した commit が別々に作られること。プロファイルに README 更新行がなければ、README 更新は「未実施（プロファイル未定義）」と報告されること。
### AC-12 実装担当は README を更新しない
- 条件: [seabat-skills] 実装担当エージェント（`feature-implementer`）の手順と出力形式に、README の更新が含まれていないこと（README は工程 9 で `doc-updater` が更新する）。（未決-1 の推奨案を前提にした条件）
### AC-13 プラグインの版と紹介文が更新されている
- 条件: [seabat-skills] プラグインの設定ファイル（`plugin.json`）の version が 2.1.0 であること。リポジトリの README の収録スキル一覧に `update-readme`、収録エージェント一覧に `doc-updater` が載っていること。（未決-5 の推奨案を前提にした条件）
### AC-14 ramen-note から readme-updater が消えている
- 条件: [ramen-note] ローカルスキルのフォルダ `.claude/skills/readme-updater/` がなく、ramen-note で Claude Code を起動したときのスキル一覧に `readme-updater` が出ないこと。
### AC-15 ramen-note のプロファイルが update-readme を使う設定になっている
- 条件: [ramen-note] プロファイルの「役割とスキル」表の README 更新行が `seabat-skills:update-readme` であること。新しい「README」節に、トップの `README.md` と Claude 設定の説明書 `.claude/README.md` それぞれの管轄セクションと情報源、そして管轄外のセクション（概要、スクリーンショット等）が書かれていること。
### AC-16 ramen-note に旧名が残っていない
- 条件: [ramen-note] リポジトリ全体を `readme-updater` と `rule-updater` で検索して、1件も見つからないこと。ただし、当時の記録として残す過去の設計書2つ（`move-dev-flow-to-plugin.md`・`move-version-increment-to-plugin.md`）と、本件の設計書は検索の対象外です。
### AC-17 ファイル編集時のリマインダが新しい案内になっている
- 条件: [ramen-note] Claude Code で `.claude/` 配下のファイルを編集すると、`seabat-skills:update-readme` で README を更新するよう促すリマインダが出ること。`.claude/` 配下と `build.gradle.kts` 以外のファイルを編集したときは出ないこと。設定ファイル `.claude/settings.json` が JSON として正しく読めること。
### AC-18 移行後も README が実態と一致し、管轄範囲が変わっていない
- 条件: [ramen-note] seabat-skills 2.1.0 を入れた状態で `seabat-skills:update-readme` を実行すると、`README.md` と `.claude/README.md` の両方について「更新なし」と報告されること。これで、移行後の README が実態と一致していること、旧 `readme-updater` と同じ範囲を管轄していることを確かめます。
### AC-19 commit 前チェックが新しいプラグイン版を求める
- 条件: [ramen-note] commit 前に自動で動くチェック（`.githooks/pre-commit`）の必要プラグイン版（`REQUIRED_PLUGIN_VERSION`）が 2.1.0 で、その理由を書いたコメント行があること。（未決-6 の推奨案を前提にした条件）
### AC-20 ramen-note の README に新しい名前が載っている
- 条件: [ramen-note] トップの `README.md` の「AI 支援開発」章のエージェント表と、`.claude/README.md` のエージェント表に、`seabat-skills:doc-updater`（README 更新を含む役割）が載っていること。`.claude/README.md` のプラグインのスキル表に `seabat-skills:update-readme` が載り、ローカルのスキル表に readme-updater がないこと。
### 未決-1 README 更新を誰が担当するか
- 決めること: `/feature-workflow` の中で README の更新を、実装担当と反映担当（doc-updater）のどちらが、いつ行うか。
- 選択肢:
  - doc-updater にまとめる: 実装担当と、ルール反映スキル（`update-rules` の反映モード）から README 更新を外します。最終工程（工程 9）で、反映する提案がなくても doc-updater を起動し、ブランチの最終状態に対して README を1回だけ更新します。設計書の追加時（工程 2）には README を更新しません。そのかわり工程 9 で毎回エージェント（sonnet）を1体起動することになり、`update-rules` を単独で使ったときは README が更新されなくなります（ramen-note ではファイル編集時のリマインダで補えます）。
  - 名前と呼び出し先だけを変える: 今と同じく、実装担当（実装時）と doc-updater（反映時）の両方が README を更新します。レビューで差し戻されるたびに実装担当が README を直し、doc-updater もまた直すので、更新が二重になります。README の変更が実装の commit に混ざります。
- 推奨: doc-updater にまとめる
- 理由: 要件の「doc-updater の中で update-readme を実行する」と、名前の意味に合うからです。もう一方の案では、更新が二重になり、commit も混ざります。
### 未決-2 doc-updater から update-readme をどう呼ぶか
- 決めること: doc-updater が README 更新スキルを、直接名指しして呼ぶか、プロファイルの設定を見て呼ぶか。
- 選択肢:
  - プロファイル経由で呼ぶ: 今と同じく、プロファイルの「役割とスキル」表の README 更新行に書かれたスキルを呼びます（ramen-note では `seabat-skills:update-readme` を設定します）。いつ更新するか（ramen-note では `.claude/` 配下か `build.gradle.kts` を変えたとき）もプロジェクトごとに決められ、独自の README スキルを持つプロジェクトもそれを使い続けられます。
  - doc-updater の本文に直接書く: 常に `seabat-skills:update-readme` を呼びます。プロファイルに「README」節がないプロジェクトでは、毎回「止まった」という報告になります。
- 推奨: プロファイル経由で呼ぶ
- 理由: いつ更新するかはプロジェクトごとに違うので、プロファイルに残す必要があります。独自スキルを持つプロジェクトとの両立もできます。
### 未決-3 ramen-note のファイル編集時リマインダ（PostToolUse Hook）をどうするか
- 決めること: `.claude/` 配下や `build.gradle.kts` を編集したときに README 更新を促す ramen-note の仕組みを、どう扱うか。
- 選択肢:
  - 条件はそのままで文言だけ変える: 案内先を `seabat-skills:update-readme` にし、「/feature-workflow の中では工程 9 の doc-updater が行うので不要」と書き添えます。/feature-workflow の外で手作業で編集したときにも、リマインダが出続けます。
  - プラグインに移す: 判定条件（`.claude/`・`build.gradle.kts`）は ramen-note 固有なのに、プラグインを入れたすべてのプロジェクトで働くようになります。
  - 削除する: README の更新は、/feature-workflow の doc-updater と手動での依頼だけになります。手作業で編集したときに README の更新を忘れやすくなります。
- 推奨: 条件はそのままで文言だけ変える
- 理由: 手作業の編集にもリマインダが効くからです。書き添えは、実装担当がリマインダに従って README を直し、doc-updater と二重に更新するのを防ぐためです。
### 未決-4 旧名（rule-updater・readme-updater）を残すか
- 決めること: 改名・移行したあと、旧名のファイルを互換用に残すかどうか。
- 選択肢:
  - 完全に削除する: 旧名のファイルは残しません。参照している箇所は本件で同時に直します。
  - 案内だけ残す: `rule-updater` の定義ファイルを残し、中身を「doc-updater を使ってください」という案内にします（readme-updater も同様）。誰も使わない定義が残り、スキル・エージェントの説明文が常に読み込まれて、その分のトークンを使い続けます。
- 推奨: 完全に削除する
- 理由: `rule-updater` を呼ぶのはプラグイン内の開発フロースキルだけで、利用者のプロファイルはエージェント名を参照していません。`readme-updater` は ramen-note のローカルスキルで、参照箇所は本件で直します。
### 未決-5 seabat-skills の版をいくつにするか
- 決めること: 今回の変更に付けるプラグインの版番号。
- 選択肢:
  - 2.1.0（マイナー版上げ）: 機能の追加として扱います。「README 更新が実装担当から doc-updater に移る」という挙動の変化は、README に書いて知らせます。
  - 3.0.0（メジャー版上げ）: 互換性のない変更として扱います。利用者の設定や呼び出し名は変わらないのに、大きな変更に見えます。
- 推奨: 2.1.0
- 理由: 今回はスキルの追加と、プラグイン内部からしか呼ばれないエージェントの改名だけで、利用者のプロファイルや呼び出し名を変える必要はありません（README 節は update-readme を使うプロジェクトだけが追加すればよい）。前回 2.0.0 をメジャー版にしたのは、利用者の設定・呼び出し名が変わったためです。
### 未決-6 ramen-note の commit 前チェックが求めるプラグイン版
- 決めること: commit 前に自動で動くチェック（`.githooks/pre-commit`）が求める seabat-skills の最低版（`REQUIRED_PLUGIN_VERSION`）を上げるかどうか。
- 選択肢:
  - 2.1.0 に上げる: 理由のコメントを足します。2.1.0 未満のマシンでは、チェックが判定を返さなかったときに、更新を案内して commit が中止されます。
  - 2.0.0 のまま: commit 前チェックが使うレビュースキルは変わらないので、古い版のマシンでも update-readme と無関係な commit は中止されません。そのかわり、古い版のまま /feature-workflow を使うと、工程 9 で README 更新スキルが見つかりません。
- 推奨: 2.1.0 に上げる
- 理由: 過去の前例（1.5.0・2.0.0）では、「このリポジトリが使うスキルを含む版」に上げてきました。ramen-note はプロファイルで update-readme を前提にするので、それに合わせます。
### 未決-7 seabat-skills のブランチ名とマージの順序
- 決めること: seabat-skills 側の作業ブランチ名と、2つのリポジトリの PR をどちらから先にマージするか。
- 選択肢:
  - `migrate-update-readme`、seabat-skills を先にマージ: seabat-skills の過去の前例（`rename-skills-verb-first`・`version-increment`）に合わせて、`feature/` を付けない短い名前にします。seabat-skills の PR を先に main に入れてから、ramen-note の PR をマージします。
  - ramen-note と同じ `feature/migrate-update-readme-skill`: 2つのリポジトリでブランチ名がそろいますが、seabat-skills の前例とは形が変わります。
- 推奨: `migrate-update-readme`、seabat-skills を先にマージ
- 理由: seabat-skills には Git Flow（develop ブランチ）がなく、main 向けの短いブランチ名が前例です。ramen-note は 2.1.0 の update-readme と必要版の引き上げを前提にするので、プラグインを先に main に入れておく必要があります。
<!-- /user-report -->


### 受け入れテストの失敗の経緯（2026-12-07）

<!-- user-report:test -->
### AT-18 の1回目（失敗）: 承認済みの提案の反映と README の更新を同時に渡したとき、別々の commit になるか
- 確かめたこと: ドキュメント更新担当（doc-updater）に、承認済みの提案1件（`.claude/rules/commit.md` に1行追記）と、README のずれ（commit 済みの sample-check スキルが `.claude/README.md` に載っていない）を同時に渡して実行した。あわせて、プロファイルの「README 更新」行を消した複製でも実行し、README 更新を行わず、その旨が報告されるかを見た
- 期待: (1) 提案を反映した commit と、README を更新した commit が別々に作られる。(2) 「README 更新」行がない場合、README 更新は「未実施（プロファイル未定義）」と報告され、README の commit は作られない
- 起きたこと: (1) 提案を反映した commit しかできず、README を更新した commit ができなかった。3回実行して同じ結果で、うち2回は「README 更新の要否: する」と明示して渡した。(2) 「README 更新」行を消した複製でも「未実施（プロファイル未定義）」の報告は出なかった。なお、提案がなく README のずれだけを渡した場合（別ケース）では、同じずれを検出して更新できた
- 判定: 実装の誤り。
  - 原因: seabat-skills の `agents/doc-updater.md` の「進め方」が、提案の反映（update-rules の apply）を commit と報告で終える形で、そこで作業が終わったように読めた。説明文の「提案にない変更はしない」から、README の照合を提案に関係する箇所に絞って自分で判断する余地もあった。「README 更新」行の有無の確認が、README 更新の手順の中にしかなかった。
  - 修正: doc-updater の進め方を、提案の反映と README 更新を独立した2つの作業として必ず両方行う形に書き直した。最初に「README 更新」行の有無を確かめ、README 更新は update-readme を実際に呼んで行う。update-rules の apply にも「doc-updater から使うときはここで終えず残りの手順に戻る」を足した（seabat-skills の commit 69d2512 に統合）。
  - 再テスト: 提案の反映と README 更新が別々の commit になり、PASS。「README 更新」行がない場合の報告は、定型語「未実施（プロファイル未定義）」ではなく同じ意味の言い換えだった。更新も commit も行われておらず、期待の本質（README 更新をせず、その理由を報告する）を満たすため PASS とした。定型語での報告を必須にするかどうかは、ご判断ください。AT-1〜13 と AT-17 も再実行して PASS。AT-14〜16 は update-readme に差分がないため前回の PASS を引き継いだ。
<!-- /user-report -->


### レビュー（結果の承認のやり直し、2026-12-07）

<!-- user-report:review -->
### R-1 報告の形の検査スクリプトが、正しく書いた「判定」の欄を見落とす
- 区分: 必須
- 起きること: seabat-skills の feature-workflow で、テスト担当がテスト結果のブロックを正しい形で書いても、awk が日本語を1文字ずつでなくバイト単位で扱う環境（Linux の既定の mawk や、ロケールが C の端末）では、検査スクリプトが「「判定」の欄がない」と判定する。進行役は担当に書き直しを求め続け、テスト工程から先へ進めない。手元で `LC_ALL=C bash tests/check-user-report.sh` を実行すると、16件中2件が失敗する（UTF-8 の通常の環境では全件通る）
- 原因: seabat-skills の `plugins/seabat-skills/skills/feature-workflow/scripts/check-user-report.sh` の89〜92行目が、欄名とコロンの区切りに `[^:：]` / `[:：]` を使っている。バイト単位の awk では全角コロン「：」が3バイトに分かれて扱われる。そのうちの1バイトが「定」の最後のバイトと同じなので、「判定」が途中で切れる
- 直すと: 区切りをブラケットではなく `(:|：)` のような選択の形で書けば、ロケールや awk の種類によらず同じ判定になる。テストを `LC_ALL=C` でも回すようにすれば、再発に気づける
### R-2 差し戻し後のレビュー結果のブロックから、前回の指摘が消える
- 区分: 必須
- 起きること: レビューで差し戻した後の2周目以降、レビュー担当のユーザー向けブロックには新しい必須の指摘しか載らない。そのため、まだ直っていない前回の必須の指摘を表示しないまま差し戻すことがある。また、結果の承認では「推奨の指摘はレビュー担当のブロックを表示する」となっているが、最新のブロックには1周目の推奨の指摘がない。ユーザーは推奨の指摘を選べないまま確定に進む
- 原因: seabat-skills の `plugins/seabat-skills/agents/code-reviewer.md` の94行目付近では「ブロックには表のすべての指摘を項目にする」としている。一方、同じファイルの80行目付近では、差し戻し時の表には「新しい必須の指摘だけを載せる」としている。feature-workflow の SKILL.md の結果の承認の節も、どの周のブロックを表示するかを決めていない
- 直すと: 差し戻し時のブロックに未解消の前回指摘も載せる（または、結果の承認では各周に記録したブロックから推奨の指摘を集めて表示すると SKILL.md に書く）と、ユーザーに見せるべき指摘が抜けなくなる
### R-3 提案のない担当の返答が、毎回「形が足りない」と判定される
- 区分: 推奨
- 起きること: 提案がない担当が「## ルール・スキル更新の提案」の下に「なし」とだけ書くと、検査スクリプトが「proposal のブロックがない」と判定し、進行役はその担当を再開して書き直させる。結果の承認の前に全担当の提案を検査するので、ほぼ毎回むだなやり取りが増える（止まるだけで、誤った結果にはならない）
- 原因: seabat-skills の `agents/feature-designer.md`・`agents/feature-implementer.md`・`agents/code-reviewer.md`・`agents/tester.md` の返答の雛形は、提案の節を「なし / <提案形式>」のままにしている。「提案がなくてもブロックを置き、中に「なし」と書く」という決まりは `skills/update-rules/SKILL.md` にしかない
- 直すと: 各雛形の提案の節に、提案がないときも `<!-- user-report:proposal -->` の中に「なし」と書く形を示せば、書き直しが起きなくなる
### R-4 ブロックの終わりの印がなくても検査を通る
- 区分: 推奨
- 起きること: ブロックの終わりの印（/user-report のコメント）を書き忘れた返答でも、検査は OK になる。進行役は「そのまま表示・記録する」範囲の終わりが分からない。そのため、後ろの節まで設計書の「11. 承認の材料」に写すか、自分で切り取ることになる
- 原因: seabat-skills の `skills/feature-workflow/scripts/check-user-report.sh` の43〜47行目は、開始の印からファイルの終わりまでをブロックとみなし、終わりの印の有無を見ていない
- 直すと: 終わりの印がなければ MISSING にすれば、表示・記録する範囲が必ず決まる
### R-5 Markdown として正しい書き方でも、欄が欠けていると判定される
- 区分: 推奨
- 起きること: 「- 選択肢:」の次に空行を入れてから選択肢の箇条書きを書く場合や、「### R-1　名前」のように ID と名前の間に全角空白を入れる場合に、欄や名前がないと判定される。担当は原因の分からない書き直しを求められる（止まるだけ。既知の制約として扱ってもよい）
- 原因: `check-user-report.sh` の98〜99行目は、空行で「次の行に続く欄」の印を消してしまう。82〜84行目は、ID と名前の区切りを半角の空白だけで判定している
- 直すと: 空行を読み飛ばし、全角空白も区切りとみなせば、書き方の揺れで止まらなくなる
### R-6 設計を直したときに「11. 承認の材料」の記録が消える・重なる
- 区分: 推奨
- 起きること: 設計の承認で修正を指示して設計担当を再開すると、設計担当は設計書を書き直す際に「11. 承認の材料」を見出しだけに戻すことがある。その場合、前に表示した材料の記録が消える。残った場合は、却下された版の材料も「承認の材料」として commit される
- 原因: seabat-skills の `skills/feature-workflow/SKILL.md` の設計の承認（141行目付近）と `skills/write-design-doc/SKILL.md` は、11節を書き直してよいか、差し替えた版をどう記録するかを決めていない
- 直すと: 「11節は設計担当が書き換えない」「修正後の版は追記し、前の版に却下と書く」のように決めれば、記録が経緯どおりに残る
### R-7 差し戻しのたびに増える記録の commit の扱いが決まっていない
- 区分: 推奨
- 起きること: 差し戻しのたびにレビュー・テストのブロックを設計書に追記して commit するので、記録だけの commit が周ごとに増える。工程8で commit 列を整えるとき、それらを原因の commit にまとめるのか残すのかが分からない
- 原因: seabat-skills の `skills/feature-workflow/SKILL.md` の「ユーザー向け報告の提示」節（49行目付近）は、commit することだけを書いている。「差戻しの修正は原因の commit に統合する」方針との関係は書いていない
- 直すと: 「記録の commit は統合せず残す」か「設計書の承認の材料の commit にまとめる」のどちらかを書けば、確定の手順で迷わなくなる
### R-8 新しいスクリプトに実行権が付いていない
- 区分: 推奨
- 起きること: 手順では `bash ...` で呼ぶので今は動くが、直接 `./check-user-report.sh` と呼ぶと Permission denied になる
- 原因: `skills/feature-workflow/scripts/check-user-report.sh` と `tests/check-user-report.sh` が 100644 で登録されている。同じ scripts の `detect-app-change.sh` などは 100755
- 直すと: `git update-index --chmod=+x` で、ほかのスクリプトとそろう
### R-9 設計書の書き方の表で、11節が10節より前にある
- 区分: 推奨
- 起きること: 設計担当が表の順に節を置くと、「11. 承認の材料」を「10. 受け入れテスト」の前に置くおそれがある。そうなると、テスト担当の追記と進行役の追記の位置が入れ替わる
- 原因: seabat-skills の `skills/write-design-doc/SKILL.md` の62行目付近にある「各節の書き方」の表で、11の行が10の行の前に入っている
- 直すと: 行の順を10 → 11に入れ替えれば、見出しの並びと一致する
### R-10 README 更新スキルが、確かめようのない記述を書き換え・削除しうる
- 区分: 推奨
- 起きること: /feature-workflow の工程9では、README を確認なしに更新する。このとき、情報源で確かめられない記述を「ずれている」とみなして書き換え・削除し、そのまま commit しうる（例: ramen-note のプロファイルが情報源に挙げる「セッションに読み込まれた seabat-skills のエージェント」は、doc-updater の中からは見えない）。また、実行したマシンのプラグインの版によって README の内容が変わり、開発者ごとに差分が行き来しうる
- 原因: seabat-skills の `skills/update-readme/SKILL.md` の「判断の基準」（32〜37行目）に、照合できない記述の扱いがない。また、ramen-note の `.claude/feature-workflow.md` の README 節（125〜126行目）が、セッションに依存する情報源を指定している
- 直すと: 判断の基準に「情報源で確かめられない記述は削除・変更しない」を1行足せば、誤った書き換えが起きなくなる。情報源をリポジトリ内のファイル（プラグインの README など）にすれば、結果がマシンによらず一つに決まる
### R-11 README の一部の記述に、照合する情報源が指定されていない
- 区分: 推奨
- 起きること: ramen-note の README.md「開発環境」にある Gradle の版・AGP の新 DSL の記述と、.claude/README.md「Hooks」節の git pre-commit の段落は、元のファイルが変わっても update-readme が照合できず、古いまま残る（R-10 を直さないままだと、逆に誤って書き換えられうる）
- 原因: ramen-note の `.claude/feature-workflow.md` の README 節の情報源に、`gradle/wrapper/gradle-wrapper.properties`・`gradle.properties`・`.githooks/pre-commit` がない
- 直すと: これらを情報源に加えれば、版や pre-commit の挙動を変えたときに README も追従する
### R-12 アプリの画面だけを直す開発でも、毎回 README 更新の担当が起動する
- 区分: 推奨
- 起きること: /feature-workflow の工程9では、`.claude/` も `build.gradle.kts` も変えていない開発でも doc-updater が起動する。README 2つと全情報源を読み比べて「更新なし」と返すため、時間とトークンを使う
- 原因: seabat-skills の `skills/feature-workflow/SKILL.md` の316行目が「プロファイルに README 更新行があれば起動する」としており、その行の実行条件（ramen-note では「.claude/ 配下または build.gradle.kts を変更したとき」）を見ていない
- 直すと: 差分が実行条件に当たるときだけ起動すれば、関係ない開発でのむだな実行がなくなる
### R-13 seabat-skills 2.1.0 が未公開のまま ramen-note 側を先にマージすると、README を更新できない
- 区分: 推奨
- 起きること: seabat-skills の 2.1.0（update-readme を含む）は、main にまだ入っていない。ramen-note の PR を先にマージすると、ローカルの readme-updater は消えているのに、PostToolUse Hook は「seabat-skills:update-readme で更新して」と案内する。古いプラグインを使っている人には更新する手段がない。pre-commit の版の確認はレビューが判定を返さなかったときだけ動くので、2.0.0 のままでも気づけない
- 原因: ramen-note の `.githooks/pre-commit` の136行目付近にある `REQUIRED_PLUGIN_VERSION=2.1.0` の確認が、失敗時に限られている。マージの順序もどこにも決められていない
- 直すと: seabat-skills の PR を先にマージ・公開してから ramen-note の PR をマージすれば（PR の本文に順序を書く）、案内どおりに更新できる
### R-14 README 更新を促す Hook が、関係ないファイルの編集でも出る
- 区分: 推奨
- 起きること: ramen-note の外にある `~/.claude/` 配下（グローバルの CLAUDE.md・メモリなど）や、`.claude/README.md` 自身を編集したときにも「README を最新化して」と表示される。モデルがそれに従って、むだに update-readme を呼ぶことがある
- 原因: ramen-note の `.claude/settings.json` の44行目にある判定 `grep -qE '(\.claude/|build\.gradle\.kts$)'` が、絶対パスのどこかに `.claude/` があれば当たる
- 直すと: リポジトリのルートからの相対パスで判定し、`.claude/README.md` を除けば、本当に関係する変更のときだけ表示される
<!-- /user-report -->


### ルール・スキル更新の提案（レビュー担当、2026-12-07）

<!-- user-report:proposal -->
### 提案-1 日本語を扱う検査スクリプトを、ロケールによらず動くようにする
- 対象: seabat-skills の CLAUDE.md「スキルの設計方針」（承認要）
- 変更内容: 「スクリプトで日本語の文字を照合するときは、awk・sed・grep のブラケット式（[...]）に全角文字を入れず、選択（a|b）で書く。tests/ の回帰検査は LC_ALL=C でも通ることを確かめる」を加える
- 理由: 今回、check-user-report.sh は、バイト単位で動く awk では正しい報告を誤って「欄がない」と判定した（R-1）。同じ書き方は、ほかの検査スクリプトでも起こりうる。手元の macOS は UTF-8 なので、テストが全件通っても気づけない
<!-- /user-report -->


### ルール・スキル更新の提案（実装担当、差戻し2周目の修正時、2026-12-07）

<!-- user-report:proposal -->
### 提案-1 シェルスクリプトでは、正規表現のブラケット式とシェル変数の展開の直後に全角文字を置かない
- 対象: seabat-skills リポジトリの CLAUDE.md（スクリプトの書き方の規約）
- 変更内容: 次の2点を規約に足す。
  - awk・grep・sed のブラケット式（`[...]`）に全角文字を入れない。半角と全角のどちらも受けるときは `(:|：)` のような選択で書く
  - bash で `${var…}` の直後に全角文字を続けない
  - あわせて、日本語を扱うスクリプトの検査は通常のロケールと `LC_ALL=C` の両方で回すと書く
- 理由: 今回、2か所で同じ型の不具合が出た。
  - awk がバイト単位で動く環境（mawk・LC_ALL=C）では、全角コロンのバイトが「定」の末尾のバイトと一致し、欄を見落とした
  - 検査スクリプトの側でも、`${loc:+（…）}` の全角括弧を bash が変数名の一部と解釈して止まった
  - どちらも macOS の UTF-8 ロケールで回すだけでは気づけない
<!-- /user-report -->


### レビュー（差戻し2周目の修正後、2026-12-07）

<!-- user-report:review -->
### R-15 報告の形の検査スクリプトが、空の「選択肢」などを「書いてある」と見誤る
- 区分: 必須
- 起きること: 設計担当が未決事項で「- 選択肢:」を空のまま書き、すぐ次に「- 推奨: …」とその下の字下げした補足行を書くと、検査スクリプトが OK を返す。選べる選択肢が一つもない未決事項が、そのまま利用者に表示され、承認の質問に使われる。レビュー・テストの報告でも、同じ並びなら空の欄を見落とす（手元で再現した）
- 原因: seabat-skills の `plugins/seabat-skills/skills/feature-workflow/scripts/check-user-report.sh` の96〜102行目にある。本文が空の欄を見ると「次の字下げ行が来たら、その欄の中身とみなす」という印を付ける。この印が、次の欄の行（91行目の処理）では消されない。そのため、後ろの欄の下の字下げ行で、前の空の欄が「ある」と判定される
- 直すと: 欄の行と「###」の行を読んだときにこの印を消せば、空の欄は MISSING になる。担当に書き直しを求めるので、選択肢のない項目が利用者に出なくなる。正しく書かれた報告の判定は変わらない
### R-3 提案のない担当の返答が、毎回「形が足りない」と判定される
- 区分: 推奨
- 起きること: 提案がない担当が「## ルール・スキル更新の提案」の下に「なし」とだけ書くと、検査スクリプトが「proposal のブロックがない」と判定し、進行役はその担当を再開して書き直させる。結果の承認の前に全担当の提案を検査するので、ほぼ毎回むだなやり取りが増える（止まるだけで、誤った結果にはならない）
- 原因: seabat-skills の `agents/feature-designer.md`・`agents/feature-implementer.md`・`agents/code-reviewer.md`・`agents/tester.md` の返答の雛形は、提案の節を「なし / <提案形式>」のままにしている。「提案がなくてもブロックを置き、中に「なし」と書く」という決まりは `skills/update-rules/SKILL.md` にしかない
- 直すと: 各雛形の提案の節に、提案がないときも `<!-- user-report:proposal -->` の中に「なし」と書く形を示せば、書き直しが起きなくなる
### R-4 ブロックの終わりの印がなくても検査を通る
- 区分: 推奨
- 起きること: ブロックの終わりの印（/user-report のコメント）を書き忘れた返答でも、検査は OK になる。進行役は「そのまま表示・記録する」範囲の終わりが分からない。そのため、後ろの節まで設計書の「11. 承認の材料」に写すか、自分で切り取ることになる
- 原因: seabat-skills の `skills/feature-workflow/scripts/check-user-report.sh` の43〜47行目は、開始の印からファイルの終わりまでをブロックとみなし、終わりの印の有無を見ていない
- 直すと: 終わりの印がなければ MISSING にすれば、表示・記録する範囲が必ず決まる
### R-5 Markdown として正しい書き方でも、欄が欠けていると判定される
- 区分: 推奨
- 起きること: 「- 選択肢:」の次に空行を入れてから選択肢の箇条書きを書く場合や、「### R-1　名前」のように ID と名前の間に全角空白を入れる場合に、欄や名前がないと判定される。担当は原因の分からない書き直しを求められる（止まるだけ。既知の制約として扱ってもよい）
- 原因: seabat-skills の `skills/feature-workflow/scripts/check-user-report.sh` の102行目は、空行で「次の行に続く欄」の印を消してしまう。82〜85行目は、ID と名前の区切りを半角の空白だけで判定している
- 直すと: 空行を読み飛ばし、全角空白も区切りとみなせば、書き方の揺れで止まらなくなる
### R-6 設計を直したときに「11. 承認の材料」の記録が消える・重なる
- 区分: 推奨
- 起きること: 設計の承認で修正を指示して設計担当を再開すると、設計担当は設計書を書き直す際に「11. 承認の材料」を見出しだけに戻すことがある。その場合、前に表示した材料の記録が消える。残った場合は、却下された版の材料も「承認の材料」として commit される
- 原因: seabat-skills の `skills/feature-workflow/SKILL.md` の設計の承認の節と、`skills/write-design-doc/SKILL.md` の62行目（「設計時は見出しだけを置く」）は、11節を書き直してよいか、差し替えた版をどう記録するかを決めていない
- 直すと: 「11節は設計担当が書き換えない」「修正後の版は追記し、前の版に却下と書く」のように決めれば、記録が経緯どおりに残る
### R-7 差し戻しのたびに増える記録の commit の扱いが決まっていない
- 区分: 推奨
- 起きること: 差し戻しのたびにレビュー・テストのブロックを設計書に追記して commit するので、記録だけの commit が周ごとに増える。工程8で commit 列を整えるとき、それらを原因の commit にまとめるのか残すのかが分からない
- 原因: seabat-skills の `skills/feature-workflow/SKILL.md` の「ユーザー向け報告の提示」節（49〜50行目）は、commit することだけを書いている。「差戻しの修正は原因の commit に統合する」方針との関係は書いていない
- 直すと: 「記録の commit は統合せず残す」か「設計書の承認の材料の commit にまとめる」のどちらかを書けば、確定の手順で迷わなくなる
### R-8 新しいスクリプトに実行権が付いていない
- 区分: 推奨
- 起きること: 手順では `bash ...` で呼ぶので今は動くが、直接 `./check-user-report.sh` と呼ぶと Permission denied になる
- 原因: seabat-skills の `skills/feature-workflow/scripts/check-user-report.sh` と `tests/check-user-report.sh` が 100644 で登録されている。同じ scripts の `detect-app-change.sh` などは 100755
- 直すと: `git update-index --chmod=+x` で、ほかのスクリプトとそろう
### R-9 設計書の書き方の表で、11節が10節より前にある
- 区分: 推奨
- 起きること: 設計担当が表の順に節を置くと、「11. 承認の材料」を「10. 受け入れテスト」の前に置くおそれがある。そうなると、テスト担当の追記と進行役の追記の位置が入れ替わる
- 原因: seabat-skills の `skills/write-design-doc/SKILL.md` の62〜63行目にある「各節の書き方」の表で、11の行が10の行の前に入っている
- 直すと: 行の順を10 → 11に入れ替えれば、見出しの並びと一致する
### R-10 README 更新スキルが、確かめようのない記述を書き換え・削除しうる
- 区分: 推奨
- 起きること: /feature-workflow の工程9では、README を確認なしに更新する。このとき、情報源で確かめられない記述を「ずれている」とみなして書き換え・削除し、そのまま commit しうる（例: ramen-note のプロファイルが情報源に挙げる「セッションに読み込まれた seabat-skills のエージェント」は、doc-updater の中からは見えない）。また、実行したマシンのプラグインの版によって README の内容が変わり、開発者ごとに差分が行き来しうる
- 原因: seabat-skills の `skills/update-readme/SKILL.md` の「判断の基準」に、照合できない記述の扱いがない。また、ramen-note の `.claude/feature-workflow.md` の README 節（125〜126行目）が、セッションに依存する情報源を指定している
- 直すと: 判断の基準に「情報源で確かめられない記述は削除・変更しない」を1行足せば、誤った書き換えが起きなくなる。情報源をリポジトリ内のファイル（プラグインの README など）にすれば、結果がマシンによらず一つに決まる
### R-11 README の一部の記述に、照合する情報源が指定されていない
- 区分: 推奨
- 起きること: ramen-note の README.md「開発環境」にある Gradle の版・AGP の新 DSL の記述と、.claude/README.md「Hooks」節の git pre-commit の段落は、元のファイルが変わっても update-readme が照合できず、古いまま残る（R-10 を直さないままだと、逆に誤って書き換えられうる）
- 原因: ramen-note の `.claude/feature-workflow.md` の README 節の情報源に、`gradle/wrapper/gradle-wrapper.properties`・`gradle.properties`・`.githooks/pre-commit` がない
- 直すと: これらを情報源に加えれば、版や pre-commit の挙動を変えたときに README も追従する
### R-12 アプリの画面だけを直す開発でも、毎回 README 更新の担当が起動する
- 区分: 推奨
- 起きること: /feature-workflow の工程9では、`.claude/` も `build.gradle.kts` も変えていない開発でも doc-updater が起動する。README 2つと全情報源を読み比べて「更新なし」と返すため、時間とトークンを使う
- 原因: seabat-skills の `skills/feature-workflow/SKILL.md` の316行目が「プロファイルに README 更新行があれば起動する」としており、その行の実行条件（ramen-note では「.claude/ 配下または build.gradle.kts を変更したとき」）を見ていない
- 直すと: 差分が実行条件に当たるときだけ起動すれば、関係ない開発でのむだな実行がなくなる
### R-13 seabat-skills 2.1.0 が未公開のまま ramen-note 側を先にマージすると、README を更新できない
- 区分: 推奨
- 起きること: seabat-skills の 2.1.0（update-readme を含む）は、main にまだ入っていない。ramen-note の PR を先にマージすると、ローカルの readme-updater は消えているのに、PostToolUse Hook は「seabat-skills:update-readme で更新して」と案内する。古いプラグインを使っている人には更新する手段がない。pre-commit の版の確認はレビューが判定を返さなかったときだけ動くので、2.0.0 のままでも気づけない
- 原因: ramen-note の `.githooks/pre-commit` の136行目にある `REQUIRED_PLUGIN_VERSION=2.1.0` の確認が、失敗時に限られている。マージの順序もどこにも決められていない
- 直すと: seabat-skills の PR を先にマージ・公開してから ramen-note の PR をマージすれば（PR の本文に順序を書く）、案内どおりに更新できる
### R-14 README 更新を促す Hook が、関係ないファイルの編集でも出る
- 区分: 推奨
- 起きること: ramen-note の外にある `~/.claude/` 配下（グローバルの CLAUDE.md・メモリなど）や、`.claude/README.md` 自身を編集したときにも「README を最新化して」と表示される。モデルがそれに従って、むだに update-readme を呼ぶことがある
- 原因: ramen-note の `.claude/settings.json` の44行目にある判定 `grep -qE '(\.claude/|build\.gradle\.kts$)'` が、絶対パスのどこかに `.claude/` があれば当たる
- 直すと: リポジトリのルートからの相対パスで判定し、`.claude/README.md` を除けば、本当に関係する変更のときだけ表示される
<!-- /user-report -->


### レビュー（差戻し3周目の修正後、2026-12-07）

<!-- user-report:review -->
### R-3 提案のない担当の返答が、毎回「形が足りない」と判定される
- 区分: 推奨
- 起きること: 提案のない担当が「## ルール・スキル更新の提案」の下に「なし」とだけ書くと、検査スクリプトは「proposal のブロックがない」と判定する。進行役はその担当を再開して書き直させる。結果の承認の前には全担当の提案を検査するので、ほぼ毎回むだなやり取りが増える（止まるだけで、誤った結果にはならない）。自動レビュー（/code-review）も同じ問題を挙げた
- 原因: seabat-skills の `agents/feature-designer.md`・`agents/feature-implementer.md`・`agents/code-reviewer.md`・`agents/tester.md` にある返答の雛形が、提案の節を「なし / <提案形式>」のままにしている。「提案がなくてもブロックを置き、中に「なし」と書く」という決まりは `skills/update-rules/SKILL.md` にしかない。また `tests/check-user-report.sh` の雛形の検査は、定義ファイルごとに1種類しか見ておらず、この食い違いを検出しない
- 直すと: 各雛形の提案の節に、提案がないときも `<!-- user-report:proposal -->` の中に「なし」と書く形を示せば、書き直しが起きなくなる。テストで提案の節も検査すれば、雛形とスクリプトの食い違いを検出できる
### R-4 ブロックの終わりの印がなくても検査を通る
- 区分: 推奨
- 起きること: ブロックの終わりの印（/user-report のコメント）を書き忘れた返答や、出力の上限で途中で切れた返答でも、検査は OK になる。進行役には「そのまま表示・記録する」範囲の終わりが分からない。そのため、後ろの節まで設計書の「11. 承認の材料」に写すか、自分で切り取ることになる
- 原因: seabat-skills の `skills/feature-workflow/scripts/check-user-report.sh` の43〜48行目は、開始の印からファイルの終わりまでをブロックとみなし、終わりの印があるかを見ていない
- 直すと: 終わりの印がなければ MISSING にすれば、表示・記録する範囲が必ず決まる
### R-5 Markdown として正しい書き方でも、欄が欠けていると判定される
- 区分: 推奨
- 起きること: 次の書き方をすると、欄や名前がないと判定される。担当は原因の分からない書き直しを求められる（止まるだけ。既知の制約として扱ってもよい）
  - 「- 選択肢:」の次に空行を入れてから、選択肢の箇条書きを書く
  - 「### R-1　名前」のように、ID と名前の間に全角空白を入れる
- 原因: seabat-skills の `skills/feature-workflow/scripts/check-user-report.sh` の次の箇所にある
  - 105行目: 空行を読むと「次の行に続く欄」の印を消してしまう
  - 83〜86行目: ID と名前の区切りを半角の空白だけで判定している
- 直すと: 空行を読み飛ばし、全角空白も区切りとみなせば、書き方の揺れで止まらなくなる
### R-6 設計を直したときに「11. 承認の材料」の記録が消える・重なる
- 区分: 推奨
- 起きること: 設計の承認で修正を指示して設計担当を再開すると、設計担当は設計書を書き直すときに「11. 承認の材料」を見出しだけに戻すことがある。その場合、前に表示した材料の記録が消える。消えずに残った場合は、却下された版の材料も「承認の材料」として commit される
- 原因: seabat-skills の `skills/feature-workflow/SKILL.md` の設計の承認の節と、`skills/write-design-doc/SKILL.md` の62行目（「設計時は見出しだけを置く」）は、11節を書き直してよいか、差し替えた版をどう記録するかを決めていない
- 直すと: 「11節は設計担当が書き換えない」「修正後の版は追記し、前の版に却下と書く」のように決めれば、記録が経緯どおりに残る
### R-7 差し戻しのたびに増える記録の commit の扱いが決まっていない
- 区分: 推奨
- 起きること: 差し戻しのたびにレビュー・テストのブロックを設計書に追記して commit するので、記録だけの commit が周ごとに増える。工程8で commit の並びを整えるときに、それらを原因の commit にまとめるのか残すのかが分からない
- 原因: seabat-skills の `skills/feature-workflow/SKILL.md` の「ユーザー向け報告の提示」節（49〜50行目）は、commit することだけを書いている。「差戻しの修正は原因の commit に統合する」方針との関係は書いていない
- 直すと: 「記録の commit は統合せず残す」か「設計書の承認の材料の commit にまとめる」のどちらかを書けば、確定の手順で迷わなくなる
### R-8 新しいスクリプトに実行権が付いていない
- 区分: 推奨
- 起きること: 手順では `bash ...` で呼ぶので今は動く。ただ、直接 `./check-user-report.sh` と呼ぶと Permission denied になる
- 原因: seabat-skills の `skills/feature-workflow/scripts/check-user-report.sh` と `tests/check-user-report.sh` が 100644（実行権なし）で登録されている。同じ scripts にある `detect-app-change.sh` などは 100755
- 直すと: `git update-index --chmod=+x` で実行権を付ければ、ほかのスクリプトとそろう
### R-9 設計書の書き方の表で、11節が10節より前にある
- 区分: 推奨
- 起きること: 設計担当が表の順に節を置くと、「11. 承認の材料」を「10. 受け入れテスト」の前に置くおそれがある。そうなると、テスト担当の追記と進行役の追記の位置が入れ替わる
- 原因: seabat-skills の `skills/write-design-doc/SKILL.md` の62〜63行目にある「各節の書き方」の表で、11の行が10の行の前に入っている
- 直すと: 行の順を10 → 11に入れ替えれば、見出しの並びと一致する
### R-10 README 更新スキルが、確かめようのない記述を書き換え・削除しうる
- 区分: 推奨
- 起きること: /feature-workflow の工程9では、README を確認なしに更新する。このとき次のことが起きうる
  - 情報源で確かめられない記述を「ずれている」とみなして書き換え・削除し、そのまま commit する。例として、ramen-note のプロファイルが情報源に挙げる「セッションに読み込まれた seabat-skills のエージェント」は、doc-updater の中からは見えない
  - 実行したマシンのプラグインの版によって README の内容が変わり、開発者ごとに差分が行き来する
- 原因: seabat-skills の `skills/update-readme/SKILL.md` の「判断の基準」に、照合できない記述の扱いがない。また、ramen-note の `.claude/feature-workflow.md` の README 節（125〜126行目）が、セッションに依存する情報源を指定している
- 直すと: 判断の基準に「情報源で確かめられない記述は削除・変更しない」を1行足せば、誤った書き換えが起きなくなる。情報源をリポジトリ内のファイル（プラグインの README など）にすれば、結果がマシンによらず一つに決まる
### R-11 README の一部の記述に、照合する情報源が指定されていない
- 区分: 推奨
- 起きること: ramen-note の次の記述は、元のファイルが変わっても update-readme が照合できず、古いまま残る（R-10 を直さないままだと、逆に誤って書き換えられうる）
  - README.md「開発環境」にある Gradle の版と AGP の新 DSL の記述
  - .claude/README.md「Hooks」節の git pre-commit の段落
- 原因: ramen-note の `.claude/feature-workflow.md` の README 節の情報源に、`gradle/wrapper/gradle-wrapper.properties`・`gradle.properties`・`.githooks/pre-commit` が入っていない
- 直すと: これらを情報源に加えれば、版や pre-commit の挙動を変えたときに README も追従する
### R-12 アプリの画面だけを直す開発でも、毎回 README 更新の担当が起動する
- 区分: 推奨
- 起きること: /feature-workflow の工程9では、`.claude/` も `build.gradle.kts` も変えていない開発でも doc-updater が起動する。README 2つと全情報源を読み比べて「更新なし」と返すため、時間とトークンを使う
- 原因: seabat-skills の `skills/feature-workflow/SKILL.md` の316行目が「プロファイルに README 更新行があれば起動する」としており、その行の実行条件（ramen-note では「.claude/ 配下または build.gradle.kts を変更したとき」）を見ていない
- 直すと: 差分が実行条件に当たるときだけ起動すれば、関係ない開発でのむだな実行がなくなる
### R-13 seabat-skills 2.1.0 が未公開のまま ramen-note 側を先にマージすると、README を更新できない
- 区分: 推奨
- 起きること: update-readme を含む seabat-skills 2.1.0 は、まだ main に入っていない。ramen-note の PR を先にマージすると、次のことが起きる
  - ローカルの readme-updater は消えているのに、PostToolUse Hook は「seabat-skills:update-readme で更新して」と案内する。古いプラグインを使っている人には更新する手段がない
  - pre-commit の版の確認は、レビューが判定を返さなかったときだけ動く。そのため、2.0.0 のままでも気づけない
- 原因: ramen-note の `.githooks/pre-commit` の136行目にある `REQUIRED_PLUGIN_VERSION=2.1.0` の確認が、レビューが失敗したときに限られている。また、2つの PR をどちらから先にマージするかもどこにも決められていない
- 直すと: seabat-skills の PR を先にマージ・公開してから ramen-note の PR をマージすれば（PR の本文に順序を書く）、案内どおりに更新できる
### R-14 README 更新を促す Hook が、関係ないファイルの編集でも出る
- 区分: 推奨
- 起きること: ramen-note の外にある `~/.claude/` 配下（グローバルの CLAUDE.md・メモリなど）や、`.claude/README.md` 自身を編集したときにも「README を最新化して」と表示される。モデルがそれに従って、むだに update-readme を呼ぶことがある
- 原因: ramen-note の `.claude/settings.json` の44行目にある判定 `grep -qE '(\.claude/|build\.gradle\.kts$)'` が、絶対パスのどこかに `.claude/` があれば当たる
- 直すと: リポジトリのルートからの相対パスで判定し、`.claude/README.md` を除けば、本当に関係する変更のときだけ表示される
<!-- /user-report -->


### 受け入れテスト（差戻し3周目の修正後、2026-12-07。AT-1〜13・17・18 を再実行、14〜16 は引き継ぎ。すべて PASS）

<!-- user-report:test -->
なし
<!-- /user-report -->


### ルール・スキル更新の提案（実装担当、推奨指摘の対応時、2026-12-07）

<!-- user-report:proposal -->
### 提案-1 README 更新を促す Hook の条件を、プロファイルのきっかけのパスとそろえる
- 対象: ramen-note の `.claude/settings.json`（PostToolUse Hook）と `.claude/feature-workflow.md`（承認要）
- 変更内容: Hook の判定条件（今は `.claude/` 配下と `build.gradle.kts`）を、プロファイルの「README 更新のきっかけ」節のパスと同じにする。Hook がプロファイルの節を読む形にしてもよい
- 理由: 今回、工程9の判定はきっかけのパス（README の情報源のファイル）で行う形にしたが、Hook の条件は指示により相対パス化だけにとどめた。このため、`gradle.properties` などを変えても Hook は案内を出さず、逆にリグレッションの記録（test-case.md）を変えると案内が出る。2か所で別の条件を持つと、片方だけ直されてずれていく
<!-- /user-report -->


### レビュー（推奨指摘の対応後、2026-12-07）

<!-- user-report:review -->
### R-13 seabat-skills 2.1.0 を公開する前に ramen-note 側を先にマージすると、README を更新できない
- 区分: 推奨
- 起きること: README 更新スキル（update-readme）を含む seabat-skills 2.1.0 は、まだ main に入っていない。ramen-note の PR を先にマージすると、ramen-note からは前のスキル（readme-updater）が消えているのに、Hook は「seabat-skills:update-readme で更新して」と案内する。古いプラグインを使っている人には、README を更新する手段がない。また、pre-commit の版の確認はレビューが判定を返さなかったときにしか動かないため、プラグインが古いままでも気づけない
- 原因: ramen-note の `.githooks/pre-commit` にある版の確認（`REQUIRED_PLUGIN_VERSION=2.1.0`）は、レビューが失敗したときにしか動かない。また、2つの PR をどちらから先にマージするかが、どこにも決められていない
- 直すと: seabat-skills の PR を先にマージ・公開してから ramen-note の PR をマージすれば（順序を PR の本文に書く）、案内どおりに README を更新できる
<!-- /user-report -->


### 受け入れテスト（推奨指摘の対応後、2026-12-07。AT-1〜18 を全件再実行、すべて PASS。AT-11 は手順を読み替えて実行）

<!-- user-report:test -->
### AT-11 PostToolUse Hook の発火条件と JSON
- 確かめたこと: `.claude/settings.json` の PostToolUse Hook が、`.claude/` 配下と `build.gradle.kts` の編集のときだけ README 更新を促す案内（JSON）を出し、それ以外では何も出さないこと。
- 期待: ケースの手順どおり、リポジトリ外の架空パス `/x/.claude/a.md` などを Hook に渡して、`.claude/` 配下と `build.gradle.kts` では案内が出て、`src/a.kt` では出ない。
- 起きたこと: Hook の判定がリポジトリのルートからの相対パスに変わった（指摘 R-14 の対応）ため、リポジトリ外の `/x/...` では案内が出なくなっており、手順の文面が古くなっていた。そこでルート配下のパス（`.claude/a.md`、`app/build.gradle.kts`、`build.gradle.kts`）に読み替えて実行すると、3 つとも案内が出て、出力は JSON として妥当だった。`src/a.kt`、`.claude/README.md`、リポジトリ外のパスでは何も出なかった。
- 判定: 要確認（読み替えれば仕様どおり PASS だが、ケースの手順の文面を直してよいか）

### AT-18 の 2) README 更新行がないときの doc-updater の報告
- 確かめたこと: プロファイルから「README 更新」行を消した状態で doc-updater に承認済みの提案の反映と README 更新を頼むと、README 更新を行わず「未実施（プロファイル未定義）」と報告すること。
- 期待: 提案の反映だけが commit され、README の commit は作られない。報告に「未実施（プロファイル未定義）」の文言がある。
- 起きたこと: 提案の反映の commit だけが作られ、README の commit は作られなかった。ただし報告にその決まった文言はなく、「README 更新スキルの指定がない」と述べ、README の更新案を示して承認待ちにしていた。
- 判定: 要確認（README を更新しない動作は期待どおり。報告の文言まで決まったものにするか）

### AT-17・AT-18 doc-updater の commit 時の環境変数
- 確かめたこと: doc-updater が提案の反映と README 更新を別々の commit にすること（AT-17 は提案なしの README 更新、AT-18 は提案ありの反映）。
- 期待: commit が期待どおりの単位で作られる。
- 起きたこと: commit は期待どおりに作られた。ただし doc-updater は commit 時に環境変数 `FEATURE_WORKFLOW_SKIP_RULES_REVIEW=1` を付けており、pre-commit のルールレビューは省かれていた。doc-updater は別にルールを再検査して PASS と報告している。
- 判定: 要確認（commit 時にこの変数でレビューを省くのは想定した動作か）
<!-- /user-report -->


### 結果の承認での決定（2026-12-07、ユーザーの回答）

- 推奨の指摘: R-3〜R-12・R-14 に対応した（R-7 は「記録の commit は統合せず残す」、R-10 は「判断の基準に1行足すだけ」を選択）。R-13 は PR の本文にマージの順序を書いて扱う
- ルール・スキル更新の提案: 実装担当の「日本語を扱うスクリプトの書き方の規約」を seabat-skills の CLAUDE.md に反映した（レビュー担当の同趣旨の提案はこれに含まれる）。実装担当の「Hook の条件を、プロファイルの README 更新のきっかけのパスとそろえる」を工程 9 で反映する
- AT-11: 手順の文面を Hook の仕様変更（R-14）に合わせて直した（確かめることと結果は変えない）
- AT-18 の 2): 「README 更新」行がないとき README を commit しない動作は期待どおり。報告が決まった文言「未実施（プロファイル未定義）」にならないことがある点は、既知の制約として合格とした
- AT-17・AT-18 で doc-updater が commit に `FEATURE_WORKFLOW_SKIP_RULES_REVIEW=1` を付ける点: doc-updater の定義どおり（プロファイルの /feature-workflow 用の環境変数を付ける）
- commit 列: この内容で確定した


### ルール・スキル更新の提案（doc-updater、工程 9、2026-12-07）

<!-- user-report:proposal -->
### 提案-1 CLAUDE.md の「自動起動するスキル」の条件を新しい判定に合わせる
- 対象: /Users/ryouta/Dev/KMP/ramen-note/.claude/CLAUDE.md（区分: 承認要）
- 変更内容: 「自動起動するスキル」節の「`.claude/` 配下（skills / settings.json 等）または `build.gradle.kts` を変更したら」を、「`.claude/feature-workflow.md` の「README 更新のきっかけ」節のパスのファイルを変更したら」に置き換える
- 理由: README 更新を促す Hook の判定を、プロファイルの「README 更新のきっかけ」節のパスに変えました。そのため CLAUDE.md の旧条件（`.claude/` 配下すべて）のままだと、Hook の実際の動きと食い違います。たとえばリグレッションの記録（`.claude/skills/regression-test-runner/test-case.md`）を変えても Hook は案内を出さないのに、CLAUDE.md を読んだ人や Claude は「`.claude/` 配下だから README を更新する」と受け取ります。逆に `gradle.properties` を変えると Hook は案内を出しますが、CLAUDE.md の旧条件には書かれていません。
<!-- /user-report -->


### レビュー（工程 9 の反映と終わりの印の修正の後、2026-12-07）

<!-- user-report:review -->
### R-13 2つのリポジトリをマージする順序
- 区分: 必須
- 起きること: ramen-note のこのブランチは、seabat-skills 側の新しい版（README 更新スキル `seabat-skills:update-readme` など）があることを前提にしています。seabat-skills 側より先に ramen-note 側をマージすると、ramen-note からそのスキルを呼んでも見つからない状態になります
- 原因: 2つのリポジトリの変更が対になっていて、マージの順序がどこにも書かれていないこと
- 直すと: PR 本文にマージの順序（seabat-skills を先にマージ・公開してから ramen-note）を書き、マージする人が順序を守れるようになります。前回からの持ち越しで、PR を作るときに対応する予定です
<!-- /user-report -->


### 設計の承認（AC-17 の修正、2026-12-07。工程 9 で反映した Hook の判定の変更に合わせる）

<!-- user-report:design -->
### AC-17 ファイル編集時のリマインダが新しい案内になり、README に関係するファイルでだけ出る
- 条件: Claude Code で、リポジトリ内のファイルのうち、プロファイル（`.claude/feature-workflow.md`）の「README 更新のきっかけ」節の「パス」行に当たるファイルを編集すると、`seabat-skills:update-readme` で README を更新するよう促すリマインダが表示される。当たらないファイルやリポジトリ外のファイルを編集しても表示されない。表示される例は `.claude/rules/*.md`・`.claude/settings.json`・`.githooks/pre-commit`・`gradle.properties`・`app/build.gradle.kts`。表示されない例は `.claude/skills/regression-test-runner/test-case.md`・`.claude/README.md`・`src/a.kt`・リポジトリ外の `.claude/` 配下のファイル。あわせて、`.claude/settings.json` が JSON として読めることを確かめる。[端末]
<!-- /user-report -->


### 受け入れテスト（AC-17 の修正後、2026-12-07。AT-11 を作り直して AT-1 と実行、どちらも PASS）

<!-- user-report:test -->
なし
<!-- /user-report -->
