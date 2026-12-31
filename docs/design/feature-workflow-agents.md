# 開発エージェント群（/feature-workflow）設計書

設計・実装・レビュー・テストを担う Claude Code のサブエージェント群と、それらを進行させる
`/feature-workflow` スキルの設計。ramen-note で運用しているが、**言語・プラットフォームを問わず**使えるよう、
汎用部分（プロセス）とプロジェクト固有部分（プロファイル・ルール）を分けて作っている。
汎用部分（エージェント・`feature-workflow`・汎用スキル・`check-project-rule-compliance`）は seabat-skills プラグインに移し、
`seabat-skills:<name>` の名前で使う（移行の経緯は `docs/design/move-dev-flow-to-plugin.md`）。

---

## 1. 目的

- 機能開発（設計 → 実装 → レビュー → テスト）をエージェントに任せ、人が判断するのを**承認2回**だけにする
- プロジェクトに蓄積したルール（`.claude/rules/`）・スキル（`.claude/skills/`）を開発プロセスの中で使う。
  ただしエージェントはそれらだけに頼らず、一般的なベストプラクティスや外部ドキュメント（context7 等）も使う
- 開発の過程で得た知見を、承認を経てルール・スキルへ還元し、開発するほどルールが育つようにする

### 対象外

- iOS 物理端末でのテスト（操作レシピ `.claude/seabat-skills/operate-ios-app/recipe.md` に手順が未整備）
- リグレッションテストの全件実行（`seabat-skills:verify-regression` を手動で使う）
- Git Flow の hotfix・release ブランチの操作

---

## 2. 設計原則

1. **進行役は進行操作だけを行う。** `/feature-workflow`（メインセッション）は、ユーザー確認・ブランチ作成・commit・
   エージェントの起動と成果物の受け渡しだけを行い、設計・実装・レビュー・テスト・ルール反映はエージェントに任せる。
   コードの調査などで文脈を大きく消費する作業をメインセッションに持ち込まないため
2. **サブエージェントの制約に合わせて役割を分ける。** サブエージェントは別のサブエージェントを起動できず、
   ユーザーにも質問できない。そのため並列化とユーザー確認は `/feature-workflow` が担い、エージェントは判断できない事項を
   「未決事項」「要確認」として返す
3. **エージェントには「役割・判断基準・入出力形式・どのスキルをいつ呼ぶか」だけを書く。**
   具体的な操作手順はスキルに置く
4. **汎用 / 固有の分離。** エージェント・`/feature-workflow`・汎用スキルは言語・プラットフォームに依存しない。
   固有値はプロファイル（`.claude/seabat-skills/profile.md`）、固有の規約はルール（`.claude/rules/`）に置く
5. **ルールは動的に選ぶ。** エージェントは `gather-project-context` で CLAUDE.md の索引と `rules/` から関連ルールを選ぶ。
   ルールにない事項は一般知識で判断し、**根拠（ルール名 / 一般知識）を明記**する
6. **スキルは役割で参照する。** プロファイルで「役割 → スキル名」を定義し、実行時に Skill ツールで呼ぶ。
   frontmatter の `skills:` による事前読み込みはしない
7. **エージェント・スキルは名前空間付きで参照する。** プラグイン内の参照はすべて `seabat-skills:<name>` で書く
   （名前空間なしの名前は、プロジェクトや他のプラグインに同名のものがあると別物に解決されるため）。
   `feature-workflow` 冒頭の参照表に一覧を置く
8. **プラグインで無効になる機能に依存しない。** エージェント frontmatter の `hooks` / `mcpServers` /
   `permissionMode` / `initialPrompt` は使わない。書き込み範囲の制限は `tools` と指示文で行う
9. **軽い作業・承認を伴う作業・リポジトリ全体の状態を変える作業は進行役に残す。** ブランチの作成はこれに当たるため
   エージェント化しない（起動コストが作業より大きく、設計の承認での確認が要り、後続の全エージェントの作業場所を変えるため）

---

## 3. 全体構成

汎用部分は seabat-skills プラグイン、固有部分はプロジェクト（ramen-note）に置く。

