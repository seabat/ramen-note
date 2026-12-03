# 開発エージェント群（/dev-flow）設計ドキュメント

設計・実装・レビュー・テストを担う Claude Code のサブエージェント群と、それらを進行させる
`/dev-flow` スキルの設計。今回は ramen-note 内でのお試し導入だが、将来 seabat-skills
プラグインへ移して**言語・プラットフォームを問わず**使えるようにすることを前提とする。

> 本書自体が `design-doc` スキルのテンプレート（10節構成）の最初の適用例を兼ねる。

---

## 1. 目的・背景

- 機能開発（設計 → 実装 → レビュー → テスト）をエージェントに任せ、人間は**承認2回**だけで済むようにする
- ramen-note に蓄積したルール（`.claude/rules/`）・スキル（`.claude/skills/`）を開発プロセスの中で活用する。
  ただしエージェントはそれらだけに依存せず、一般的なベストプラクティスや外部ドキュメント（context7 等）も使う
- 開発の過程で得た知見を、ルール・スキルへ還元できるようにする（承認制）
- 将来の seabat-skills 移行に備え、**汎用部分（プロセス）とプロジェクト固有部分（プロファイル・ルール）を分離**する

---

## 2. スコープ / スコープ外

### スコープ

- エージェント4つ・`/dev-flow` スキル・汎用スキル8つ・プロジェクトプロファイルの新規作成
- 既存ルールへの判定基準（チェック対象ファイル / チェック項目）の追加、ルール2つの新設
- 既存スキルの改修（rules-reviewer への統合、regression-test-runner、ui-operator）と不要資産の削除
- `.githooks/pre-commit`・`.claude/settings.json`・CLAUDE.md・README の追従

### スコープ外

- seabat-skills への実際の移行（今回は移行しやすい構造にするだけ）
- iOS 物理端末でのテスト対応（`recipe.md` に手順がないため）
- `regression-test-runner` による全件リグレッション（従来どおり手動実行で使う）
- GitHub PR 向けの公式 `code-review` プラグインの導入

---

## 3. 受け入れ条件

本件はツール整備のため、検証タグは `[確認]`（ファイル・設定の静的確認）/ `[試運転]`（実際に `/dev-flow`
を回して確認）を用いる（アプリ開発では `[単体]` / `[端末]`）。

| ID | 受け入れ条件 | 検証 |
|---|---|---|
| AC-1 | `/dev-flow <要件>` で、設計 → 承認① → 実装 → レビュー → テスト → 承認② → commit まで一連で進む | [試運転] |
| AC-2 | `/dev-flow --quick <要件>` で設計エージェントを起動せず、作業メモの確認を承認①として進む。リグレッションテストは省略し、承認②で「未実施（軽量モード）」と報告する | [試運転] |
| AC-3 | 引数なしでも小規模修正と判断した場合は軽量モードを提案し、同意時のみ切り替える | [試運転] |
| AC-4 | 必須指摘・テスト FAIL のみが実装へ差し戻され、差戻しは全体で最大3周。修正は原因の commit に統合される。超過時はそれ以上修正せず、状況と選択肢を報告する | [試運転] |
| AC-5 | 起点ブランチを推定（`X.Y.Z` 形式等）し、承認①でブランチ名とともに確認した上で feature ブランチを作成する | [試運転] |
| AC-6 | code-reviewer の指摘が「必須 / 推奨」と根拠（ルール名 or 一般知識）付きの単一リストで返る | [試運転] |
| AC-7 | 受け入れテストとリグレッションテストの端末での実行が android / ios で並列に動き、受け入れテスト → リグレッションテストの順に実行される | [試運転] |
| AC-8 | 端末は標準で Pixel_9 AVD / iPhone 17 シミュレータを使い、物理端末は `--device` 指定時のみ使う | [確認][試運転] |
| AC-9 | テストで登録したデータ（接頭辞付き）のみ終了時に削除され、端末は起動したまま残る | [試運転] |
| AC-10 | ルール・スキル更新の提案が承認①/②で提示され、承認分のみが実装とは別 commit で反映される | [試運転] |
| AC-11 | エージェント本体・汎用スキルに ramen-note 固有の値（コマンド・端末名・パス・スキル名）が直接書かれていない | [確認] |
| AC-12 | `.claude/dev-flow.md`（プロファイル）に無い役割の工程は「未実施」として報告され、フローが止まらない | [試運転] |
| AC-13 | rules-reviewer が `rules/` 配下の全ルールを各ルールの判定基準で動的に判定し、pre-commit では `claude -p` が1回だけ実行される | [確認][試運転] |
| AC-14 | regression-reviewer・ui-ux-designer（エージェント・agent-memory・PostToolUse リマインダ）が削除され、参照が残っていない | [確認] |
| AC-15 | `/code-review` を code-reviewer 内から呼び、指摘が code-reviewer の返り値に含まれる | [試運転] |

