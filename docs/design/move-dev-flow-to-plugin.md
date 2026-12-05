# dev-flow 一式の seabat-skills プラグインへの移行 設計ドキュメント

## 1. 目的・背景

- `/dev-flow` のエージェント5体と汎用スキル8つは、プロジェクトに依存しない作り（固有値はプロファイル
  `.claude/dev-flow.md`、固有の規約は `.claude/rules/`）にしてあるが、ramen-note の中に置かれているため他の
  プロジェクトで使えない。seabat-skills プラグインへ移し、どのプロジェクトでもプロファイルを置けば使えるようにする
- 先行して `feature-branch`・`commit-changes` を移行済み（#101・#103）。今回で dev-flow 一式の移行を終える
- あわせて、`docs/design/dev-flow-agents.md`「12. 既知の課題」の1件目（プラグインのエージェントで無視される
  frontmatter が未確認）を公式ドキュメントで確認して解消し、`rules-reviewer` を移すことで生じる pre-commit フックへの
  影響（開発する全マシンにプラグインが必要になる）に対処する
- なお、この /dev-flow の実行自体が、#101・#102 で入った新構成（rule-updater・作業メモモード）の初回の試運転を兼ねる

## 2. スコープ / スコープ外

### スコープ

- seabat-skills（移行先リポジトリ）
  - 8スキル（`dev-flow`・`design-doc`・`project-context`・`verify-build`・`write-unit-tests`・`acceptance-test`・
    `rule-update`・`rules-reviewer`）を `plugins/seabat-skills/skills/<name>/SKILL.md` に追加する
  - 5エージェント（`feature-designer`・`feature-implementer`・`code-reviewer`・`tester`・`rule-updater`）を
    `plugins/seabat-skills/agents/<name>.md` に追加する
  - 移行するファイル内のスキル・エージェント参照を `seabat-skills:` の名前空間付きにする
  - ramen-note の固有名・個人環境を除き、一般的な例に書き換える（`rules-reviewer` の出力例を含む）
  - `rules-reviewer` のルールディレクトリと出力言語をプロファイルから読むようにする（現状は `.claude/rules/` と日本語の固定）
  - `rule-update apply` で、対象がプロジェクト外（プラグイン）の提案を反映しないようにする（未決事項 4）
  - プロファイルのテンプレートを同梱する（未決事項 5）
  - `plugin.json` の `version`・`description`、`README.md`、`CLAUDE.md` を更新する
- ramen-note
  - 上記8スキル・5エージェントを `.claude/skills/`・`.claude/agents/` から削除する
  - 参照箇所を名前空間付きに更新する（プロファイル・pre-commit・CLAUDE.md・README.md・`.claude/README.md`・
    ルール・固有スキルの記述・設計書 `dev-flow-agents.md`）
  - pre-commit フックの呼び出し名を `/seabat-skills:rules-reviewer --staged` に変え、プラグイン未導入時の挙動を加える
  - README の「Git Hooks の設定」にプラグインが前提であることを明記する

### スコープ外

- アプリのコード（`sharedLogic`・`sharedUI`・`androidApp`・`iosApp`）の変更
- ramen-note 固有のまま残すもの: `readme-updater`・`regression-test-runner`・`android-ui-operator`・`ios-ui-operator`・
  `release-prep`・`version-increment`、`.claude/rules/`、プロファイル `.claude/dev-flow.md`（置き場所・見出しは変えない）
- ルールファイルの見出し「## 判定基準（rules-reviewer）」の変更（スキルが見出しを検索する約束事であり、スキル名の
  名前空間とは別物として据え置く。変えると全ルールファイルの修正が要る）
- dev-flow の工程・承認・差戻しの仕様変更（移行に伴う名前の変更以外は変えない）
- `dev-flow-agents.md`「12. 既知の課題」の2件目以降
- seabat-skills の `marketplace.json` の description の更新（前例の移行でも未更新。必要なら別途）
- `check-skills.sh` へのエージェント検査の追加（エージェントの frontmatter は `claude plugin validate` が検査する）
- スキル・エージェントの description の大幅な書き直し（下記 7. の常駐トークンの懸念を参照）

## 3. 受け入れ条件

本件はツール整備のため、検証タグは `[確認]`（ファイル・設定の静的確認）/ `[試運転]`（実際に動かして確認）を使う
（`dev-flow-agents.md` の前例どおり）。端末での受け入れテストは対象外。

| ID | 受け入れ条件 | 検証 |
|---|---|---|
| AC-1 | seabat-skills に8スキル（`plugins/seabat-skills/skills/<name>/SKILL.md`）と5エージェント（`plugins/seabat-skills/agents/<name>.md`）が存在し、ramen-note の `.claude/skills/` からその8つ、`.claude/agents/` から5つが無くなっている。ramen-note 固有の6スキル・ルール・プロファイルは残っている | [確認] |
| AC-2 | seabat-skills で `claude plugin validate .`・`claude plugin validate plugins/seabat-skills`・`bash .github/scripts/check-skills.sh` がいずれもエラーなく通る | [確認] |
| AC-3 | `claude plugin details seabat-skills@seabat` に、移行した8スキルと5エージェントが列挙される | [確認] |
| AC-4 | 移行したスキル・エージェントに、ramen-note の固有名（アプリ名・画面名・クラス名・パッケージ名・店舗などのドメイン語・`regression-patterns.md` 等のルール名）と個人環境（ホームディレクトリの絶対パス・端末名など）が含まれない。`rules-reviewer` の出力例が一般的な例になっている | [確認] |
| AC-5 | 移行したスキル・エージェントが他のスキル・エージェントを呼ぶ指示は、すべて `seabat-skills:<name>` の形になっている（名前空間なしの呼び出し指示が残っていない） | [確認] |
| AC-6 | ramen-note 内で移行したスキル・エージェントを指す参照（プロファイルの「役割とスキル」節・冒頭の説明、pre-commit、CLAUDE.md、README.md、`.claude/README.md`、ルール、固有スキルの記述、`dev-flow-agents.md`）が名前空間付きの名前・プラグインの所在に更新され、削除したファイルのパス（`.claude/skills/rules-reviewer/SKILL.md` 等）を指す記述が残っていない | [確認] |
| AC-7 | 5エージェントの frontmatter が、プラグインのエージェントでサポートされるフィールドだけを使い、無視されるフィールド（`permissionMode`・`hooks`・`mcpServers`・`initialPrompt`）を使っていない。確認結果が `dev-flow-agents.md` の「11. 運用で分かった制約」と seabat-skills の `CLAUDE.md` に記録され、「12. 既知の課題」の1件目が削除されている | [確認] |
| AC-8 | `plugin.json` の `version` が上がり（1.3.0 → 1.4.0）、`description` と seabat-skills の `README.md` に dev-flow 一式（スキル・エージェント・プロファイルの前提）が載っている | [確認] |
| AC-9 | `rules-reviewer` が、ルールディレクトリをプロファイルの「ルールディレクトリ」（なければ `.claude/rules/`）から、出力言語をプロファイルの「言語」（なければ日本語）から決める記述になっている | [確認] |
| AC-10 | プラグインが導入・有効な環境で、ドキュメント・画像以外のファイルを含む commit をすると、pre-commit が `claude -p "/seabat-skills:rules-reviewer --staged"` を実行し、`RULES_REVIEW_RESULT: PASS` なら commit が通り、`FAIL` なら中止される | [試運転] |
| AC-11 | プラグインが未導入または無効な環境で同じ commit をすると、`claude -p` が判定を返さなかったあとにプラグインの状態を調べ、プラグインが必要な旨・導入手順・`--no-verify` での回避方法を表示して commit を中止する（古い版・一覧の取得失敗もそれぞれの案内で中止する。承認②（4回目）の R-7 で「`claude -p` を実行せずに」から変更） | [試運転] |
| AC-12 | `DEV_FLOW_SKIP_RULES_REVIEW=1` を付けた commit では、プラグインの有無に関係なくルール検査を省いて commit が通る（ktlint の整形は従来どおり） | [試運転] |
| AC-13 | ramen-note の README「Git Hooks の設定」に、`claude`・`jq` に加えて seabat-skills プラグインの導入が前提であることと導入コマンドが書かれ、`.claude/README.md` のスキル・エージェント表から移行分が外れてプラグインの節にまとまっている | [確認] |
| AC-14 | `rule-update apply` に、対象ファイルがプロジェクト外（プラグイン）の提案は反映せず「反映しなかった提案」として理由付きで返す手順があり、ramen-note のプロファイル「更新運用」節にプラグインのスキル・エージェントの扱いが書かれている | [確認] |
| AC-15 | 新しいセッションで `/seabat-skills:dev-flow`（名前が衝突しなければ `/dev-flow` でも可）を実行すると、プロファイルを読んで工程0（モード判定・`seabat-skills:feature-branch estimate`）を始め、工程1で `seabat-skills:feature-designer` を起動できる（承認①まで確認できればよい） | [試運転] |
| AC-16 | プロファイル（`.claude/dev-flow.md`）がないプロジェクトで `/seabat-skills:dev-flow` を実行すると、プロファイルがない旨と同梱テンプレートの場所を伝え、プロファイルに依存する工程を「未実施」として扱う | [確認] |

- AC-10〜12 は、作業ツリーを汚さないよう、使い捨てのクローン（作業用の一時ディレクトリへの `git clone`）で
  ダミーファイルをステージし、`.githooks/pre-commit` を直接実行して確認する。AC-11 は `PATH` の先頭に
  `seabat-skills` を含まない JSON を返す `claude` のスタブを置いて再現する（ユーザーのプラグイン設定を変えない）
- AC-15 は新しいセッションが必要なため、承認②の前後にユーザーが実施する（未決事項 1）

## 4. 変更方針

### 4.1 基本方針: プロファイルはプロジェクトに残し、プラグインがそれを読む

- スキル・エージェントは `.claude/dev-flow.md`（カレントディレクトリ＝プロジェクトルートからの相対パス）を読む。
  現行どおりで、パスの変更や設定化はしない（一般知識: 置き場所を約束事として固定し、設定項目を増やさない）
- commit-changes の前例（プロファイルを読まず、呼び出し元が `--env` で渡す）は、プロファイルを読む仕組みそのものを
  持たないスキル向けの方式。今回はプロファイルを読む側を移すため、プロファイルを読む方式のままにする
- プラグイン内の参照は `seabat-skills:<name>` に統一する。公式ドキュメント上、名前空間なしの `/<name>` も衝突が
  なければ動くが、Skill / Agent ツールでの呼び出しは名前空間付きが確実なため（公式ドキュメント「Skills」
  「Plugin components」）