```
seabat-skills プラグイン（plugins/seabat-skills/）
├── agents/
│   ├── feature-designer.md     # 設計
│   ├── feature-implementer.md  # 実装
│   ├── code-reviewer.md        # レビュー
│   ├── tester.md               # テスト
│   └── doc-updater.md          # ルール・スキル・README の更新
└── skills/
    ├── feature-workflow/               # 進行役（メインセッションで実行）。profile-template.md を同梱
    ├── write-design-doc/             # ┐
    ├── gather-project-context/        # │
    ├── verify-build/           # │ 汎用スキル
    ├── write-unit-tests/       # │ 固有値はプロファイルから読む
    ├── verify-acceptance/        # │
    ├── verify-regression/        # │ リグレッション（役割「リグレッション」。テストケース集はプロファイルの「リグレッション」節）
    ├── propose-agent-doc-updates/  # │ エージェント向け文書（ルール・プロファイル・操作レシピなど）の更新の提案
    ├── apply-agent-doc-updates/    # ┘ 承認された提案の反映
    ├── operate-android-app/     # 端末操作（プロファイルの「プラットフォーム」節の操作スキル。起動手順・画面遷移は操作レシピから読む）
    ├── operate-ios-app/         #
    ├── update-readme/           # README 更新（プロファイルの役割「README 更新」。管轄はプロファイルの「README」節）
    ├── check-project-rule-compliance/  # ルール検査（プロファイルの役割「ルール検査」）
    ├── create-feature-branch/         # feature ブランチの命名・作成
    ├── commit-changes/         # まとまりごとの commit、fixup / autosquash
    └── create-pr/              # PR 作成（プロファイルの役割「PR 作成」）

ramen-note（.claude/）
├── seabat-skills/              # seabat-skills の設定（1つのスキルだけが使うものはスキル名のフォルダ、共有は直下）
│   ├── profile.md              # プロジェクトプロファイル（固有値）
│   ├── screenshots/            # 失敗時の証跡（リグレッション・受け入れ。git 管理外）
│   ├── operate-android-app/recipe.md  # 操作レシピ（プロファイルの「プラットフォーム」節の「操作レシピ」列）
│   ├── operate-ios-app/recipe.md      # 同上（iOS）
│   └── verify-regression/test-cases.md  # リグレッションのテストケース集
└── rules/                      # 固有の規約。各ファイル末尾に判定基準節を持つ
```

- プラグインのエージェント名・スキル名は `seabat-skills:<name>`（例: `seabat-skills:feature-designer`）。
  本書の以下の節では、読みやすさのため名前空間を省いて書くことがある
- `/feature-workflow` の起動は `/seabat-skills:feature-workflow`（同名のスキルがなければ `/feature-workflow` でも可）
- commit-changes には /feature-workflow 用の環境変数を `--env` で渡す（commit-changes はプロファイルを読まない）

---

## 4. 処理の流れ

```
/feature-workflow [--quick] [--device <platform>] <要件>
│
├─ 0. 準備 ──────── プロファイルを読む / モード判定 / create-feature-branch estimate（機能名・ブランチ名の決定）
├─ 1. 設計 ──────── 通常: feature-designer → docs/design/<機能名>.md
│                  軽量: feature-designer（作業メモモード）→ 作業メモを返答で返す
├─ ★ 設計の承認 ──── 設計書 or 作業メモ / 未決事項 / ブランチ名 / 設計担当のルール更新提案
├─ 2. 準備 ──────── create-feature-branch create / 承認された更新を doc-updater が反映（README は更新しない） / 設計書を commit
├─ 3. 実装 ──────── feature-implementer
├─ 4. レビュー ──── code-reviewer
├─ 5. 単体テスト ──────── tester（unit）※アプリのコードを変えていなければ省略
├─ 6. 受け入れテスト ──── tester（acceptance create）→ tester（acceptance run local / acceptance run × プラットフォーム数）（並列）
├─ 7. リグレッションテスト ─ tester（regression select）→ tester（regression run）× プラットフォーム数（並列）
│                          ※軽量モード・アプリのコードを変えていなければ省略
│      ↑ 4〜7 で必須指摘 / FAIL → 3 へ差戻し（全体で最大3周）
├─ ★ 結果の承認 ──── commit 一覧・確認結果・推奨指摘・全エージェントのルール更新提案
├─ 8. commit 列の確定 ─ 未 commit・fixup の残りがないことを確認
├─ 9. ドキュメント更新 ── doc-updater（承認分を反映 → ルール再検査 → 別 commit / README 更新 → 別 commit）
└─ 10. PR ───────── 確認の上 create-pr
```