---

## 4. 変更方針

### 4.1 全体構成

```
.claude/
├── dev-flow.md                 # プロジェクトプロファイル（ramen-note 固有値）
├── agents/
│   ├── feature-designer.md
│   ├── feature-implementer.md
│   ├── code-reviewer.md
│   └── tester.md
├── skills/
│   ├── dev-flow/               # 進行役（メインセッションで実行）
│   ├── design-doc/             # ┐
│   ├── project-context/        # │
│   ├── verify-build/           # │ 汎用スキル（将来 seabat-skills へ）
│   ├── write-unit-tests/       # │ 設定はプロファイルから読む
│   ├── acceptance-test/        # │
│   ├── feature-branch/         # │
│   ├── commit-changes/         # │
│   ├── rule-update/            # ┘
│   ├── rules-reviewer/         # 改修（regression-reviewer を統合）
│   ├── regression-test-runner/ # 改修
│   ├── android-ui-operator/    # 改修
│   └── ios-ui-operator/        # 改修
└── rules/
    ├── ui-ux.md                # 新設（ui-ux-designer から移行）
    ├── compose-kmp.md          # 新設
    └── *.md                    # 既存ルールに判定基準節を追加
```

### 4.2 設計原則

1. **エージェントには「役割・判断基準・入出力形式・どのスキルをいつ呼ぶか」だけを書く。**
   具体的な操作手順はすべてスキルに置く
2. **汎用 / 固有の分離**: エージェント・`/dev-flow`・汎用スキルは言語・プラットフォーム非依存。
   固有値はプロファイル、固有の規約はルールに置く
3. **ルールは動的に選ぶ**: エージェントは `project-context` で CLAUDE.md の索引と `rules/` から
   関連ルールを選ぶ。ルールにない事項は一般知識で判断し、**根拠（ルール名 or 一般知識）を明記**する
4. **スキルは名前でなく役割で参照**: プロファイルで「役割 → スキル名」を定義し、実行時に Skill ツールで呼ぶ。
   frontmatter の `skills:` による事前読み込みはしない
5. **プラグイン移行で無効になる機能に依存しない**: エージェント frontmatter の `hooks` / `mcpServers` /
   `permissionMode` は使わない（プラグインのエージェントでは無視される見込み。移行時に要再確認）。
   書き込み範囲の制限は `tools` と指示文で行う
6. **エージェント名の参照は `/dev-flow` 冒頭の表1か所に集約**（移行時の名前空間付与に備える）
7. サブエージェントは別のサブエージェントを起動できず、ユーザーにも質問できない。
   並列化とユーザー確認は `/dev-flow`（メインセッション）が担う

### 4.3 /dev-flow の流れ