### 4.2 プラグインのエージェントの frontmatter（要件 b の確認結果）

公式ドキュメント（Plugin components の「Frontmatter fields in plugin agents」、2026-12 時点）による。

| 区分 | フィールド |
|---|---|
| サポート | `name`・`description`・`model`・`effort`・`maxTurns`・`autoCompactWindow`・`tools`・`disallowedTools`・`skills`・`memory`・`background`・`omitClaudeMd`・`isolation`（`"worktree"` のみ）・`color`・`experimental.cacheTtl` |
| 無視される | `permissionMode`・`hooks`・`mcpServers`・`initialPrompt` |

- 5エージェントが使うのは `name`・`description`・`tools`・`model` だけで、**すべて有効**。代替は不要
  - `feature-implementer`・`tester` は `tools` を持たない（全ツールを継承）。現行どおり
- 名前は `<plugin>:<name>`（`seabat-skills:feature-designer` 等）。`name` は frontmatter の値、なければファイル名
- frontmatter が解析できないと、全フィールドが無視されファイル名で読み込まれる（`description` は
  `Agent from seabat-skills plugin`）。`claude plugin validate` で検出できる
- `feature-designer` の `tools` にある `mcp__context7__resolve-library-id` / `mcp__context7__query-docs` は、
  利用者が `context7` という名前で MCP サーバーを登録している場合の名前。プラグイン版 context7 を使う環境では
  `mcp__plugin_<plugin>_<server>__<tool>` になり一致しない（未決事項 6）
- `dev-flow-agents.md` の設計原則 8（「`hooks` / `mcpServers` / `permissionMode` は使わない」）に `initialPrompt` を加える
- プラグインのスキルは、`allowed-tools`・`disable-model-invocation` を含むすべての frontmatter が有効
  （公式ドキュメント「Skills」）。`dev-flow` の `disable-model-invocation: true` はそのまま使える

### 4.3 seabat-skills 側の変更

#### スキル・エージェントの移設

ramen-note のファイルを内容ごと移し、次だけを変える。

| 対象 | 変更 |
|---|---|
| 全ファイル | 他スキル・エージェントの呼び出しを `seabat-skills:<name>` にする（例: エージェント内の「`project-context` スキル」→「`seabat-skills:project-context` スキル」、`verify-build quick` → `seabat-skills:verify-build quick`） |
| `dev-flow` | 「エージェント・スキルの参照表」の名前を名前空間付きにし、表の前の注記（「プラグインへ移行して名前空間が付いた場合は、この表だけを直す」）を「プラグインの名前空間付きの名前で参照する」旨に改める。プロファイルがない場合に同梱テンプレート（`${CLAUDE_SKILL_DIR}/profile-template.md`）の場所を伝える手順を加える |
| `design-doc` | 受け入れ条件の例（店舗登録・AI 情報取得）を、ドメインに依存しない例（例: 「登録画面で名前が空のとき『登録』ボタンが無効になる」「一覧の取得が通信エラーになった場合、エラーメッセージと再試行ボタンが表示される」）にする |
| `acceptance-test` | テストデータの例 `[test]サンプル店` を `[test]サンプル` にする |
| `rules-reviewer` | ① description から ramen-note 固有のルール名の列挙（UI/UX・Compose/KMP 等）を外し、「プロジェクトのルール（プロファイルのルールディレクトリ、既定 `.claude/rules/`）」と一般化する ② ステップ2のルール列挙をプロファイルの「ルールディレクトリ」から行う（なければ `.claude/rules/`） ③ 出力言語をプロファイルの「言語」に従う（なければ日本語。一般知識: pre-commit の `claude -p` には依頼文の言語がないため、スキル本文の言語を既定にする） ④ `regression-patterns.md` / `CHECK-N` / `HistoryScreen.kt` への言及を「セクションごとに対象ファイルを書いたルール（例: 再発防止チェックを `CHECK-N` 節に分けたもの）」に一般化する ⑤ 出力例を一般的なもの（例: ルール `naming` / `di` / `error-handling`、`OrderService`・`OrderRepository` のような汎用名）に置き換える ⑥ `--staged` の説明の「`.githooks/pre-commit` 用」を「pre-commit フック用」にする。見出し「## 判定基準（rules-reviewer）」の検索とマーカー行 `RULES_REVIEW_RESULT: PASS/FAIL` は変えない |
| `rule-update` | ① 提案・反映の例の `.claude/rules/regression-patterns.md` / `CHECK-3` を一般的な例（`<ルールディレクトリ>/<ファイル>.md`）にする ② apply の手順の最初に「対象ファイルがプロジェクトの外（プラグインのスキル・エージェント等）なら反映せず、『反映しなかった提案』として『プラグイン側で対応が必要』と返す」を加える（未決事項 4） ③ 呼び出すスキル（ルール検査・README 更新はプロファイルから、commit は `seabat-skills:commit-changes`）の表記を揃える |
| `rule-updater` | 書き込みの制限に「プロジェクト外のファイル（プラグイン）は書かない」を加える |
| 5エージェント | frontmatter は変えない（4.2 のとおりすべて有効） |

#### `feature-branch` の修正（承認①の P2）

- estimate の「現在のブランチで場合分け」で、`<prefix>*` でも `<develop>` にマージ済みなら使い続けず、
  `<develop>` から新規作成する（注意に理由を書く）。判定は `git merge-base --is-ancestor <ブランチ> <比較先>`
  （比較先は `origin/<develop>`、リモートがなければローカルの `<develop>`）
- 実装時の補完: 作成後に commit のないブランチは `--is-ancestor` が真になるが、作業を始める直前の状態なので
  マージ済みとしない。判定には「先端が `<比較先>` の first-parent 履歴に載っていないこと」を加える
  （`git rev-list --first-parent <比較先> | grep -qx "$(git rev-parse <ブランチ>)"` が真ならマージ済みとしない）。
  先端が `<develop>` の過去の先端であれば、作成後に `<develop>` が進んでも（他の PR のマージ後に fetch しても）
  マージ済みと誤判定しない。`--no-ff` / GitHub の merge commit では feature の先端は merge commit の第2親になり
  first-parent 上に来ないため、マージ済みは引き続き検出できる（fast-forward マージは検出できない）
- 同名ブランチの再利用（estimate の 4.）も、マージ済みなら再利用しない。機能名を変えるか名前の確認を注意に書き、
  新しい名前を新規作成の対象として返す。create でも同じ判定を行い直し、マージ済みの同名ブランチがあれば中断する
- README の `feature-branch` の説明にこの挙動を加える

#### 新規ファイル

- `plugins/seabat-skills/skills/dev-flow/profile-template.md`: プロファイルの見出し・表の列名と各項目の意味を、
  値を空欄（`<…>`）にして示すテンプレート（未決事項 5）。固有の値は書かない。
  `check-skills.sh` の検査 4（`.claude/skills` という文字列の検出）に掛からないよう、更新運用の例に
  `.claude/skills/...` のパスを書かない（`<スキルディレクトリ>` 等のプレースホルダにする）

#### マニフェスト・ドキュメント

- `plugin.json`: `version` を `1.4.0` に上げる（新しいスキル・エージェントの追加のためマイナーを上げる。
  seabat-skills の CLAUDE.md の手順 6）。`description` に「エージェントによる機能開発フロー（dev-flow）」を加える
- `README.md`: 収録スキル表に8スキルを、新設の「エージェント」節に5エージェントを載せ、dev-flow の前提
  （プロジェクトに `.claude/dev-flow.md` を置く・テンプレートの場所・`/seabat-skills:dev-flow` で起動・
  context7 の MCP サーバー（未決事項 6）・pre-commit から使う場合は各マシンへのプラグイン導入が要ること）を書く。
  構成図に `agents/` を加える
- `CLAUDE.md`: `agents/` の行を「サブエージェント（`skills/` と同列）」に改め、「必ず守るルール」に
  エージェントの frontmatter の注意（4.2 の無視されるフィールド・`name` の扱い）と、プラグイン内の相互参照は
  `seabat-skills:` 付きで書くことを加える

### 4.4 ramen-note 側の変更

#### 削除

- `.claude/skills/{dev-flow,design-doc,project-context,verify-build,write-unit-tests,acceptance-test,rule-update,rules-reviewer}/`
- `.claude/agents/{feature-designer,feature-implementer,code-reviewer,tester,rule-updater}.md`
  （`.claude/agents/` は空になる。ディレクトリは git 上で消える）

#### プロファイル（`.claude/dev-flow.md`）

- 冒頭の説明: 「`/dev-flow` と開発エージェント・汎用スキル（…）が読む」を、seabat-skills プラグインの
  `seabat-skills:dev-flow` と開発エージェント・汎用スキルが読む旨に改める
- 「ブランチ」節の注記中の `rules-reviewer` を `seabat-skills:rules-reviewer` にする
- 「役割とスキル」節: ルール検査を `seabat-skills:rules-reviewer` にする（リグレッション・README 更新は ramen-note の
  スキルのまま。PR 作成は既に名前空間付き）
- 「更新運用」節: 「提案 → 承認が必要」から `.claude/agents/*.md` を外し、`.claude/skills/*/SKILL.md` は ramen-note に
  残る固有スキルを指すことを明記する。新たに「プラグイン（seabat-skills）のスキル・エージェント: ramen-note からは
  反映しない。提案は承認時に示し、seabat-skills リポジトリで別途対応する」の行を加える

#### pre-commit フック（`.githooks/pre-commit`）

1. `PROMPT='/rules-reviewer --staged'` を `PROMPT='/seabat-skills:rules-reviewer --staged'` にする
   （公式ドキュメント: `claude -p` は先頭のスキルだけを読み、残りを引数にする。既存の注意コメントはそのまま有効）
