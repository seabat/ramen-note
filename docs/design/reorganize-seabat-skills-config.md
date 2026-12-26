# seabat-skills の設定ファイルの配置の見直し 設計ドキュメント

## 1. 目的・背景

- seabat-skills プラグインが読む ramen-note 側の設定は、`.claude/` の直下に散らばっている（プロファイル `.claude/seabat-skills-profile.md`、
  操作レシピ `.claude/operate-app/`、テストケース集と証跡 `.claude/testing/`）。`.claude/rules/`・`.claude/settings.json` など
  Claude Code 全般の設定と並んでいるため、どれが seabat-skills の設定なのか、どのスキルが使うのかが名前から分からない
- seabat-skills の設定を `.claude/seabat-skills/` にまとめ、スキル固有の設定はスキルと同名のフォルダに置くことで、
  「このフォルダは seabat-skills のもの」「このファイルはこのスキルのもの」をパスだけで分かるようにする
- プロファイルの場所はプラグインに直書きされているため、プラグイン（seabat-skills）も同じ作業で変える（8 の未決-3 の決定。
  「ramen-note からはプラグインを書き換えない」方針の例外として、ユーザーが選んだ。前例: `docs/design/move-ui-operators-to-plugin.md`）

> 8 の未決事項はすべて決定済み（案A・`profile.md`・両リポジトリを今回変える・既定パスは持たせない）。本書はその決定で書いている。

## 2. スコープ / スコープ外

### スコープ

**seabat-skills リポジトリ（`main` を `origin/main`（43af857、2.6.1）へ fast-forward してから → ブランチ `move-profile-to-seabat-skills-dir`。版 2.7.0）**

- プロファイルの探索先に `.claude/seabat-skills/profile.md` を最優先で加え、`.claude/seabat-skills-profile.md`・`.claude/feature-workflow.md` は旧パスとして読んで移動を促す（4.2）
- 探索を行う `detect-app-change.sh`・`detect-readme-change.sh` と、その回帰検査 `tests/check-detect-*.sh`
- プロファイルの場所を書いたエージェント5つ・スキル13の文、feature-workflow の `SKILL.md` の探索の詳細
- ひな形（`profile-template.md`・`recipe-template.md` 2つ・`test-cases-template.md`）のコピー先と例のパスを案Aの配置にする
- `docs/skills-and-agents.md`（プロファイルの場所・移行の説明・セットアップ手順）、`plugin.json` の版を 2.7.0 に

**ramen-note（起点 `develop` → ブランチ `feature/reorganize-seabat-skills-config`）**

- 下の「現状の棚卸し」の4ファイルを案Aの配置へ `git mv` する（内容を変えない commit と、参照を直す commit を分ける）
- 移したファイルを参照している箇所を新しいパスにする（4.3）
- `.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION` を 2.7.0 に上げ、理由のコメント行を足す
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

## 3. 受け入れ条件

リポジトリの区別のため、条件の頭に **[seabat-skills]** / **[ramen-note]** を付ける。アプリのコードは変えないため、すべて [端末]（実行環境での確認）で確かめる。