```
/dev-flow [--quick] [--device <platform>] <要件>
│
├─ 0. モード判定 ── --quick 指定 or 小規模と判断（1〜2ファイル、新規画面・クラス・DB マイグレーション・
│                  プラットフォーム固有変更なし）→ 軽量モードを提案し同意時のみ切替
│   起点推定 ────── feature-branch（推定のみ）。設計書のファイル名に使うため設計より先に行う
├─ 1. 設計 ──────── 通常: feature-designer → docs/design/<起点ブランチ>-<機能名>.md
│                  軽量: メインセッションが作業メモ（要件・受け入れ条件・変更予定ファイル）を作成
│                  （軽量モードで省くのは設計エージェントと 7. リグレッションテスト）
├─ ★ 承認① ─────── 設計書 or 作業メモ / 未決事項 / 起点ブランチとブランチ名 / designer のルール更新提案
│                  （承認したルール更新は実装前に反映。起点ブランチが変更されたら設計書をリネーム）
├─ 2. ブランチ ──── feature-branch（作成）
├─ 3. 実装 ──────── feature-implementer
├─ 4. レビュー ──── code-reviewer
├─ 5. 単体テスト ──────── tester（unit。単体テスト作成・ビルド・全テスト）
├─ 6. 受け入れテスト ──── tester（acceptance create）→ tester（acceptance run）× プラットフォーム数（並列）
├─ 7. リグレッションテスト ─ tester（regression select）→ tester（regression run）× プラットフォーム数（並列）。軽量モードでは省略
│      ↑ 4〜7 で必須指摘 / FAIL → 3 へ差戻し（全体で最大3周）
├─ ★ 承認② ─────── 結果・推奨指摘・ルール/スキル更新提案
├─ 8. commit 列の確定 ─ 未 commit・fixup の残りがないことを確認（commit は各工程で済んでいる）
├─ 9. ルール更新 ── rule-update（承認分のみ反映 → rules-reviewer 再実行 → readme-updater → 別 commit）
└─ 10. PR ───────── 確認の上 pr-create
```

- **差戻し**: 対象は「必須」の指摘・テスト FAIL のみ。「推奨」は承認②で提示する。
  修正後は 4 → 5 → 6 → 7 を再実行（リグレッションテストは前回の対象ケースを再実行）
- **commit の方針**: 変更のまとまりごとに小さく commit する（1つの commit に1つの目的）。設計書は承認①後に /dev-flow が、
  実装は feature-implementer が、単体テスト・受け入れテストケース・テストケース集の棚卸しは tester が、それぞれ作った時点で
  commit する。端末で並列に動く tester は git の衝突を避けるため commit せず、結果の記録は /dev-flow がまとめて commit する
- **修正の統合**: 差戻しの修正は `git commit --fixup=<原因の commit>` で記録し、`git rebase --autosquash <起点>` で
  原因の commit に統合する（Git 2.44 以降は非対話で動く。2026-11-30 に検証済み）。push 済みの commit は書き換えない
- **3周超過時**: それ以上修正せず、未解決の指摘・各周の試行・原因の見立てを報告し、「自分で直す / 設計からやり直す /
  指示を足して続行 / 破棄」から選んでもらう（破棄は選択時のみ。起点以降の commit 一覧を示して確認してから行う）
- **ユーザー確認が必要な事象**（シミュレータが複数起動中など）: サブエージェントは停止して /dev-flow に戻り、
  /dev-flow が確認後に再開する

### 4.4 エージェント

| エージェント | モデル | 役割 | 主なツール・書き込み範囲 | 呼ぶスキル |
|---|---|---|---|---|
| `feature-designer` | opus | 要件から設計書を作成。未決事項は列挙して返す（質問はできない） | Read/Grep/Glob、context7・Web、Write は `docs/design/` のみ | design-doc, project-context |
| `feature-implementer` | opus | 設計書（作業メモ）に沿って実装（Kotlin・Swift 等を問わず1エージェント）。引き渡し前に整形・コンパイルを通す | 編集・Bash・Skill | project-context, verify-build, readme-updater（`build.gradle.kts`・`.claude/` 変更時） |
| `code-reviewer` | opus | 下記①〜④を統合し、必須 / 推奨・根拠付きの単一リストを返す。コードは編集しない | Read/Grep/Glob・Bash（git diff 等）・Skill | project-context, rules-reviewer, /code-review |
| `tester` | sonnet | 単体テスト・受け入れテスト・リグレッションテスト（ケース作成・選定は1体、端末での実行はプラットフォームごとに並列）。プロダクションコードの不具合は直さず差し戻す | テストコード・`docs/design/` の「受け入れテスト」節・test-case.md・recipe.md・screenshots/ のみ編集可 | verify-build, write-unit-tests, acceptance-test, regression-test-runner, 各 ui-operator |

**共通**: 報告の末尾に「ルール・スキル更新の提案」節（対象・変更案・根拠）を持つ。
提案するのは後から見て非自明なことのみ。

#### code-reviewer の観点

| # | 観点 | 手段 |
|---|---|---|
| ① | 設計書（作業メモ）との照合。AC の漏れ・設計にない変更 | 設計書を読む |
| ② | プロジェクトルール（ui-ux・compose-kmp・regression-patterns を含む全ルール） | `rules-reviewer` |
| ③ | ルールで扱っていない言語・フレームワーク特有の落とし穴、軽めのセキュリティ | 一般知識 |
| ④ | 正しさのバグ（→ 必須）、再利用・簡素化・効率（→ 推奨） | 組み込み `/code-review` |