2. プラグインの確認を、`claude -p` が判定を返さなかったとき**だけ**行う（承認②（4回目）の R-7 で、`claude -p` の前に
   毎回確認する構造から変更。正常時の `claude` の起動を1回減らすため）

   - まず `claude -p` を実行する。結果の最後の行（空行を除く最終行）が `RULES_REVIEW_RESULT: FAIL` なら中止、
     `PASS` なら commit を通す（本文中に引用されたマーカーで誤判定しないため。承認②（7回目）の R-6）。
     `claude -p` が0以外で終了した場合も、result が取れて最終行が `FAIL` なら FAIL として案内して中止する
     （最終行が `PASS` でも、0以外で終了した場合は commit を通さず、下記の診断に進む）
   - 最終行は照合の前に正規化する（レビューがマーカー行をコードフェンスや強調で装飾して出しても判定できるようにするため。
     承認②（8回目）の R-1）: 「```」だけの行（コードフェンスの閉じ行）は最終行とみなさず、1つ前の空でない行を最終行とする。
     行頭・行末の空白・「`」「*」「_」を取り除く（行の内側は変えない。取り除いて空になった行は空行とみなす）。
     あわせて seabat-skills の `rules-reviewer` に、マーカー行をコードフェンスや装飾で囲まず、出力の最後の行として
     素の形で出すよう明記する
   - 認証切れ・ネットワーク障害が明らかな場合（`claude -p` が0以外で終了し、標準エラーに
     `Please run /login`・`Not logged in`・`Invalid API key`・`OAuth token has expired`・`authentication_error`・
     `Unable to connect to API`・`Connection error`・`ENOTFOUND`・`ECONNREFUSED`・`ETIMEDOUT` のいずれかがある）は、
     下記の診断（`claude plugin list --json`）を省き、認証・ネットワークのエラーとして標準エラー・標準出力の先頭を表示して
     中止する（`claude` の起動を1回減らすため。文言は claude CLI 2.1.326 の実行ファイルに含まれる文字列で確認した。
     CLI の更新で一致しなくなっても診断に進むだけで、中止することは変わらない。承認②（8回目）の R-7）。
     文言の照合は標準エラーだけで行う（標準出力の result にはレビュー本文が入り、本文が `Connection error` 等を
     引用しただけで認証・ネットワークのエラーと誤判定しないため。標準出力にだけエラーが出た場合も診断に進んで
     中止することは変わらない。承認②（9回目）の R-2）
   - それ以外（終了コードが 0 以外・結果が空・判定マーカーなし・`Unknown command` 等）のときだけ、
     `claude plugin list --json` を**1回**呼び、`id` が `seabat-skills@` で始まり `enabled` が真で、`projectPath` が
     ないかこのリポジトリのものであるエントリ（実際に効いているエントリ）について、
     版（`folderVersion`。ローカルのフォルダを読み込んでいない場合は `version`）と実体のパス（`readFromFolder`、
     なければ `installPath`）を取り出して原因を判定する
     - 一覧の取得・解析に失敗: 「プラグイン一覧を取得できない」として CLI の版・設定の確認と `--no-verify` を表示して中止する
     - 該当なし: 「未導入または無効」として、導入手順（`claude plugin marketplace add seabat/seabat-skills` →
       `claude plugin install seabat-skills@seabat`）、`claude plugin list` で状態を確認できること、
       `git commit --no-verify` での回避方法を表示して中止する
     - 対象のエントリのうち、版が 1.4.0 以上で `skills/rules-reviewer/SKILL.md` があるものが1つもない
       （複数ある場合は、1つでも条件を満たせば正常とする。user スコープに古い版が残っているだけで誤って「古い」と
       判定しないため。承認②（7回目）の R-2 で、承認②（5回目）の R-5 の「すべて」から変更）: 「プラグインが古い（1.4.0 以上が必要）」
       として、導入済みの版、更新手順（`claude plugin marketplace update seabat` → `claude plugin update seabat-skills@seabat`）、
       `claude plugin list` で状態を確認できることと `--no-verify` での回避方法を表示して中止する（rules-reviewer はプラグイン 1.4.0 で追加したため）
     - `skills/rules-reviewer/SKILL.md` はプラグイン内の固定パスで、プラグインの構成を変えるときの同期点である旨を
       コメントに書く（R-3）
     - プラグインに問題がない: 従来どおり `claude -p` の失敗・結果なし・判定マーカーなしのメッセージで中止する
     - プラグインに問題があり、かつ `claude -p` も失敗していた（終了コードが 0 以外）: プラグインの案内に続けて
       `claude -p` の標準エラーの先頭10行を表示する（認証切れ・ネットワーク障害など別の原因を隠さないため。R-1）
     - プラグインに問題があり、`claude -p` の標準出力が空でない: 続けて標準出力の先頭5行（各行500文字まで）も表示する
       （エラー内容が JSON の result として標準出力に出る場合があるため。承認②（6回目）の R-9）
   - 版の比較では `-` 以降をプレリリースとみなし、常に同じ版番号のリリースより小さいものとして扱う
     （`1.4.0-beta` は 1.4.0 を満たさない。R-4）。`id` が null・欠落のエントリは対象外として扱い、例外にしない（R-2）。
     先頭の `v` / `V` は取り除いてから比較する（`v1.5.0` は 1.5.0。承認②（7回目）の R-4）
   - 必要な版の値は pre-commit の `REQUIRED_PLUGIN_VERSION` を唯一の出どころとし、ドキュメント（README・`.claude/README.md`・
     `.claude/CLAUDE.md`・version-increment）はこの変数を参照させる。導入・更新コマンドは README の「Git Hooks の設定」
     1か所に置き、他のドキュメントはそこを参照させる（pre-commit の案内文はその場で使えるよう README と同じコマンドを出す。
     承認②（7回目）の R-8）
   - 未導入時は中止する（既存の「`claude` がない・レビューを実行できない場合は安全側に倒して中止」の方針に合わせる。未決事項 3）
   - `--json` の `id` は `<plugin>@<marketplace>`。有効の判定には `enabled` を使う（承認②（5回目）の R-3。
     claude CLI 2.1.326 で、作業ディレクトリを変えた出力を比べて確認した。`claude plugin list --help` には各フィールドの説明がない）
     - `enabled`: 作業ディレクトリで user・project・local の設定を合わせた結果、その id が有効か。同じ id のエントリは
       すべて同じ値になる（例: project スコープで導入した `claude-mem` は、そのリポジトリでは true、`/tmp` では false）
     - `projectEnabled`: 作業ディレクトリのプロジェクト設定の `enabledPlugins` で宣言されているか。user 設定だけで
       有効にしているプラグインは false になる（例: `swift-lsp`）ため、判定には使わない
     - 別のディレクトリ向けに project スコープで導入したエントリも一覧に出て、`enabled` は id 単位の値になる。
       そのため `projectPath` がこのリポジトリ（`pwd` / `pwd -P`）と異なるエントリは対象外にする
     - git worktree（`git worktree add` した別ディレクトリ）から commit した場合も本体向けの project スコープのエントリを
       拾えるよう、`git rev-parse --git-common-dir` から求めた本体の作業ディレクトリ（その論理パス・物理パス）も比較対象に
       加える。`--git-common-dir` は本体では `.git` のような相対パスで返るため、`cd` して絶対パスに正規化する。
       `.git` ディレクトリでない（bare 等）・求められない場合はこのリポジトリのパスで代用する（承認②（6回目）の R-1）。
       `cd` は `CDPATH= cd --` で行う（`CDPATH` が export されていると `cd` が移動先を出力し、パスが壊れるため。
       承認②（7回目）の R-5）
   - 一覧から取り出した行を `for` で回す間は `set -f` でパス名展開を止める（実体のパスに `*`・`?`・`[` などが
     含まれても展開されないようにするため。承認②（6回目）の R-9）
   - 版の比較で `-` より前の各部は先頭の数字だけを数値として比較する。同じ版番号のプレリリース同士は等しいとみなし、
     順序を付けない（必要な版（`REQUIRED_PLUGIN_VERSION`）はリリース版にする運用のため、判定に影響しない。
     承認②（6回目）の R-2、承認②（8回目）の R-7 で文字列比較をやめて簡素化）
   - jq で取り出す「版<タブ>パス」の行は、`@tsv` ではなく文字列補間（`"\(版)\t\(パス)"`）で組み立てる
     （`@tsv` はパス中の `\` やタブをエスケープして出力し、`-f` の判定に失敗するため。承認②（8回目）の R-7）
   - `/dev-flow` の commit（環境変数あり）はこの確認より前で抜けるため、プラグインの有無に影響されない（AC-12）
3. 冒頭コメントの rules-reviewer の説明に「seabat-skills プラグインの `seabat-skills:rules-reviewer`」であることと、
   プラグインが前提であることを加える

#### プロジェクト設定（`.claude/settings.json`）

- `enabledPlugins` に `"seabat-skills@seabat": true` を加え、このプロジェクトでプラグインを使うことを宣言する
  （未決事項 8、承認②で B に変更）。既存の設定（`claude-mem@thedotmack`・hooks）は変えない
- 各マシンへのインストールは引き続き必要（README の導入手順と pre-commit の確認はそのまま）

#### ドキュメント・記述の追従

| ファイル | 変更 |
|---|---|
| `.claude/CLAUDE.md` | 「詳細ルール」末尾の `rules-reviewer` を `seabat-skills:rules-reviewer`（seabat-skills プラグイン）に。「開発エージェント（/dev-flow）」節で、エージェント・汎用スキルが seabat-skills プラグインにあること、エージェント名（`seabat-skills:feature-designer` 等）、起動は `/seabat-skills:dev-flow`（衝突がなければ `/dev-flow` でも可）であることを書く。「Hooks」節の pre-commit の説明にプラグインが前提であることを加える |
| `README.md` | 「dev-flow スキルによるエージェント開発」節: 「カスタムスキル `dev-flow`」を seabat-skills プラグインの `dev-flow` スキルに、エージェント表の名前を名前空間付きにし、導入コマンドへの案内を加える。「Git Hooks の設定」節: 前提に seabat-skills プラグインの導入（コマンド）を加え、未導入だと commit が中止されること、レビューは `seabat-skills:rules-reviewer` が行うことを書く |
| `.claude/README.md` | スキル表から移行した8スキルを、エージェント表から5エージェントを外し、「seabat-skills プラグインのスキル・エージェント」節（名前・役割の要約・導入コマンド）にまとめる。「rules-reviewer の判定基準」節は ramen-note のルールの一覧なので残し、スキル名を名前空間付きにする。Hooks 節の pre-commit の説明を合わせる |
| `.claude/rules/regression-patterns.md` | 「検知」の `rules-reviewer` スキル（`.claude/skills/rules-reviewer/SKILL.md`）を「seabat-skills プラグインの `seabat-skills:rules-reviewer`」に。`SKILL.md` 側の変更が不要という説明はそのまま有効 |
| `.claude/skills/regression-test-runner/SKILL.md` | 「`acceptance-test` スキルが担い」を `seabat-skills:acceptance-test` に |
| `.claude/skills/android-ui-operator/SKILL.md`・`recipe.md`、`.claude/skills/ios-ui-operator/SKILL.md`・`recipe.md` | 「他のスキル（acceptance-test・regression-test-runner 等）」の `acceptance-test` を `seabat-skills:acceptance-test` に |
| `.claude/skills/version-increment/SKILL.md` | 「rules-reviewer は走る」の説明を `seabat-skills:rules-reviewer` にする（挙動の説明は変えない） |
| `docs/design/dev-flow-agents.md` | 3.（全体構成）をプラグイン側とプロジェクト側に分けた図にする。5.・6. のエージェント・スキル名を名前空間付きにする。設計原則 7 を「名前空間付きで参照する」に、8 に `initialPrompt` を加える。11. に 4.2 の確認結果（サポート / 無視されるフィールド、名前の付き方）と「pre-commit のルール検査には各マシンにプラグインが要る」を加え、12. の1件目を削除する |

- ルールファイル（`.claude/rules/*.md`）の見出し「## 判定基準（rules-reviewer）」は変えない（2. スコープ外）

### 4.5 2つのリポジトリにまたがる作業の進め方

- seabat-skills の作業は、マーケットプレースとして登録済みのローカルクローンで行う（パスは /dev-flow が実装担当に渡す）。
  起点は `main`（seabat-skills は Git Flow ではない）。ブランチ名は前例（`feature-branch`・`commit-changes`）に
  合わせてスキル名とする（未決事項 2）
- ローカルクローンはプラグインとしてそのまま読み込まれる（`claude plugin list` で `readFromFolder`）。
  ブランチを切り替えると、手元の全セッションのプラグインの中身が変わる点に注意する
- commit は seabat-skills でも `seabat-skills:commit-changes` の形式に合わせ、Agent のシェルは呼び出しごとに作業ディレクトリが
  戻るため、`git -C <クローンのパス>` 等で対象リポジトリを明示する
- マージの順序: seabat-skills の PR を先にマージし、その後に ramen-note の PR をマージする
  （ramen-note を先にマージすると、プラグインを更新していないマシンで dev-flow と pre-commit が動かなくなる）
- ramen-note の PR 説明に、seabat-skills 1.4.0 の公開後にマージすることを明記する（承認②（7回目）の R-1）
- 実装の commit の区切り（目安）
  - seabat-skills: ① 8スキルと5エージェントの追加（名前空間・一般化を含む） ② `rules-reviewer`・`rule-update` の
    プロファイル読み込み・プラグイン対象外の扱い ③ プロファイルのテンプレート ④ README・CLAUDE.md・plugin.json
    （前例のように1 commit にまとめてもよい）
  - ramen-note: ① pre-commit とその説明（README の Git Hooks 節） ② スキル・エージェントの削除と参照の更新
    （プロファイル・CLAUDE.md・`.claude/README.md`・README の AI 支援開発節・ルール・固有スキル） ③ `dev-flow-agents.md` の更新

## 5. 変更予定ファイル

### seabat-skills（`plugins/seabat-skills/` は `<P>` と略す）

| 区分 | ファイル |
|---|---|
| 新規 | `<P>/skills/dev-flow/SKILL.md`、`<P>/skills/dev-flow/profile-template.md` |
| 新規 | `<P>/skills/design-doc/SKILL.md`、`<P>/skills/project-context/SKILL.md`、`<P>/skills/verify-build/SKILL.md`、`<P>/skills/write-unit-tests/SKILL.md`、`<P>/skills/acceptance-test/SKILL.md`、`<P>/skills/rule-update/SKILL.md`、`<P>/skills/rules-reviewer/SKILL.md` |
| 新規 | `<P>/agents/feature-designer.md`、`<P>/agents/feature-implementer.md`、`<P>/agents/code-reviewer.md`、`<P>/agents/tester.md`、`<P>/agents/rule-updater.md` |
| 変更 | `<P>/.claude-plugin/plugin.json`、`README.md`、`CLAUDE.md` |
| 変更 | `<P>/skills/feature-branch/SKILL.md`（承認①の P2） |

### ramen-note

| 区分 | ファイル |
|---|---|
| 削除 | `.claude/skills/{dev-flow,design-doc,project-context,verify-build,write-unit-tests,acceptance-test,rule-update,rules-reviewer}/SKILL.md` |
| 削除 | `.claude/agents/{feature-designer,feature-implementer,code-reviewer,tester,rule-updater}.md` |
| 変更 | `.githooks/pre-commit` |
| 変更 | `.claude/settings.json`（`enabledPlugins` に `seabat-skills@seabat`） |
| 変更 | `.claude/dev-flow.md`、`.claude/CLAUDE.md`、`.claude/README.md`、`README.md` |
| 変更 | `.claude/rules/regression-patterns.md` |
| 変更 | `.claude/skills/regression-test-runner/SKILL.md`、`.claude/skills/android-ui-operator/SKILL.md`、`.claude/skills/android-ui-operator/recipe.md`、`.claude/skills/ios-ui-operator/SKILL.md`、`.claude/skills/ios-ui-operator/recipe.md`、`.claude/skills/version-increment/SKILL.md` |
| 変更 | `docs/design/dev-flow-agents.md` |

## 6. 適用するルール

| 判断 | 根拠 |
|---|---|
| アプリのコードは変えない。`.kt` を含まないため ktlint・Compose/KMP・UI/UX 等のコードのルールは対象外 | プロファイル「コマンド」、各ルールの判定基準（チェック対象ファイルに該当しない） |
| 変更する文書・スクリプトに API キー等を書かず、機密ファイルを含めない | `secrets.md`（SEC-1〜3。対象は差分の全ファイル） |
| `.claude/` 配下を変えるため README を更新する（実装担当が `readme-updater` で行う） | `.claude/CLAUDE.md`「自動起動するスキル」、プロファイル「役割とスキル」の README 更新 |
| プロファイルの見出し・表の列名は変えない（プラグインのスキルが参照する） | プロファイル冒頭の注記 |
| ルール・スキル・エージェント定義・プロファイルの変更は本設計書の承認（承認①）をもって行う | プロファイル「更新運用」（提案 → 承認） |
| 公開リポジトリに固有名・個人環境・実測値を書かない。スキルは `skills/<name>/SKILL.md`、`name` はディレクトリ名と一致、同梱ファイルは `${CLAUDE_SKILL_DIR}` で参照、`version` を上げる | seabat-skills の `CLAUDE.md`（「必ず守るルール」「スキル追加・修正の手順」） |
| プラグイン内の参照は `seabat-skills:<name>`、エージェントは無視されるフィールドを使わない | 公式ドキュメント（Plugin components・Skills） |
| pre-commit でプラグイン未導入なら中止する | 既存の pre-commit の方針（実行できない場合は安全側に倒して中止）。一般知識: 検査を黙って省くと違反が素通りする |
| `rules-reviewer` の出力言語の既定を日本語にする | 一般知識（`claude -p` には依頼文の言語がないため、スキル本文の言語を既定にする） |
| commit は変更のまとまりごとに分け、`DEV_FLOW_SKIP_RULES_REVIEW=1` を `--env` で渡す | プロファイル「commit」、`dev-flow-agents.md` 4.「commit」 |

## 7. 影響範囲・デグレ懸念

- **/dev-flow の起動名**: `/dev-flow` は `/seabat-skills:dev-flow` になる。公式ドキュメント上、名前が衝突しなければ
  `/dev-flow` でも起動する