### モード

| モード | 指定 | 違い |
|---|---|---|
| 通常 | 既定 | 設計書ファイルを作る。リグレッションテストを行う |
| 軽量 | `--quick`、または小規模と判断し同意を得た場合 | 設計書ファイルを作らず、作業メモ（要件・受け入れ条件・変更予定ファイル等）で進める。リグレッションテストを省略し、結果の承認で「未実施（軽量モード）」と報告する |

- 小規模の目安: 変更が1〜2ファイルで、新規の画面・クラス・データ構造の変更・プラットフォーム固有の変更を含まない。
  `--quick` がなくてもこれに当たると判断したら軽量モードを提案し、**同意された場合のみ**切り替える
- 軽量モードでも作業メモは設計担当が作る（コードの調査が要るため）。調査の結果、小規模に収まらないと分かれば
  未決事項として返し、設計の承認で通常モードへの切り替えを提案する

### アプリのコードを変えていないとき

- 工程 5・7 の前に、`/feature-workflow` が同梱のスクリプト `detect-app-change.sh <起点>` を実行し、差分（commit 済み・
  未 commit・untracked。移動・改名の元のパスを含む）がプロファイルの「アプリのコード」節のパスに触れるかを判定する
- `NO_APP_CHANGE` なら単体テストとリグレッションテストを省き、結果の承認で「未実施（アプリのコードの変更なし）」と報告する。
  `APP_CHANGED`・`NO_LIST`（一覧がない）・`ERROR` なら省かない
- 照合をスクリプトに任せるのは、判定を誤ると黙ってテストを省いてしまうため（ハーネス設計の「黙って誤った結果になるものは
  仕組みでふさぐ」）。判定するのが tester ではなく `/feature-workflow` なのは、省くときにエージェントを起動しないで済ませるため
  （公式ドキュメントでも、いつ任せるかはメインの会話が決める）
- 単体テストを省いたときは、`[単体]` の受け入れ条件も受け入れテストのケースにして確かめる（`acceptance create` に伝える）

### 差戻し

- 差し戻すのは**必須の指摘・テストの FAIL・ビルド失敗**だけ。推奨の指摘・環境起因の失敗は結果の承認で提示する
- 差戻し後は 3 → 4 → 5 → 6 → 7 を再実行する（リグレッションテストは前回の対象ケースを再実行）
- 差戻し後のレビューは、前回の指摘が直ったかと新しい**必須**の問題だけを見て、新しい推奨の指摘は出さない。新しい推奨の
  指摘は1周目のレビューだけで出す（推奨の指摘は差戻しの周回数に数えないため、修正のたびに新しい推奨が出ると止まらなくなる。
  2026-12-06 の app-version-increment の移行では8回くり返した）
- 工程をまたいで戻るとき（レビュー・テストから実装、結果の承認で選ばれた推奨の指摘への対応）は、前に動かしたエージェントを
  再開せず、新しく起動して必要な情報を渡す。再開したエージェントは過去の全周回の会話を持ち続け、周回ごとにトークンが膨らむため
  （同じ移行で実装担当が約65万トークンになった）。同じ工程の中の短い続き（設計の承認での修正指示、「要確認」への答え、
  レビューの④のみのやり直し）だけは `SendMessage` で再開する
- **全体で最大3周。** 超えたら修正をやめ、未解決の指摘・各周の試行・原因の見立てを示して
  「自分で直す / 設計からやり直す / 指示を足して続行 / 破棄」から選んでもらう（破棄は選ばれた場合のみ、
  対象の commit 一覧を示して確認してから行う）

### commit

- **変更のまとまりごとに小さく commit する**（1つの commit に1つの目的）。設計書は設計の承認後に `/feature-workflow` が、
  実装は `feature-implementer` が、単体テスト・受け入れテストケース・テストケース集の棚卸しは `tester` が、
  それぞれ作った時点で commit する
