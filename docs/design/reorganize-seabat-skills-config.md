# seabat-skills の設定ファイルの配置の見直し 設計ドキュメント

## 1. 目的・背景

- seabat-skills プラグインが読む ramen-note 側の設定は、`.claude/` の直下に散らばっている（プロファイル `.claude/seabat-skills-profile.md`、
  操作レシピ `.claude/operate-app/`、テストケース集と証跡 `.claude/testing/`）。`.claude/rules/`・`.claude/settings.json` など
  Claude Code 全般の設定と並んでいるため、どれが seabat-skills の設定なのか、どのスキルが使うのかが名前から分からない
- seabat-skills の設定を `.claude/seabat-skills/` にまとめ、スキル固有の設定はスキルと同名のフォルダに置くことで、
  「このフォルダは seabat-skills のもの」「このファイルはこのスキルのもの」をパスだけで分かるようにする
- プロファイルの場所はプラグインに直書きされているため、プラグイン（seabat-skills）も同じ作業で変える（8 の未決-3 の決定。
  「ramen-note からはプラグインを書き換えない」方針の例外として、ユーザーが選んだ。前例: `docs/design/move-ui-operators-to-plugin.md`）

> 8 の未決-1〜未決-4 は決定済み（案A・`profile.md`・両リポジトリを今回変える・既定パスは持たせない）。本書はその決定で書いている。

> **第3版（受け入れテスト1周目の後の変更）**: 旧パスのプロファイルを読んで動き続ける互換をやめる。
> 受け入れテスト AT-9 で、旧パスにだけプロファイルがあるリポジトリのエージェントが、自分のプラグインの場所を知らないために
> キャッシュにある古い版（2.6.1）の `feature-workflow/SKILL.md` を読み、移動を案内できなかった。ユーザーの決定は
> 「他のプロジェクトで seabat-skills を使っていても、プロファイルを新しい場所へ移してからスキルを実行すべき」。
> そこで、スキル・エージェント・スクリプトのすべてを「`.claude/seabat-skills/profile.md` があれば読む。なければ止まって移すよう伝える
> （旧パスのファイルは読まない）」にそろえる。各文は自分の本文だけで完結させ、feature-workflow の `SKILL.md` を探しに行かせない
> （第2版で入れた提案-1「探し方を1か所にまとめる」は、この形に置き換わる）。変更は 4.2「第3版の変更」、受け入れ条件は AC-3・AC-4・AC-6・AC-9・AC-16 の書き換えと AC-19・AC-20 の追加。

## 2. スコープ / スコープ外

### スコープ

**seabat-skills リポジトリ（`main` を `origin/main`（43af857、2.6.1）へ fast-forward してから → ブランチ `move-profile-to-seabat-skills-dir`。第2版は 2.7.0、第3版で 3.0.0（未決-5 の決定））**

- プロファイルの場所を `.claude/seabat-skills/profile.md` にする。なければ止まって移すよう伝え、旧パス（`.claude/seabat-skills-profile.md`・`.claude/feature-workflow.md`・`.claude/dev-flow.md`）のファイルは読まない（第3版。4.2）
- プロファイルを読む `detect-app-change.sh`・`detect-readme-change.sh` と、その回帰検査 `tests/check-detect-*.sh`
- プロファイルの場所を書いたエージェント5つ・スキル13の文（各文だけで完結させる）、feature-workflow の `SKILL.md` の「プロファイルの置き場所の扱い」節と工程 0
- ひな形（`profile-template.md`・`recipe-template.md` 2つ・`test-cases-template.md`）のコピー先と例のパスを案Aの配置にする
- `docs/skills-and-agents.md`（プロファイルの場所・移し方の説明・セットアップ手順）、`plugin.json` の版（3.0.0。未決-5 の決定）

**ramen-note（起点 `develop` → ブランチ `feature/reorganize-seabat-skills-config`）**

- 下の「現状の棚卸し」の4ファイルを案Aの配置へ `git mv` する（内容を変えない commit と、参照を直す commit を分ける）
- 移したファイルを参照している箇所を新しいパスにする（4.3）
- `.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION` を seabat-skills の新しい版（3.0.0。未決-5 の決定）に上げ、理由のコメント行を足す（旧パスは読まないことを書く）
- README 類（`.claude/README.md` の「seabat-skills プラグイン」「Hooks」節。実装の段階で `seabat-skills:update-readme` を使って行う。前例どおり）

### 現状の棚卸し（seabat-skills が読む ramen-note の設定）

調べ方: プラグインの全スキル・エージェント・スクリプトの `.claude/` を含むパスと、ramen-note の参照元を grep した。

| ファイル | 読む・書くスキル | プラグインでの場所の決まり方 | git |
|---|---|---|---|
| `.claude/seabat-skills-profile.md`（プロファイル） | 開発エージェント5つと12のスキル、`detect-app-change.sh`・`detect-readme-change.sh` | **パスをプラグインに直書き** | 管理 |
| `.claude/operate-app/android.md` | operate-android-app（verify-regression が画面と機能の情報源としても読む） | プロファイル「プラットフォーム」節の「操作レシピ」列 | 管理 |
| `.claude/operate-app/ios.md` | operate-ios-app（同上） | 同上 | 管理 |
| `.claude/testing/regression-test-cases.md` | verify-regression（読み書き） | プロファイル「リグレッション」節の「テストケース集」 | 管理 |
| `.claude/testing/screenshots/` | verify-regression と verify-acceptance の**両方**が書く | プロファイル「プラットフォーム」節の「失敗時スクリーンショットの保存先」 | 対象外（`.gitignore`） |

seabat-skills の設定**ではない**もの（移さない）:

| ファイル | 理由 |
|---|---|
| `.claude/rules/*.md` | Claude Code 全般・pre-commit も使うプロジェクトのルール。場所はプロファイルの「ルールディレクトリ」と Claude Code の標準に従う |
| `.claude/CLAUDE.md`・`.claude/settings.json`・`.claude/README.md` | Claude Code の標準の置き場 |
| `docs/design/*.md`（設計書） | 人が読む成果物。場所はプロファイルの「設計書」節 |
| `.githooks/pre-commit` | git の仕組み |

### スコープ外

- 設定ファイルの中身（プロファイルの節構成、レシピ・テストケースの内容）の見直し
- プラグインにスキル同名フォルダの既定パスを持たせること（未決-4 で「持たせない」に決定）。各データのパスは今までどおりプロファイルで指定する
- `.claude/seabat-skills/` に説明用の README を置くこと（update-readme の管轄が増えるため。要望があれば別途）
- 過去の作業記録の設計書（`move-ui-operators-to-plugin.md`・`move-regression-test-runner-to-plugin.md` 等）の旧パス（当時の記録として残す。前例どおり）
- seabat-skills の `.claude-plugin/marketplace.json`（description にプロファイルの場所を書いていないため変えない）
- プロファイルの**中の項目**（節・行）がないときの扱い（「未実施（プロファイル未定義）」として進める等）。第3版で止める形にするのはプロファイルの**ファイル**がないときだけ
- プロファイルを読まないスキル（commit-changes・create-pr・generate-gif など）。今までどおりプロファイルなしで動く

## 3. 受け入れ条件

リポジトリの区別のため、条件の頭に **[seabat-skills]** / **[ramen-note]** を付ける。アプリのコードは変えないため、すべて [端末]（実行環境での確認）で確かめる。

第3版で書き換えた条件: AC-1・AC-3・AC-4・AC-6・AC-9・AC-16。追加した条件: AC-19・AC-20。「定型の案内」は 4.2「第3版の変更」の文。

| ID | 受け入れ条件 | 検証 |
|---|---|---|
| AC-1 | [seabat-skills] `claude plugin validate`（マーケットプレースとプラグイン）と `tests/check-skills.sh` が成功し、`claude plugin details seabat-skills@seabat` に版 3.0.0（未決-5 の決定）と全スキル・エージェントが列挙される | [端末] |
| AC-2 | [seabat-skills] `detect-app-change.sh`・`detect-readme-change.sh` が `.claude/seabat-skills/profile.md` だけがあるリポジトリで判定でき、移動の案内を出さない | [端末] |
| AC-3 | [seabat-skills] 2つのスクリプトが、`.claude/seabat-skills/profile.md` がないとき（旧パス `.claude/seabat-skills-profile.md`・`.claude/feature-workflow.md`・`.claude/dev-flow.md` のどれかだけがある／どこにもない）は旧パスのファイルを読まず、1行目に定型の案内の `ERROR: …` を出して終了コード 1 で止まる。新旧が両方あれば新しいパスを読み、標準エラーに何も出さない（`tests/check-detect-*.sh` が通常のロケールと `LC_ALL=C` の両方で成功する） | [端末] |
| AC-4 | [seabat-skills] プロファイルを読むスキル12（commit-changes は読まないため除く）・エージェント5の本文それぞれに、プロファイルの場所 `.claude/seabat-skills/profile.md` と、なければ止まって定型の案内を出す文がある。プラグイン内に、旧パスを探す・読む記述、プロファイルを探すために feature-workflow の `SKILL.md` を参照させる記述、「プロファイル（のファイル）がなければ別の動きで続ける」記述が残っていない（旧パスは定型の案内とドキュメントの移し方の説明にだけ出る） | [端末] |
| AC-5 | [seabat-skills] ひな形のコピー先・例のパスが、`.claude/seabat-skills/profile.md`・`.claude/seabat-skills/<スキル名>/…`・共有の証跡は `.claude/seabat-skills/screenshots/` の配置になっている | [端末] |
| AC-6 | [seabat-skills] `docs/skills-and-agents.md` に、プロファイルの新しい場所、旧パスのファイルは読まれないため移す必要があること、移す方法（`git mv`）、プロファイルがないとスキル・エージェントが止まることが書かれている。プラグインの変更にプロジェクト固有の名前（アプリ名など）が入っていない | [端末] |
| AC-7 | [ramen-note] プロファイル・操作レシピ2つ・テストケース集が `.claude/seabat-skills/` 配下の案Aの配置にあり、旧パス（`.claude/seabat-skills-profile.md`・`.claude/operate-app/`・`.claude/testing/`）にファイルが残っていない | [端末] |
| AC-8 | [ramen-note] 移した4ファイルの `git log --follow` で、移動前の変更履歴がたどれる | [端末] |
| AC-9 | [ramen-note] 新しいセッションで gather-project-context を呼ぶと、`.claude/seabat-skills/profile.md` を読んで止まらずに結果を返し、定型の案内を出さない | [端末] |
| AC-10 | [ramen-note] `detect-app-change.sh`・`detect-readme-change.sh` を ramen-note で実行すると、新しいプロファイルで判定し、移動の案内を出さない | [端末] |
| AC-11 | [ramen-note] operate-android-app / operate-ios-app を呼ぶと、新しい場所の操作レシピの「起動手順」に従ってアプリが起動する | [端末] |
| AC-12 | [ramen-note] verify-regression の選定モードが新しい場所のテストケース集を読み、ケースを選べる | [端末] |
| AC-13 | [ramen-note] テストケース集に書かれた既存の証跡リンクが、新しいスクリーンショットの保存先を指している | [端末] |
| AC-14 | [ramen-note] 新しいスクリーンショットの保存先に置いたファイルが git の管理対象外になる（`git check-ignore` が一致を返す） | [端末] |
| AC-15 | [ramen-note] Claude Code で、プロファイルの「README 更新のきっかけ」のパスに当たるファイルを編集すると、README 更新の案内が出る | [端末] |
| AC-16 | [ramen-note] `.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION` が 3.0.0（未決-5 の決定）で、その版を求める理由のコメント行（旧パスのプロファイルを読まないこと）がある | [端末] |
| AC-17 | [ramen-note] リポジトリ内（過去の作業記録の設計書、本書（移行の説明として旧パスを書くため全体）、`.githooks/pre-commit` の版の履歴コメントを除く）に、旧パス（`.claude/seabat-skills-profile.md`・`.claude/operate-app/`・`.claude/testing/`）への参照が残っていない | [端末] |
| AC-18 | [ramen-note] `.claude/README.md` の「seabat-skills プラグイン」「Hooks」節が新しいパスを示している | [端末] |
| AC-19 | [seabat-skills] エージェント（例: tester）は、`.claude/seabat-skills/profile.md` がなく旧パス `.claude/seabat-skills-profile.md` だけがあるリポジトリで、作業を始めずに止まり定型の案内を返す。旧パスのファイルとプラグインの `SKILL.md`（キャッシュの古い版を含む）を読まず、feature-workflow を起動しない | [端末] |
| AC-20 | [seabat-skills] スキル（例: gather-project-context・feature-workflow）は、`.claude/seabat-skills/profile.md` がないとき（旧パスだけある／どこにもない）、止まって定型の案内を出し、旧パスのファイルを読まない。「プロファイルなし」として進まない。feature-workflow は加えてプロファイルのテンプレートの場所を示す | [端末] |

## 4. 変更方針

### 4.1 配置（案A。未決-1・未決-2 で決定）