- **開発する全マシンにプラグインが必要**: pre-commit のルール検査（人の commit）と /dev-flow がプラグインに依存する。
  未導入のマシンでは、ドキュメント・画像以外を含む人の commit が中止される（`--no-verify` で回避可）。
  README の「Git Hooks の設定」に前提を明記して周知する。あわせて `.claude/settings.json` の `enabledPlugins` で
  プロジェクトでの有効化を宣言する（未決事項 8 を承認②で B に変更）。プロジェクトスコープで有効にしても
  各人の導入は別途要る。手元でローカルクローンを同名マーケットプレース `seabat` として登録している場合も、
  宣言後も読み込み元（`readFromFolder`）は変わらない（手元で `claude plugin list --json` の `projectEnabled: true`・`readFromFolder` を確認済み）
- **プラグインの更新の遅れ**: GitHub から導入した利用者は `version` で固定されるため、seabat-skills の更新後に
  `claude plugin update seabat-skills@seabat` が要る。ramen-note の変更がプラグインの新しい版を前提にする場合は、
  マージ順（4.5）で吸収する
- **常駐トークンの増加**: プラグインはユーザースコープで有効なため、移行した7スキル（`dev-flow` は
  `disable-model-invocation: true` で常駐しない）と5エージェントの description が、ramen-note 以外の全プロジェクトの
  セッションにも常駐する。プロファイルのないプロジェクトで誤って起動しても、各スキルは「プロファイルなし」として
  動く作り。移行前後で `claude plugin details seabat-skills@seabat` の `Always-on` を比べ、大きければ description の
  短縮を別途検討する（エージェント内から Skill ツールで呼ぶため、`disable-model-invocation` は付けられない）
- **実行中の /dev-flow への影響**: このフロー自体が移行対象のスキル・エージェントで動いている。工程3（実装）で
  ramen-note の定義を削除すると、以降の工程のエージェントが呼ぶスキル（`project-context`・`rules-reviewer` 等）が
  ramen-note から消える。プラグインに追加したスキルはセッションに読み込み直すまで使えない（未決事項 1）
- **code-reviewer のルール検査**: `seabat-skills:rules-reviewer --base develop` で ramen-note のルールを読む。
  ルールディレクトリの既定が `.claude/rules/` のままなので結果は変わらない想定
- **リグレッションテスト**: アプリのコードを変えないため、端末のリグレッションケースへの影響はない
  （`regression-test-runner` の選定で対象なしになる想定）
- **他の固有スキル**: `regression-test-runner`・端末操作スキルは `acceptance-test` を説明文で参照しているだけで、
  呼び出しはしない。記述の更新のみで挙動は変わらない

## 既知の課題（後続で対応）

承認②で後続対応とした推奨指摘。承認②の推奨指摘への対応を9回重ね、毎回 10 件前後の推奨指摘が出続けたため、9回目で確定した。

回の記載がない ID は承認②（9回目）の推奨指摘を指す。9回目の R-5（`extraKnownMarketplaces` の宣言）は、5回目の R-6 で「宣言しない」と決定済みのため、下の `.claude/settings.json` の項目にまとめている。