- `/code-review` のレベルは**作成時に検証して決める**: 小さな差分で、サブエージェント内で動作し
  指摘が返り値に含まれる最高レベルを採用。差戻し2周目以降は1段下げる。実行時に失敗したら自動で
  1段下げて再実行し、実際のレベルを報告する。下げても動かなければメインセッション実行方式へ戻すか相談

#### テストの種類

| 種類 | 確かめること | どこで | ケースの出どころ |
|---|---|---|---|
| 単体テスト | 変更したクラスの振る舞い | Gradle（端末を使わない） | AC の `[単体]` と差分 |
| 受け入れテスト | 今回の要件が受け入れ条件どおりに動くか | 端末 | AC の `[端末]` から作る `AT-n` |
| リグレッションテスト | 既存の機能を壊していないか | 端末 | `test-case.md` から影響ケースを選定 |

- 受け入れテストは、開発チームが要件（ストーリー）単位で受け入れ条件を確かめるテスト（アジャイルの Acceptance Test、
  ATDD に近い進め方）。UAT（ユーザー自身の最終確認）とは区別する。V字モデルの結合テスト・総合テストのどちらかに
  寄せず、両方の意味を含む呼び名として「受け入れテスト」を採用した
- 受け入れテストのうち定着させるものは、リグレッションテストのケースに追加する

#### tester の呼び出し方

| 指定 | 体数 | 内容 |
|---|---|---|
| `unit` | 1 | 単体テスト: `write-unit-tests` で追加・更新 → `verify-build full` でビルド・lint・全テスト |
| `acceptance create` | 1 | 受け入れテスト（ケース作成）: `acceptance-test create` で AC から `AT-n`（目的 / 手順 / 期待）を作り設計書へ記載 |
| `acceptance run <platform>` | プラットフォーム数（並列） | 受け入れテスト（実行）: `acceptance-test run` で端末実行し、設計書の自分の列に記録 |
| `regression select` | 1 | リグレッションテスト（対象選定）: regression-test-runner の選定モードで棚卸し（定着すべき受け入れテストケースを test-case.md に新 No. で追加）と影響ケース選定（前提ケース・CHECK-N 対応ケースを含む） |
| `regression run <platform>` | プラットフォーム数（並列） | リグレッションテスト（実行）: `regression-test-runner <platform> <No.一覧> --skip-inventory` を実行し、test-case.md の自プラットフォーム表に記録（書き込み直前に再読込） |

- 単体テスト → 受け入れテスト → リグレッションテストの順に行い、前のテストで差戻し対象が出たら次に進まない
- **単体テストの層方針**（慣習は既存テストから読み取る）: UseCase・Repository・ViewModel は必ず書く。
  DataSource（プラットフォーム固有）・Composable・Swift は受け入れテストで確認
- **判定**: 期待との相違・クラッシュ・空白画面は FAIL（差戻し）。App Check トークン未登録・端末起動不可・
  ビルド環境問題は「環境起因」として報告し差し戻さない
- **端末**: 標準は仮想端末。起動していなければ起動する。物理端末は `--device` 指定時のみ（当面 Android のみ）
- **データ**: テストで登録するデータには接頭辞（例 `[test]`）を付け、終了時にそれだけ削除。
  既存データは編集・削除しない。アプリの初期化はしない。端末は起動したまま残す

### 4.5 汎用スキル