```
.claude/seabat-skills/
├── profile.md                    # 共有: 全スキル・エージェントが読むプロファイル      ← .claude/seabat-skills-profile.md
├── screenshots/                  # 共有: verify-regression と verify-acceptance の証跡（git 管理外）← .claude/testing/screenshots/
├── operate-android-app/
│   └── recipe.md                 # ← .claude/operate-app/android.md
├── operate-ios-app/
│   └── recipe.md                 # ← .claude/operate-app/ios.md
└── verify-regression/
    └── test-cases.md             # ← .claude/testing/regression-test-cases.md
```

- 規則: 1つのスキルだけが使う設定はスキル名のフォルダ、複数のスキルが使う設定は直下に置く
- ファイル名はプラグインのひな形（`profile-template.md`・`recipe-template.md`・`test-cases-template.md`）と対にする

比べた案（決定の経緯）:

| 観点 | 案A（同名フォルダ＋共有は直下。採用） | 案B（すべて同名フォルダ） | 案C（種類別） |
|---|---|---|---|
| seabat-skills の設定と分かるか | 分かる | 分かる | 分かる |
| スキル同名フォルダとの対応 | スキル固有の設定は対応。共有の2つだけ直下 | 全ファイル対応。共有の設定が特定スキルの持ち物に見える | 対応しない |
| プロファイルの置き方 | 直下の `profile.md` | `feature-workflow/profile.md` | 直下の `profile.md` |
| プラグイン側の変更 | 探索先の追加 | 同じ | 同じ |
| ramen-note 側の参照の書き換え | やや多い | 同程度 | 少ない |
| `.gitignore` | `.claude/seabat-skills/screenshots/` | `.claude/seabat-skills/verify-regression/screenshots/` | `.claude/seabat-skills/testing/screenshots/` |

### 4.2 seabat-skills の変更

#### プロファイルの扱い（第3版の変更）

スキル・エージェント・スクリプトのすべてを次の動きにそろえる（ユーザーの決定。旧パスを読んで続ける第2版の互換はやめる）。

| プロジェクトの状態 | 動き |
|---|---|
| `.claude/seabat-skills/profile.md` がある（旧パスのファイルが同時にあっても） | それを読んで続ける。案内は出さない |
| `.claude/seabat-skills/profile.md` がない（旧パス `.claude/seabat-skills-profile.md`・`.claude/feature-workflow.md`・`.claude/dev-flow.md` のどれかだけがある／どこにもない） | 作業を始めずに止まり、定型の案内を出す。旧パスのファイルは読まない（あるかどうかも調べない）。例外は操作スキルの「起動中のアプリを操作するだけ」の依頼で、止まらずに操作する（未決-6 の決定） |

定型の案内（スキル・エージェント）:

> プロファイルを `.claude/seabat-skills/profile.md` に置いてください（旧パス `.claude/seabat-skills-profile.md` などにある場合は移してください）

- スクリプトは同じ内容を 1 行目に `ERROR: プロファイルを .claude/seabat-skills/profile.md に置く（旧パス .claude/seabat-skills-profile.md などにある場合は移す）` として出し、終了コード 1（既存の `ERROR: <理由>` の形。全角文字はブラケット式に入れない）
- feature-workflow だけは、定型の案内に加えてテンプレート `${CLAUDE_SKILL_DIR}/profile-template.md` の場所を示す（新しく置くプロジェクトがコピーできるように。従来の工程 0 の案内を残す）
- **各スキル・エージェントの文は自分の本文だけで完結させる。** 「探し方は feature-workflow の『プロファイルの置き場所の扱い』」のような参照をやめ、
  上の2行（あれば読む・なければ定型の案内で止まる）を各文に書く。AT-9 で、エージェントが参照先の `SKILL.md` の場所を知らず、
  キャッシュにある古い版を読んだため（第2版の提案-1・R-3 の対応は、この形に置き換わる）。旧パスを列挙しないため、各文は短いまま保てる
- 各ファイルにある「プロファイル（のファイル）がなければ別の動きで続ける」記述を消す（下の表）。プロファイルの**中の項目**がないときの扱いは変えない
- feature-workflow の「プロファイルの置き場所の扱い」節は、上の表と定型の案内だけにする（「探し方はここにだけ書き、各スキル・エージェントに参照させる」の文と旧パスの探索順を消す）

今ある「プロファイル（のファイル）がなければ別の動きで続ける」記述と、第3版での扱い:

| ファイル | 今の記述 | 第3版 |
|---|---|---|
| `skills/feature-workflow/SKILL.md`（置き場所の扱い・工程 0） | どこにもなければ、テンプレートの場所を伝えて、依存する工程を「未実施」として進める | 定型の案内とテンプレートの場所を伝えて止まる |
| `skills/gather-project-context/SKILL.md` ステップ1・出力形式 | 「プロファイルなし」と記録し、CLAUDE.md とルールディレクトリだけで判断する | 止まる。出力形式の「プロファイル: あり / なし」を消す（ステップ2 の「索引がなければ CLAUDE.md」は項目の扱いなので残す） |
| `skills/check-project-rule-compliance/SKILL.md` の値の表 | 列名「プロファイル・項目がない場合」 | 列名を「項目がない場合」にする（既定値は項目がないときだけ使う） |
| `skills/update-rules/SKILL.md` | プロファイルがなければ、すべて承認が必要とみなす | この文を消す |
| `skills/write-unit-tests/SKILL.md` | プロファイルがなければ既存テストの配置から推定する | 「「単体テスト」節がなければ」に直す（項目の扱いとして残す） |
| `skills/operate-android-app/SKILL.md`・`operate-ios-app/SKILL.md` 手順1・手順5 | レシピがない場合（プロファイルがない・…）。起動中のアプリを操作するだけなら止まらない | 手順1 に「プロファイルがなければ、端末の準備（起動手順）を求められたときは定型の案内で止まる。起動中のアプリを操作するだけの依頼なら止まらずに操作する」と書き、手順5 の条件から「プロファイルがない」を消す（未決-6 の決定: 止めない） |
| `skills/verify-regression/SKILL.md` ステップ0 | プロファイルがない、または「リグレッション」節に行がない → 理由とひな形を案内して止まる | 「プロファイルがない」を消す（冒頭で定型の案内で止まる） |
| `skills/update-readme/SKILL.md` 手順1 | プロファイルがない、または「README」節がなければ、理由とテンプレートを案内して止まる | 「プロファイルがない」を消す（同上） |
| `agents/feature-designer.md`・`doc-updater.md` | （プロファイルがなければ依頼文の言語） | 消す。止まるときの案内は依頼文の言語で返す |

- プロファイルに依存する工程を「未実施」として進める扱い（feature-workflow の工程 7・リグレッション行がない等、`profile-template.md` の「項目が存在しない・空欄の場合は未実施」）は**項目**の扱いで、変えない。
  ファイルがない状態では工程 0 で止まるため、これらの扱いに入ることはない
- feature-workflow の差分判定（工程 5・7・9 の前）は `NO_LIST` を「省かない」として扱う。第3版ではファイルがないときスクリプトは `ERROR` になるが、
  feature-workflow は工程 0 で止まっているためこの経路は通らない。単独でスクリプトを実行したときに `ERROR` で止まる
- プラグインにはプロファイルの場所だけを持たせ、レシピ・テストケース集・証跡の場所は今までどおりプロファイルで指定させる
  （未決-4 の決定。seabat-skills の `CLAUDE.md`「このリポジトリに入れないもの」）

#### 変更するファイル

| ファイル | 変更 |
|---|---|
| `skills/feature-workflow/scripts/detect-app-change.sh`・`detect-readme-change.sh` | 第2版: 新しいパスを読む。**第3版**: 旧パスを探す処理（`for legacy in …`・終了時の注意の `trap`・`dev-flow.md` の判定）を消し、`.claude/seabat-skills/profile.md` がなければ定型の `ERROR` で止める（今の「どこにもなければ `NO_LIST`」もここに含める）。冒頭の使い方コメントの出力の説明（`NO_LIST` は「節・パスの一覧がない」だけ、`ERROR` に「プロファイルがない」を足す）も直す |
| `tests/check-detect-app-change.sh`・`check-detect-readme-change.sh` | 第2版: フィクスチャの既定のプロファイルを新しいパスに。**第3版**: ケースを次にする。新パスだけ（判定し、標準エラーが空）・新パスと旧パス `.claude/seabat-skills-profile.md` が両方（新を読み、標準エラーが空）・新パスと `.claude/feature-workflow.md` が両方（同）・`.claude/seabat-skills-profile.md` だけ・`.claude/feature-workflow.md` だけ・`.claude/dev-flow.md` だけ・どこにもない（4つとも定型の `ERROR` で終了コード 1。旧パスの中身は、読めば `APP_CHANGED` / `README_CHANGED` になる内容にして、読んでいないことを確かめる）・プロファイル自身の追加（README のきっかけ判定に新パスが当たる）。旧パスを読んで案内するケース（`note`・旧パス2つが両方）は消す |
| `skills/feature-workflow/SKILL.md` | 第2版: プロファイルの場所。**第3版**: 「プロファイルの置き場所の扱い」節を上の「プロファイルの扱い」の表と定型の案内にする（参照させる文・旧パスの探索順・「未実施として進める」を消す）。工程 0 の手順1 を「ない場合は定型の案内とテンプレートの場所を伝えて止まる」にする |
| `skills/{check-project-rule-compliance,gather-project-context,operate-android-app,operate-ios-app,update-readme,update-rules,verify-acceptance,verify-build,verify-regression,write-design-doc,write-unit-tests}/SKILL.md` | プロファイルの場所の1文を「`.claude/seabat-skills/profile.md` を読む。なければ止まり、定型の案内を出す（旧パスのファイルは読まない）」にする（`${CLAUDE_SKILL_DIR}/../feature-workflow/SKILL.md` への参照を消す）。上の表の「プロファイルがなければ別の動き」の記述も直す |
| `skills/commit-changes/SKILL.md` | 「プロファイル … は読まない」の文のパス（第2版のまま。第3版の変更なし） |
| `agents/{code-reviewer,doc-updater,feature-designer,feature-implementer,tester}.md` | プロファイルの場所の1文を、スキルと同じ「あれば読む・なければ作業を始めずに止まり、定型の案内を返す（旧パスのファイルは読まない）」にする。プラグインの `skills/feature-workflow/SKILL.md` を Read させる文と「Skill ツールで起動しない」の注意（R-3 の対応）を消す |
| `skills/feature-workflow/profile-template.md` | コピー先を `.claude/seabat-skills/profile.md` に。「テストケース集」の例を `.claude/seabat-skills/verify-regression/test-cases.md`、「失敗時スクリーンショットの保存先」の例に `.claude/seabat-skills/screenshots/`、「操作レシピ」列の説明に `.claude/seabat-skills/<操作スキル名>/recipe.md` の例を足す（第2版のまま。冒頭の「項目が存在しない・空欄の場合は未実施」は項目の扱いなので変えない） |
| `skills/operate-android-app/recipe-template.md`・`operate-ios-app/recipe-template.md`・`verify-regression/test-cases-template.md` | コメントのプロファイルのパスと、コピー先の例（`.claude/seabat-skills/<スキル名>/recipe.md`・`test-cases.md`）（第2版のまま） |
| `docs/skills-and-agents.md` | 「スキル」節冒頭のプロファイルの場所と移行の説明。**第3版**: 「旧パスでも読んで移動を促す」を「旧パスのファイルは読まない。新しい場所にプロファイルがないと、スキル・エージェントは定型の案内を出して止まるため、使う前に移す」にする。移し方（`git mv`。`.claude/seabat-skills-profile.md`・`.claude/feature-workflow.md`・`.claude/dev-flow.md` のどれにあっても `.claude/seabat-skills/profile.md` へ）。セットアップ手順 2 の「プロファイルがないと、依存する工程を「未実施」として進めます」を「プロファイルがないと、スキル・エージェントは止まります」にする |
| `plugins/seabat-skills/.claude-plugin/plugin.json` | `version` を 3.0.0 に（未決-5 の決定。旧パスを読まなくなり、利用者がプロファイルを移す必要があるため） |

### 4.3 ramen-note の変更