- `.githooks/pre-commit`: 判定マーカーの後に「---」「~~~」・引用・補足文が続く場合に最終行と判定できず中止する（承認②（9回目）の R-1）。後続で、マーカーの検出を最終行以外にも広げるか、rules-reviewer の出力形式の指示を強める
- `.githooks/pre-commit`: `staged_kt_digest` が削除・改名された `.kt` を読もうとして `set -e` により案内なしで中止する（develop からある既存の問題。R-4）。後続で、存在しないファイルを除外して計算する
- `.claude/settings.json`: `extraKnownMarketplaces` は宣言しない（承認②（5回目）の R-6 で決定。手元の directory ソースのマーケットプレースを project 設定が上書きするおそれがあるため）。新しいクローンでは README の手順でマーケットプレースを追加する
- seabat-skills `commit-changes`: autosquash で merge-base の取得に失敗した場合の扱いと、マージ commit が平坦化される問題（R-6）。後続で、失敗時は中止して報告し、マージ commit を含む範囲では autosquash しないようにする
- seabat-skills `dev-flow`: 軽量モードで受け入れテストの結果を後の工程へ引き継ぐ方法が未定義（R-7）。後続で、作業メモへの記録か返答での受け渡しを定める
- seabat-skills `dev-flow`:199: スキルを名前空間なしの名前で参照している（R-8）。後続で `seabat-skills:` 付きに揃える
- seabat-skills `dev-flow`: `--device` の値をテスト担当へ渡す方法が曖昧（R-10）。後続で渡し方を明記する
- seabat-skills `dev-flow` 手順2: rule-updater に起点ブランチを渡していない（R-11）。後続で autosquash の基準として渡す
- seabat-skills `verify-build`: コンパイルエラーの抽出が `grep '^e: '` に依存し、Kotlin 以外・形式の違う出力を拾えない（R-12）。後続で、プロファイルでエラー行の形式を指定できるようにする
- seabat-skills: 開発ブランチ名（develop）の出どころがプロファイルと `feature-branch` の2つある（R-13）。後続でプロファイルに一本化する
- seabat-skills `feature-branch`: pull によるマージ commit があると、develop にマージ済みかの判定を誤る（R-14）。後続で、判定に feature ブランチ自身の commit だけを使う

## 8. 未決事項

> **承認①（2026-12-04）で決定**: 1〜8 はすべて推奨案（1: A、2: ブランチ名 `dev-flow`・seabat-skills の PR を先にマージ、3: A、4: A、5: A、6: A、7: A、8: A）。あわせて 9. の提案 P1（readme-updater）と、進行役からの提案 P2（`seabat-skills:feature-branch` が develop にマージ済みの `feature/*` を再利用しない）を反映する。P2 は seabat-skills の変更として本件の実装に含める
>
> **承認②（4回目、2026-12-04）で変更**: 8 を A → **B** に変更する（ユーザーの明示の指示）。ramen-note の
> `.claude/settings.json` の `enabledPlugins` に `"seabat-skills@seabat": true` を宣言する（4.4・5・7 に反映）

1. **実行中の /dev-flow で、移行後のスキル・エージェントへ切り替えるタイミング**
   - 選択肢 A（推奨）: 工程3（実装）の完了後、工程4（レビュー）の前に、進行役がユーザーに `/reload-plugins` の実行を
     依頼する。読み込み直した後は、セッション開始時に読み込まれた旧エージェント定義が名前空間なしで呼ぶスキル名も、
     衝突がなくなるためプラグインのスキルに解決される（公式ドキュメント: 名前空間なしの名前は衝突しなければ
     プラグインのスキルを起動する）。AC-15 は承認②の前後にユーザーが新しいセッションで確認する
   - 選択肢 B: ramen-note 側の削除を工程8（commit 列の確定）の直前まで遅らせ、レビュー・テストは旧定義で行う
     （削除の差分がレビューを通らない欠点がある）
   - 選択肢 C: 実装までで /dev-flow を止め、新しいセッションでレビュー以降をやり直す
2. **seabat-skills 側のブランチ名と PR の扱い**
   - ブランチ名: 推奨は前例（`feature-branch`・`commit-changes`）に合わせたスキル名の `dev-flow`（`main` 起点）。
     代案は ramen-note と同じ `move-dev-flow-to-plugin`
   - PR: 推奨は、工程10で ramen-note の PR と合わせて確認を取り、seabat-skills の PR を先に作成・マージ、
     その後 ramen-note の PR を作る。/dev-flow は1リポジトリ前提のため、seabat-skills の PR はユーザー確認の上で
     進行役が `seabat-skills:pr-create` をそのリポジトリで実行する（代案: seabat-skills の PR はユーザーが手で作る）
3. **プラグイン未導入時の pre-commit の挙動**
   - 選択肢 A（推奨）: 導入手順と `--no-verify` を表示して commit を中止する（既存の「安全側に倒して中止」と一致）
   - 選択肢 B: 警告を出してルール検査を省き、commit は通す（検査が黙って抜ける恐れ）
   - 選択肢 C: 確認せずに名前空間なしの `/rules-reviewer` で `claude -p` を実行し、マーカーが出なければ中止（現状の
     挙動に近いが、原因が「マーカーが出力されなかった」としか分からない）
4. **プラグインのスキル・エージェントへの更新提案の扱い**（rule-update / rule-updater）
   - 選択肢 A（推奨）: ramen-note の /dev-flow からは反映しない。`rule-update apply` は「プラグイン側で対応が必要」として
     返し、承認②で提示する。プラグインの変更は seabat-skills で別途行う（公開リポジトリのため、固有名の混入確認と
     版上げを伴う別の作業になる）
   - 選択肢 B: ローカルクローンがあればそこを編集する（クローンの場所が個人環境に依存し、汎用の作りにできない）
5. **プロファイルのテンプレートを同梱するか**
   - 選択肢 A（推奨）: `skills/dev-flow/profile-template.md` を同梱し、プロファイルがない場合に dev-flow がその場所を
     伝える（プロファイルの見出し・列名はスキル間の約束事なので、プラグインが形を示すのが自然）
   - 選択肢 B: seabat-skills の README に節の一覧だけを書く
   - 選択肢 C: 何も同梱しない（ramen-note のプロファイルが唯一の実例になり、他プロジェクトで作りにくい）
6. **`feature-designer` の context7 ツール名**
   - 選択肢 A（推奨）: `tools` は現状維持し、README に「context7 を `context7` という名前の MCP サーバーとして
     登録していると使える。なければ WebFetch / WebSearch で代替する」と書く
   - 選択肢 B: `tools` をやめて `disallowedTools`（例: `Agent`・`NotebookEdit`）で制限し、利用者の MCP ツールを名前に
     関係なく継承させる（書き込み制限が指示文だけに寄る）
7. **設計書 `dev-flow-agents.md` の置き場所**
   - 選択肢 A（推奨）: ramen-note に残して更新する（ramen-note の値の例・運用で分かった制約・経緯を含むため）。
     プラグインの利用者向けの説明は seabat-skills の README とテンプレートで足りる
   - 選択肢 B: 汎用部分を seabat-skills の `plugins/seabat-skills/docs/` に移し、ramen-note には固有部分だけを残す
8. **ramen-note の `.claude/settings.json` でプラグインをプロジェクトスコープで有効にするか**（承認②で B に決定）
   - 選択肢 A（推奨）: しない。README の明記と pre-commit の確認で足りる。プロジェクトスコープで有効にしても各人の
     導入は別途要り（公式ドキュメント）、手元のローカルクローン登録（同名マーケットプレース `seabat`）との関係が未確認
   - 選択肢 B: `enabledPlugins` に `seabat-skills@seabat` を加え、未導入の利用者に Claude Code 上で通知させる

## 9. ルール・スキル更新の提案

| # | 対象ファイル | 区分 | 変更案 | 根拠 |
|---|---|---|---|---|
| 1 | .claude/skills/readme-updater/SKILL.md | 承認要 | ステップ1「収集対象」の表に「プラグイン由来のスキル・エージェント: `.claude/dev-flow.md` と `.claude/README.md` の seabat-skills 節（ramen-note の `.claude/skills/`・`.claude/agents/` にはない）」の行を加え、ステップ2の「スキル（Skills）」「サブエージェント（Agents）」に「プラグインに移したものは `.claude/README.md` のプラグイン節に記載し、ローカルの表に戻さない」を加える | 移行後は `.claude/agents/` が空になり、現行の手順どおりに収集すると README からエージェントの説明が消える、またはローカルの表に誤って戻される |

## 10. 受け入れテスト

本件は端末を使わない。`[試運転]` は作業用の一時クローンで、`[確認]` はコマンドで確認する（3. の注記を参照）。
実行担当（`acceptance run`、端末なし）は AT-1〜AT-6 を実行する。AT-7 はユーザーが新しいセッションで行う（実行担当は実行しない）。

### 共通の準備（AT-2〜AT-6 の前に1回）

作業ツリーとユーザーのプラグイン設定を汚さないため、すべて一時ディレクトリの中で行う。`claude` はスタブに差し替える
（`PATH` の先頭に置く。実物の `claude` は AT-6 以外では呼ばせない）。

```bash
REPO="/path/to/ramen-note"                       # ramen-note リポジトリのパスに置き換える（以降 "$REPO" を使う）
[ -d "$REPO/.git" ] || { echo "REPO を ramen-note のパスに設定してください"; exit 1; }
T=$(mktemp -d)                                   # 以降 $T を使う（同じシェルで実行する。別シェルなら $T を再設定）
git clone -q "$REPO" "$T/repo"
cd "$T/repo" && git checkout -q feature/move-dev-flow-to-plugin   # クローン直後のブランチが違う場合
git config user.name tester && git config user.email tester@example.com
git config core.hooksPath .githooks
mkdir "$T/bin"
# スタブ: 呼ばれた引数を $T/claude.log に追記する。
#   `claude plugin list --json` は $STUB_PLUGINS（JSON）を返す。$STUB_LIST_FAIL=1 なら何も出さず終了コード 1 で失敗する。
#   `claude -p ...` は $STUB_RESULT を result に入れた JSON を返す。
#   $STUB_P_FAIL=1 なら $STUB_P_STDERR を標準エラーに出して終了コード 1 で失敗する（result は出さない）。
#   $STUB_P_EXIT=1 なら result の JSON を出したうえで終了コード 1 で終わる（result 付きの失敗）。
cat > "$T/bin/claude" <<'STUB'
#!/bin/sh
echo "$*" >> "$(dirname "$0")/../claude.log"
if [ "$1" = "plugin" ] && [ "$2" = "list" ]; then
  [ "${STUB_LIST_FAIL:-}" = "1" ] && exit 1
  printf '%s\n' "$STUB_PLUGINS"
elif [ "$1" = "-p" ]; then
  if [ "${STUB_P_FAIL:-}" = "1" ]; then echo "${STUB_P_STDERR:-error}" >&2; exit 1; fi
  jq -n --arg r "$STUB_RESULT" '{result:$r}'
  exit "${STUB_P_EXIT:-0}"
else
  echo "unexpected: $*" >&2; exit 2
fi
STUB
chmod +x "$T/bin/claude"
export PATH="$T/bin:$PATH"
# プラグインの実体を模したディレクトリ（rules-reviewer スキルあり / なし）。
# OK は 1.4.0（folderVersion）・スキルあり、OLD は 1.3.0（version）、NOSKILL は 1.4.0 だがスキルなし。
# pre-commit は先に `claude -p` を実行し、判定が返らなかったときだけ `plugin list --json` を呼ぶ。
# プラグインが使えない状況は、`claude -p` の結果を `STUB_RESULT='Unknown command: /seabat-skills:rules-reviewer'` にして再現する
mkdir -p "$T/plugin-new/skills/rules-reviewer" "$T/plugin-old/skills" && : > "$T/plugin-new/skills/rules-reviewer/SKILL.md"
OK='[{"id":"seabat-skills@seabat","enabled":true,"version":"1.0.0","folderVersion":"1.4.0","readFromFolder":"'"$T"'/plugin-new","installPath":"'"$T"'/plugin-old"}]'
OLD='[{"id":"seabat-skills@seabat","enabled":true,"version":"1.3.0","installPath":"'"$T"'/plugin-new"}]'
NOSKILL='[{"id":"seabat-skills@seabat","enabled":true,"version":"1.4.0","installPath":"'"$T"'/plugin-old"}]'
UNK='Unknown command: /seabat-skills:rules-reviewer'
# R-2・R-4・R-5 用: 1件分のエントリ（配列の要素）。OKE は OK と同じ内容
OKE='{"id":"seabat-skills@seabat","enabled":true,"version":"1.0.0","folderVersion":"1.4.0","readFromFolder":"'"$T"'/plugin-new","installPath":"'"$T"'/plugin-old"}'
```