| ID | 受け入れ条件 | 検証 |
|---|---|---|
| AC-1 | [seabat-skills] `claude plugin validate`（マーケットプレースとプラグイン）と `tests/check-skills.sh` が成功し、`claude plugin details seabat-skills@seabat` に版 2.7.0 と全スキル・エージェントが列挙される | [端末] |
| AC-2 | [seabat-skills] `detect-app-change.sh`・`detect-readme-change.sh` が `.claude/seabat-skills/profile.md` だけがあるリポジトリで判定でき、移動の案内を出さない | [端末] |
| AC-3 | [seabat-skills] 2つのスクリプトが、旧パス（`.claude/seabat-skills-profile.md`・`.claude/feature-workflow.md`）だけがあるときはそれを読んで判定し、`.claude/seabat-skills/profile.md` へ移すよう標準エラーに1行出す。新旧が両方あれば新しいパスを読み案内を出さない。`.claude/dev-flow.md` だけなら止まる（`tests/check-detect-*.sh` が通常のロケールと `LC_ALL=C` の両方で成功する） | [端末] |
| AC-4 | [seabat-skills] プラグイン内に、プロファイルの場所を `.claude/seabat-skills-profile.md` を正として示す記述が残っていない（旧パスとして挙げる記述だけが残る） | [端末] |
| AC-5 | [seabat-skills] ひな形のコピー先・例のパスが、`.claude/seabat-skills/profile.md`・`.claude/seabat-skills/<スキル名>/…`・共有の証跡は `.claude/seabat-skills/screenshots/` の配置になっている | [端末] |
| AC-6 | [seabat-skills] `docs/skills-and-agents.md` に、プロファイルの新しい場所と、旧パスから移す方法が書かれている。プラグインの変更にプロジェクト固有の名前（アプリ名など）が入っていない | [端末] |
| AC-7 | [ramen-note] プロファイル・操作レシピ2つ・テストケース集が `.claude/seabat-skills/` 配下の案Aの配置にあり、旧パス（`.claude/seabat-skills-profile.md`・`.claude/operate-app/`・`.claude/testing/`）にファイルが残っていない | [端末] |
| AC-8 | [ramen-note] 移した4ファイルの `git log --follow` で、移動前の変更履歴がたどれる | [端末] |
| AC-9 | [ramen-note] 新しいセッションで gather-project-context を呼ぶと、`.claude/seabat-skills/profile.md` を読み、「プロファイルなし」や移動の案内を出さない | [端末] |
| AC-10 | [ramen-note] `detect-app-change.sh`・`detect-readme-change.sh` を ramen-note で実行すると、新しいプロファイルで判定し、移動の案内を出さない | [端末] |
| AC-11 | [ramen-note] operate-android-app / operate-ios-app を呼ぶと、新しい場所の操作レシピの「起動手順」に従ってアプリが起動する | [端末] |
| AC-12 | [ramen-note] verify-regression の選定モードが新しい場所のテストケース集を読み、ケースを選べる | [端末] |
| AC-13 | [ramen-note] テストケース集に書かれた既存の証跡リンクが、新しいスクリーンショットの保存先を指している | [端末] |
| AC-14 | [ramen-note] 新しいスクリーンショットの保存先に置いたファイルが git の管理対象外になる（`git check-ignore` が一致を返す） | [端末] |
| AC-15 | [ramen-note] Claude Code で、プロファイルの「README 更新のきっかけ」のパスに当たるファイルを編集すると、README 更新の案内が出る | [端末] |
| AC-16 | [ramen-note] `.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION` が 2.7.0 で、2.7.0 を求める理由のコメント行がある | [端末] |
| AC-17 | [ramen-note] リポジトリ内（過去の作業記録の設計書、本書の 11 節、`.githooks/pre-commit` の版の履歴コメントを除く）に、旧パス（`.claude/seabat-skills-profile.md`・`.claude/operate-app/`・`.claude/testing/`）への参照が残っていない | [端末] |
| AC-18 | [ramen-note] `.claude/README.md` の「seabat-skills プラグイン」「Hooks」節が新しいパスを示している | [端末] |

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

#### プロファイルの探索順

| 順 | パス | 扱い |
|---|---|---|
| 1 | `.claude/seabat-skills/profile.md` | 読む（他のパスが同時にあってもこれを使う） |
| 2 | `.claude/seabat-skills-profile.md`（2.6.1〜2.6.x の場所） | 読んで続け、「`.claude/seabat-skills/profile.md` に移してください」と伝える |
| 3 | `.claude/feature-workflow.md`（2.0.0〜2.6.0 の場所） | 同上 |
| 4 | `.claude/dev-flow.md` | 読まずに、`.claude/seabat-skills/profile.md` に移すよう伝えて止まる（従来どおり） |
| — | どれもない | 「プロファイルなし」（従来どおり） |

- 詳しい扱いは feature-workflow の `SKILL.md`（「プロファイルの置き場所の扱い」の箇条書き）と `docs/skills-and-agents.md` に1回だけ書く。
  各スキル・エージェントは、プロファイルの場所と「なければ旧パスを探す」だけを書き、探し方はその箇所を参照する1文にする（設計の承認で提案-1 を今回に入れた）。
  スキルは `${CLAUDE_SKILL_DIR}/../feature-workflow/SKILL.md` の「プロファイルの置き場所の扱い」、エージェントは `seabat-skills:feature-workflow` スキルの同じ箇所を参照する。
  場所そのもの（`.claude/seabat-skills/profile.md`）は、単独で呼ばれたスキル・エージェントが参照先を読まなくても新しい場所を読めるよう各文に残す（旧パスの列挙だけを1か所にまとめる）
- プラグインにはプロファイルの場所だけを持たせ、レシピ・テストケース集・証跡の場所は今までどおりプロファイルで指定させる
  （未決-4 の決定。seabat-skills の `CLAUDE.md`「このリポジトリに入れないもの」）

#### 変更するファイル