- 端末で並列に動く `tester` は git の衝突を避けるため commit せず、結果の記録は `/feature-workflow` がまとめて commit する
- 差戻しの修正は `git commit --fixup=<原因の commit>` で記録し、`git rebase --autosquash <起点>` で原因の commit に
  統合する（Git 2.44 以降は非対話で動く）。push 済みの commit は書き換えない
- ルール・スキル更新の反映は、実装とは別の commit にする

### ユーザー確認が必要な事象

シミュレータが複数起動しているなど、エージェントが判断できない事象に当たったら、エージェントは停止して「要確認」を返す。
`/feature-workflow` がユーザーに確認し、その答えを渡してエージェントを再開する（`SendMessage`）。

---

## 5. エージェント

エージェントはすべて seabat-skills プラグインにあり、`seabat-skills:<name>` で起動する。

| エージェント | モデル | 役割 | 書き込み範囲 | 呼ぶスキル |
|---|---|---|---|---|
| `seabat-skills:feature-designer` | opus | 要件から設計書を作る（軽量モードでは作業メモを返答で返す）。未決事項は決めずに選択肢と推奨案を添えて返す | 設計書1ファイル（作業メモモードでは書き込みなし） | gather-project-context, write-design-doc |
| `seabat-skills:feature-implementer` | opus | 設計書（作業メモ）に沿って実装する。言語・プラットフォームを問わず1エージェント。引き渡し前に整形・ビルドを通す | プロダクションコード、設計書の「変更予定ファイル」節 | gather-project-context, verify-build, commit-changes |
| `seabat-skills:code-reviewer` | opus | 下記①〜④を統合し、必須 / 推奨・根拠付きの単一の指摘リストを返す | なし（編集しない） | gather-project-context, ルール検査, /code-review |
| `seabat-skills:tester` | sonnet | 単体テスト・受け入れテスト・リグレッションテスト。プロダクションコードの不具合は直さず差し戻す | テストコード、設計書の「受け入れテスト」節、テストケース集、操作手順、スクリーンショット | verify-build, write-unit-tests, verify-acceptance, リグレッション, 端末操作 |
| `seabat-skills:doc-updater` | sonnet | 承認されたルール・スキル更新提案の反映と、README の更新を行い、それぞれ別 commit にする。反映できない提案・再検査の FAIL は止めて返す | 提案の対象ファイル、README | apply-agent-doc-updates, ルール検査, README 更新（`--no-confirm`）, commit-changes |

- 判断の重い設計・実装・レビューは opus、手順の決まったテスト・反映は sonnet にしている
- **共通**: 返答の末尾に「エージェント向け文書の更新の提案」節（`propose-agent-doc-updates` の提案形式）を持つ。提案するのは、
  コードや git 履歴を読んでも分からない、後から見て非自明なことだけ

### code-reviewer の観点

| # | 観点 | 手段 | 指摘の区分 |
|---|---|---|---|
| ① | 設計書（作業メモ）との照合。受け入れ条件の漏れ・設計にない変更 | 設計書を読む | 必須 |
| ② | プロジェクトのルール | ルール検査スキル（`--base <起点>`） | ルールの必須 / 推奨に従う |
| ③ | ルールで扱っていない言語・フレームワーク特有の落とし穴、軽めのセキュリティ | 一般知識 | 内容による |
| ④ | 正しさのバグ / 再利用・簡素化・効率 | 組み込みの `/code-review` | 必須 / 推奨 |

- `/code-review` のレベルはプロファイルの「レビュー」節で決め、差戻し2周目以降は1段下げる
- `/code-review` はサブエージェント内で fork 実行され、結果が非同期に届く。code-reviewer は通知を待ってから返答する
- `xhigh` 以上は複数のサブエージェントを起動する前提のため、サブエージェント内では使わない
- 差戻し後（前回の指摘一覧を受け取ったとき）は、前回の指摘の解消状況と新しい必須の指摘だけを返す（「差戻し」節）

### テスト