| スキル | 呼び出し元 | 内容 |
|---|---|---|
| `dev-flow` | ユーザー | 4.3 の進行。エージェント名の参照表、各工程の入出力形式の定義、リグレッションスキルとのインターフェース約束を持つ |
| `design-doc` | designer、/dev-flow（軽量） | 設計書テンプレート（本書の10節）と書き方、作業メモの形式 |
| `project-context` | 全エージェント | プロファイルと CLAUDE.md の索引を読み、関連ルール・スキルを選んで返す |
| `verify-build` | implementer、tester（`unit`） | プロファイルのコマンドを実行し、ログを要約して失敗原因を分類 |
| `write-unit-tests` | tester（`unit`） | 既存テストから慣習を読み取り、層方針に沿ってテストを追加。AC との対応表を作成 |
| `acceptance-test` | tester（`acceptance create` / `run`） | AC → 受け入れテストケース作成、プロファイルの操作スキルで実行、結果記録、テストデータ削除 |
| `feature-branch` | /dev-flow | 推定（設計前）: 起点ブランチを推定（現在が `X.Y.Z` ならそこ、feature 上ならその起点、それ以外は最新の `X.Y.Z` を候補）し確認情報を出力。作成（承認①後）: feature ブランチを作成 |
| `commit-changes` | /dev-flow、implementer、tester | 変更のまとまりごとに日本語メッセージで commit。修正を原因の commit に統合する fixup / autosquash。pre-commit が整形差分で中止した場合は再試行、FAIL 時は内容を報告。pr-create の commit 部分と共通化 |
| `rule-update` | 全エージェント（提案）、/dev-flow（反映） | 提案の形式、反映手順（書式準拠 → rules-reviewer 再実行 → readme-updater → 別 commit） |

#### 設計書（design-doc）のファイル名

- `<設計書の置き場所>/<起点ブランチ名>-<機能名>.md`（例: `docs/design/1.5.0-dev-flow-agents.md`）
- 機能名は英小文字・数字・ハイフンの kebab-case
- 軽量モードの作業メモはファイルにしない（報告にのみ残す）

#### 設計書（design-doc）の受け入れ条件の書式

- `AC-n` の番号付きで、**利用者から観測できる振る舞いを1条件1つ**書く
- 検証方法タグ `[単体]` / `[端末]`（両方なら併記）を付ける
- 異常系（空・エラー・通信失敗など）も条件として明記する
- レビュー指摘・単体テスト対応表・受け入れテストケースはすべて `AC-n` を参照する

#### リグレッションスキルのインターフェース約束

他プロジェクトのリグレッションスキルも、次の2つの呼び方に応えれば tester から使える。

- **選定モード**: `--affected --base <起点ブランチ>` → 棚卸し（ケース追加・更新）と、影響ケースの No. 一覧・選定理由を返す
- **実行モード**: `<platform> <No.一覧>` → fork せずに実行し、結果を記録して要約を返す

### 4.6 プロジェクトプロファイル（`.claude/dev-flow.md`）

| 項目 | ramen-note の値 |
|---|---|
| ビルド・lint・テストコマンド | `dependencies.md` の検証セット（`ktlintCheck`、`:sharedLogic:allTests :sharedUI:allTests`、`:androidApp:assembleDebug`、`:sharedUI:linkDebugFrameworkIosSimulatorArm64`、Screen 変更時 `generatePreviewGallery`、依存変更時のみ `--rerun-tasks`） |
| 整形コマンド | `./gradlew ktlintFormat` |
| プラットフォーム | android（標準 `Pixel_9` AVD / 操作 `android-ui-operator`）、ios（標準 `iPhone 17` / 操作 `ios-ui-operator`） |
| 起点ブランチ規則 | `X.Y.Z` 形式のバージョンブランチ |
| 設計書の置き場所・ファイル名 | `docs/design/<起点ブランチ名>-<機能名>.md` |
| 役割 → スキル | ルール検査 `rules-reviewer` / リグレッション `regression-test-runner` / README `readme-updater` / PR `pr-create` |
| テストデータ接頭辞 | `[test]` |

### 4.7 ルールと rules-reviewer

- **全ルールに判定基準節を追加**: 「チェック対象ファイル」と「チェック項目（必須 = FAIL / 推奨 = WARN）」。
  `regression-patterns.md` の CHECK-N 形式を他ルールにも展開する
- **rules-reviewer**: `rules/` の全ファイルを読み、差分が対象に該当するルールのみ判定する。
  SKILL.md 内のルール一覧・要約は削除（ルール追加時に SKILL.md 変更不要にする）。
  `regression-reviewer` を統合して削除。`disable-model-invocation` を外す。
  未 commit 変更がない場合の比較基準を `main` 固定から起点ブランチへ