| 対象 | 変更 |
|---|---|
| 移動（`git mv` だけの commit） | `.claude/seabat-skills-profile.md` → `.claude/seabat-skills/profile.md`、`.claude/operate-app/android.md` → `.claude/seabat-skills/operate-android-app/recipe.md`、`.claude/operate-app/ios.md` → `.claude/seabat-skills/operate-ios-app/recipe.md`、`.claude/testing/regression-test-cases.md` → `.claude/seabat-skills/verify-regression/test-cases.md` |
| プロファイル | 「プラットフォーム」表の「操作レシピ」列とスクリーンショットの保存先、「リグレッション」節のテストケース集と画面と機能の情報源、「README」節の情報源（プロファイル自身のパス）、「README 更新のきっかけ」のパス（プロファイル自身）と補足文、「更新運用」の対象 |
| テストケース集 | 冒頭（3・9 行目のプロファイルと保存先の説明、52 行目の iOS レシピ）、証跡リンク3件（`screenshots/` → `../screenshots/`） |
| 操作レシピ | プロファイル参照（android 15 行目、ios 12・155 行目）、iOS レシピ内の `android.md` 参照（7・93・112 行目 → `../operate-android-app/recipe.md`） |
| `.gitignore` | 33・36 行目を `.claude/seabat-skills/screenshots/` に |
| `.claude/settings.json` | PostToolUse フックの `PROF` を `.claude/seabat-skills/profile.md` に |
| `.githooks/pre-commit` | 108 行目のコメントのパス、`REQUIRED_PLUGIN_VERSION` と理由のコメント行。**第3版**: 値を 3.0.0（未決-5 の決定）にし、第2版で足した `# 2.7.0: …（旧パスの互換あり）…` の行を、その版の1行（例: `# 3.0.0: プロファイルと設定の置き場所 .claude/seabat-skills/ を前提にし、旧パスのプロファイルを読まなくなったため`）に置き換える（2.7.0 は公開前のため、履歴の行として残さない）。旧パスの文字列はコメントに書かない（AC-17） |
| `.claude/CLAUDE.md` | 88 行目のプロファイルのパス |
| `.claude/rules/ai-implementation.md` | 68・83 行目のテストケース集のパス（内容は変えない） |
| `docs/design/feature-workflow-agents.md`（現行の設計書） | 20・37・82〜83（構成図）・296・340・343・383 行目 |
| `.claude/README.md` | 75〜79・92 行目（`seabat-skills:update-readme` で行う） |

- スクリーンショットは今ローカルにない（`.claude/testing/screenshots/` 自体がない）ため、移すファイルはない。ある環境では手で移す（git 管理外）

### 4.4 commit の分け方（目的だけを示す。形式は commit-changes が各リポジトリの規則・前例から決める）

seabat-skills（ブランチ `move-profile-to-seabat-skills-dir`）:
1. 目的: 差分判定スクリプトが新しい場所のプロファイルを読む（`detect-*.sh`・`tests/check-detect-*.sh`）
2. 目的: スキル・エージェントがプロファイルを新しい場所から読む（`SKILL.md` 13・エージェント5）
3. 目的: ひな形のコピー先と例を新しい配置にする（`profile-template.md`・`recipe-template.md` 2・`test-cases-template.md`）
4. 目的: ドキュメントの更新と版を 2.7.0 に上げる（`docs/skills-and-agents.md`・`plugin.json`）

seabat-skills の第3版の変更（1〜4 は push 前だが、目的が「互換をやめる」という別のまとまりのため、fixup で統合せず次の commit として足す。一般知識）:
5. 目的: 差分判定スクリプトが旧パスを読まず、プロファイルがなければ止まる（`detect-*.sh`・`tests/check-detect-*.sh`）
6. 目的: スキル・エージェントが旧パスを読まず、プロファイルがなければ止まる（`SKILL.md` 12（commit-changes を除く）・エージェント5）
7. 目的: ドキュメントの移し方の説明と版の更新（`docs/skills-and-agents.md`・`plugin.json`。版は 3.0.0）

ramen-note（/feature-workflow の中では `--env FEATURE_WORKFLOW_SKIP_RULES_REVIEW=1`）:
1. 目的: 本設計書の追加
2. 目的: seabat-skills の設定の移動（`git mv` のみ。内容は変えない）
3. 目的: 移動に合わせた参照の更新（プロファイル・レシピ・テストケース集・`.gitignore`・`settings.json`・`CLAUDE.md`・`ai-implementation.md`）
4. 目的: 現行の設計書（feature-workflow-agents.md）の追従
5. 目的: pre-commit が求めるプラグインの版の更新（seabat-skills の 4 の後）
6. 目的: README の更新（`seabat-skills:update-readme`）

ramen-note の第3版の変更:
7. 目的: 本設計書の第3版（進行役が記録する）
8. 目的: pre-commit が求めるプラグインの版と理由のコメントの更新（seabat-skills の 7 の後）

### 4.5 作業順とプラグインの状態

この端末のプラグインは seabat-skills の clone を直接読み込む（seabat-skills の `CLAUDE.md`「手元の運用」）ため、clone のブランチで版と探索先が変わる。

| 順 | 作業 | seabat-skills の clone | ramen-note のプロファイル |
|---|---|---|---|
| 1 | clone の作業ツリーが clean であることを確かめ、`main` を `origin/main` へ fast-forward し（今の `main` は 369ef51 で遅れている）、`move-profile-to-seabat-skills-dir` を作る | 2.6.1 | 旧パス（読める） |
| 2 | seabat-skills の commit 1〜4。各 commit の後に 4.6 の検査を回す | 2.7.0 | 旧パス（読める。移動の案内が出る） |
| 3 | ramen-note の commit 2〜6 | 2.7.0 | 新パス |
| 4 | 受け入れテスト。新しいセッションでプラグインを読み直してから行う | 2.7.0 | 新パス |
| 5 | PR を両方作る（ユーザーの確認後）。**seabat-skills を先にマージ**し、その後 ramen-note をマージする | — | — |
| 6 | 他のマシンでは ramen-note の新しい `develop` を取り込む前に、`claude plugin marketplace update seabat` と `claude plugin update seabat-skills@seabat` で 2.7.0 にする | — | — |

- 順 2 を先に行うため、移動前の ramen-note でも新しい版は旧パスを読めて壊れない。逆に ramen-note を先に移すと、2.6.1 のスキルは新パスを見つけられず「プロファイルなし」として**止まらずに進む**（gather-project-context 等）ため、この順を守る
- （第3版）順 1〜4 は第2版で済んでいる。第3版の変更は、ramen-note のプロファイルが新パスに移った後に行うため、ramen-note では止まらない。
  第3版の後は、新しい版のプラグインは旧パスを読まないため、まだ移していない他のプロジェクトはスキルを使う前に `git mv` で移す（ユーザーの決定。7 節）
- 順 6 の版は 3.0.0（未決-5 の決定）。PR 本文には「プラグインを更新したら、各プロジェクトでプロファイルを `.claude/seabat-skills/profile.md` に移す（移すまではスキル・エージェントが止まる）」も書く
- ramen-note の commit 5（版 2.7.0）は seabat-skills の commit 4 の後にする（前例 4.5 と同じ。clone が 2.6.1 のときにルール検査が判定を返さないと、pre-commit が版の不足を案内して止まる）
- `REQUIRED_PLUGIN_VERSION` はルール検査（`claude -p`）が判定を返さなかったときに原因を案内する値で、古い版の commit を止めるものではない（前例 4.6）。古い版の利用者への対策は、マージ順と更新の周知（PR 本文に順 6 を書く）で行う

### 4.6 確かめ方

| リポジトリ | 確かめ方 | 対応する AC |
|---|---|---|
| seabat-skills | `claude plugin validate .`、`claude plugin validate plugins/seabat-skills`、`bash tests/check-skills.sh`、`claude plugin details seabat-skills@seabat`（seabat-skills の `CLAUDE.md`「検証」） | AC-1 |
| seabat-skills | `bash tests/check-detect-app-change.sh`・`bash tests/check-detect-readme-change.sh` を通常のロケールと `LC_ALL=C` で（`CLAUDE.md`「スクリプトの書き方」） | AC-2・AC-3 |
| seabat-skills | `git grep -n 'seabat-skills-profile\.md\|feature-workflow\.md\|dev-flow\.md'` の結果が、定型の案内・ドキュメントの移し方の説明・`SKILL.md` そのものを指す記述だけであること。スキル13・エージェント5に定型の案内の文が1つずつあること。テンプレート・ドキュメントの目視 | AC-4〜AC-6 |
| seabat-skills | `claude -p --plugin-dir` で、旧パスだけのリポジトリと、どこにもないリポジトリで tester エージェント・gather-project-context・feature-workflow を動かす | AC-19・AC-20 |
| ramen-note | `git status`・`ls`・`git log --follow --oneline <新パス>` | AC-7・AC-8 |
| ramen-note | 新しいセッションで gather-project-context を呼ぶ。`bash <clone>/plugins/seabat-skills/skills/feature-workflow/scripts/detect-*.sh develop` | AC-9・AC-10 |
| ramen-note | 操作スキルで Android・iOS のアプリを起動する。verify-regression の選定モードを `--base develop` で実行する | AC-11・AC-12 |
| ramen-note | テストケース集のリンク先のパスを確かめる。`git check-ignore -v .claude/seabat-skills/screenshots/x.png` | AC-13・AC-14 |
| ramen-note | 新しいセッションで `.claude/CLAUDE.md` などを Edit し、フックの案内を確かめる（確かめた後に戻す） | AC-15 |
| ramen-note | `.githooks/pre-commit` を読む。`git grep -n` で旧パスを探す。`.claude/README.md` を読む | AC-16〜AC-18 |

## 5. 変更予定ファイル

### seabat-skills（`plugins/seabat-skills/` からの相対パス。`tests/`・`docs/` はリポジトリ直下）

- 変更: `skills/feature-workflow/scripts/detect-app-change.sh`、`skills/feature-workflow/scripts/detect-readme-change.sh`、
  `tests/check-detect-app-change.sh`、`tests/check-detect-readme-change.sh`、
  `skills/{feature-workflow,check-project-rule-compliance,commit-changes,gather-project-context,operate-android-app,operate-ios-app,update-readme,update-rules,verify-acceptance,verify-build,verify-regression,write-design-doc,write-unit-tests}/SKILL.md`、
  `agents/{code-reviewer,doc-updater,feature-designer,feature-implementer,tester}.md`、
  `skills/feature-workflow/profile-template.md`、`skills/operate-android-app/recipe-template.md`、`skills/operate-ios-app/recipe-template.md`、
  `skills/verify-regression/test-cases-template.md`、`docs/skills-and-agents.md`、`.claude-plugin/plugin.json`
- 新規・削除: なし

### ramen-note

| 種別 | ファイル |
|---|---|
| 新規 | `docs/design/reorganize-seabat-skills-config.md`（本書） |
| 移動 | `.claude/seabat-skills-profile.md` → `.claude/seabat-skills/profile.md` |
| 移動 | `.claude/operate-app/android.md` → `.claude/seabat-skills/operate-android-app/recipe.md` |
| 移動 | `.claude/operate-app/ios.md` → `.claude/seabat-skills/operate-ios-app/recipe.md` |
| 移動 | `.claude/testing/regression-test-cases.md` → `.claude/seabat-skills/verify-regression/test-cases.md` |
| 変更 | 移した4ファイル、`.gitignore`、`.claude/settings.json`、`.githooks/pre-commit`、`.claude/CLAUDE.md`、`.claude/rules/ai-implementation.md`、`.claude/README.md`、`docs/design/feature-workflow-agents.md` |
| 削除 | なし（空になる `.claude/operate-app/`・`.claude/testing/` は、ファイルの移動で消える） |

## 6. 適用するルール

| 判断 | 根拠 |
|---|---|
| seabat-skills も今回の作業で変える（「ramen-note からはプラグインを書き換えない」方針の例外） | ユーザーの決定（未決-3）。前例: `docs/design/move-ui-operators-to-plugin.md` |
| プロファイル・`.claude/rules/ai-implementation.md`（パスだけ）の変更は設計の承認で代える | プロファイル「更新運用」節（提案 → 承認） |
| 各データのパスはプラグインに固定せず、プロファイルで指定する | seabat-skills `CLAUDE.md`「このリポジトリに入れないもの」、未決-4 の決定 |
| プラグインの変更にプロジェクト固有の名前（アプリ名・個人のパス）を書かない | seabat-skills `CLAUDE.md`「公開リポジトリとして書いてはならないもの」 |
| スクリプトを変えたら対応する `tests/check-detect-*.sh` を回し、通常のロケールと `LC_ALL=C` の両方で確かめる。全角文字をブラケット式に入れない | seabat-skills `CLAUDE.md`「スキル追加・修正の手順」3・「スクリプトの書き方」 |
| manifest の検証・スキル本体の検証・`plugin details` での列挙の確認を行い、`plugin.json` の `version` を上げる（タグは打たない） | seabat-skills `CLAUDE.md`「スキル追加・修正の手順」2〜6・「検証」 |
| スキル本文に commit の形式を書かない | seabat-skills `CLAUDE.md`「commit の形式をスキル本文に固定しない」（今回は形式に触れない） |
| 移動は内容を変えない commit と参照を直す commit に分ける | 一般知識（`git log --follow` の改名検出のため。前例: `move-ui-operators-to-plugin.md`） |
| 過去の作業記録の設計書の旧パスは残す | 前例: `move-ui-operators-to-plugin.md` のスコープ外 |
| commit メッセージの形式 | ramen-note は `.claude/rules/commit.md`、seabat-skills は commit の前例（commit-changes が決める） |
| `.gitignore` の変更で `local.properties` 等の除外を崩さない | `.claude/rules/secrets.md`（SEC-3） |
| pre-commit が求める版を上げ、理由のコメント行を足す | `.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION` のコメントの運用 |
| PR は両リポジトリとも作成前にユーザーの確認を取る | プロファイル「役割とスキル」の PR 作成（ユーザーの確認後のみ） |
| 旧パスのプロファイルを読まず、新しい場所になければ止まる（ファイルがないときも止まる） | ユーザーの決定（第3版。受け入れテスト AT-9 の結果を受けて） |
| 止まるのはプロファイルの**ファイル**がないときだけで、**項目**がないときの「未実施」扱いは変えない | 一般知識（ユーザーの決定の趣旨は「移してから実行する」で、項目の扱いはその範囲外。スコープを広げない） |
| 各スキル・エージェントの文を自分の本文だけで完結させ、他のスキルの `SKILL.md` を探させない | 一般知識（AT-9 で、エージェントは自分のプラグインの場所を知らず、キャッシュの古い版を読んだ） |
| 版の上げ方（未決-5 の推奨 3.0.0） | 前例: `docs/design/migrate-update-readme-skill.md` 未決-5「前回 2.0.0 をメジャー版にしたのは、利用者の設定・呼び出し名が変わったため」 |