| 種類 | 確かめること | どこで | ケースの出どころ |
|---|---|---|---|
| 単体テスト | 変更したクラスの振る舞い | ビルドツール（端末を使わない） | 受け入れ条件の `[単体]` と差分 |
| 受け入れテスト | 今回の要件が受け入れ条件どおりに動くか | ケースごとの確かめ方（端末 / コマンド / claude -p） | 受け入れ条件の `[端末]` から作る `AT-n`（単体テストを省いたときは `[単体]` も） |
| リグレッションテスト | 既存の機能を壊していないか | 端末 | テストケース集から影響するケースを選定 |

- 受け入れテストは、開発チームが要件単位で受け入れ条件を確かめるテスト（アジャイルの Acceptance Test）。
  ユーザー自身が行う UAT とは別物。V字モデルの結合テスト・総合テストの両方の意味を含む呼び名として採用した。
  今後もデグレを確認すべきものは、リグレッションテストのケースに追加して定着させる
- 単体テスト → 受け入れテスト → リグレッションテストの順に行い、前のテストで差戻し対象が出たら次に進まない
- **受け入れテストの確かめ方**: ケースごとに、確かめられるなかで一番安い方法を選ぶ。コマンドの結果（終了コード・出力・
  ファイルの内容）で判定できるものは `コマンド`、画面の操作が要るものは `端末`、スキル・エージェントが手順どおり動くかなど
  Claude の動きでしか確かめられないものだけ `claude -p`（1回ごとに Claude を起動するため、主な流れを1回通す程度にする。
  プラグイン自体を変えたときは `--plugin-dir` で作業中の版を読み込み、必要なツールを `--allowedTools` で許可する）
- **単体テストを書く層**はプロファイルの「単体テスト」節で決める（ramen-note: UseCase・Repository・ViewModel。
  プラットフォーム固有の DataSource・Composable・Swift は受け入れテストで確認する）
- **判定**: 期待との相違・クラッシュ・空白画面は FAIL（差戻し）。プロファイルの「環境起因とみなす事象」に当たるものは
  差し戻さずに報告する
- **端末**: 標準は仮想端末。起動していなければ起動する。物理端末は `--device` 指定時のみ使う
- **データ**: テストで登録するデータには接頭辞（ramen-note: `[test]`）を付け、終了時にそれだけを削除する。
  既存データは編集・削除せず、アプリの初期化もしない。端末は起動したまま残す

#### tester の呼び出し方

| 指定 | 体数 | 内容 |
|---|---|---|
| `unit` | 1 | `write-unit-tests` で追加・更新し、`verify-build full` でビルド・lint・全テストを確認する |
| `acceptance create` | 1 | `verify-acceptance create` で受け入れ条件から `AT-n`（確かめ方 / 目的 / 手順 / 期待）を作り、設計書に書く |
| `acceptance run local` | 1 | `verify-acceptance run local` で確かめ方が `コマンド` / `claude -p` のケースを端末なしで実行し、結果を返す |
| `acceptance run <platform>` | プラットフォーム数（並列） | `verify-acceptance run` で確かめ方が `端末` のケースを実行し、結果（記録値）を返す |
| `regression select` | 1 | リグレッションスキルの選定モードで、テストケース集の棚卸し（定着させる受け入れテストケースの追加）と影響ケースの選定を行う |
| `regression run <platform>` | プラットフォーム数（並列） | リグレッションスキルの実行モード（記録しない指定）で指定ケースを実行し、結果（記録値）を返す |

ケース作成・対象選定は1体で行い、端末での実行だけをプラットフォームごとに並列にする
（作成・選定を並列にすると、同じファイルへの書き込みが衝突するため）。実行の担当は記録も commit もせず結果を返し、
`/feature-workflow` が全担当の結果を設計書・テストケース集に1回で記録して commit する。

---

## 6. スキル

### 汎用スキル

汎用スキルはすべて seabat-skills プラグインにあり、`seabat-skills:<name>` で呼ぶ。