- **新設 `ui-ux.md`**: ui-ux-designer から規約部分のみ移行（MD3、ユーザビリティ、アクセシビリティ、
  Composable 設計、テーマ・`ui/screens/componens/` 等の固有事実）。客観的に判定できる項目
  （48dp・`contentDescription`・色や文字列のハードコード禁止など）を必須、主観的な項目を推奨とする。
  **`ShopInputField` / `DropdownAnchorField` の BasicTextField 構造は意図的に維持**することを明記する。
  手順・出力フォーマット・他ルールと重複する内容（アーキテクチャ・ktlint・@Preview）は移さない
- **新設 `compose-kmp.md`**: 副作用の `LaunchedEffect` 化、`remember` のキー、コルーチンスコープ、
  `collectAsStateWithLifecycle` など
- **pre-commit**: `claude -p` を1回に統合し、判定マーカーを `RULES_REVIEW_RESULT` に一本化。
  起動条件は `*.kt`・`*.swift`・`build.gradle.kts`・機密ファイルを含む場合に単純化
  （ルール該当判定は rules-reviewer 側）。ktlint の整形判定と再ステージは**ステージ済みの `*.kt` だけ**を対象にする
  （小さな commit に分ける運用で、未ステージの別の変更が混ざらないようにするため）。
  /dev-flow の commit（環境変数 `DEV_FLOW_SKIP_RULES_REVIEW=1`）ではルール検査を省く。本当は commit ごとに検査したいが、
  約 0.4 ドル・30〜60秒 × commit 数（1回の開発で 5〜15 commit）かかる一方、同じ検査を code-reviewer がブランチ全体に
  対して必ず行い検出範囲がほぼ変わらないため、トークン節約を優先した。人の commit では従来どおり検査する

### 4.8 既存スキルの改修

- **regression-test-runner**: 選定モード（`--affected --base`）を追加。プラットフォーム指定時は fork せず直接実行。
  `disable-model-invocation` を外し「手動呼び出し専用」の記述を修正。Android 標準端末を `Pixel_9` に。
  ビルド・起動手順は ui-operator の手順を呼ぶ形にして重複を解消
- **android-ui-operator / ios-ui-operator**: 「端末起動 → ビルド → インストール → アプリ起動」を
  呼び出せる独立手順として整備

### 4.9 ルール・スキルの更新運用

| 種類 | 対象 | 扱い |
|---|---|---|
| 操作手順・テストケース | `recipe.md`、`test-case.md` | tester が直接更新 |
| デグレ防止チェック | `regression-patterns.md`（差戻しで直したバグが再発しうる型なら CHECK-N 追加） | 提案 → 承認 |
| 規約・制約 | `rules/*.md` | 提案 → 承認 |
| スキル・エージェント定義 | `skills/*/SKILL.md`、`agents/*.md` | 提案 → 承認 |

- designer の提案は承認①で確認し、承認分は実装前に反映（implementer・reviewer がそれに従う）
- それ以外は承認②で確認し、実装とは別 commit で反映
- readme-updater は**変更した本人**が呼ぶ（implementer: 実装で `build.gradle.kts`・`.claude/` を変えたとき /
  /dev-flow: ルール更新を反映したとき）

---

## 5. 変更予定ファイル

### 新規

- `.claude/dev-flow.md`
- `.claude/agents/feature-designer.md`、`feature-implementer.md`、`code-reviewer.md`、`tester.md`
- `.claude/skills/{dev-flow,design-doc,project-context,verify-build,write-unit-tests,acceptance-test,feature-branch,commit-changes,rule-update}/SKILL.md`
- `.claude/rules/ui-ux.md`、`.claude/rules/compose-kmp.md`
- `docs/design/dev-flow-agents.md`（本書）

### 変更

- `.claude/rules/*.md`（既存9ファイルに判定基準節を追加。`regression-patterns.md` は冒頭説明も修正）
- `.claude/skills/rules-reviewer/SKILL.md`
- `.claude/skills/regression-test-runner/SKILL.md`
- `.claude/skills/android-ui-operator/{SKILL.md,recipe.md}`、`.claude/skills/ios-ui-operator/{SKILL.md,recipe.md}`
- `.claude/settings.json`（PostToolUse から Screen.kt リマインダを削除）
- `.githooks/pre-commit`
- `.claude/CLAUDE.md`、`README.md`

### 削除

- `.claude/skills/regression-reviewer/`
- `.claude/agents/ui-ux-designer.md`、`.claude/agent-memory/ui-ux-designer/`

---

## 6. 適用するルール