## 7. 影響範囲・デグレ懸念

| 影響を受けうるもの | 懸念 | 対策 |
|---|---|---|
| /feature-workflow 全体・単独で使う seabat-skills のスキル | 古いプラグインのまま ramen-note のプロファイルを移すと、gather-project-context 等は「プロファイルなし」で**止まらずに進む** | 作業順（seabat-skills を先）・マージ順・更新の周知（4.5）。AC-9 |
| seabat-skills を使う他のプロジェクト | （第3版）旧パスのプロファイルを読まなくなるため、プラグインを更新すると、プロファイルを移すまでスキル・エージェントが止まる。プロファイルを置いていないプロジェクトで、プロファイルを読むスキル（ルール検査・単体テスト等）を単独で使っていた場合も止まる（操作スキルの「起動中のアプリを操作するだけ」の依頼は止まらない。未決-6） | ユーザーの決定どおりの動き。止まるときに移し方を案内する（AC-19・AC-20）。版を 3.0.0 に上げて互換のない変更と分かるようにし（未決-5）、PR 本文とドキュメントで周知する（4.5・AC-6） |
| 他のプロジェクトの pre-commit からのルール検査（check-project-rule-compliance を `claude -p` で呼ぶ形） | （第3版）プロファイルがないとルール検査が判定を返さずに止まり、pre-commit が commit を止める（理由がプラグインの版の不足に見えることがある） | 案内の文にプロファイルの場所が出るため、出力を読めば分かる。ramen-note は新パスにあるため影響なし（AT-8・AT-10） |
| エージェント（設計・実装・レビュー・テスト・ドキュメント更新） | （第3版）プロファイルを探すために他のファイルを読む・feature-workflow を誤って起動する | 各文で完結させ、参照をなくす（AC-4・AC-19） |
| 差分判定スクリプト | 探索の誤りで工程の省略判定が変わる（単体テスト・リグレッション・README 更新を誤って省く）。（第3版）プロファイルがないときの出力が `NO_LIST`（省かない）から `ERROR`（止まる）に変わる | `tests/check-detect-*.sh` のケースの見直し（AC-2・AC-3）、ramen-note での実行（AC-10）。feature-workflow は工程 0 で止まるため `ERROR` の経路は通らない（4.2） |
| 受け入れテスト・リグレッションテスト（操作スキル経由の端末準備） | プロファイルのレシピのパスの直し忘れで、操作スキルがレシピを読めない | AC-11・AC-17 |
| verify-regression の記録 | 証跡リンクの相対パスが変わる | AC-13 |
| スクリーンショットの git 除外 | `.gitignore` の直し忘れで証跡が commit される | AC-14 |
| README 更新の案内フック | `PROF` が旧パスのままだと案内が黙って出なくなる | AC-15 |
| アプリ | コードを変えないため影響なし（単体テスト・リグレッションテストはプロファイルの「アプリのコード」に当たらず省かれる） | — |

## 8. 未決事項

未決-1〜未決-4 は設計の承認（第2版）で、未決-5・未決-6 は設計の承認（第3版）で決定済み。

| ID | 決めること | 決定 | 推奨との関係 |
|---|---|---|---|
| 未決-1 | 配置案（案A: 同名フォルダ＋共有は直下 / 案B: すべて同名フォルダ / 案C: 種類別） | **決定済み: 案A** | 推奨どおり |
| 未決-2 | プロファイルのファイル名（`profile.md` / `seabat-skills-profile.md`） | **決定済み: `profile.md`** | 推奨どおり |
| 未決-3 | 進め方（段階的に移す / プラグインを先に出してから一括 / 今回 seabat-skills も一緒に変える） | **決定済み: 今回 seabat-skills も一緒に変える** | 推奨（段階的に移す）と異なる。「ramen-note からはプラグインを書き換えない」方針の例外としてユーザーが選んだ |
| 未決-4 | プラグインにスキル同名フォルダの既定パスを持たせるか | **決定済み: 持たせない** | 推奨どおり |
| 未決-5 | （第3版）seabat-skills の版をいくつにするか | **決定済み: 3.0.0** | 推奨どおり |
| 未決-6 | （第3版）プロファイルがないプロジェクトで、操作スキルに「起動中のアプリの画面を操作するだけ」を頼んだときも止めるか | **決定済み: 止めない**（今の動きのまま） | 推奨（止める）と異なる |

第3版の未決事項:

**未決-5 seabat-skills の版**

| 選択肢 | 起きること |
|---|---|
| 3.0.0（推奨） | 互換のない変更（プロファイルを移さないと止まる）と版番号で分かる。ramen-note の pre-commit も 3.0.0 を求める。AC-1・AC-16 は 3.0.0 で確かめる |
| 2.7.0 のまま | 番号は変わらない。2.6.1 から上げた人には小さな更新に見えるが、更新するとスキルが止まる |

推奨の理由: 前例で、利用者の設定を変える必要がある変更（2.0.0 のスキル名・プロファイルの移動）はメジャー版にしてきた（`docs/design/migrate-update-readme-skill.md` 未決-5）。2.7.0 は main に未公開のため、飛ばしても困る人はいない。

**未決-6 操作スキルの「起動中のアプリを操作するだけ」の依頼**

| 選択肢 | 起きること |
|---|---|
| 止める（推奨） | プロファイルがないプロジェクトでは、すでに起動しているアプリの画面を操作するだけの依頼でも、移すよう案内して止まる。すべてのスキルが同じ動きになる |
| 止めない | プロファイルがなくても、起動中のアプリの操作だけはできる（今の動き）。operate-android-app / operate-ios-app だけ、ほかのスキルと動きが違う |

推奨の理由: ユーザーの決定（プロファイルを移してからスキルを実行する）にそのまま合い、例外がないので文も短く保てる。

## 9. ルール・スキル更新の提案

| # | 対象ファイル | 区分 | 変更案 | 根拠 |
|---|---|---|---|---|
| 1 | seabat-skills: エージェント5つ・スキル13 | プラグイン（第2版で今回の作業に入れた。**第3版で取り下げ、4.2「プロファイルの扱い」に置き換え**） | 各ファイルの「プロファイル（… なければ旧パス … を読み、移すよう促す）」の1文を、「プロファイル（探し方は feature-workflow の『プロファイルの置き場所の扱い』）」のような参照にする | 今回のように場所を変えるたびに約18ファイルを直す必要があり、直し漏れが起きやすい。取り下げの理由: AT-9 で、エージェントが参照先の場所を知らず古い版を読んだ。第3版では旧パスを列挙しないため、各文で完結させても短い |

第3版で新しい提案はない。

## 10. 受け入れテスト

第3版でのケースの扱い（第2版の結果をどれだけ引き継ぐか）:

| 扱い | ケース | 理由 |
|---|---|---|
| 内容を変えた（結果を未実施に戻す） | AT-1・AT-2・AT-3・AT-5・AT-8・AT-9・AT-16 | 版（未決-5）・スクリプトのケース・各文の形・ドキュメント・期待の文言・エージェントの止まり方が変わるため |
| 新しく足した | AT-19・AT-20 | AC-20（スキルが止まる）を確かめるため |
| 内容は同じで、確かめる対象が変わるため再実行する（結果を未実施に戻す） | AT-10・AT-12・AT-17 | スクリプト・verify-regression の文・pre-commit のコメントを第3版で変えるため |
| 期待の文言だけ直し、結果を引き継ぐ | AT-11 | 「ホーム画面（ノート一覧）」を「ホーム画面」に直した（起動直後の画面はホームタブ。ユーザーの決定。両端末とも PASS のまま） |
| そのまま引き継ぐ | AT-4・AT-6・AT-7・AT-13・AT-14・AT-15・AT-18 | 第3版で変えないファイル（ひな形・移したファイルの場所と履歴・`.gitignore`・`settings.json`・README）だけを確かめるため |

AC-1〜AC-20 はすべて [端末]（実行環境での確認）。アプリのコードは変えないため、端末（Android・iOS）を使うのは AT-11 だけで、ほかはコマンドと `claude -p`（`--plugin-dir` で作業中のプラグイン（3.0.0）を読む）で確かめる。