| スキル | 呼び出し元 | 内容 |
|---|---|---|
| `seabat-skills:feature-workflow` | ユーザー | 4. の進行。エージェント名の参照表、工程間の受け渡し形式、リグレッションスキルとの約束事を持つ |
| `seabat-skills:write-design-doc` | feature-designer | 機能の設計書（10節構成）と作業メモの形式・書き方 |
| `seabat-skills:gather-project-context` | 全エージェント | プロファイルと CLAUDE.md の索引を読み、作業に関係するルール・スキルを選んで要点を返す |
| `seabat-skills:verify-build` | feature-implementer（`quick`）、tester（`full`） | プロファイルのコマンドを実行し、ログを要約して失敗原因を分類する |
| `seabat-skills:write-unit-tests` | tester | 既存テストから書き方を読み取り、受け入れ条件と差分からテストを追加し、受け入れ条件との対応表を作る |
| `seabat-skills:verify-acceptance` | tester | 受け入れ条件からケースを作り、プロファイルの端末操作スキルで実行・記録し、テストデータを削除する |
| `seabat-skills:propose-agent-doc-updates` | 設計・実装・レビュー・テストの各エージェント | エージェント向け文書（ルール・プロファイル・操作レシピなど）の更新を提案する。提案の基準と形式を持つ |
| `seabat-skills:apply-agent-doc-updates` | doc-updater | 承認された提案の反映手順（既存書式に合わせる → ルール再検査 → 別 commit） |
| `seabat-skills:update-readme` | doc-updater（プロファイルの役割「README 更新」）、ユーザー | プロファイルの「README」節の管轄セクションだけを情報源と照合し、ずれている箇所を直す（`--no-confirm` で確認を省く） |

### 機能の設計書と受け入れ条件

- 設計書は `<プロファイルの置き場所>/<機能名>.md`（ramen-note: `docs/design/<機能名>.md`）。機能名は
  `create-feature-branch` が要件から作るもので、feature ブランチ名と一致する
- 軽量モードの作業メモはファイルにしない（返答と報告にのみ残る）
- 受け入れ条件は `AC-n` の番号付きで、**利用者から観測できる振る舞いを1条件1つ**書き、検証方法タグ
  `[単体]` / `[端末]` を付ける。異常系（空・エラー・通信失敗など）も条件にする
- レビュー指摘・単体テストの対応表・受け入れテストケースは、すべて `AC-n` を参照する

### リグレッションスキルとの約束事

他プロジェクトのリグレッションスキルも、次の2つの呼ばれ方に応えれば tester から使える。

- **選定モード**: 起点ブランチと設計書を受け取り、テストケースの棚卸しを行って、プラットフォームごとの対象 No. と選定理由を返す
- **実行モード**: プラットフォームと No. 一覧を受け取り、棚卸しを省略して fork せずに実行し、結果を記録して要約を返す

---

## 7. ブランチ（Git Flow）

- **Git Flow の feature ブランチだけを扱う。** 起点は開発ブランチ（`develop`）。hotfix・release は扱わない
- 命名・作成は `seabat-skills:create-feature-branch` が行う
  - `estimate <要件>`: 要件から機能名（英小文字 kebab-case・動詞始まり・2〜5単語・最大 40 文字）を作り、
    `feature/<機能名>` を返す
  - `create <ブランチ名>`: ローカルの `develop` を fast-forward で最新にしてから素の git で作る。
    fast-forward できない・未 commit の変更が競合する場合は中断する
  - `feature/*` 上にいればそのブランチを使い続け、同名ブランチがあればそれに切り替える。
    ただし `develop` にマージ済みのブランチは使わず、`develop` から新規作成する
  - 開発ブランチ名・プレフィックスは `git config gitflow.*` があればそれに従い、なければ `develop` / `feature/`
- 機能名は設計書のファイル名にも使うため、設計より前（工程0）に決め、ブランチの作成は設計の承認の後（工程2）に行う。
  設計の承認で機能名が変わったら、設計書のファイル名も変える
- 差分の比較基準（ルール検査・リグレッションの選定）は、プロファイルの開発ブランチ（`develop`）にする

---

## 8. プロジェクトプロファイル（`.claude/seabat-skills/profile.md`）

エージェント・汎用スキルが読む固有値をまとめたファイル。見出しと表の列名は各スキルが参照するため変えない。
項目がない工程は「未実施（プロファイル未定義）」として報告し、フローは止めない。