| ルール / 知識 | 適用箇所 |
|---|---|
| `regression-patterns.md`（CHECK-N 形式・自己記述型の対象判定） | rules-reviewer の新方式の雛形 |
| `dependencies.md`（検証コマンド、`allTests` 必須、iOS リンク必須） | プロファイルのコマンド定義 |
| `ai-implementation.md`（App Check） | tester の環境起因判定 |
| `secrets.md`（機密ファイルの編集ブロック） | pre-commit の起動条件、各エージェントの書き込み範囲 |
| ユーザーメモリ（DropdownAnchorField は BasicTextField 構造を維持） | `ui-ux.md` |
| 一般知識: Claude Code のサブエージェントはネスト起動・ユーザー質問不可 | 並列化・確認を /dev-flow に集約 |
| 一般知識: プラグインのエージェントでは一部 frontmatter が無視される | 設計原則5 |

---

## 7. 影響範囲・デグレ懸念

- **pre-commit の挙動変更**: レビュー統合・起動条件の拡大により、従来 commit できていた変更が FAIL する／
  `claude -p` の起動回数・所要時間が変わる可能性。統合後に既存の FAIL 事例（CHECK-2 の AddAreaScreen パターン）で
  検出できることを確認する
- **ルールへの判定基準追加**: 必須 / 推奨の振り分けを誤ると commit が不当に止まる。主観項目は推奨に寄せる
- **ui-ux-designer の廃止**: agent-memory の既知課題一覧（2026-03-14 レビュー）は移行しない。必要なら別途課題化する
- **regression-test-runner の改修**: 手動での全件実行（引数なし）が従来どおり動くこと
- **`disable-model-invocation` の解除**: rules-reviewer / regression-test-runner が通常の会話中に意図せず
  起動しやすくなる。description で起動条件を明確にする
- **CLAUDE.md の自動読み込み**: `.claude/rules/` は実際には毎セッション読み込まれている。
  判定基準節の追加でコンテキストが増える点に留意（`paths` frontmatter による条件付き読み込みは別途検討）

---

## 8. 未決事項

| # | 事項 | 決め方 |
|---|---|---|
| 1 | `/code-review` を code-reviewer 内で呼んだときに使えるレベルと、指摘の受け渡し可否 | **解決**（手順5）: `high` で動作・指摘をテキストで受領。fork 実行で結果は非同期通知のため、通知を待ってから返答する。値はプロファイルの「レビュー」節 |
| 2 | プラグインのエージェントで無視される frontmatter の正確な一覧 | 移行時に公式ドキュメントで確認 |
| 3 | 各既存ルールの「必須 / 推奨」の振り分け | **解決**（手順2）: 各ルールの判定基準節を参照。判定は差分の追加・変更行のみ。色の直書き（UX-5）は既存17か所を考慮し推奨 |
| 4 | `compose-kmp.md` の具体的な項目 | **解決**（手順2）: CK-1〜CK-7 |
| 5 | 軽量モードで、承認②の推奨指摘への対応が受け入れ条件を増やすほど範囲を広げた場合の扱い（試運転では AC-4 件 → 8 件に拡大し、範囲外の判断が2件発生） | /dev-flow に「推奨対応で AC が増える場合は作業メモを更新し、設計判断が必要なものは実装前に確認する」手順を追加するか、通常モードへの切り替えを提案するか、次回以降の運用で決める |
| 6 | レビュー経路間の助言の食い違い（code-reviewer の推奨で外したフォールバックを、pre-commit の rules-reviewer が「参考」で戻すよう勧めた） | rules-reviewer の「参考（ルール外の気付き）」を出さないようにするか、残すかを決める |
| 7 | iOS の `open -a Simulator` が「Unable to find application named 'Simulator'」で失敗する（Maestro 経由の操作は可能） | `open -a "$(xcode-select -p)/Applications/Simulator.app"` 等への修正を ios recipe で検討する |
| 8 | Unsplash の画像取得の失敗（応答が `UnsplashPhoto` として解析できない）の原因 | API キー・レート制限・API 仕様変更のどれかを別途調査する（現状は環境起因として扱う） |
| 9 | Android エミュレータ（Pixel_9）の画面ロック（secure）でテストが実施できない | テスト用 AVD の画面ロックを「なし」にする（ユーザー側の設定） |