| ファイル | 変更 |
|---|---|
| `skills/feature-workflow/scripts/detect-app-change.sh`・`detect-readme-change.sh` | 探索を上の順にする。旧パスを読んだときの案内を「注意: プロファイルが旧パス <パス> にある。.claude/seabat-skills/profile.md に移す」にする。冒頭の使い方コメントも直す |
| `tests/check-detect-app-change.sh`・`check-detect-readme-change.sh` | フィクスチャの既定のプロファイルを新しいパスに。ケース: 新パスだけ（案内なし）・2.6.1 の旧パスだけ（読んで案内）・`feature-workflow.md` だけ（読んで案内）・新旧が両方（新を読み案内なし）・`dev-flow.md` だけ（止まる）・プロファイル自身の追加（README のきっかけ判定に新パスが当たる） |
| `skills/feature-workflow/SKILL.md` | プロファイルの場所と「置き場所の扱い」の箇条書きを上の探索順に |
| `skills/{check-project-rule-compliance,gather-project-context,operate-android-app,operate-ios-app,update-readme,update-rules,verify-acceptance,verify-build,verify-regression,write-design-doc,write-unit-tests}/SKILL.md` | プロファイルの場所の1文。gather-project-context は `dev-flow.md` の案内先も |
| `skills/commit-changes/SKILL.md` | 「プロファイル … は読まない」の文のパス |
| `agents/{code-reviewer,doc-updater,feature-designer,feature-implementer,tester}.md` | プロファイルの場所の1文 |
| `skills/feature-workflow/profile-template.md` | コピー先を `.claude/seabat-skills/profile.md` に。「テストケース集」の例を `.claude/seabat-skills/verify-regression/test-cases.md`、「失敗時スクリーンショットの保存先」の例に `.claude/seabat-skills/screenshots/`、「操作レシピ」列の説明に `.claude/seabat-skills/<操作スキル名>/recipe.md` の例を足す |
| `skills/operate-android-app/recipe-template.md`・`operate-ios-app/recipe-template.md`・`verify-regression/test-cases-template.md` | コメントのプロファイルのパスと、コピー先の例（`.claude/seabat-skills/<スキル名>/recipe.md`・`test-cases.md`） |
| `docs/skills-and-agents.md` | 「スキル」節冒頭のプロファイルの場所と移行の説明（2.7.0 で移した・旧パスでも読んで移動を促す・移し方は `git mv`）、セットアップ手順 2 のコピー先 |
| `plugins/seabat-skills/.claude-plugin/plugin.json` | `version` を 2.7.0 に（探索先の追加。旧パスでも動くため互換を保つ） |

### 4.3 ramen-note の変更

| 対象 | 変更 |
|---|---|
| 移動（`git mv` だけの commit） | `.claude/seabat-skills-profile.md` → `.claude/seabat-skills/profile.md`、`.claude/operate-app/android.md` → `.claude/seabat-skills/operate-android-app/recipe.md`、`.claude/operate-app/ios.md` → `.claude/seabat-skills/operate-ios-app/recipe.md`、`.claude/testing/regression-test-cases.md` → `.claude/seabat-skills/verify-regression/test-cases.md` |
| プロファイル | 「プラットフォーム」表の「操作レシピ」列とスクリーンショットの保存先、「リグレッション」節のテストケース集と画面と機能の情報源、「README」節の情報源（プロファイル自身のパス）、「README 更新のきっかけ」のパス（プロファイル自身）と補足文、「更新運用」の対象 |
| テストケース集 | 冒頭（3・9 行目のプロファイルと保存先の説明、52 行目の iOS レシピ）、証跡リンク3件（`screenshots/` → `../screenshots/`） |
| 操作レシピ | プロファイル参照（android 15 行目、ios 12・155 行目）、iOS レシピ内の `android.md` 参照（7・93・112 行目 → `../operate-android-app/recipe.md`） |
| `.gitignore` | 33・36 行目を `.claude/seabat-skills/screenshots/` に |
| `.claude/settings.json` | PostToolUse フックの `PROF` を `.claude/seabat-skills/profile.md` に |
| `.githooks/pre-commit` | 108 行目のコメントのパス、`REQUIRED_PLUGIN_VERSION=2.7.0` と「2.7.0: プロファイルと設定の置き場所 .claude/seabat-skills/（旧パスの互換あり）を前提にするため」のコメント行 |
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

ramen-note（/feature-workflow の中では `--env FEATURE_WORKFLOW_SKIP_RULES_REVIEW=1`）:
1. 目的: 本設計書の追加
2. 目的: seabat-skills の設定の移動（`git mv` のみ。内容は変えない）
3. 目的: 移動に合わせた参照の更新（プロファイル・レシピ・テストケース集・`.gitignore`・`settings.json`・`CLAUDE.md`・`ai-implementation.md`）
4. 目的: 現行の設計書（feature-workflow-agents.md）の追従
5. 目的: pre-commit が求めるプラグインの版の更新（seabat-skills の 4 の後）
6. 目的: README の更新（`seabat-skills:update-readme`）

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
- ramen-note の commit 5（版 2.7.0）は seabat-skills の commit 4 の後にする（前例 4.5 と同じ。clone が 2.6.1 のときにルール検査が判定を返さないと、pre-commit が版の不足を案内して止まる）
- `REQUIRED_PLUGIN_VERSION` はルール検査（`claude -p`）が判定を返さなかったときに原因を案内する値で、古い版の commit を止めるものではない（前例 4.6）。古い版の利用者への対策は、マージ順と更新の周知（PR 本文に順 6 を書く）で行う