| 節 | 内容（ramen-note の値の例） |
|---|---|
| 基本 | 言語（日本語）、ルールの索引とディレクトリ（commit メッセージ形式は `.claude/rules/commit.md`） |
| ブランチ | 開発ブランチ `develop`、プレフィックス `feature/` |
| 設計書 | 置き場所 `docs/design/`、ファイル名 `<機能名>.md` |
| コマンド | 整形・簡易検証・lint・単体テスト・ビルド（Android と iOS のリンク）・追加検証と、それぞれの実行条件 |
| アプリのコード | アプリの動作に関わるパス（`sharedLogic/`・`sharedUI/`・`androidApp/`・`iosApp/`・`gradle/`・Gradle の設定・`.editorconfig`）。差分が触れなければ単体テストとリグレッションテストを省く。節がなければ省かない |
| 単体テスト | テストの置き場所、必ず書く層・書かない層 |
| プラットフォーム | 標準端末・物理端末の可否・端末操作スキル、テストデータの接頭辞、環境起因とみなす事象 |
| commit | /feature-workflow の commit に付ける環境変数（`FEATURE_WORKFLOW_SKIP_RULES_REVIEW=1`。`commit-changes` に `--env` で渡す） |
| レビュー | `/code-review` のレベル |
| README | `update-readme` が管轄する README・セクションと情報源（`README.md` と `.claude/README.md`）、書式の細則、管轄外のセクション |
| 役割とスキル | ルール検査・リグレッション・README 更新・PR 作成に使うスキル |
| 更新運用 | 直接更新してよいファイルと、承認が必要なファイル |

---

## 9. ルールと品質ゲート

- **ルールの判定基準節**: 各ルールファイルの末尾に「チェック対象ファイル」と「チェック項目（必須 = FAIL / 推奨 = WARN）」を
  持つ。ルール検査スキル（`seabat-skills:check-project-rule-compliance`）はこの節を読んで、差分が対象に当たるルールだけを判定する。
  ルールを追加しても検査スキルの変更は要らない
- **判定の範囲**: 差分の追加・変更行だけを判定する（既存コードの違反で作業が止まらないようにするため）
- **主観的な項目は推奨にする**: 必須 / 推奨の振り分けを誤ると commit が不当に止まるため、客観的に判定できる
  項目（タッチターゲット 48dp・`contentDescription`・文字列の直書きなど）だけを必須にする
- **pre-commit フック**: ktlint の整形（ステージ済みの `*.kt` のみ）→ ルール検査
  （`claude -p "/seabat-skills:check-project-rule-compliance --staged"` を1回）。FAIL なら commit を止める。
  seabat-skills プラグインが未導入・無効なら、導入手順を表示して commit を止める
- **/feature-workflow の commit ではルール検査を省く**（`FEATURE_WORKFLOW_SKIP_RULES_REVIEW=1`）。本当は commit ごとに検査したいが、
  1回あたり約 0.4 ドル・30〜60秒かかり、/feature-workflow は1回の開発で 5〜15 commit を作る。同じ検査を code-reviewer が
  ブランチの差分全体に対して必ず行い、検出範囲がほぼ変わらないため、トークン節約を優先した。
  ktlint の整形は省かない。人の commit では従来どおり検査する

---

## 10. ルール・スキルの更新運用

| 種類 | 対象 | 扱い |
|---|---|---|
| 操作手順・テストケース | 操作レシピ（`.claude/seabat-skills/operate-android-app/recipe.md`・`.claude/seabat-skills/operate-ios-app/recipe.md`）、リグレッションの `.claude/seabat-skills/verify-regression/test-cases.md` | tester が直接更新 |
| デグレ防止チェック | `regression-patterns.md`（差戻しで直したバグが同じ型で再発しうるなら CHECK-N を追加） | 提案 → 承認 |
| 規約・制約 | `rules/*.md` | 提案 → 承認 |
| 固有スキル・プロファイル | `skills/*/SKILL.md`（ramen-note に残る固有スキル）、`.claude/seabat-skills/profile.md` | 提案 → 承認 |
| プラグインのスキル・エージェント | seabat-skills の `skills/`・`agents/` | ramen-note からは反映しない（`apply-agent-doc-updates` は「プラグイン側で対応が必要」として返す）。seabat-skills リポジトリで別途対応する |