---

## 9. ルール・スキル更新の提案

本件自体がルール・スキルの大規模更新のため、個別提案はなし。

---

## 10. 受け入れテスト

手順6の試運転（2026-11-29〜30）として、`/dev-flow --quick` でエリア名の trim 不一致の修正（`4186f36`）を
最後まで通した結果を記録する。

| AC | ケース | 結果 |
|---|---|---|
| AC-1 | 通常モード（feature-designer → 設計書）での一連の進行 | 未確認（試運転は軽量モードのみ） |
| AC-2 | `--quick` で作業メモを承認①として進行 | PASS（作業メモ → 承認① → 実装 → レビュー → 単体テスト・受け入れテスト・リグレッションテスト → 承認② → commit まで完走） |
| AC-3 | 引数なしで小規模修正と判断し軽量モードを提案 | 未確認（`--quick` を指定したため） |
| AC-4 | 必須指摘・FAIL のみ差戻し、最大3周、超過時は commit せず報告 | 一部確認（必須指摘が出なかったため差戻しは未発生。推奨指摘は差し戻さず承認②で提示されることは確認） |
| AC-5 | 起点推定とブランチの扱い | PASS（`main` と `1.5.0` の分岐点が同点のとき `1.5.0` を優先。feature ブランチ上では現在のブランチを使用）。新規ブランチの作成は未確認 |
| AC-6 | code-reviewer の指摘リスト | PASS（必須 / 推奨・観点・根拠付きの単一リスト。前回指摘の解消状況も返った） |
| AC-7 | 端末での実行の並列化と、受け入れテスト → リグレッションテストの順序 | PASS（android / ios を並列起動。iOS は受け入れテスト → リグレッションテストの順で実行。試運転時は両者を1体で続けて行う旧構成） |
| AC-8 | 標準端末と `--device` | 一部確認（Pixel_9 / iPhone 17 を使用。`--device` は未確認） |
| AC-9 | `[test]` データのみ削除し端末は残す | PASS（iOS）。Android はテスト未実施 |
| AC-10 | ルール・スキル更新の提案と別 commit での反映 | PASS（P1〜P4 を承認②で選択し `e1bf0ad` として反映） |
| AC-11 | 汎用部分に固有値がない | PASS（固有語の検索で 0 件） |
| AC-12 | プロファイル未定義の役割は「未実施」で継続 | 未確認 |
| AC-13 | rules-reviewer の動的判定と pre-commit 1回実行 | PASS（違反を仕込んだ検証で CK-1・CHECK-2・UX-3 を FAIL、UX-5 を WARN。実 commit でも `RULES_REVIEW_RESULT: PASS`。ドキュメントのみの commit ではレビュー省略） |
| AC-14 | 廃止資産の削除と参照の除去 | PASS（README を含め、経緯の説明以外の参照なし） |
| AC-15 | code-reviewer 内での `/code-review` | PASS（`high` が fork で実行され、指摘を受領） |

### 試運転で判明し、反映済みのこと

- 新しいエージェント定義はセッション開始時に読み込まれる（作成直後のセッションでは使えず、`general-purpose` で代替検証した）
- `/code-review` は fork 実行で結果が非同期に届くため、code-reviewer は通知を待ってから返答する（code-reviewer 定義に反映）
- pre-commit フックがクローンで無効だった（`git config core.hooksPath .githooks` で有効化）
- Android: 日本語入力の制約、Maestro `inputText` でのエミュレータ停止、消灯・ロック時の対処（android recipe に反映）
- 実行できなかったリグレッションの結果列を上書きしてしまった（regression-test-runner に規則を追加）
- `/dev-flow` の引数のうち要件の説明文が届かず（`--quick AddAreaViewModel` のみ）、会話の文脈から要件を補って作業メモで確認した

---

## 付録: 作業手順

1. 本設計書の作成
2. ルールとレビュー基盤（判定基準追加、ui-ux / compose-kmp 新設、rules-reviewer 統合、pre-commit）
3. 汎用スキルとプロファイル
4. 既存スキルの改修（regression-test-runner、ui-operator）
5. エージェントと /dev-flow（`/code-review` レベル検証を含む）
6. 試運転（小さな実修正を `/dev-flow --quick` で通す）→ readme-updater → commit

各手順の終わりに確認を取る。