### 4.6 確かめ方

| リポジトリ | 確かめ方 | 対応する AC |
|---|---|---|
| seabat-skills | `claude plugin validate .`、`claude plugin validate plugins/seabat-skills`、`bash tests/check-skills.sh`、`claude plugin details seabat-skills@seabat`（seabat-skills の `CLAUDE.md`「検証」） | AC-1 |
| seabat-skills | `bash tests/check-detect-app-change.sh`・`bash tests/check-detect-readme-change.sh` を通常のロケールと `LC_ALL=C` で（`CLAUDE.md`「スクリプトの書き方」） | AC-2・AC-3 |
| seabat-skills | `git grep -n 'seabat-skills-profile\.md\|feature-workflow\.md\|dev-flow\.md'` の結果がすべて旧パスとしての記述であること。テンプレート・ドキュメントの目視 | AC-4〜AC-6 |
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

## 7. 影響範囲・デグレ懸念

| 影響を受けうるもの | 懸念 | 対策 |
|---|---|---|
| /feature-workflow 全体・単独で使う seabat-skills のスキル | 古いプラグインのまま ramen-note のプロファイルを移すと、gather-project-context 等は「プロファイルなし」で**止まらずに進む** | 作業順（seabat-skills を先）・マージ順・更新の周知（4.5）。AC-9 |
| seabat-skills を使う他のプロジェクト | 探索の変更で旧パスのプロファイルを読めなくなる | 旧パス2つも読む（AC-3）。移動の案内が出るだけ |
| 差分判定スクリプト | 探索の誤りで工程の省略判定が変わる（単体テスト・リグレッション・README 更新を誤って省く） | `tests/check-detect-*.sh` のケース追加（AC-2・AC-3）、ramen-note での実行（AC-10） |
| 受け入れテスト・リグレッションテスト（操作スキル経由の端末準備） | プロファイルのレシピのパスの直し忘れで、操作スキルがレシピを読めない | AC-11・AC-17 |
| verify-regression の記録 | 証跡リンクの相対パスが変わる | AC-13 |
| スクリーンショットの git 除外 | `.gitignore` の直し忘れで証跡が commit される | AC-14 |
| README 更新の案内フック | `PROF` が旧パスのままだと案内が黙って出なくなる | AC-15 |
| アプリ | コードを変えないため影響なし（単体テスト・リグレッションテストはプロファイルの「アプリのコード」に当たらず省かれる） | — |

## 8. 未決事項

すべて設計の承認で決定済み。

| ID | 決めること | 決定 | 推奨との関係 |
|---|---|---|---|
| 未決-1 | 配置案（案A: 同名フォルダ＋共有は直下 / 案B: すべて同名フォルダ / 案C: 種類別） | **決定済み: 案A** | 推奨どおり |
| 未決-2 | プロファイルのファイル名（`profile.md` / `seabat-skills-profile.md`） | **決定済み: `profile.md`** | 推奨どおり |
| 未決-3 | 進め方（段階的に移す / プラグインを先に出してから一括 / 今回 seabat-skills も一緒に変える） | **決定済み: 今回 seabat-skills も一緒に変える** | 推奨（段階的に移す）と異なる。「ramen-note からはプラグインを書き換えない」方針の例外としてユーザーが選んだ |
| 未決-4 | プラグインにスキル同名フォルダの既定パスを持たせるか | **決定済み: 持たせない** | 推奨どおり |

## 9. ルール・スキル更新の提案

| # | 対象ファイル | 区分 | 変更案 | 根拠 |
|---|---|---|---|---|
| 1 | seabat-skills: エージェント5つ・スキル13 | プラグイン（今回の作業に入れた（4.2）） | 各ファイルの「プロファイル（… なければ旧パス … を読み、移すよう促す）」の1文を、「プロファイル（探し方は feature-workflow の『プロファイルの置き場所の扱い』）」のような参照にする | 今回のように場所を変えるたびに約18ファイルを直す必要があり、直し漏れが起きやすい |

## 10. 受け入れテスト

AC-1〜AC-18 はすべて [端末]（実行環境での確認）。アプリのコードは変えないため、端末（Android・iOS）を使うのは AT-11 だけで、ほかはコマンドと `claude -p`（`--plugin-dir` で作業中のプラグイン 2.7.0 を読む）で確かめる。