- 設計担当の提案は設計の承認で確認し、承認分は**実装の前に** doc-updater が反映する（実装担当・レビュー担当がそれに従えるようにするため）
- それ以外のエージェントの提案は結果の承認で確認し、doc-updater が実装とは別の commit で反映する
- ルールを変えたら、今回の差分が新しいルールにも適合するかを再検査する。FAIL なら反映を止め、
  実装を直すかルール案を見直すかをユーザーが決める
- README 更新は、工程 9 で doc-updater がブランチの最終状態に対して1回だけ行う（選ばれた提案がなくても、プロファイルに
  「README 更新」行があれば起動する）。実装担当は README を更新しない（差戻しのたびの二重更新と、README の変更が実装の commit に
  混ざるのを避けるため）。/feature-workflow の外では PostToolUse Hook のリマインダに従って `seabat-skills:update-readme` を使う

---

## 11. 運用で分かった制約

設計判断の前提になっている、運用・試運転で判明した事実。

- 新しいエージェント定義はセッション開始時に読み込まれる。作成したセッションではまだ使えない
- `/code-review` はサブエージェント内で fork 実行され、結果は非同期に届く（`high` で動作を確認）
- `/feature-workflow` の引数のうち要件の説明文が届かないことがある。その場合は会話の文脈から補い、設計の承認で確認する
- pre-commit フックはクローン直後は無効。`git config core.hooksPath .githooks` で有効にする
- 実行できなかったリグレッションテストの結果列を上書きしない（seabat-skills:verify-regression の規則）
- プラグインのエージェントの frontmatter（公式ドキュメント「Plugin components」、2026-12 確認）
  - 使える: `name`・`description`・`model`・`effort`・`maxTurns`・`autoCompactWindow`・`tools`・`disallowedTools`・
    `skills`・`memory`・`background`・`omitClaudeMd`・`isolation`（`"worktree"` のみ）・`color`・`experimental.cacheTtl`
  - 無視される: `permissionMode`・`hooks`・`mcpServers`・`initialPrompt`
  - 5エージェントが使うのは `name`・`description`・`tools`・`model` だけで、すべて有効
  - 名前は `<plugin>:<name>`（`name` がなければファイル名）。frontmatter が解析できないと全フィールドが無視される
  - プラグインのスキルは `allowed-tools`・`disable-model-invocation` を含めすべての frontmatter が有効
- pre-commit のルール検査は seabat-skills プラグインの `check-project-rule-compliance` を使うため、commit する**各マシンに
  プラグインの導入**が要る（未導入なら pre-commit が commit を止める）

---

## 12. 既知の課題

| 課題 | 方針 |
|---|---|
| 軽量モードで、結果の承認の推奨指摘への対応が受け入れ条件を増やすほど範囲を広げることがある（試運転で AC 4件 → 8件） | 推奨対応で受け入れ条件が増える場合に作業メモを更新し、設計判断が要るものを実装前に確認する手順を足すか、通常モードへの切り替えを提案するかを決める |
| レビュー経路で助言が食い違うことがある（code-reviewer の推奨で外した処理を、pre-commit の check-project-rule-compliance が「参考」で戻すよう勧めた） | check-project-rule-compliance の「参考（ルール外の気付き）」を出さないようにするかを決める |
| iOS の `open -a Simulator` が失敗する（Maestro 経由の操作は可能） | `open -a "$(xcode-select -p)/Applications/Simulator.app"` 等への修正を操作レシピ `.claude/seabat-skills/operate-ios-app/recipe.md` で検討する |
| Unsplash の画像取得が失敗することがある | 原因（API キー・レート制限・API 仕様変更）を別途調査する。現状は環境起因として扱う |
| Android エミュレータの画面ロックでテストが実施できない | テスト用 AVD の画面ロックを「なし」にする（ユーザー側の設定） |
| `.claude/rules/` は毎セッション読み込まれ、判定基準節の分だけ文脈が増える | `paths` frontmatter による条件付き読み込みを検討する |