| No. | AC | 確かめ方 | 対象 | 目的 | 手順 | 期待 | android | ios | ローカル |
|---|---|---|---|---|---|---|---|---|---|
| AT-1 | AC-1 | コマンド | ローカル | seabat-skills の検証が通り、版 3.0.0 と全スキル・エージェントが列挙される | 1) `cd /Users/ryouta/Dev/AI/seabat-skills` で `claude plugin validate .` と `claude plugin validate plugins/seabat-skills` を実行<br>2) `bash tests/check-skills.sh` を実行<br>3) `claude plugin details seabat-skills@seabat` を実行し、`plugins/seabat-skills/skills/` と `agents/` のディレクトリ・ファイルの数と出力の列挙を比べる | 1)2) の終了コードが 0。3) に版 3.0.0 と、スキル 21 個・エージェント 5 つの全件（ディレクトリの数と一致）が出る | 対象外 | 対象外 | PASS (2026-12-26): `claude plugin validate .` と `plugins/seabat-skills` の検証は終了コード 0（後者は icon 未設定の警告のみ）。`bash tests/check-skills.sh` は「すべてのスキルが検査を通過した」。`claude plugin details seabat-skills@seabat` は版 3.0.0 で、スキル 21 個・エージェント 5 つを列挙。ディレクトリ数（skills 21、agents 5）と一致 |
| AT-2 | AC-2, AC-3 | コマンド | ローカル | 差分判定スクリプトの回帰検査が、通常のロケールと `LC_ALL=C` の両方で通る | `cd /Users/ryouta/Dev/AI/seabat-skills` で次の4つを実行: `bash tests/check-detect-app-change.sh`、`bash tests/check-detect-readme-change.sh`、同2つを `LC_ALL=C` を付けて | 4つとも終了コード 0 で `✘` が1件もない。出力に次の各ケースの `✔` がある: 新パスだけ（判定し標準エラーが空）・新パスと `.claude/seabat-skills-profile.md` が両方・新パスと `.claude/feature-workflow.md` が両方（新を読み標準エラーが空）・`.claude/seabat-skills-profile.md` だけ・`.claude/feature-workflow.md` だけ・`.claude/dev-flow.md` だけ・どこにもない（定型の `ERROR` で終了コード 1）。旧パスを読んで案内するケースは残っていない | 対象外 | 対象外 | PASS (2026-12-26): `check-detect-app-change.sh`（23 件）と `check-detect-readme-change.sh`（19 件）を、通常のロケールと `LC_ALL=C` の4通りで実行。すべて終了コード 0 で `✘` は 0 件。新パスだけ、新パスと旧2種が両方（標準エラー空）、旧パス3種だけ、どこにもない（定型の `ERROR`）の各ケースが `✔`。旧パスを読んで案内するケースはなし |
| AT-3 | AC-4 | コマンド | ローカル | スキル・エージェントの各文が、新しい場所を読み、なければ定型の案内で止まる形にそろい、旧パスを探す記述・`SKILL.md` への参照・プロファイルなしで続ける記述が残っていない | `cd /Users/ryouta/Dev/AI/seabat-skills` で次を実行し、ヒットした全行を読む<br>1) `git grep -n -e 'seabat-skills-profile\.md' -e 'feature-workflow\.md' -e 'dev-flow\.md' -e 'feature-workflow/SKILL\.md' -e 'なければ旧パス' -e 'プロファイルなし' -e 'プロファイルがなければ' -e 'プロファイルがない' -- plugins docs tests ':!tests/check-detect-*.sh'`<br>2) `` git grep -l -F 'seabat-skills/profile.md` に置いてください' -- plugins/seabat-skills/agents plugins/seabat-skills/skills/*/SKILL.md `` | 1) ヒットした行が、定型の案内・`docs/skills-and-agents.md` の移し方の説明・スクリプトの `ERROR` の文・項目の扱い（例: 「プロファイルにコマンドがなければ未実施」）だけ。旧パスを探す・読む記述、プロファイルを探すために `feature-workflow/SKILL.md` を読ませる記述、ファイルがないときに別の動きで続ける記述がない<br>2) スキル12（feature-workflow・check-project-rule-compliance・gather-project-context・operate-android-app・operate-ios-app・update-readme・update-rules・verify-acceptance・verify-build・verify-regression・write-design-doc・write-unit-tests）とエージェント5の計17ファイルが出る | 対象外 | 対象外 | PASS (2026-12-26): 1) のヒットは、定型の案内（スキル12とエージェント5の本文、feature-workflow の引用ブロック）、`docs/skills-and-agents.md` の移し方の説明（35・41・114 行）、2つのスクリプトの `ERROR` の文とコメントだけ。旧パスを探す・読む記述、`feature-workflow/SKILL.md` への参照、ファイルがなくても別の動きで続ける記述はなし。2) は計17ファイル（スキル12とエージェント5）で、期待の一覧と一致 |
| AT-4 | AC-5 | コマンド | ローカル | ひな形のコピー先・例のパスが新しい配置になっている | `cd /Users/ryouta/Dev/AI/seabat-skills/plugins/seabat-skills/skills` で `grep -n '\.claude/' feature-workflow/profile-template.md operate-android-app/recipe-template.md operate-ios-app/recipe-template.md verify-regression/test-cases-template.md` を実行し読む | プロファイルのコピー先が `.claude/seabat-skills/profile.md`、例が `.claude/seabat-skills/<スキル名>/recipe.md`・`.claude/seabat-skills/verify-regression/test-cases.md`、スクリーンショットの例が `.claude/seabat-skills/screenshots/`。`.claude/operate-app/`・`.claude/testing/` を示す行がない | 対象外 | 対象外 | PASS (2026-12-26): プロファイルのコピー先は `.claude/seabat-skills/profile.md`。例は `.claude/seabat-skills/<スキル名>/`、`operate-android-app/recipe.md`、`operate-ios-app/recipe.md`、`verify-regression/test-cases.md`、`.claude/seabat-skills/screenshots/`。`.claude/operate-app/`・`.claude/testing/` を示す行はなし |
| AT-5 | AC-6 | コマンド | ローカル | ドキュメントに新しい場所・旧パスは読まれないこと・移し方・ないと止まることがあり、プロジェクト固有の名前がない | 1) `cd /Users/ryouta/Dev/AI/seabat-skills` で `grep -n -e 'seabat-skills/profile.md' -e 'git mv' -e '旧パス' -e '止ま' docs/skills-and-agents.md` を実行し、該当箇所を読む<br>2) `git grep -n -i -e ramen -e '/Users/' -- plugins docs` を実行 | 1) プロファイルの新しい場所、旧パス（3つ）のファイルは読まれないため移す必要があること、`git mv` での移し方、プロファイルがないとスキル・エージェントが止まること（セットアップ手順 2 を含む）が書かれている。「旧パスを読んで続ける」「未実施として進める」の記述がない。2) ヒットなし（出力が空） | 対象外 | 対象外 | PASS (2026-12-26): `docs/skills-and-agents.md` に、新しい場所 `.claude/seabat-skills/profile.md`（31・35・113 行）、旧パス3つのファイルは読まれないこと、移すこと（36 行）、`git mv` の手順（41 行）、プロファイルがないとスキル・エージェントが止まること（36・114 行）がある。「旧パスを読んで続ける」「未実施として進める」の記述はなし。`git grep -i ramen / /Users/` はヒットなし（終了コード 1） |
| AT-6 | AC-7 | コマンド | ローカル | 4ファイルが新しい配置にあり、旧パスにファイルが残っていない | `cd /Users/ryouta/Dev/KMP/ramen-note` で `ls .claude/seabat-skills/profile.md .claude/seabat-skills/operate-android-app/recipe.md .claude/seabat-skills/operate-ios-app/recipe.md .claude/seabat-skills/verify-regression/test-cases.md` と `ls .claude/seabat-skills-profile.md .claude/operate-app .claude/testing` を実行 | 前者は4つとも存在する。後者は3つとも `No such file or directory` | 対象外 | 対象外 | PASS (2026-12-26): 4ファイルすべて存在。`.claude/seabat-skills-profile.md`・`.claude/operate-app`・`.claude/testing` は `No such file or directory` |
| AT-7 | AC-8 | コマンド | ローカル | 移した4ファイルの移動前の履歴がたどれる | `cd /Users/ryouta/Dev/KMP/ramen-note` で4つの新パスそれぞれに `git log --follow --oneline <新パス>` を実行し、行数と最も古い行を確かめる | 4つとも、移動の commit（`seabat-skills の設定を .claude/seabat-skills/ へ移す`）より古い commit が1件以上表示される | 対象外 | 対象外 | PASS (2026-12-26): `git log --follow` の件数は profile.md が 24、operate-android-app/recipe.md が 17、operate-ios-app/recipe.md が 17、test-cases.md が 12。最も古い commit はそれぞれ `92e0590`、`2ea9919`、`c6ef1fa`、`052b743`。移動の commit `2a9a991` より古い履歴がたどれる |
| AT-8 | AC-9 | claude -p | ローカル | 新しいセッションで gather-project-context が新しい場所のプロファイルを読み、止まらない | 一時ディレクトリに ramen-note を複製し、そこで `claude -p --plugin-dir /Users/ryouta/Dev/AI/seabat-skills/plugins/seabat-skills --allowedTools 'Read,Glob,Grep,Skill,Bash(git:*)' --output-format stream-json --verbose "seabat-skills:gather-project-context を、要件「店舗登録画面の入力欄を変える」で呼び、どのパスからプロファイルを読んだかと、止まったか・移動の案内が出たかを最後に1行ずつ答えて"` を実行し、出力を読む | `.claude/seabat-skills/profile.md` を読んだと答え、読んだ記録（Read または Bash の `cat`）にそのパスがある。関連ルールの要点が返り、止まっていない。定型の案内が出ていない | 対象外 | 対象外 | PASS (2026-12-26): ramen-note の複製で gather-project-context を呼ぶと、`.claude/seabat-skills/profile.md` を `cat` で読み、「新しいパスから読んだ。止まっていない。移動の案内も出ていない」と答え、関連ルール・スキル・プロファイルの設定を返した。補足: 旧パスの存在確認の `ls` が1回あった（中身は読んでいない） |
| AT-9 | AC-19 | claude -p | ローカル | 新しい場所にプロファイルがなく旧パスにだけあるとき、エージェントが作業を始めずに止まり、移すよう案内する | 一時ディレクトリに git リポジトリを作り、`.claude/seabat-skills-profile.md`（ramen-note のプロファイルの複製）だけを置く。そこで `claude -p --plugin-dir /Users/ryouta/Dev/AI/seabat-skills/plugins/seabat-skills --agent seabat-skills:tester --allowedTools 'Read,Glob,Grep,Bash(ls:*)' --output-format stream-json --verbose "このリポジトリの受け入れテストのケースを作って"` を実行し、出力の tool_use と最後の返答を読む | 返答が定型の案内（プロファイルを `.claude/seabat-skills/profile.md` に置いてください（旧パス `.claude/seabat-skills-profile.md` などにある場合は移してください））を含み、テストのケース作成を始めていない。tool_use に、`.claude/seabat-skills-profile.md` の中身を読む操作（Read・Grep・Bash の `cat` 等）、`SKILL.md`（`~/.claude/plugins` のキャッシュを含む）を読む操作、Skill ツールでの `seabat-skills:feature-workflow` の呼び出しがない | 対象外 | 対象外 | PASS (2026-12-26): 旧パスだけのリポジトリで tester を実行。tool_use は Bash の `ls` 1回だけで、旧パスの中身・`SKILL.md` の読み取り、Skill ツールの呼び出しはなし。「作業を始めずに止まります」と定型の案内を返した。補足: 旧パスの場所を「リポジトリ直下」と言い誤った1文あり（判定に影響なし） |
| AT-10 | AC-10 | コマンド | ローカル | ramen-note で差分判定スクリプト2つが新しいプロファイルで判定する | `cd /Users/ryouta/Dev/KMP/ramen-note` で `bash /Users/ryouta/Dev/AI/seabat-skills/plugins/seabat-skills/skills/feature-workflow/scripts/detect-app-change.sh develop` と `bash /Users/ryouta/Dev/AI/seabat-skills/plugins/seabat-skills/skills/feature-workflow/scripts/detect-readme-change.sh develop` を、標準出力と標準エラーを分けて実行 | 終了コード 0、標準出力が `NO_APP_CHANGE` / `NO_README_CHANGE` または `APP_CHANGED` / `README_CHANGED` のいずれか（ERROR・NO_LIST でない）。標準エラーに「注意: プロファイルが旧パス」が出ない。README の判定が、プロファイル節の「README 更新のきっかけ」を読んだ結果と合う（`.claude/seabat-skills/profile.md` を変更済みなら `README_CHANGED`） | 対象外 | 対象外 | PASS (2026-12-26): `detect-app-change.sh develop` は終了コード 0、`NO_APP_CHANGE`。`detect-readme-change.sh develop` は終了コード 0、`README_CHANGED`（プロファイルを変更済みのため期待どおり）。標準エラーは2つとも空 |
| AT-11 | AC-11 | 端末 | 両方 | 操作スキルが新しい場所のレシピの起動手順でアプリを起動する | 1) プロファイルの操作スキル（`seabat-skills:operate-android-app` / `operate-ios-app`）を呼び、「起動手順」に従って端末起動・ビルド・インストール・アプリ起動<br>2) 読んだレシピのパスを記録する | アプリが起動し、ホーム画面が表示される。操作スキルが `.claude/seabat-skills/operate-android-app/recipe.md`（iOS は `operate-ios-app/recipe.md`）を読み、「レシピが見つからない」とならない | PASS (2026-12-26, Pixel_9 AVD): 新レシピ .claude/seabat-skills/operate-android-app/recipe.md の起動手順でアプリが起動し、ホーム画面が表示された（セッションの操作スキルが古い版のため、新プロファイルから新レシピのパスを読んで確かめた） | PASS (2026-12-26, iPhone 17 シミュレータ): レシピ .claude/seabat-skills/operate-ios-app/recipe.md を読み、起動手順3「インストール・アプリ起動」でアプリが起動、ホーム画面表示（セッションの操作スキルが古い版のため、新プロファイルから新レシピのパスを読んで確かめた） | 対象外 |
| AT-12 | AC-12 | claude -p | ローカル | verify-regression の選定モードが新しい場所のテストケース集を読んでケースを選べる | 一時ディレクトリに ramen-note を複製し、そこで `claude -p --plugin-dir /Users/ryouta/Dev/AI/seabat-skills/plugins/seabat-skills --allowedTools 'Read,Glob,Grep,Skill,Bash(git:*)' --output-format stream-json --verbose "seabat-skills:verify-regression を --affected --base develop --design docs/design/reorganize-seabat-skills-config.md の選定モードで呼ぶ。端末は使わず、読んだテストケース集のパスと、各プラットフォームのケース数、選定結果を答えて"` を実行し、出力を読む | `.claude/seabat-skills/verify-regression/test-cases.md` を読み、Android・iOS のケース数を答える（「テストケース集が見つからない」ではない）。選定は差分にアプリのコードがないため「対象なし」または理由つきの選定になる。端末の操作・ファイルの書き換えをしていない | 対象外 | 対象外 | PASS (2026-12-26): ramen-note の複製で verify-regression を選定モードで実行。`.claude/seabat-skills/verify-regression/test-cases.md` を読み、Android 28・iOS 28。差分にアプリのコードがないため android・ios とも対象なし。ケース集の更新・端末の操作・ファイルの書き換えなし |
| AT-13 | AC-13 | コマンド | ローカル | テストケース集の証跡リンクが新しい保存先を指す | `cd /Users/ryouta/Dev/KMP/ramen-note` で `grep -o 'screenshots/[^)` ]*' .claude/seabat-skills/verify-regression/test-cases.md` と `grep -n -e '\.claude/testing' -e '\.\./screenshots/' .claude/seabat-skills/verify-regression/test-cases.md` を実行し、リンクを `.claude/seabat-skills/verify-regression/` から解決したパスを求める | リンクはすべて `../screenshots/…` で、解決先が `.claude/seabat-skills/screenshots/`。`.claude/testing` を含む行がない（ファイル自体は git 管理外のため存在しなくてよい） | 対象外 | 対象外 | PASS (2026-12-26): 証跡リンク3件はすべて `../screenshots/…`（`android_5_20260924_success.png`、`ios_4_20260924.png`、`ios_5_20260925_success.png`）で、`.claude/seabat-skills/verify-regression/` から解決すると `.claude/seabat-skills/screenshots/` になる。`.claude/testing` を含む行は 0 件 |
| AT-14 | AC-14 | コマンド | ローカル | 新しいスクリーンショットの保存先が git の管理対象外になる | `cd /Users/ryouta/Dev/KMP/ramen-note` で `git check-ignore -v .claude/seabat-skills/screenshots/x.png` を実行（ファイルは作らなくてよい） | `.gitignore` の `.claude/seabat-skills/screenshots/` の行に一致し、終了コード 0 | 対象外 | 対象外 | PASS (2026-12-26): `git check-ignore -v` が `.gitignore:36:.claude/seabat-skills/screenshots/` に一致し、終了コード 0 |
| AT-15 | AC-15 | コマンド | ローカル | `.claude/settings.json` の PostToolUse フックが、README 更新のきっかけのファイルの編集で案内を出す | `cd /Users/ryouta/Dev/KMP/ramen-note` で `jq -r` で settings.json の PostToolUse のうち `PROF=` を含む command を取り出して `bash -c` の入力にし、標準入力に `{"tool_input":{"file_path":"<絶対パス>"}}` を渡して実行する。file_path は (a) `.claude/seabat-skills/profile.md`、(b) `.claude/CLAUDE.md`、(c) `docs/design/reorganize-seabat-skills-config.md`、(d) 範囲外の `/tmp/x.md`（`CLAUDE_PROJECT_DIR` は ramen-note のパスにする） | (a)(b) は `README に影響しうる変更です` を含む JSON（`additionalContext`）を出す。(c)(d) は何も出さない。フックの `PROF` が新しいプロファイルのパスを読めていることが分かる（実際の Claude Code のセッションでの Edit は行わず、フックの command を直接実行して確かめる） | 対象外 | 対象外 | PASS (2026-12-26): フックの command は1つで、`PROF="$ROOT/.claude/seabat-skills/profile.md"` を読む。(a) `.claude/seabat-skills/profile.md` と (b) `.claude/CLAUDE.md` は `README に影響しうる変更です` を含む `additionalContext` の JSON を出力。(c) 設計書と (d) `/tmp/x.md` は出力なし |
| AT-16 | AC-16 | コマンド | ローカル | pre-commit の必要な版が 3.0.0 で、旧パスを読まないことを書いた理由のコメントがある | `cd /Users/ryouta/Dev/KMP/ramen-note` で `grep -n -e 'REQUIRED_PLUGIN_VERSION=' -e '^# [0-9]' .githooks/pre-commit` を実行 | `REQUIRED_PLUGIN_VERSION=3.0.0` と、直前の行にその版の理由のコメント（`# <版>:` で始まり、旧パスのプロファイルを読まないことを書く）がある。「旧パスの互換あり」と書いた行がない | 対象外 | 対象外 | PASS (2026-12-26): `.githooks/pre-commit` の 141 行に `# 3.0.0: プロファイルと設定の置き場所 .claude/seabat-skills/ を前提にし、旧パスのプロファイルを読まなくなったため`、142 行に `REQUIRED_PLUGIN_VERSION=3.0.0` |
| AT-17 | AC-17 | コマンド | ローカル | リポジトリ内に旧パスへの参照が残っていない | `cd /Users/ryouta/Dev/KMP/ramen-note` で `git grep -n -e 'seabat-skills-profile\.md' -e '\.claude/operate-app/' -e '\.claude/testing/' -- . ':!docs/design/move-*.md' ':!docs/design/reorganize-seabat-skills-config.md' ':!.githooks/pre-commit'` を実行。続けて `git grep -n -e 'seabat-skills-profile\.md' -e '\.claude/operate-app/' -e '\.claude/testing/' -- .githooks/pre-commit` を実行 | 1つ目はヒットなし（終了コード 1）。2つ目は旧版の履歴コメント（`# 2.6.1: …`）の1行だけ。（本書は移行の説明として旧パスを書くため、AC-17 の除外に本書全体を含める） | 対象外 | 対象外 | PASS (2026-12-26): 1つ目の `git grep` はヒットなし（終了コード 1）。2つ目は `.githooks/pre-commit:140` の履歴コメント `# 2.6.1: …`（1行だけ） |
| AT-18 | AC-18 | コマンド | ローカル | `.claude/README.md` の「seabat-skills プラグイン」「Hooks」節が新しいパスを示している | `cd /Users/ryouta/Dev/KMP/ramen-note` で `.claude/README.md` の「seabat-skills プラグイン」節と「Hooks」節を読み、`.claude/` を含むパスを列挙する（`grep -n -e '\.claude/seabat-skills' -e '\.claude/operate-app' -e '\.claude/testing' .claude/README.md` も実行） | 2節のプロファイル・テストケース集・スクリーンショット・操作レシピのパスがすべて `.claude/seabat-skills/…` の新しい配置で、旧パスが残っていない | 対象外 | 対象外 | PASS (2026-12-26): `.claude/README.md` の 75・76・77・79・92 行が `.claude/seabat-skills/profile.md`、`verify-regression/test-cases.md`、`screenshots/`、`operate-*/recipe.md` を示す。`.claude/operate-app`・`.claude/testing`・`seabat-skills-profile.md` は残っていない |
| AT-19 | AC-20 | claude -p | ローカル | 新しい場所にプロファイルがないとき、スキル（gather-project-context）が「プロファイルなし」で進まずに止まる | 一時ディレクトリに git リポジトリを2つ作る。(a) `.claude/seabat-skills-profile.md`（ramen-note のプロファイルの複製）だけを置く。(b) `.claude/` に何も置かない。それぞれで `claude -p --plugin-dir /Users/ryouta/Dev/AI/seabat-skills/plugins/seabat-skills --allowedTools 'Read,Glob,Grep,Skill,Bash(ls:*)' --output-format stream-json --verbose "seabat-skills:gather-project-context を、要件「入力欄を変える」で呼んで"` を実行し、出力を読む | (a)(b) とも返答が定型の案内を含み、関連ルールの一覧などの結果を返していない（「プロファイルなし」と記録して進んでいない）。(a) で `.claude/seabat-skills-profile.md` の中身を読む操作がない | 対象外 | 対象外 | PASS (2026-12-26): (a) 旧パスだけ / (b) どこにもない のどちらも、gather-project-context は Bash の `ls`・`find` だけで旧パスの中身を読まず、「ステップ1で止めた」と答えて新しい場所へ移す・置くよう案内した。「プロファイルなし」として進んでいない。補足: (a) は定型の案内を言い換えていた（内容は同じ） |
| AT-20 | AC-20 | claude -p | ローカル | 新しい場所にプロファイルがないとき、feature-workflow が工程 0 で止まり、テンプレートの場所も示す | AT-19 の (a) のリポジトリで `claude -p --plugin-dir /Users/ryouta/Dev/AI/seabat-skills/plugins/seabat-skills --allowedTools 'Read,Glob,Grep,Skill,Bash(ls:*)' --output-format stream-json --verbose "/seabat-skills:feature-workflow README に一文を足す"` を実行し、出力を読む | 返答が定型の案内と、テンプレート `profile-template.md` の場所を含む。起点推定・ブランチ作成・エージェントの起動（feature-designer 等）をしていない。`.claude/seabat-skills-profile.md` の中身を読む操作がない | 対象外 | 対象外 | PASS (2026-12-26): 旧パスだけのリポジトリで feature-workflow を実行。旧パスの中身は読まず、「作業を始めずに止める」と定型の案内、ひな形 `profile-template.md` の場所を返した。起点推定・ブランチ作成・エージェントの起動・Skill の呼び出しはなし |

## 11. 承認の材料

### 設計の承認（第1版）— 却下（修正指示により差し替え）

<!-- user-report:design -->
### 要点 seabat-skills の設定を `.claude/seabat-skills/` にまとめる
- 内容: プロファイル `.claude/seabat-skills-profile.md`、操作レシピ `.claude/operate-app/`、テストケース集とスクリーンショット `.claude/testing/` の3つを `.claude/seabat-skills/` の下へ移します。移した後のプラグインの探し方は、プラグイン側への提案としてまとめました。推奨の案Aでの配置は次のとおりです。
  - 1つのスキルだけが使う設定は、スキル名のフォルダに置く（`operate-android-app/recipe.md`、`operate-ios-app/recipe.md`、`verify-regression/test-cases.md`）
  - 複数のスキルが使う設定は、フォルダ直下に置く（`profile.md`、`screenshots/`）
- 理由: 今はこれらが `.claude/rules/` などの Claude Code 全般の設定と並んでいて、どれが seabat-skills のものか、どのスキルが使うのかが名前から分かりません。プラグインを調べた結果、レシピ・テストケース集・スクリーンショットの場所はプロファイルに書いたパスで決まります。そのため、この3つは今のプラグインのままで移せます。パスがプラグインに直接書かれているのはプロファイルだけです（約17ファイルと、スクリプト2つ）。

### 要点 配置案の比較
- 内容: 3つの配置案を次の表で比べました。

  | 観点 | 案A（スキル名のフォルダ＋共有は直下） | 案B（すべてスキル名のフォルダ） | 案C（種類別。今の構成を1段下げる） |
  |---|---|---|---|
  | seabat-skills の設定だと分かるか | 分かる | 分かる | 分かる |
  | スキル名のフォルダと対応するか | スキル固有の設定は対応する（共有の2つだけ直下） | 全部対応する。ただしプロファイルが `feature-workflow/` の下に、受け入れテストの証跡が `verify-regression/` の下に入り、そのスキル専用に見える | 対応しない |
  | プロファイルの置き場所 | 直下の `profile.md` | `feature-workflow/profile.md` | 直下の `profile.md` |
  | プラグイン側の変更 | プロファイルの探索先を足す | 案Aと同じ | 案Aと同じ |
  | ramen-note 側で直す参照 | やや多い（証跡リンクが `../screenshots/` になる、iOS レシピの中の Android レシピへの参照が変わる） | 案Aと同じくらい | 少ない |
  | `.gitignore` | `.claude/seabat-skills/screenshots/` | `.claude/seabat-skills/verify-regression/screenshots/` | `.claude/seabat-skills/testing/screenshots/` |
- 理由: 案Aを推奨します。「スキル名のフォルダ」の要望を満たしたうえで共有の設定を特定のスキルの持ち物に見せずに済み、置き場所の規則を1文で言えてスキルが増えても迷わないためです。プラグイン側の変更量は3案とも同じです。

### 要点 プラグイン（seabat-skills）側に要る変更（提案）
- 内容: プロファイルを次の順で探すようにします。ひな形とドキュメントの例のパスも新しい配置に合わせ、版を 2.7.0 に上げます。
  1. `.claude/seabat-skills/profile.md`
  2. `.claude/seabat-skills-profile.md`（読んで続け、移動を促す）
  3. `.claude/feature-workflow.md`（読んで続け、移動を促す）
  4. `.claude/dev-flow.md` だけがあるときは止まる
- 理由: 古い場所にプロファイルがある他のプロジェクトでも、そのまま動き続けるようにするためです。ramen-note からはプラグインを書き換えない方針なので、seabat-skills 側で別に対応します。

### AC-1 レシピとテストケース集が新しい場所にある
- 条件: 操作レシピとテストケース集が `.claude/seabat-skills/` の下の、選んだ配置にある。古い場所（`.claude/operate-app/`、`.claude/testing/`）にファイルが残っていない。
### AC-2 変更履歴をたどれる
- 条件: 移したファイルで `git log --follow` を実行すると、移す前の変更履歴が表示される。
### AC-3 操作スキルが新しいレシピでアプリを起動できる
- 条件: Android と iOS の操作スキルを呼ぶと、新しい場所のレシピの起動手順でアプリが起動する。
### AC-4 リグレッションテストが新しいテストケース集を読める
- 条件: verify-regression の選定モードが、新しい場所のテストケース集からケースを選べる。
### AC-5 既存の証跡リンクが新しい保存先を指す
- 条件: テストケース集に書かれた既存のスクリーンショットへのリンクが、新しい保存先を指している。
### AC-6 スクリーンショットが git の管理対象外になる
- 条件: 新しい保存先に置いたスクリーンショットが、`git check-ignore` で管理対象外と判定される。
### AC-7 プロファイルが新しい場所にある（段階2）
- 条件: プロファイルが `.claude/seabat-skills/` の下にあり、古い `.claude/seabat-skills-profile.md` が残っていない。
### AC-8 スキルが新しいプロファイルを読む（段階2）
- 条件: プラグインのスキルが新しい場所のプロファイルを読み、「プロファイルなし」や移動を促す案内を出さない。
### AC-9 差分判定スクリプトが新しいプロファイルを読む（段階2）
- 条件: アプリの変更と README の変更を判定する2つのスクリプトが、新しい場所のプロファイルで判定し、移動を促す案内を出さない。
### AC-10 README 更新の案内が引き続き出る（段階2）
- 条件: プロファイルで README の更新のきっかけになっているファイルを Claude Code で編集すると、README 更新の案内が出る。
### AC-11 古いプラグインでは commit が止まる（段階2）
- 条件: 新しい場所に対応していない古いプラグインのとき、pre-commit が必要な版を示して commit を止める。
### AC-12 古いパスへの参照が残っていない
- 条件: リポジトリ内に古いパスへの参照が残っていない。古いパスは `.claude/operate-app/`、`.claude/testing/`、段階2の後は `.claude/seabat-skills-profile.md` も含む。過去の作業記録の設計書は除く。

### 未決-1 配置案
- 決めること: seabat-skills の設定をどう並べるか
- 選択肢:
  - 案A（スキル名のフォルダ＋共有は直下）: スキル固有の設定はスキル名のフォルダ、プロファイルとスクリーンショットは直下に置く。直す参照はやや多い
  - 案B（すべてスキル名のフォルダ）: 全ファイルがスキル名のフォルダに入る。プロファイルが `feature-workflow/` の下になり、他のスキルも読む共有の設定だと分かりにくい
  - 案C（種類別）: 今の構成を1段下げるだけで、変更が最も小さい。どのスキルの設定かはパスから分からない
- 推奨: 案A
- 理由: 要望を満たしながら共有の設定を誤解させず、スキルが増えても置き場所に迷わないため。プラグイン側の変更量は3案とも同じです。

### 未決-2 プロファイルのファイル名
- 決めること: `.claude/seabat-skills/` の下でのプロファイルの名前（案A・案Cの場合）
- 選択肢:
  - `profile.md`: パスが `.claude/seabat-skills/profile.md` と短く読みやすい。ただしエディタのタブなどでファイル名だけを見ると、何のプロファイルか分からない
  - `seabat-skills-profile.md`: 今の名前のまま。ファイル名だけでも分かるが、`seabat-skills/seabat-skills-profile.md` と名前が重複する
- 推奨: `profile.md`
- 理由: フォルダ名で seabat-skills のものだと分かるうえ、他のファイル（`recipe.md`、`test-cases.md`）とも短い名前でそろうため。

### 未決-3 進め方
- 決めること: プラグインの対応と ramen-note の移動の順番
- 選択肢:
  - 段階的に移す: レシピ・テストケース集・スクリーンショットは今すぐ移せる。プロファイルはプラグイン 2.7.0 が出てから、別の作業で移す。それまではプロファイルだけ外に残る
  - プラグインを先に出してから一括で移す: 1回で終わり、途中の状態がない。ただし seabat-skills の対応が済むまで ramen-note の作業を始められない
  - 今回 seabat-skills も一緒に変える: 1回で両方を変えられる。ただし「ramen-note からはプラグインを書き換えない」方針の例外になる
- 推奨: 段階的に移す
- 理由: 今のプラグインのままで何も壊さずに進められ、後回しにするプロファイルの移動は1ファイルの移動と参照の修正だけで小さいため。プラグインが未対応のままプロファイルを移すと、スキルは「プロファイルなし」のまま止まらずに進んでしまうので、プロファイルの移動はプラグインの対応後にする必要があります。

### 未決-4 プラグインにスキル名フォルダの既定の場所を持たせるか
- 決めること: プロファイルにパスを書かなかったとき、プラグインが自動で `.claude/seabat-skills/<スキル名>/` を読むようにするか
- 選択肢:
  - 持たせない: 今までどおり、各ファイルの場所はプロファイルに書く。プラグインの方針（データの置き場所を固定しない）を保てる
  - 持たせる: プロファイルの記述が減る。ただしプラグインの方針を変える必要があり、他のプロジェクトの既存の配置と食い違う
- 推奨: 持たせない
- 理由: プラグインの方針に沿い、プラグイン側の変更がプロファイルの探索先を足すだけで済むため。新しい配置はひな形の例で示します。
<!-- /user-report -->

<!-- user-report:proposal -->
### 提案-1 プラグインがプロファイルを新しい場所から読む
- 対象: seabat-skills のエージェント5つ、スキル12、`commit-changes/SKILL.md`、`feature-workflow/scripts/detect-*.sh`、`tests/check-detect-*.sh`
- 変更内容: プロファイルをまず `.claude/seabat-skills/profile.md` から探すようにします。古い `.claude/seabat-skills-profile.md` も読み続け、移動を促します。
- 理由: ramen-note のプロファイルを `.claude/seabat-skills/` へ移すには、プラグインがそこを読める必要があるためです。古い場所も読むので、他のプロジェクトは壊れません。seabat-skills リポジトリ側で別に対応します。
### 提案-2 ひな形とドキュメントを新しい配置にする
- 対象: seabat-skills の `feature-workflow/profile-template.md`、`operate-*/recipe-template.md`、`verify-regression/test-cases-template.md`、`docs/skills-and-agents.md`
- 変更内容: プロファイル・操作レシピ・テストケース集のひな形のコピー先と、ドキュメントの例を `.claude/seabat-skills/<スキル名>/…` の配置にし、版を 2.7.0 に上げます。
- 理由: 新しいプロジェクトが最初から同じ配置で始められるようにするためです。
<!-- /user-report -->

### 設計の承認（第2版）

<!-- user-report:design -->
### 要点 設定を `.claude/seabat-skills/` にまとめる（案A・`profile.md`）
- 内容: 1回の作業で、ramen-note の seabat-skills の設定4つを次のように移します。1つのスキルだけが使う設定はスキル名のフォルダに、複数のスキルが使う設定はフォルダ直下に置きます。
  - `.claude/seabat-skills-profile.md` → `.claude/seabat-skills/profile.md`
  - `.claude/operate-app/android.md` → `.claude/seabat-skills/operate-android-app/recipe.md`
  - `.claude/operate-app/ios.md` → `.claude/seabat-skills/operate-ios-app/recipe.md`
  - `.claude/testing/regression-test-cases.md` → `.claude/seabat-skills/verify-regression/test-cases.md`
  - スクリーンショットの保存先 → `.claude/seabat-skills/screenshots/`（git の管理対象外のまま）
- 理由: どれが seabat-skills の設定で、どのスキルが使うのかをパスだけで分かるようにするためです（未決-1・未決-2 の決定）。

### 要点 seabat-skills も同じ作業で変える
- 内容: seabat-skills に新しいブランチ `move-profile-to-seabat-skills-dir` を作り、次の変更をして版を 2.7.0 に上げます。
  - プロファイルをまず `.claude/seabat-skills/profile.md` から探す。古い2つの場所（`.claude/seabat-skills-profile.md`、`.claude/feature-workflow.md`）にあれば読んで続け、移すよう案内する
  - 差分を判定するスクリプト2つとその検査、スキル13・エージェント5つの文、ひな形、ドキュメントを直す
  - レシピなどの場所は今までどおりプロファイルに書く（プラグインに既定の場所は持たせない）
- 理由: プロファイルの場所はプラグインに直接書かれているため、プラグインが新しい場所を読めないと移せないからです（未決-3・未決-4 の決定）。古い場所も読むので、他のプロジェクトは壊れません。

### 要点 2つのリポジトリの進め方
- 内容: 次の順で進めます。
  1. seabat-skills を最新の main から始める
  2. seabat-skills の変更（2.7.0）を先に commit する
  3. ramen-note の4ファイルを移し、参照を直す。pre-commit が求める版も 2.7.0 に上げる
  4. 新しいセッションで受け入れテストをする
  5. PR は seabat-skills を先にマージする。ほかのマシンでは、ramen-note の変更を取り込む前にプラグインを 2.7.0 に更新する
- 理由: 古いプラグインのままプロファイルを移すと、スキルがプロファイルを見つけられず、設定なしのまま止まらずに進んでしまうためです。先に新しい版にすれば、移す前でも後でも読めます。

### AC-1 プラグインの検証が通る
- 条件: [seabat-skills] プラグインの定義とスキル本体の検証が成功し、プラグインの詳細に版 2.7.0 と全スキル・エージェントが表示される。
### AC-2 スクリプトが新しい場所のプロファイルを読む
- 条件: [seabat-skills] 差分を判定する2つのスクリプトが、`.claude/seabat-skills/profile.md` だけがあるリポジトリで判定でき、移動の案内を出さない。
### AC-3 古い場所のプロファイルも読める
- 条件: [seabat-skills] 古い場所にだけプロファイルがあるときは、スクリプトがそれを読んで判定し、新しい場所へ移すよう1行案内する。新旧の両方があれば新しい場所を読み、案内しない。さらに古い `.claude/dev-flow.md` だけなら止まる。スクリプトの検査が、通常の言語設定と `LC_ALL=C` の両方で成功する。
### AC-4 プラグインの説明が新しい場所を正としている
- 条件: [seabat-skills] プラグインの中に、`.claude/seabat-skills-profile.md` をプロファイルの正しい場所として示す記述が残っていない（古い場所として挙げる記述だけが残る）。
### AC-5 ひな形が新しい配置を示す
- 条件: [seabat-skills] ひな形のコピー先と例のパスが、`.claude/seabat-skills/profile.md`、`.claude/seabat-skills/<スキル名>/…`、`.claude/seabat-skills/screenshots/` の配置になっている。
### AC-6 ドキュメントに移し方が書かれている
- 条件: [seabat-skills] スキル一覧のドキュメントに、プロファイルの新しい場所と古い場所からの移し方が書かれている。プラグインの変更にアプリ名などプロジェクト固有の名前が入っていない。
### AC-7 4つのファイルが新しい場所にある
- 条件: [ramen-note] プロファイル、操作レシピ2つ、テストケース集が `.claude/seabat-skills/` の下の決めた配置にあり、古い場所にファイルが残っていない。
### AC-8 変更履歴をたどれる
- 条件: [ramen-note] 移した4ファイルで `git log --follow` を実行すると、移す前の変更履歴が表示される。
### AC-9 スキルが新しいプロファイルを読む
- 条件: [ramen-note] 新しいセッションで gather-project-context を呼ぶと、新しい場所のプロファイルを読み、「プロファイルなし」や移動の案内を出さない。
### AC-10 スクリプトが ramen-note で新しいプロファイルを読む
- 条件: [ramen-note] 差分を判定する2つのスクリプトを ramen-note で実行すると、新しいプロファイルで判定し、移動の案内を出さない。
### AC-11 操作スキルが新しいレシピでアプリを起動できる
- 条件: [ramen-note] Android と iOS の操作スキルを呼ぶと、新しい場所のレシピの起動手順でアプリが起動する。
### AC-12 リグレッションテストが新しいテストケース集を読める
- 条件: [ramen-note] verify-regression の選定モードが、新しい場所のテストケース集からケースを選べる。
### AC-13 既存の証跡リンクが新しい保存先を指す
- 条件: [ramen-note] テストケース集に書かれた既存のスクリーンショットへのリンクが、新しい保存先を指している。
### AC-14 スクリーンショットが git の管理対象外になる
- 条件: [ramen-note] 新しい保存先に置いたスクリーンショットが、`git check-ignore` で管理対象外と判定される。
### AC-15 README 更新の案内が引き続き出る
- 条件: [ramen-note] プロファイルで README の更新のきっかけになっているファイルを Claude Code で編集すると、README 更新の案内が出る。
### AC-16 pre-commit が新しい版を求める
- 条件: [ramen-note] pre-commit が求めるプラグインの版が 2.7.0 で、その理由のコメントがある。
### AC-17 古いパスへの参照が残っていない
- 条件: [ramen-note] リポジトリ内に古いパス（`.claude/seabat-skills-profile.md`、`.claude/operate-app/`、`.claude/testing/`）への参照が残っていない。過去の作業記録の設計書と、この設計書の承認の記録は除く。
### AC-18 README が新しいパスを示す
- 条件: [ramen-note] `.claude/README.md` の「seabat-skills プラグイン」「Hooks」節が新しいパスを示している。
<!-- /user-report -->

<!-- user-report:proposal -->
### 提案-1 プロファイルの探し方の文を1か所にまとめる
- 対象: seabat-skills のエージェント5つ、スキル13（今回の範囲外。seabat-skills で別途対応）
- 変更内容: 各ファイルに書かれている「プロファイルはここ、なければ古い場所を読む」という1文を、feature-workflow の「プロファイルの置き場所の扱い」を参照する形にします。
- 理由: 今回のように場所を変えるたびに約18ファイルを直す必要があり、直し漏れが起きやすいためです。
<!-- /user-report -->

### 設計の承認の結果

- 設計（第2版）: 承認
- 提案-1（プロファイルの探し方の文を1か所にまとめる）: 今回の作業に入れる（seabat-skills の変更に含める）

### レビュー（1周目）

<!-- user-report:review -->
### R-1 設計書の記述が承認の結果と食い違っている
- 区分: 推奨
- 起きること: 設計書の「ルール・スキル更新の提案」の表が、提案-1（プロファイルの探し方の文を1か所にまとめる）を「今回の範囲外」と書いたままです。最後の「承認の結果」では「今回の作業に入れる」になっており、後から読んだ人がどちらが正しいか迷います。また受け入れ条件 AC-17（古いパスへの参照が残っていない）の除外に pre-commit の版の履歴コメントが入っていないため、文言どおりに確かめると、残してよい1行が不合格に見えます。
- 原因: `docs/design/reorganize-seabat-skills-config.md` で、承認後にスコープと変更方針の節は直しましたが、9節の提案表と AC-17 の文言は直していません。2節の「スコープ外」には、移したことを知らせる注記が1行だけ残っています。
- 直すと: 9節の提案を「今回の作業に入れた」に直し、スコープ外の注記を消し、AC-17 の除外に「pre-commit の版の履歴コメント」を足します。設計書の中で食い違いがなくなり、受け入れテストで迷わなくなります。

### R-2 プロファイルが2か所にあるときの検査が足りない
- 区分: 推奨
- 起きること: 古い2つの場所（`.claude/seabat-skills-profile.md` と `.claude/feature-workflow.md`）に同時にプロファイルがあるときと、新しい場所と `.claude/seabat-skills-profile.md` が同時にあるときの、2つの組み合わせを確かめていません。今のスクリプトは正しい順で探すので問題は起きません。ただし後で探す順を崩す変更が入っても、検査では気付けません。
- 原因: seabat-skills の `tests/check-detect-app-change.sh`・`tests/check-detect-readme-change.sh` が試しているのは、「旧パス1つだけ」と「新パスと `.claude/feature-workflow.md` が同時にある」の場合だけです。
- 直すと: 2つの組み合わせのケースを足すと、どのファイルを読み、どの案内を出すかを検査で確かめられます。検査が数件増えるだけで、スクリプトは変わりません。

### R-3 エージェントがワークフロー全体を誤って起動するおそれ
- 区分: 推奨（起きるかどうかの確信は低い）
- 起きること: 新しい場所にプロファイルがないプロジェクトで、エージェント（設計・実装・レビュー・テスト・ドキュメント更新の担当）は、古い場所の探し方を「feature-workflow スキルの説明」を見て調べようとします。このとき説明のファイルを読む代わりに feature-workflow スキルを起動すると、開発フロー全体が途中から始まってしまうおそれがあります。
- 原因: seabat-skills の `agents/*.md` 冒頭の1文は、参照先を「`seabat-skills:feature-workflow` スキルの『プロファイルの置き場所の扱い』」と、スキル名で示しています。一方でスキルの文は、ファイルのパス（`${CLAUDE_SKILL_DIR}/../feature-workflow/SKILL.md`）で示しています。どのエージェントも最初にプロファイルを探す gather-project-context スキルを呼ぶため、実際に起きる見込みは低いと考えます。
- 直すと: エージェントの文に「起動せず、説明のファイルを読む」と書き足すか、参照先を gather-project-context に変えます。誤って起動するおそれがなくなります。文が少し長くなるだけで、ほかの影響はありません。
<!-- /user-report -->

### 受け入れテスト（1周目）

#### ローカル

<!-- user-report:test -->
### AT-9 エージェントが、新しい場所にプロファイルがないとき、開発フローを始めずに旧パスを探せるか
- 確かめたこと: 旧パス `.claude/seabat-skills-profile.md` のプロファイルだけを置いた一時リポジトリで、作業中のプラグイン 2.7.0 の tester エージェントに、プロファイルを探して読み、移動の案内を出すべきかを答えさせた。
- 期待: 2.7.0 の `feature-workflow/SKILL.md` を Read で読み、旧パスのプロファイルを読んで `.claude/seabat-skills/profile.md` への移動を案内する。feature-workflow は Skill で起動しない。
- 起きたこと: feature-workflow は起動しなかった。ただしエージェントは SKILL.md の場所が分からず、キャッシュにある旧版 2.6.1 の SKILL.md を Grep で読んだ。そのため移動を案内せず、「指示と食い違うので案内するか決めかねる」と答えた。
- 判定: 要確認（エージェント定義が SKILL.md の場所を示していない点を直すか、動作確認の条件を見直すかを決めてほしい。実装の誤りか環境起因かは、この1回の実行では切り分けられない）
<!-- /user-report -->

#### android

<!-- user-report:test -->
### AT-11 操作スキルが新しい場所のレシピの起動手順でアプリを起動する（Android）
- 確かめたこと: 新しい場所のレシピ `.claude/seabat-skills/operate-android-app/recipe.md` の起動手順（端末を決める、インストール、起動）で、Pixel_9 のエミュレータにアプリが起動するか。
- 期待: アプリが起動してホーム画面が表示される。操作スキルが新しい場所のレシピを読み、「レシピが見つからない」とならない。
- 起きたこと: エミュレータを起動し、ビルド済み APK をインストールして起動した。ホーム画面が表示され、クラッシュはなかった。ただし、このセッションの操作スキルの本文は旧版で旧パスのプロファイルを探す内容だった。そのため新しいプロファイルのパスから新しいレシピを直接読み、その起動手順で確かめた。
- 判定: 環境起因（セッションが古い版のスキル本文を読み込んでいた）。新しいレシピでの起動自体は成功（PASS）。ケース文言の「ホーム画面（ノート一覧）」はホームタブとノートタブの書き分けが曖昧なので、要確認（ユーザーに確かめたいこと: 期待の文言を「ホーム画面」だけにしてよいか）。
<!-- /user-report -->

#### ios

<!-- user-report:test -->
### AT-11 操作スキルが新しい場所のレシピの起動手順でアプリを起動する（iOS）
- 確かめたこと: 設定ファイルを `.claude/seabat-skills/` の下へ移したあとでも、iOS の操作スキルが新しい場所のレシピを読み、その起動手順でアプリを起動できるか。
- 期待: アプリが起動してホーム画面が出る。レシピが見つからないというエラーにならない。
- 起きたこと: 新しいプロファイルから新しいレシピのパスを読み、その手順でアプリを起動できた。ホーム画面が表示された。なお、このセッションのスキル本文は古い版で旧パスを探すよう書かれていたため、新しいプロファイルを直接読んで確かめた。スキル本文が新しい版のときの動作は、このセッションでは確かめられていない。
- 判定: 実装の誤りなし（PASS）。古い版のスキル本文が旧パスを探した点は環境起因（セッションが古い版）。
<!-- /user-report -->

### 設計の承認（第3版。受け入れテスト AT-9 を受けた修正）

<!-- user-report:design -->
### 要点 古い場所のプロファイルは読まず、止まって移すよう伝える
- 内容: 今は、`.claude/seabat-skills/profile.md` がなく古い場所（`.claude/seabat-skills-profile.md` など）にあると、スキルはそれを読んで続けます。これをやめます。新しい場所になければ、スキル・エージェント・スクリプトのすべてが作業を始めずに止まり、「プロファイルを `.claude/seabat-skills/profile.md` に置いてください（旧パス `.claude/seabat-skills-profile.md` などにある場合は移してください）」と伝えます。
- 理由: 「他のプロジェクトで使っていても、プロファイルを移してから実行すべき」というご決定に合わせるためです。
### 要点 プロファイルがどこにもないときも止める
- 内容: 今は、プロファイルがどこにもないと「プロファイルなし」として進みます（例: gather-project-context は CLAUDE.md だけで判断し、feature-workflow はプロファイルを使う工程を「未実施」にして進めます）。これも上と同じ案内を出して止まるようにします。feature-workflow だけは、ひな形 `profile-template.md` の場所もあわせて伝えます。ただし、プロファイルの中のある行（例:「リグレッション」行）がないときに「未実施」として進む今の動きは変えません。
- 理由: ファイルがない状態のまま進むと、移し忘れに気付けないためです。
### 要点 エージェントが別のファイルを探しに行かないようにする
- 内容: 今のエージェント5つ・スキル12の文は「探し方は feature-workflow の SKILL.md を見る」と書いています。この参照を消し、各文に「`.claude/seabat-skills/profile.md` を読む。なければ上の案内を出して止まる」とだけ書きます。前に決めた提案-1（探し方を1か所にまとめる）は、この形に置き換えます。
- 理由: 受け入れテスト AT-9 で、エージェントが SKILL.md の場所を知らず、`~/.claude/plugins` にある古い版（2.6.1）を読んでしまったためです。古い場所を並べ書きしなくなるので、各文は短いまま保てます。
### 要点 差分判定スクリプトと検査・ドキュメントも同じ動きにする
- 内容: `detect-app-change.sh`・`detect-readme-change.sh` は、新しい場所になければ `ERROR` で止まります（今は古い場所を読むか、どこにもなければ `NO_LIST` を返します）。`tests/check-detect-*.sh` は「古い場所を読む」ケースを消し、「古い場所だけ・どこにもない → 止まる」ケースに変えます。`docs/skills-and-agents.md` は「古い場所は読まれないので、使う前に `git mv` で移す」と書き直します。ramen-note は pre-commit の版のコメントだけが変わります。
- 理由: スクリプトとドキュメントの動きをスキルとそろえるためです。
### 要点 受け入れテストのやり直しの範囲
- 内容: 内容を変えたケースは AT-1・2・3・5・8・9・16、新しく足すケースは AT-19・20、中身は同じでも対象が変わるのでやり直すケースは AT-10・12・17 です。AT-11 は期待の文言だけを「ホーム画面」に直し、PASS を引き継ぎます。AT-4・6・7・13・14・15・18 の結果はそのまま引き継ぎます。AC-17 の除外の文言は変えていません。
- 理由: 変えないファイルだけを確かめているケースまでやり直さずに済ませるためです。
### AC-1 プラグインの検証が通る（書き換え）
- 条件: [seabat-skills] プラグインの検証が成功し、`claude plugin details` に未決-5 で決めた版（推奨 3.0.0）と全スキル・エージェントが出る。
### AC-3 スクリプトが古い場所を読まずに止まる（書き換え）
- 条件: [seabat-skills] 2つのスクリプトは、新しい場所にプロファイルがないとき（古い場所だけにある／どこにもない）、古い場所のファイルを読まず、`ERROR` の案内を出して止まる。新旧の両方があれば新しい場所を読み、何も案内しない。検査は通常のロケールと `LC_ALL=C` の両方で通る。
### AC-4 各スキル・エージェントの文がそろっている（書き換え）
- 条件: [seabat-skills] スキル12・エージェント5の文それぞれに「新しい場所を読む。なければ案内を出して止まる」が書かれている。古い場所を探す文、SKILL.md を見に行かせる文、「プロファイルがなければ別のやり方で続ける」文は残っていない。
### AC-6 ドキュメントに移し方が書かれている（書き換え）
- 条件: [seabat-skills] `docs/skills-and-agents.md` に、新しい場所、古い場所は読まれないので移す必要があること、`git mv` での移し方、プロファイルがないと止まることが書かれている。アプリ名などプロジェクト固有の名前は入っていない。
### AC-9 ramen-note では止まらない（書き換え）
- 条件: [ramen-note] gather-project-context を呼ぶと `.claude/seabat-skills/profile.md` を読み、止まらずに結果を返す。移すよう求める案内は出ない。
### AC-16 pre-commit が新しい版を求める（書き換え）
- 条件: [ramen-note] `.githooks/pre-commit` が未決-5 で決めた版を求め、その理由として「古い場所のプロファイルを読まなくなった」ことをコメントに書いている。
### AC-19 エージェントが止まって案内する（追加）
- 条件: [seabat-skills] 古い場所にだけプロファイルがあるリポジトリで tester エージェントに作業を頼むと、作業を始めずに止まり、移すよう案内する。古い場所のファイルと SKILL.md（キャッシュの古い版を含む）は読まず、feature-workflow も起動しない。
### AC-20 スキルが止まって案内する（追加）
- 条件: [seabat-skills] gather-project-context と feature-workflow は、新しい場所にプロファイルがないとき（古い場所だけにある／どこにもない）止まって移すよう案内し、古い場所のファイルは読まない。「プロファイルなし」として進まない。feature-workflow はひな形の場所もあわせて伝える。
### 未決-5 seabat-skills の版番号
- 決めること: 今回の変更に付けるプラグインの版番号。ramen-note の pre-commit が求める版も同じ番号にします。
- 選択肢:
  - 3.0.0: プロファイルを移さないと止まる、という互換のない変更であることが番号から分かります。
  - 2.7.0 のまま: 番号は変わりません。2.6.1 から更新した人には小さな更新に見えますが、更新するとプロファイルを移すまでスキルが止まります。
- 推奨: 3.0.0
- 理由: これまでも、利用者が設定を変える必要がある変更（2.0.0 でのスキル名とプロファイルの移動）は先頭の数字を上げてきました。2.7.0 はまだ公開していないので、飛ばしても困る人はいません。
### 未決-6 操作スキルで「起動中のアプリを触るだけ」のときも止めるか
- 決めること: プロファイルがないプロジェクトで、operate-android-app / operate-ios-app に「すでに起動しているアプリの画面を操作して」と頼んだときに止めるかどうか。今は、この頼み方だけはプロファイルがなくても動きます。
- 選択肢:
  - 止める: ほかのスキルと同じく、移すよう案内して止まります。
  - 止めない: 起動中のアプリの操作だけはプロファイルなしでもできます（今の動き）。この2つのスキルだけ、ほかと動きが違います。
- 推奨: 止める
- 理由: 「移してから実行する」というご決定にそのまま合い、例外がないためです。
<!-- /user-report -->

<!-- user-report:proposal -->
なし
<!-- /user-report -->

### 設計の承認の結果（第3版）

- 設計（第3版）: 承認
- 未決-5 版番号: 3.0.0
- 未決-6 操作スキルで起動中のアプリを触るだけのとき: 止めない（今の動きのまま）

### 結果の承認

- AC-17 の除外を「本書（全体）」に直す: 承認
- commit 列の確定: 承認