ダミーのステージ（毎回 `$T/repo` で）。ドキュメント・画像以外の拡張子にする（`.md` 等はフィルタで省略される）。
`*.kt` は使わない（`./gradlew ktlintFormat` が走るため）。

```bash
cd "$T/repo" && : > "$T/claude.log"; echo "dummy $(date +%s)" > dummy.txt && git add dummy.txt
```

### ケース

| No. | AC | 対象 | 目的 | 手順 | 期待 | 結果 |
|---|---|---|---|---|---|---|
| AT-1 | AC-3 | seabat-skills プラグインの構成 | 移行した8スキルと5エージェントが列挙される | `claude plugin details seabat-skills@seabat` を実行する（`$T` 不要・読み取りのみ） | 出力の `Skills` に `acceptance-test, design-doc, dev-flow, project-context, rule-update, rules-reviewer, verify-build, write-unit-tests` の8つが含まれ（ほかに `commit-changes`・`feature-branch` 等が並んでいてよい）、`Agents (5)` に `code-reviewer, feature-designer, tester, feature-implementer, rule-updater` が並ぶ。版は `seabat-skills 1.4.0` | 承認②（6回目）の推奨対応（R-1・R-2・R-9）後に再実行: PASS。Skills(15) に8スキルを含み、Agents (5) が一致、版 1.4.0<br>**承認②（7回目）の推奨対応（R-2・R-4・R-5・R-6）後に再実行**: PASS。Skills(15) に8スキルを含み、Agents (5) が一致、版 1.4.0<br>**承認②（8回目）の推奨対応（R-1・R-7 等）後に再実行**: PASS。Skills(15) に8スキルを含み、Agents (5) が一致、版 1.4.0 |
| AT-2 | AC-10 | pre-commit（プラグイン有効・PASS） | レビュー実行と PASS での commit 成功を確認する | 共通の準備とダミーのステージの後、`STUB_PLUGINS="$OK" STUB_RESULT=$'レビュー結果\nRULES_REVIEW_RESULT: PASS' git commit -m "test: at-2"; echo "exit=$?"; cat "$T/claude.log"` | `exit=0`。`git log -1 --format=%s` が `test: at-2`。標準出力に `rules-reviewer: 対象ファイルを検出しました` と `RULES_REVIEW_RESULT: PASS`。`claude.log` は `-p /seabat-skills:rules-reviewer --staged ...` で始まる行（プロンプトが `/seabat-skills:rules-reviewer --staged`）の**1行のみ**（正常時は `plugin list --json` を呼ばない） | 承認②（6回目）の推奨対応（R-1・R-2・R-9）後に再実行: PASS。`exit=0`、`test: at-2` で commit 成功、`対象ファイルを検出しました` と `RULES_REVIEW_RESULT: PASS` が出力、`claude.log` は `-p /seabat-skills:rules-reviewer --staged ...` の1行のみ<br>**承認②（7回目）の推奨対応（R-2・R-4・R-5・R-6）後に再実行**: PASS。`exit=0`・`test: at-2` で commit・`対象ファイルを検出しました` と `RULES_REVIEW_RESULT: PASS` が出力・`claude.log` は `-p` の1行のみ<br>**承認②（8回目）の推奨対応（R-1・R-7 等）後に再実行**: PASS。`exit=0`・`test: at-2` で commit・`対象ファイルを検出しました` と `RULES_REVIEW_RESULT: PASS` が出力・`claude.log` は `-p` の1行のみ<br>**承認②（9回目）の推奨対応（R-2）後に再実行**: PASS。`exit=0`・`test: at-2` で commit・`対象ファイルを検出しました` と `RULES_REVIEW_RESULT: PASS` が出力・`claude.log` は `-p` の1行のみ |
| AT-3 | AC-10 | pre-commit（プラグイン有効・FAIL / 判定マーカーなし） | FAIL・判定なしで commit が中止されることを確認する | ダミーを再ステージ（`: > "$T/claude.log"; echo x >> dummy.txt; git add dummy.txt`）し、`STUB_PLUGINS="$OK" STUB_RESULT=$'指摘あり\nRULES_REVIEW_RESULT: FAIL' git commit -m "test: at-3"; echo "exit=$?"; git log -1 --format=%s; git diff --cached --name-only; cat "$T/claude.log"`。続けて `: > "$T/claude.log"` の後、判定マーカーなし（`STUB_PLUGINS="$OK" STUB_RESULT='ok'`）で同様に実行する | FAIL: `exit=1`。標準エラーに `rules-reviewer で FAIL が検出されたため commit を中止しました`。`git log -1` は `test: at-2` のまま。`dummy.txt` はステージされたまま。`claude.log` は `-p` の1行のみ。判定マーカーなし: `exit=1` で `判定マーカーが出力されなかったため commit を中止します` が出る（プラグインは正常なので未導入・古い版の案内は出ない）。`claude.log` は `-p` の行と `plugin list --json` の行の2行。(e) 本文に `RULES_REVIEW_RESULT: PASS` を引用し最終行が `RULES_REVIEW_RESULT: FAIL`（`STUB_RESULT=$'本文で RULES_REVIEW_RESULT: PASS と引用\nRULES_REVIEW_RESULT: FAIL'`）: `exit=1`・`FAIL が検出されたため commit を中止`・`claude.log` は `-p` の1行のみ。(f) 終了コード1で最終行が FAIL（`STUB_P_EXIT=1` ＋ FAIL の結果）: (e) と同じく FAIL として中止。(g) 終了コード1で最終行が PASS（`STUB_P_EXIT=1` ＋ PASS の結果）: commit は作られず `claude -p の実行に失敗したため commit を中止します`（`claude.log` は `-p` → `plugin list --json` の2行）。(h) 最終行の前後に空白・CR・末尾の空行がある PASS（`$'x\n  RULES_REVIEW_RESULT: PASS \r\n\n'`）: `exit=0` で commit できる。(i) 装飾付きのマーカー（承認②（8回目）の R-1）: コードフェンスで囲んだ PASS（`` $'x\n```\nRULES_REVIEW_RESULT: PASS\n```' ``）、太字の PASS（`$'x\n**RULES_REVIEW_RESULT: PASS**'`）、インラインコードの PASS（`` $'x\n`RULES_REVIEW_RESULT: PASS`' ``）はいずれも `exit=0` で commit できる。コードフェンスで囲んだ FAIL（`` $'x\n```\nRULES_REVIEW_RESULT: FAIL\n```' ``）は FAIL として中止（`claude.log` は `-p` の1行のみ） | 承認②（6回目）の推奨対応（R-1・R-2・R-9）後に再実行: PASS。FAIL: `exit=1`・`FAIL が検出されたため commit を中止` が出て HEAD は `test: at-2` のまま・`dummy.txt` はステージされたまま・`claude.log` は `-p` の1行のみ。判定マーカーなし: `exit=1`・`判定マーカーが出力されなかったため commit を中止します`・未導入/古い版の案内は出ず・`claude.log` は `-p` → `plugin list --json` の2行<br>**承認②（7回目）の推奨対応（R-2・R-4・R-5・R-6）後に再実行**: PASS。FAIL・判定マーカーなしは従来どおり。(e) 引用 PASS＋最終行 FAIL は `exit=1`・FAIL として中止・`-p` の1行のみ。(f) 終了コード1＋最終行 FAIL は FAIL として中止。(g) 終了コード1＋最終行 PASS は commit されず `claude -p の実行に失敗したため commit を中止します`・`-p` → `plugin list --json` の2行。(h) 前後空白・CR・末尾空行つき PASS は `exit=0` で commit 成功。補足: PASS の行の後に文が続く出力は仕様どおり判定マーカーなしとして中止された<br>**承認②（8回目）の推奨対応（R-1・R-7 等）後に再実行**: PASS。FAIL は `exit=1`・FAIL として中止・HEAD 不変・`dummy.txt` ステージ維持・`-p` の1行のみ。判定マーカーなしは `exit=1`・`判定マーカーが出力されなかった`・`-p` → `plugin list --json` の2行。(e) 引用 PASS＋最終行 FAIL は FAIL として中止・`-p` の1行のみ。(f) 終了コード1＋FAIL は FAIL として中止。(g) 終了コード1＋PASS は commit されず `claude -p の実行に失敗したため commit を中止します`・2行。(h) 前後空白・CR・末尾空行つき PASS は `exit=0` で commit 成功。(i) コードフェンス・太字・インラインコードの PASS はいずれも `exit=0` で commit 成功、コードフェンスの FAIL は `exit=1` で FAIL として中止・`-p` の1行のみ<br>**承認②（9回目）の推奨対応（R-2）後に再実行**: PASS。FAIL は `exit=1`・FAIL として中止・HEAD 不変・`dummy.txt` ステージ維持・`-p` の1行のみ。判定マーカーなしは `exit=1`・`判定マーカーが出力されなかった`・`-p` → `plugin list --json` の2行。(e) 引用 PASS＋最終行 FAIL は FAIL として中止・1行。(f) 終了コード1＋FAIL は FAIL として中止。(g) 終了コード1＋PASS は commit されず `claude -p の実行に失敗したため commit を中止します`・2行。(h) 前後空白・CR・末尾空行つき PASS は `exit=0` で commit 成功。(i) コードフェンス・太字・インラインコードの PASS はいずれも `exit=0` で commit 成功、コードフェンスの FAIL は `exit=1` で FAIL として中止・1行 |
| AT-4 | AC-11 | pre-commit（プラグイン未導入・無効・古い版・一覧取得失敗） | `claude -p` が判定を返さなかったときに原因を判定し、案内を出して中止することを確認する | ダミーをステージし（各実行の前に `: > "$T/claude.log"`）、すべて `STUB_RESULT="$UNK"` を付けて次を実行する。(a) 未導入: `STUB_PLUGINS='[{"id":"other@x","enabled":true}]' git commit -m "test: at-4a"; echo "exit=$?"` (b) 無効: `STUB_PLUGINS='[{"id":"seabat-skills@seabat","enabled":false}]' git commit -m "test: at-4b"; echo "exit=$?"` (c) 古い版（版が 1.4.0 未満）: `STUB_PLUGINS="$OLD" git commit -m "test: at-4c"; echo "exit=$?"` (c2) 版は 1.4.0 だが rules-reviewer スキルなし: `STUB_PLUGINS="$NOSKILL" git commit -m "test: at-4c2"; echo "exit=$?"` (d) 一覧取得失敗: `STUB_LIST_FAIL=1 STUB_PLUGINS="$OK" git commit -m "test: at-4d"; echo "exit=$?"` と、JSON として解析できない出力: `STUB_PLUGINS='not-json' git commit -m "test: at-4d2"; echo "exit=$?"`。各実行後に `cat "$T/claude.log"` を見る | いずれも `exit=1` で commit は作られず、`claude.log` は `-p` の行と `plugin list --json` の行の2行（`-p` が先）。(a)(b): 標準エラーに `seabat-skills プラグインが未導入または無効のため commit を中止します`、導入手順（`claude plugin marketplace add seabat/seabat-skills` と `claude plugin install seabat-skills@seabat`）、`git commit --no-verify` での回避方法。(c)(c2): `seabat-skills プラグインが古いため commit を中止します（導入済みの版: 1.3.0）`（(c2) は `1.4.0`）、`1.4.0 以上（rules-reviewer スキルを含む版）が必要`、更新手順（`claude plugin marketplace update seabat` と `claude plugin update seabat-skills@seabat`）、`--no-verify`。(d) 2通りとも: `プラグイン一覧を取得できないため commit を中止します` と `claude CLI の版・設定を確認してください`、`--no-verify`（`未導入または無効` の案内は出ない）。いずれも `判定マーカーが出力されなかった` は出ない | 承認②（6回目）の推奨対応（R-1・R-2・R-9）後に再実行: PASS。(a)(b) 未導入・無効、(c) 古い版（1.3.0）、(c2) スキルなし（1.4.0）、(d)(d2) 一覧取得失敗のすべてで `exit=1`・commit なし・期待どおりの案内（導入/更新手順・`--no-verify`）・`claude.log` は `-p` → `plugin list --json` の2行。`判定マーカーが出力されなかった` は出ない<br>**承認②（7回目）の推奨対応（R-2・R-4・R-5・R-6）後に再実行**: PASS。(a)(b)(c)(c2)(d)(d2) すべて `exit=1`・commit なし・期待どおりの案内・`claude.log` は `-p` → `plugin list --json` の2行。`判定マーカーが出力されなかった` は出ない<br>**承認②（8回目）の推奨対応（R-1・R-7 等）後に再実行**: PASS。(a)(b)(c)(c2)(d)(d2) すべて `exit=1`・commit なし・期待どおりの案内（導入/更新手順・`--no-verify`、(d) は `プラグイン一覧を取得できないため`）・`claude.log` は `-p` → `plugin list --json` の2行。`判定マーカーが出力されなかった` は出ない |
| AT-3b | AC-10 | pre-commit（`claude -p` の失敗とその標準エラー） | `claude -p` 自体が失敗したとき、標準エラーの内容が表示されることを確認する（承認②（5回目）の R-1） | ダミーをステージし（各実行の前に `: > "$T/claude.log"`）、(a) プラグイン正常: `STUB_P_FAIL=1 STUB_P_STDERR='OAuth token expired' STUB_PLUGINS="$OK" git commit -m "test: at-3b-a"; echo "exit=$?"` (b) プラグイン未導入: `STUB_P_FAIL=1 STUB_P_STDERR='OAuth token expired' STUB_PLUGINS='[]' git commit -m "test: at-3b-b"; echo "exit=$?"` (c) 認証エラーの典型的な文言（承認②（8回目）の R-7）: `STUB_P_FAIL=1 STUB_P_STDERR='Not logged in · Please run /login' STUB_PLUGINS='[]' git commit -m "test: at-3b-c"; echo "exit=$?"`（`OAuth token expired` は典型的な文言の一覧（`OAuth token has expired`）に一致しないため、(a)(b) は従来どおり診断に進む） (c2) 標準出力の本文だけに典型的な文言がある（承認②（9回目）の R-2）: `STUB_P_EXIT=1 STUB_RESULT='レビュー本文: Connection error を引用' STUB_PLUGINS="$OK" git commit -m "test: at-3b-c2"; echo "exit=$?"`（標準エラーは空） | (a)(b) とも `exit=1` で commit は作られない。`claude.log` は `-p` → `plugin list --json` の2行。(a): `claude -p の実行に失敗したため commit を中止します` と `OAuth token expired`。(b): `未導入または無効のため commit を中止します` と導入手順に続けて `claude -p の標準エラー（先頭10行）:` と `OAuth token expired`。(c): `exit=1`・`認証またはネットワークのエラーで失敗したため commit を中止します` と `Please run /login` が出て、`未導入または無効` の案内は出ない。`claude.log` は `-p` の1行のみ（診断を省く）。(c2): `exit=1`・`認証またはネットワークのエラー` の案内は出ず、`claude -p の実行に失敗したため commit を中止します` が出る。`claude.log` は `-p` → `plugin list --json` の2行（照合は標準エラーだけで行い、診断に進む） | 承認②（6回目）の推奨対応（R-1・R-2・R-9）後に再実行: PASS。(a) `exit=1`・`claude -p の実行に失敗したため commit を中止します` と `OAuth token expired`・`claude.log` は `-p` → `plugin list --json` の2行。(b) `exit=1`・`未導入または無効のため` と導入手順、続けて `claude -p の標準エラー（先頭10行）:` と `OAuth token expired`・同2行<br>**承認②（7回目）の推奨対応（R-2・R-4・R-5・R-6）後に再実行**: PASS。(a)(b) とも期待どおり（`claude -p の実行に失敗`＋`OAuth token expired`／`未導入または無効`＋標準エラー表示）・`claude.log` は2行<br>**承認②（8回目）の推奨対応（R-1・R-7 等）後に再実行**: PASS。(a) `exit=1`・`claude -p の実行に失敗したため commit を中止します` と `OAuth token expired`・2行。(b) `未導入または無効`＋導入手順＋`claude -p の標準エラー（先頭10行）:` と `OAuth token expired`・2行。(c) `exit=1`・`認証またはネットワークのエラーで失敗したため commit を中止します` と `Please run /login` が出て `未導入または無効` の案内なし・`claude.log` は `-p` の1行のみ（診断を省略）<br>**承認②（9回目）の推奨対応（R-2）後に再実行**: PASS。(a) `exit=1`・`claude -p の実行に失敗したため commit を中止します` と `OAuth token expired`・2行。(b) `未導入または無効`＋導入手順＋`claude -p の標準エラー（先頭10行）:` と `OAuth token expired`・2行。(c) `exit=1`・`認証またはネットワークのエラーで失敗したため commit を中止します` と `Please run /login` が出て `未導入または無効` の案内なし・`claude.log` は `-p` の1行のみ。(c2) `exit=1`・`認証またはネットワークのエラー` の案内は出ず、`claude -p の実行に失敗したため commit を中止します`（本文 JSON を表示）・`claude.log` は `-p` → `plugin list --json` の2行（照合は標準エラーだけ） |
| AT-4b | AC-11 | pre-commit（一覧の異常なエントリ・プレリリース・複数エントリ） | 一覧のエントリの形や数によらず、正しく判定することを確認する（承認②（5回目）の R-2・R-4・R-5） | ダミーをステージし（各実行の前に `: > "$T/claude.log"`）、すべて `STUB_RESULT="$UNK"` を付けて次を実行する。(a) `id` が null・欠落のエントリを含む: `STUB_PLUGINS='[{"enabled":true},{"id":null,"enabled":true},'"$OKE"']' git commit -m "test: at-4b-a"` (b) プレリリース: `STUB_PLUGINS='[{"id":"seabat-skills@seabat","enabled":true,"version":"1.4.0-beta","installPath":"'"$T"'/plugin-new"}]' git commit -m "test: at-4b-b"`。続けて版を `1.5.0-beta` にして同様に実行する (c) 複数エントリの一方が古い（承認②（7回目）の R-2）: `STUB_PLUGINS='['"$OKE"',{"id":"seabat-skills@other","enabled":true,"version":"1.3.0","installPath":"'"$T"'/plugin-new"}]' git commit -m "test: at-4b-c"`。続けて、全エントリが古い場合として `$OKE` の `folderVersion` を `1.3.0` にして実行する (d) 古いエントリが別ディレクトリ向けの project スコープ: 1件目を古い版（`{"id":"seabat-skills@seabat","enabled":true,"version":"1.3.0","installPath":"'"$T"'/plugin-new","scope":"project","projectPath":"/nonexistent"}`）だけにして実行し、続けて `projectPath` を `$(pwd -P)` にして実行する (d2) 先頭に `v` が付いた版（R-4）: 版を `v1.5.0` にした1件で実行する (e) worktree からの commit（承認②（6回目）の R-1）: `git worktree add -q "$T/wt" && cd "$T/wt" && echo x > dummy.txt && git add dummy.txt` の後、`STUB_PLUGINS='[{"id":"seabat-skills@seabat","enabled":true,"version":"1.3.0","installPath":"'"$T"'/plugin-new","scope":"project","projectPath":"'"$(cd "$T/repo" && pwd -P)"'"}]' git commit -m "test: at-4b-e"` を実行し、終わったら `cd "$T/repo" && git worktree remove --force "$T/wt"` (f) 実体のパスにグロブ文字を含む（R-9）: `mkdir -p "$T/plug[1]*/skills/rules-reviewer" "$T/plug1x" && : > "$T/plug[1]*/skills/rules-reviewer/SKILL.md"` の後、`STUB_PLUGINS='[{"id":"seabat-skills@seabat","enabled":true,"version":"1.4.0","installPath":"'"$T"'/plug[1]*"}]' git commit -m "test: at-4b-f"`。各実行後に `echo "exit=$?"` | いずれも `exit=1` で commit は作られない。(a): jq のエラーや `プラグイン一覧を取得できない` は出ず、`判定マーカーが出力されなかったため commit を中止します`（プラグインは正常と判定）。(b) `1.4.0-beta`: `プラグインが古いため commit を中止します（導入済みの版: 1.4.0-beta）`。`1.5.0-beta`: `判定マーカーが出力されなかった`（1.4.0 以上と判定）。(c): 一方が条件を満たすので `判定マーカーが出力されなかった`（プラグインは正常と判定）。全エントリが古い場合: `プラグインが古いため commit を中止します（導入済みの版: 1.3.0 1.3.0）`と `claude plugin list` での確認の案内。(d) `/nonexistent`: 対象のエントリがないため `未導入または無効のため commit を中止します`（別ディレクトリ向けのエントリは対象外）。`$(pwd -P)`: `プラグインが古いため commit を中止します（導入済みの版: 1.3.0）`。(d2) `v1.5.0`: `判定マーカーが出力されなかった`（1.4.0 以上と判定）。(e) は `CDPATH` を export した状態（例: `CDPATH="$T"`）でも同じ結果になる（R-5）。(e): worktree の作業ディレクトリは本体と異なるが、本体向けのエントリが拾われて `プラグインが古いため commit を中止します（導入済みの版: 1.3.0）`（`未導入または無効` は出ない）。(f): `判定マーカーが出力されなかった`（グロブが展開されず、実体のパスどおりにスキルが見つかる）。(a)〜(f) とも、診断で問題ありのときは続けて `claude -p の標準出力（先頭5行・各行500文字まで）:` と `Unknown command` を含む JSON が表示される | 承認②（6回目）の推奨対応（R-1・R-2・R-9）後に再実行: PASS。いずれも `exit=1`・commit なし。(a) jq エラーなし・`判定マーカーが出力されなかった`。(b) `1.4.0-beta` は `古い（導入済みの版: 1.4.0-beta）`、`1.5.0-beta` は `判定マーカーが出力されなかった`。(c) `古い（導入済みの版: 1.4.0 1.3.0）`。(d) `projectPath=/nonexistent` は `判定マーカーが出力されなかった`、`$(pwd -P)` は `古い（導入済みの版: 1.4.0 1.3.0）`。(e) worktree（`$T/wt`）からの commit は、本体向けの project スコープのエントリが拾われ `古い（導入済みの版: 1.3.0）`（`未導入または無効` は出ない）。(f) `plug[1]*` を含むパスは `判定マーカーが出力されなかった`（グロブ非展開）。(a)〜(f) とも、診断で問題ありのときは `claude -p の標準出力（先頭5行・各行500文字まで）:` と `Unknown command` を含む JSON が表示された（判定マーカーなしの場合は本文として `Unknown command` が出力）<br>**承認②（7回目）の推奨対応（R-2・R-4・R-5・R-6）後に再実行**: PASS。(a) 判定マーカーなしで中止（jq エラーなし）。(b) `1.4.0-beta` は古い、`1.5.0-beta` は判定マーカーなし。(c) 一方が条件を満たせば判定マーカーなし（プラグイン正常と判定）、全エントリが古い場合は `古い（導入済みの版: 1.3.0 1.3.0）`。(d) `/nonexistent` は `未導入または無効`、`pwd -P` は `古い（1.3.0）`。(d2) `v1.5.0` は判定マーカーなし（1.4.0 以上と判定）。(e) worktree から（`CDPATH` を export した状態）本体向けエントリが拾われ `古い（1.3.0）`。(f) グロブ文字を含むパスは判定マーカーなし。いずれも `exit=1`・commit なし<br>**承認②（8回目）の推奨対応（R-1・R-7 等）後に再実行**: PASS。(a) 判定マーカーなしで中止（jq エラーなし）。(b) `1.4.0-beta` は古い（導入済みの版: 1.4.0-beta）、`1.5.0-beta` は判定マーカーなし。(c) 一方が条件を満たせば判定マーカーなし、全エントリが古い場合は `古い（導入済みの版: 1.3.0 1.3.0）`。(d) `/nonexistent` は `未導入または無効`、`pwd -P` は `古い（1.3.0）`。(d2) `v1.5.0` は判定マーカーなし。(e) worktree から（`CDPATH` を export した状態）本体向けエントリが拾われ `古い（1.3.0）`。(f) グロブ文字を含むパスは判定マーカーなし。いずれも `exit=1`・commit なし・`claude.log` は2行 |
| AT-5 | AC-12 | pre-commit（環境変数でスキップ） | プラグインの有無に関係なく省略されることを確認する | ダミーをステージし（`: > "$T/claude.log"`）、(a) 未導入のスタブで: `DEV_FLOW_SKIP_RULES_REVIEW=1 STUB_PLUGINS='[]' git commit -m "test: at-5a"; echo "exit=$?"` (b) 続けてダミーを更新・ステージし有効なスタブで: `DEV_FLOW_SKIP_RULES_REVIEW=1 STUB_PLUGINS="$OK" git commit -m "test: at-5b"; echo "exit=$?"` | (a)(b) とも `exit=0` で commit できる。標準出力に `/dev-flow の commit のため、ルール検査を省略します`。`claude.log` が空（`plugin list` も `-p` も呼ばれない）。ktlint の整形は `.githooks/pre-commit` のステップ1/2が変更されていないこと（`git diff develop...HEAD -- .githooks/pre-commit` の差分がステップ3以降と冒頭コメントだけ）で確認する | 承認②（6回目）の推奨対応（R-1・R-2・R-9）後に再実行: PASS。(a)(b) とも `exit=0` で commit 成功、`/dev-flow の commit のため、ルール検査を省略します` が出力、`claude.log` は空。注記: 期待欄の比較基準が `main` だったため、develop に取り込み済みの先行変更（ステップ1/2）まで差分に出ていた。比較基準を起点ブランチ `develop...HEAD` に修正し、ステップ1/2に差分がないことを進行役が確認した<br>**承認②（7回目）の推奨対応（R-2・R-4・R-5・R-6）後に再実行**: PASS。(a)(b) とも `exit=0`・省略メッセージが出力・`claude.log` は空。`develop...HEAD` の pre-commit 差分は174行追加・21行削除で、ステップ1/2は変更なし（前回確認済みの内容と同じ）<br>**承認②（8回目）の推奨対応（R-1・R-7 等）後に再実行**: PASS。(a)(b) とも `exit=0`・`/dev-flow の commit のため、ルール検査を省略します` が出力・`claude.log` は空。`git diff develop...HEAD -- .githooks/pre-commit` は201行追加・21行削除で、ステップ1/2（48〜82行）に差分なし（差分はステップ3以降と冒頭コメントのみ） |
| AT-6 | AC-10（実機） | pre-commit（実物の `claude`） | スタブでなく実物の `claude -p` でスキルが解決され、マーカーが出ることを確認する（約 0.4 ドル・30〜60秒。ユーザーのプラグインが有効な環境のみ。任意） | 新しいシェルで（スタブの `PATH` を外した状態）`cd "$T/repo"`、ダミーをステージして `git commit -m "test: at-6"; echo "exit=$?"`。実行前に `claude plugin list --json \| jq -e 'any(.[]; (.id\|startswith("seabat-skills@")) and .enabled)'` が `true` であること | `Unknown command` が出ない。出力に `RULES_REVIEW_RESULT: PASS` か `FAIL` のどちらかが出て、PASS なら `exit=0`・FAIL なら `exit=1`（判定内容自体は問わない。ダミーの `.txt` なので通常は PASS）。作業ツリー（ramen-note リポジトリ）は変化しない | 今回（承認②（6回目）後）も再実行せず（前回の PASS を維持）。変更は `claude -p` 失敗時の診断（worktree の本体パス・set -f・標準出力表示）のみで正常経路（`claude -p` 1回のみ）は AT-2 で確認済みのため。前回（承認②（4回目）の R-7 後）の結果: PASS。実物の `claude`（プラグイン有効を `claude plugin list --json | jq` で確認済み）で `Unknown command` なし、`RULES_REVIEW_RESULT: PASS`、`exit=0`、commit 成功（約12秒）。作業ツリーは変化なし<br>**承認②（7回目）の推奨対応（R-2・R-4・R-5・R-6）後に再実行**: PASS。実物の `claude -p`（プラグイン有効を確認済み）で3回実行し3回とも `Unknown command` なし・`exit=0`・commit 成功（約12秒/回）。result の末尾は「`### 集計` → `FAIL: 0 / WARN: 0` → 空行 → `RULES_REVIEW_RESULT: PASS`」で、最終行はコードフェンス・太字・後続の文なしの素の `RULES_REVIEW_RESULT: PASS`。「判定マーカーが出力されなかった」での中止は発生せず<br>**承認②（8回目）の推奨対応（R-1・R-7 等）後に再実行**: PASS。実物の `claude -p`（プラグイン有効を `claude plugin list --json | jq` で確認済み）で `Unknown command` なし・`exit=0`・commit 成功。result の末尾は「`### 集計` → `FAIL: 0 / WARN: 0` → 空行 → `RULES_REVIEW_RESULT: PASS`」で、最終行は装飾なしの素のマーカー。作業ツリーは変化なし |
| AT-7 | AC-15 | `/seabat-skills:dev-flow` の起動 | 新しいセッションで dev-flow が動き出す | **ユーザーが新しいセッションで確認する（実行担当は実行しない）。** ramen-note で新しい Claude Code セッションを開き、`/seabat-skills:dev-flow <小さな要件>`（衝突がなければ `/dev-flow` でも可）を実行し、承認①まで進める | プロファイル（`.claude/dev-flow.md`）を読んで工程0（モード判定・`seabat-skills:feature-branch estimate`）を始め、工程1で `seabat-skills:feature-designer` が起動して設計書または作業メモが出て承認①に至る。`Unknown skill` や、プロファイルを読めない旨のエラーが出ない | 未実施（ユーザー） |

### レビューで確認済み（実行担当は実行しない）

AC-1・2・4・5・6・7・8・9・13・14・16 は、レビュー工程で静的確認済み。

### 後始末

AT-2〜AT-6 の後、`rm -rf "$T"`（一時クローンとスタブのみ。作業ツリー・ユーザーのプラグイン設定は触っていない）。
実行後に `git -C "$REPO" status --short` が空であることを確認する（`REPO` は共通の準備で設定したもの）。
