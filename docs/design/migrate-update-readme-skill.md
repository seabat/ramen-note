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
| AC-17 | [ramen-note] Claude Code で `.claude/` 配下のファイルを編集すると `seabat-skills:update-readme` での README 更新を促すリマインダが表示され、`.claude/` 配下・`build.gradle.kts` 以外のファイルの編集では表示されない。`.claude/settings.json` は JSON として読める | [端末] |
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
| AT-11 | AC-17 | コマンド | ローカル | PostToolUse Hook の発火条件と JSON | 1) `jq . $R/.claude/settings.json` 2) Hook の `command` を jq で取り出し、`{"tool_input":{"file_path":"/x/.claude/a.md"}}` と `{"tool_input":{"file_path":"/x/src/a.kt"}}` と `{"tool_input":{"file_path":"/x/app/build.gradle.kts"}}` を標準入力に渡して `bash -c` で実行 | 1) JSON として読める 2) `.claude/` 配下と `build.gradle.kts` では `seabat-skills:update-readme` を促す `additionalContext` を出力し、`src/a.kt` では何も出力しない | 対象外 | 対象外 | PASS (2026-12-07) |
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