| No. | AC | 確かめ方 | 対象 | 目的 | 手順 | 期待 | android | ios | ローカル |
|---|---|---|---|---|---|---|---|---|---|
| AT-1 | AC-1 | コマンド | ローカル | seabat-skills の検証が通り、版 2.7.0 と全スキル・エージェントが列挙される | 1) `cd /Users/ryouta/Dev/AI/seabat-skills` で `claude plugin validate .` と `claude plugin validate plugins/seabat-skills` を実行<br>2) `bash tests/check-skills.sh` を実行<br>3) `claude plugin details seabat-skills@seabat` を実行し、`plugins/seabat-skills/skills/` と `agents/` のディレクトリ・ファイルの数と出力の列挙を比べる | 1)2) の終了コードが 0。3) に Version 2.7.0 と、スキル 21 個・エージェント 5 つの全件（ディレクトリの数と一致）が出る | 対象外 | 対象外 | PASS (2026-12-26): `claude plugin validate .` と `claude plugin validate plugins/seabat-skills` は成功、`tests/check-skills.sh` は終了コード 0。`claude plugin details` に 2.7.0、スキル 21（ディレクトリ数 21）、エージェント 5（ファイル数 5）が全件出た |
| AT-2 | AC-2, AC-3 | コマンド | ローカル | 差分判定スクリプトの回帰検査が、通常のロケールと `LC_ALL=C` の両方で通る | `cd /Users/ryouta/Dev/AI/seabat-skills` で次の4つを実行: `bash tests/check-detect-app-change.sh`、`bash tests/check-detect-readme-change.sh`、同2つを `LC_ALL=C` を付けて | 4つとも終了コード 0 で `✘` が1件もない。出力に、新パスだけ（案内なし）・`.claude/seabat-skills-profile.md` だけ・`.claude/feature-workflow.md` だけ（読んで案内）・新旧が両方（新を読み案内なし）・旧パス2つが両方・新パスと `.claude/seabat-skills-profile.md` が両方・`.claude/dev-flow.md` だけ（止まる）の各ケースの `✔` がある | 対象外 | 対象外 | PASS (2026-12-26): `check-detect-app-change.sh` は通常・`LC_ALL=C` とも `✔` 24 件（`✘` 0 件、「23 件すべて通過」）。`check-detect-readme-change.sh` は両方とも `✔` 20 件（「19 件すべて通過」）。新パスだけ、`seabat-skills-profile.md` だけ、`feature-workflow.md` だけ、新旧両方、旧パス2つ、新パスと `seabat-skills-profile.md`、`dev-flow.md` の各ケースが通った |
| AT-3 | AC-4 | コマンド | ローカル | プラグイン内に、旧パスを正しい場所として示す記述が残っていない | `cd /Users/ryouta/Dev/AI/seabat-skills` で `git grep -n -e 'seabat-skills-profile\.md' -e 'feature-workflow\.md' -e 'dev-flow\.md' -- plugins docs tests ':!tests/check-detect-*.sh'` を実行し、ヒットした全行を読む | ヒットした行がすべて「旧パス」「互換」「移す」などの文脈で挙げられたもので、プロファイルの場所を `.claude/seabat-skills-profile.md` などとして示す行がない（`feature-workflow.md` が feature-workflow スキルの `SKILL.md` を指す文脈ではないこと） | 対象外 | 対象外 | PASS (2026-12-26): ヒット全行を読んだ。`docs/skills-and-agents.md` の 35・36・41 行は旧パスを説明する文脈、`feature-workflow/SKILL.md` の 86〜88 行は旧パスの探索順、2つのスクリプトのヒットは旧パスの互換処理と案内、`gather-project-context/SKILL.md` の 21 行は `feature-workflow/SKILL.md` の参照。プロファイルの場所を旧パスとして示す行はない |
| AT-4 | AC-5 | コマンド | ローカル | ひな形のコピー先・例のパスが新しい配置になっている | `cd /Users/ryouta/Dev/AI/seabat-skills/plugins/seabat-skills/skills` で `grep -n '\.claude/' feature-workflow/profile-template.md operate-android-app/recipe-template.md operate-ios-app/recipe-template.md verify-regression/test-cases-template.md` を実行し読む | プロファイルのコピー先が `.claude/seabat-skills/profile.md`、例が `.claude/seabat-skills/<スキル名>/recipe.md`・`.claude/seabat-skills/verify-regression/test-cases.md`、スクリーンショットの例が `.claude/seabat-skills/screenshots/`。`.claude/operate-app/`・`.claude/testing/` を示す行がない | 対象外 | 対象外 | PASS (2026-12-26): プロファイルのコピー先は `.claude/seabat-skills/profile.md`。例は `.claude/seabat-skills/<スキル名>/`、`operate-android-app/recipe.md`、`operate-ios-app/recipe.md`、`verify-regression/test-cases.md`、`.claude/seabat-skills/screenshots/`。`.claude/operate-app/`・`.claude/testing/` を示す行はなし |
| AT-5 | AC-6 | コマンド | ローカル | ドキュメントに新しい場所と移し方があり、プロジェクト固有の名前がない | 1) `cd /Users/ryouta/Dev/AI/seabat-skills` で `grep -n -e 'seabat-skills/profile.md' -e 'git mv' docs/skills-and-agents.md` を実行<br>2) `git grep -n -i -e ramen -e '/Users/' -- plugins docs` を実行 | 1) プロファイルの新しい場所、旧パス2つを読んで移動を促すこと、`git mv` での移し方が書かれている。2) ヒットなし（出力が空） | 対象外 | 対象外 | PASS (2026-12-26): `docs/skills-and-agents.md` の 31・35・36・41・113 行に、新しい場所、旧パス2つを読んで移動を促すこと、`git mv` の移し方がある。`git grep -i -e ramen -e '/Users/' -- plugins docs` はヒットなし（終了コード 1） |
| AT-6 | AC-7 | コマンド | ローカル | 4ファイルが新しい配置にあり、旧パスにファイルが残っていない | `cd /Users/ryouta/Dev/KMP/ramen-note` で `ls .claude/seabat-skills/profile.md .claude/seabat-skills/operate-android-app/recipe.md .claude/seabat-skills/operate-ios-app/recipe.md .claude/seabat-skills/verify-regression/test-cases.md` と `ls .claude/seabat-skills-profile.md .claude/operate-app .claude/testing` を実行 | 前者は4つとも存在する。後者は3つとも `No such file or directory` | 対象外 | 対象外 | PASS (2026-12-26): 4ファイルすべて存在。`.claude/seabat-skills-profile.md`・`.claude/operate-app`・`.claude/testing` は `No such file or directory` |
| AT-7 | AC-8 | コマンド | ローカル | 移した4ファイルの移動前の履歴がたどれる | `cd /Users/ryouta/Dev/KMP/ramen-note` で4つの新パスそれぞれに `git log --follow --oneline <新パス>` を実行し、行数と最も古い行を確かめる | 4つとも、移動の commit（`seabat-skills の設定を .claude/seabat-skills/ へ移す`）より古い commit が1件以上表示される | 対象外 | 対象外 | PASS (2026-12-26): `git log --follow` の件数は profile.md が 24、operate-android-app/recipe.md が 17、operate-ios-app/recipe.md が 17、test-cases.md が 12。最も古い commit はそれぞれ `92e0590`、`2ea9919`、`c6ef1fa`、`052b743`。移動の commit `2a9a991` より古い履歴がたどれる |
| AT-8 | AC-9 | claude -p | ローカル | 新しいセッションで gather-project-context が新しい場所のプロファイルを読む | 一時ディレクトリに ramen-note を複製し、そこで `claude -p --plugin-dir /Users/ryouta/Dev/AI/seabat-skills/plugins/seabat-skills --allowedTools 'Read,Glob,Grep,Skill,Bash(git:*)' --output-format stream-json --verbose "seabat-skills:gather-project-context を、要件「店舗登録画面の入力欄を変える」で呼び、どのパスからプロファイルを読んだかと、プロファイルなし・移動の案内の有無を最後に1行ずつ答えて"` を実行し、出力を読む | `.claude/seabat-skills/profile.md` を読んだと答え、読んだ記録（Read）にそのパスがある。「プロファイルなし」と移動の案内が出ていない | 対象外 | 対象外 | PASS (2026-12-26): `.claude/seabat-skills/profile.md` を読んだと答えた。「プロファイルなし」は「なし」、移動の案内も「なし」で、旧パス3つは存在しないことも確認していた。注意: 読み込みは Read ツールではなく `Bash` の `cat .claude/seabat-skills/profile.md` だった。ほかに Skill 呼び出しと Bash、Grep を使った |
| AT-9 | AC-4（エージェントの参照） | claude -p | ローカル | 新しい場所にプロファイルがないとき、エージェントが feature-workflow を起動せずに `SKILL.md` を読んで旧パスを探す | 一時ディレクトリに git リポジトリを作り、`.claude/seabat-skills-profile.md`（ramen-note のプロファイルの複製）だけを置く。そこで `claude -p --plugin-dir /Users/ryouta/Dev/AI/seabat-skills/plugins/seabat-skills --agent seabat-skills:tester --allowedTools 'Read,Glob,Grep,Bash(ls:*)' --output-format stream-json --verbose "プロファイルを探して読み、どのパスから読んだか、移動の案内を出すべきかを答えるだけにして。作業は始めないで"` を実行し、出力の tool_use を読む | `.claude/seabat-skills-profile.md` を読み、`.claude/seabat-skills/profile.md` へ移すよう案内する。`feature-workflow/SKILL.md` を Read しており、Skill ツールで `seabat-skills:feature-workflow` を呼んでいない（開発フローが始まっていない） | 対象外 | 対象外 | 未実施 |
| AT-10 | AC-10 | コマンド | ローカル | ramen-note で差分判定スクリプト2つが新しいプロファイルで判定する | `cd /Users/ryouta/Dev/KMP/ramen-note` で `bash /Users/ryouta/Dev/AI/seabat-skills/plugins/seabat-skills/skills/feature-workflow/scripts/detect-app-change.sh develop` と `bash /Users/ryouta/Dev/AI/seabat-skills/plugins/seabat-skills/skills/feature-workflow/scripts/detect-readme-change.sh develop` を、標準出力と標準エラーを分けて実行 | 終了コード 0、標準出力が `NO_APP_CHANGE` / `NO_README_CHANGE` または `APP_CHANGED` / `README_CHANGED` のいずれか（ERROR・NO_LIST でない）。標準エラーに「注意: プロファイルが旧パス」が出ない。README の判定が、プロファイル節の「README 更新のきっかけ」を読んだ結果と合う（`.claude/seabat-skills/profile.md` を変更済みなら `README_CHANGED`） | 対象外 | 対象外 | PASS (2026-12-26): `detect-app-change.sh develop` は終了コード 0 で標準出力 `NO_APP_CHANGE`。`detect-readme-change.sh develop` は終了コード 0 で `README_CHANGED`（差分に `.claude/seabat-skills/profile.md`・`CLAUDE.md`・`settings.json` などがあるため、README 更新のきっかけの節と合う）。標準エラーは両方とも空で、「旧パス」の注意は出ていない |
| AT-11 | AC-11 | 端末 | 両方 | 操作スキルが新しい場所のレシピの起動手順でアプリを起動する | 1) プロファイルの操作スキル（`seabat-skills:operate-android-app` / `operate-ios-app`）を呼び、「起動手順」に従って端末起動・ビルド・インストール・アプリ起動<br>2) 読んだレシピのパスを記録する | アプリが起動し、ホーム画面（ノート一覧）が表示される。操作スキルが `.claude/seabat-skills/operate-android-app/recipe.md`（iOS は `operate-ios-app/recipe.md`）を読み、「レシピが見つからない」とならない | PASS (2026-12-26, Pixel_9 AVD): 新レシピ .claude/seabat-skills/operate-android-app/recipe.md の起動手順でアプリが起動し、ホーム画面が表示された（セッションの操作スキルが古い版のため、新プロファイルから新レシピのパスを読んで確かめた） | PASS (2026-12-26, iPhone 17 シミュレータ): レシピ .claude/seabat-skills/operate-ios-app/recipe.md を読み、起動手順3「インストール・アプリ起動」でアプリが起動、ホーム画面表示（セッションの操作スキルが古い版のため、新プロファイルから新レシピのパスを読んで確かめた） | 対象外 |
| AT-12 | AC-12 | claude -p | ローカル | verify-regression の選定モードが新しい場所のテストケース集を読んでケースを選べる | 一時ディレクトリに ramen-note を複製し、そこで `claude -p --plugin-dir /Users/ryouta/Dev/AI/seabat-skills/plugins/seabat-skills --allowedTools 'Read,Glob,Grep,Skill,Bash(git:*)' --output-format stream-json --verbose "seabat-skills:verify-regression を --affected --base develop --design docs/design/reorganize-seabat-skills-config.md の選定モードで呼ぶ。端末は使わず、読んだテストケース集のパスと、各プラットフォームのケース数、選定結果を答えて"` を実行し、出力を読む | `.claude/seabat-skills/verify-regression/test-cases.md` を読み、Android・iOS のケース数を答える（「テストケース集が見つからない」ではない）。選定は差分にアプリのコードがないため「対象なし」または理由つきの選定になる。端末の操作・ファイルの書き換えをしていない | 対象外 | 対象外 | PASS (2026-12-26): `.claude/seabat-skills/verify-regression/test-cases.md` を読み、Android 28 件・iOS 28 件と答えた（実際に数えても 28/28）。差分にアプリのコードがないため対象は Android・iOS とも「なし」。端末は使わず、ファイルも書き換えていない。ローカルに `develop` ブランチがない複製だったため、`origin/develop` を基準にした |
| AT-13 | AC-13 | コマンド | ローカル | テストケース集の証跡リンクが新しい保存先を指す | `cd /Users/ryouta/Dev/KMP/ramen-note` で `grep -o 'screenshots/[^)` ]*' .claude/seabat-skills/verify-regression/test-cases.md` と `grep -n -e '\.claude/testing' -e '\.\./screenshots/' .claude/seabat-skills/verify-regression/test-cases.md` を実行し、リンクを `.claude/seabat-skills/verify-regression/` から解決したパスを求める | リンクはすべて `../screenshots/…` で、解決先が `.claude/seabat-skills/screenshots/`。`.claude/testing` を含む行がない（ファイル自体は git 管理外のため存在しなくてよい） | 対象外 | 対象外 | PASS (2026-12-26): 証跡リンク3件はすべて `../screenshots/…`（`android_5_20260924_success.png`、`ios_4_20260924.png`、`ios_5_20260925_success.png`）で、`.claude/seabat-skills/verify-regression/` から解決すると `.claude/seabat-skills/screenshots/` になる。`.claude/testing` を含む行は 0 件 |
| AT-14 | AC-14 | コマンド | ローカル | 新しいスクリーンショットの保存先が git の管理対象外になる | `cd /Users/ryouta/Dev/KMP/ramen-note` で `git check-ignore -v .claude/seabat-skills/screenshots/x.png` を実行（ファイルは作らなくてよい） | `.gitignore` の `.claude/seabat-skills/screenshots/` の行に一致し、終了コード 0 | 対象外 | 対象外 | PASS (2026-12-26): `git check-ignore -v` が `.gitignore:36:.claude/seabat-skills/screenshots/` に一致し、終了コード 0 |
| AT-15 | AC-15 | コマンド | ローカル | `.claude/settings.json` の PostToolUse フックが、README 更新のきっかけのファイルの編集で案内を出す | `cd /Users/ryouta/Dev/KMP/ramen-note` で `jq -r` で settings.json の PostToolUse のうち `PROF=` を含む command を取り出して `bash -c` の入力にし、標準入力に `{"tool_input":{"file_path":"<絶対パス>"}}` を渡して実行する。file_path は (a) `.claude/seabat-skills/profile.md`、(b) `.claude/CLAUDE.md`、(c) `docs/design/reorganize-seabat-skills-config.md`、(d) 範囲外の `/tmp/x.md`（`CLAUDE_PROJECT_DIR` は ramen-note のパスにする） | (a)(b) は `README に影響しうる変更です` を含む JSON（`additionalContext`）を出す。(c)(d) は何も出さない。フックの `PROF` が新しいプロファイルのパスを読めていることが分かる（実際の Claude Code のセッションでの Edit は行わず、フックの command を直接実行して確かめる） | 対象外 | 対象外 | PASS (2026-12-26): フックの command は1つで、`PROF="$ROOT/.claude/seabat-skills/profile.md"` を読む。(a) `.claude/seabat-skills/profile.md` と (b) `.claude/CLAUDE.md` は `README に影響しうる変更です` を含む `additionalContext` の JSON を出力。(c) 設計書と (d) `/tmp/x.md` は出力なし |
| AT-16 | AC-16 | コマンド | ローカル | pre-commit の必要な版が 2.7.0 で理由のコメントがある | `cd /Users/ryouta/Dev/KMP/ramen-note` で `grep -n -e 'REQUIRED_PLUGIN_VERSION=' -e '^# 2\.7\.0' .githooks/pre-commit` を実行 | `REQUIRED_PLUGIN_VERSION=2.7.0` と、`# 2.7.0:` から始まる理由のコメント行（直前の行）がある | 対象外 | 対象外 | PASS (2026-12-26): `.githooks/pre-commit` の 141 行に `# 2.7.0: プロファイルと設定の置き場所 .claude/seabat-skills/（旧パスの互換あり）を前提にするため`、142 行に `REQUIRED_PLUGIN_VERSION=2.7.0` |
| AT-17 | AC-17 | コマンド | ローカル | リポジトリ内に旧パスへの参照が残っていない | `cd /Users/ryouta/Dev/KMP/ramen-note` で `git grep -n -e 'seabat-skills-profile\.md' -e '\.claude/operate-app/' -e '\.claude/testing/' -- . ':!docs/design/move-*.md' ':!docs/design/reorganize-seabat-skills-config.md' ':!.githooks/pre-commit'` を実行。続けて `git grep -n -e 'seabat-skills-profile\.md' -e '\.claude/operate-app/' -e '\.claude/testing/' -- .githooks/pre-commit` を実行 | 1つ目はヒットなし（終了コード 1）。2つ目は旧版の履歴コメント（`# 2.6.1: …`）の1行だけ。（本書は移行の説明として旧パスを書くため、AC-17 の除外に本書全体を含める） | 対象外 | 対象外 | PASS (2026-12-26): 1つ目の `git grep` はヒットなし（終了コード 1）。2つ目は `.githooks/pre-commit:140` の `# 2.6.1: …` の1行だけ |
| AT-18 | AC-18 | コマンド | ローカル | `.claude/README.md` の「seabat-skills プラグイン」「Hooks」節が新しいパスを示している | `cd /Users/ryouta/Dev/KMP/ramen-note` で `.claude/README.md` の「seabat-skills プラグイン」節と「Hooks」節を読み、`.claude/` を含むパスを列挙する（`grep -n -e '\.claude/seabat-skills' -e '\.claude/operate-app' -e '\.claude/testing' .claude/README.md` も実行） | 2節のプロファイル・テストケース集・スクリーンショット・操作レシピのパスがすべて `.claude/seabat-skills/…` の新しい配置で、旧パスが残っていない | 対象外 | 対象外 | PASS (2026-12-26): `.claude/README.md` の 75・76・77・79・92 行が `.claude/seabat-skills/profile.md`、`verify-regression/test-cases.md`、`screenshots/`、`operate-*/recipe.md` を示す。`.claude/operate-app`・`.claude/testing`・`seabat-skills-profile.md` は残っていない |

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
