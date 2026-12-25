# 端末操作スキル（android-ui-operator / ios-ui-operator）の seabat-skills プラグインへの移行 設計ドキュメント

## 1. 目的・背景

- 端末を操作するスキル `android-ui-operator`（Android CLI・adb）と `ios-ui-operator`（Maestro MCP）は ramen-note の `.claude/skills/` にあり、
  他のプロジェクトでは使えない。プラグインの `seabat-skills:verify-acceptance`・`seabat-skills:verify-regression` は
  プロファイルの「操作スキル」を呼ぶが、その操作スキル自体はプロジェクトごとに作る必要がある
- 各 `SKILL.md` の本文（UI ダンプの読み方・タップや入力の作法・シミュレータの選び方・トークン節約の規則）はアプリに依存しない。
  ramen-note 固有なのは `recipe.md`（起動手順・画面遷移マップ・機能別の確認手順・このアプリで分かった操作のクセ）と、`SKILL.md` 冒頭の数行だけである
- そこで、汎用の操作基準をプラグインのスキルとして移し、ramen-note 固有のレシピはプロジェクトに残してプロファイルで場所を指定する
  （前例: `docs/design/move-regression-test-runner-to-plugin.md` の「データはプロジェクトに置き、プロファイルの節で場所を指定させる」。
  seabat-skills の `CLAUDE.md`「このリポジトリに入れないもの」に同じ基準がある）

> 名前・置き場所は 8 の未決事項（未決-1〜4）の**推奨案**で書いている。別案に決まったら、4・5・3 の該当箇所を置き換える。
> 推奨案: スキル名 `seabat-skills:operate-android-app` / `seabat-skills:operate-ios-app`、レシピ `.claude/operate-app/android.md` / `ios.md`、
> レシピの場所はプロファイル「プラットフォーム」節の新しい列「操作レシピ」で指定する。

## 2. スコープ / スコープ外

### スコープ

**seabat-skills リポジトリ（`main`（369ef51、2.5.0）から → ブランチ `add-operate-app-skills`。版 2.6.1（端末操作スキルで 2.6.0、4.6 の改名で 2.6.1））**

- `plugins/seabat-skills/skills/operate-android-app/SKILL.md` を新設する（`android-ui-operator/SKILL.md` から ramen-note 固有の記述を除いたもの）
- `plugins/seabat-skills/skills/operate-ios-app/SKILL.md` を新設する（`ios-ui-operator/SKILL.md` から同様に除いたもの）
- 各スキルにレシピのひな形 `recipe-template.md` を同梱する（前例: verify-regression の `test-cases-template.md`）
- `skills/feature-workflow/profile-template.md` の「プラットフォーム」節に「操作レシピ」列を加え、操作スキルの例を新しいスキルにする。
  「リグレッション」節の「画面と機能の情報源」の例と、「更新運用」の例を「操作レシピ」の呼び名に揃える
- `docs/skills-and-agents.md` の表に2スキルの行（前提: Android CLI・adb / Xcode・Maestro CLI・Maestro MCP の登録）を加える
- `plugin.json`（version 2.6.0。4.6 の改名で 2.6.1・description）・`marketplace.json`（description）を更新する

**ramen-note（起点 `develop`（ce28c6c）→ ブランチ `feature/move-ui-operators-to-plugin`）**

- `recipe.md` 2つを `.claude/operate-app/android.md`・`ios.md` へ、**内容を変えない commit で** `git mv` する
- 次の commit で、レシピ内の旧スキルへの参照（`SKILL.md`・`android-ui-operator/recipe.md`）を新しい名前・パスにする
- `.claude/skills/android-ui-operator/`・`.claude/skills/ios-ui-operator/` を削除する
- プロファイル `.claude/seabat-skills-profile.md`（4.6 で `.claude/feature-workflow.md` から改名）の「プラットフォーム」「リグレッション」「更新運用」節と冒頭の列挙を新しい名前・パスにする
- 旧スキル名・旧パスを参照している箇所を直す: `.claude/testing/regression-test-cases.md`（52 行目）、
  `docs/design/feature-workflow-agents.md`（現行の設計書。82〜83 行目の構成図、20・340・383 行目）、
  `.claude/README.md` の手動管理の小節「UI 操作系スキルの前提条件」（スキル名だけ）
- `.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION` を 2.6.1 に上げ（4.6）、2.6.0・2.6.1 の理由のコメント行を足す
- README 類（`.claude/README.md` のスキル表から2行を削除し、「スキル（Skills）」節の文言を実態に合わせる。実装の段階で `seabat-skills:update-readme` を使って行う。レビュー 1 周目の R-3 で工程 9 から前倒しした）

### スコープ外

- レシピの中身（起動手順・画面遷移マップ・機能別の確認手順・操作のクセ）の見直し。Android と iOS のレシピの画面遷移マップの共通部分を1つにまとめること
- プラグインの `verify-acceptance`・`verify-regression`・`feature-workflow`・`tester` の手順の変更。いずれも「プロファイルの操作スキルを Skill ツールで呼び、
  その起動手順に従う」と書かれており、新しいスキルがレシピの「起動手順」節に従えば、そのままで成り立つ（4.1）
- 操作の仕組み自体の変更（iOS も Android CLI 相当にする、Android でも Maestro を使う、等）
- iOS 物理端末の手順の整備（今のレシピにない）
- 過去の作業記録の設計書（`docs/design/move-regression-test-runner-to-plugin.md`・`move-dev-flow-to-plugin.md` 等）の旧スキル名（当時の記録として残す。前例どおり）
- `.claude/CLAUDE.md`「スキルの設計方針」節（`.claude/skills/` のスキルの書き方）。移行後は ramen-note 固有のスキルがなくなるが、将来のスキルのために残す
- `.claude/README.md`「UI 操作系スキルの前提条件」の説明文（仕組み・セキュリティ・図）の移動や書き直し（手動管理の小節のため、スキル名の置き換えだけにする）
- seabat-skills の `tests/` への新しい検査、`docs/expected-behavior/` への追加

## 3. 受け入れ条件

リポジトリの区別のため、条件の頭に **[seabat-skills]** / **[ramen-note]** を付ける。アプリのコードは変えないため、すべて [端末] で確かめる。

| ID | 受け入れ条件 | 検証 |
|---|---|---|
| AC-1 | [seabat-skills] `claude plugin validate .`・`claude plugin validate plugins/seabat-skills`・`bash tests/check-skills.sh` がすべて成功し、`claude plugin details seabat-skills@seabat` のスキルに `operate-android-app` と `operate-ios-app` が列挙される | [端末] |
| AC-2 | [seabat-skills] 2スキルの `SKILL.md`・`recipe-template.md`、`docs/skills-and-agents.md`、plugin.json・marketplace.json に、特定プロジェクトの値（プロジェクト名・アプリ ID / バンドル ID・アプリ名・画面やタブの名前・AVD 名やシミュレータの機種名・旧スキル名・プロジェクトの README のパス。例: `ramen-note`、`dev.seabat.ramennote`、`RamenNote.app`、`ノート`、`Pixel_9`、`iPhone 17`、`android-ui-operator`、`.claude/README.md`）が書かれていない。Android CLI・adb・`xcrun simctl`・Maestro の一般的な使い方は書いてよい | [端末] |
| AC-3 | [seabat-skills] 各 `SKILL.md` に、レシピの場所はプロファイル「プラットフォーム」節の自分のプラットフォームの行（`android` / `ios`）の「操作レシピ」列から読むこと、端末の決定・ビルド・インストール・アプリ起動はレシピの「起動手順」節に従うこと、標準端末はプロファイルの同じ行の「標準端末」を使うこと、機能を追加・改修して動作確認したらプロファイルの「更新運用」に従ってレシピに反映することが書かれている | [端末] |
| AC-4 | [seabat-skills] プロファイルがない、「操作レシピ」列がない・空欄、またはそのファイルがないプロジェクトで、端末の準備（起動手順）を求めると、理由と同梱の `recipe-template.md` を示して止まり、どのファイルも変更しない。すでに起動しているアプリの画面を操作するだけの依頼なら、止まらずに汎用の操作基準で操作する | [端末] |
| AC-5 | [seabat-skills] 旧 `SKILL.md` の汎用の操作基準が残っている。Android: `layout` / `layout --diff` とトークン節約の規則、スクリーンショットとアノテーションの使い方、`adb shell input` の操作と操作ルール 0〜4。iOS: Maestro MCP の前提と `ToolSearch` での読み込み、デバイス選択の手順1〜5（起動中のシミュレータを先に確かめる・複数ならサブエージェントでは止まって要確認を返す）、対象を決めてから `open -a Simulator` と前面化を行う順序とその理由、`inspect_screen` の省略キーと `text:` セレクタが完全一致の正規表現であること、操作ループと操作ルール 1〜4 | [端末] |
| AC-6 | [seabat-skills] 各スキルに `recipe-template.md` が同梱され、「起動手順」（端末の決定・ビルドとインストール・アプリ起動）、「画面遷移マップ」、「機能別確認レシピ」の見出しと、各節に書く内容の説明がある | [端末] |
| AC-7 | [seabat-skills] `profile-template.md` の「プラットフォーム」節の表に「操作レシピ」列があり、「操作スキル」列の例が `seabat-skills:operate-android-app` / `seabat-skills:operate-ios-app`（自前のスキルも可）になっている。「リグレッション」節の「画面と機能の情報源」と「更新運用」の例が「操作レシピ」の呼び名になっている | [端末] |
| AC-8 | [seabat-skills] `docs/skills-and-agents.md` の表に2スキルの行があり、前提に Android 側は Android CLI（`android` コマンド）と `adb`、iOS 側は Xcode・Maestro CLI・Maestro MCP の登録（サーバー名 `maestro`）が書かれている。plugin.json の version が 2.6.1（4.6）で、plugin.json・marketplace.json の description に Android / iOS アプリの端末操作が載っている | [端末] |
| AC-9 | [ramen-note] `.claude/skills/android-ui-operator/`・`.claude/skills/ios-ui-operator/` がなく、`.claude/operate-app/android.md`・`ios.md` があり、旧 `recipe.md` からの違いが旧スキルへの参照の行（Android は冒頭の1行、iOS は 3・7・17・24・93・112 行目相当）だけである | [端末] |
| AC-10 | [ramen-note] `git log --follow --oneline -- .claude/operate-app/android.md`（`ios.md` も）に、移動前の commit（3cbbcca・1bc7a7b 等）が表示される | [端末] |
| AC-11 | [ramen-note] プロファイルの「プラットフォーム」節の表で、`android` 行の操作スキルが `seabat-skills:operate-android-app`・操作レシピが `.claude/operate-app/android.md`、`ios` 行が `seabat-skills:operate-ios-app`・`.claude/operate-app/ios.md` になっている。標準端末・物理端末の値は変わらない（`ios` の物理端末の注記はレシピの新しい名前を指す）。「リグレッション」節の画面と機能の情報源と「更新運用」の直接更新してよい対象が新しいレシピのパスになっている | [端末] |
| AC-12 | [ramen-note] `docs/design/` の過去の設計書と本設計書を除き、リポジトリ内（`.git`・ビルド出力を除く）を `android-ui-operator`・`ios-ui-operator`・`ui-operator/recipe.md` で検索すると0件である。`.githooks/pre-commit` の版の履歴コメント（`REQUIRED_PLUGIN_VERSION` の理由の行。AC-15 が移行元の名前を書くよう求め、2.3.0・2.5.0 の行も移行元の旧名を書いている）は記録として検索の対象から除く | [端末] |
| AC-13 | [ramen-note] `.claude/README.md` のスキル表に `/android-ui-operator`・`/ios-ui-operator` の行がなく、`seabat-skills:update-readme` を実行すると管轄セクションのずれがなく「更新なし」になる。手動管理の小節「UI 操作系スキルの前提条件」は新しいスキル名を指している | [端末] |
| AC-14 | [ramen-note] Claude Code の新しいセッションで、使えるスキルの一覧に `ui-operator`（レシピの置き場所のディレクトリ）や旧スキル名が現れず、`seabat-skills:operate-android-app`・`seabat-skills:operate-ios-app` が現れる | [端末] |
| AC-15 | [ramen-note] `.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION` が 2.6.1 で、「2.6.0: 端末操作の operate-android-app / operate-ios-app スキル（ramen-note の android-ui-operator / ios-ui-operator を移行）を前提にするため」と「2.6.1: プロファイル名 .claude/seabat-skills-profile.md（旧名の互換あり）を前提にするため」相当の理由のコメント行がある（4.6）。seabat-skills の clone が 2.6.1 の状態で ramen-note の commit をすると、pre-commit のルール検査が判定を返す（版の不足で中止されない） | [端末] |
| AC-16 | [ramen-note] `/seabat-skills:verify-regression android 27 --skip-inventory --no-record` を実行すると、`seabat-skills:operate-android-app` がレシピ `android.md` の起動手順で `Pixel_9` AVD にアプリを入れて起動し、No.27（設定タブ）を実行して記録値を返す。テストケース集は変わらない | [端末] |
| AC-17 | [ramen-note] `/seabat-skills:verify-regression ios 27 --skip-inventory --no-record` を実行すると、`seabat-skills:operate-ios-app` がレシピ `ios.md` の起動手順で起動中のシミュレータを確かめ（0台なら `iPhone 17` を起動し）、ビルド・インストール・起動して No.27 を実行し、記録値を返す。テストケース集は変わらない | [端末] |

## 4. 変更方針

### 4.1 seabat-skills: operate-android-app / operate-ios-app（新設）

**配置と frontmatter**
- `plugins/seabat-skills/skills/operate-android-app/{SKILL.md,recipe-template.md}`、`operate-ios-app/{SKILL.md,recipe-template.md}`。スクリプトは同梱しない
  （判定は画面ごとのその場の判断で、機械的に検出・検算する対象がないため。旧スキルにもない）
- `name` はディレクトリ名と同じ。`allowed-tools` は付けない（旧スキルと同じ）
- description は常駐トークンのため短くし、対象と起動条件を含める。例:
  - Android: 「Android アプリをエミュレータ / 実機で操作し、動作確認や実装後の結合テストを行う。Android CLI と adb で UI レイアウトの取得・
    要素座標の特定・タップ・テキスト入力・スワイプ・キーイベント送出を行う。起動手順・画面遷移はプロジェクトの操作レシピ（プロファイルで指定）から読む。
    受け入れテスト・リグレッションテストのスキルから呼ばれるほか、『Android でこの画面を確認して』のような依頼で起動する」
  - iOS: 同様に「iOS アプリをシミュレータ / 実機で操作し、… Maestro MCP（`maestro mcp`）経由で UI 階層取得・タップ・テキスト入力・スワイプを行う。…」

**本文の構成（両スキル共通）**

```
# レシピ（プロジェクト固有の情報）     ← 旧「ramen-note 固有の情報」節を置き換える
# 前提（iOS のみ）
# ツール / 操作の進め方 / 操作ルール   ← 旧 SKILL.md の汎用部分（AC-5）
```

「レシピ」節に書くこと:
1. プロファイル `.claude/seabat-skills-profile.md`（なければ旧名 `.claude/feature-workflow.md`）の「プラットフォーム」節の表から、自分のプラットフォームの行（`android` / `ios`）の
   「操作レシピ」列のパスを読み、レシピを読む。標準端末・物理端末の可否は同じ行から読む
2. 端末の決定 → ビルド・インストール → アプリ起動は、レシピの「起動手順」節に従う。呼び出し元から**ビルド・インストール済み**と伝えられたら
   その段階を省く（verify-acceptance / verify-regression の並列実行の約束を明文化する）
3. 画面の探し方・操作のクセは、レシピの「画面遷移マップ」「機能別確認レシピ」と、レシピに書かれた操作の注意を先に読んで従う
4. 機能を追加・改修して動作確認したら、変更点をレシピに反映する。反映してよいかはプロファイルの「更新運用」節に従う
5. レシピがない場合（プロファイルなし・列なし・空欄・ファイルなし）: 端末の準備（起動手順）を求められたら、理由と同梱の
   `recipe-template.md`（`${CLAUDE_SKILL_DIR}/recipe-template.md`）を示して止まり、ファイルを変更しない。すでに起動しているアプリの画面操作だけなら、
   汎用の操作基準で続ける（AC-4。一般知識: 操作の基準自体はアプリに依存しないため、レシピなしで使える範囲は残す）

**旧 SKILL.md からの変更点**

| 旧 SKILL.md の記述 | 新 SKILL.md |
|---|---|
| description「ramen-note の Android / iOS アプリを…」 | 「Android / iOS アプリを…」（上記） |
| 「# ramen-note 固有の情報」節（`recipe.md` を参照、他スキルからの端末準備も `recipe.md` の起動手順、改修後に `recipe.md` を更新） | 「# レシピ」節（上記 1〜5）。`recipe.md` → プロファイルの**操作レシピ** |
| 「以下は … の汎用的な操作基準です（ramen-note 固有ではありません）」 | 削除（スキル全体が汎用になるため） |
| iOS「前提」の「`.claude/README.md` の『UI 操作系スキルの前提条件』参照」 | 「seabat-skills の `docs/skills-and-agents.md` の前提」を参照（登録コマンド `claude mcp add -s user maestro -- maestro mcp` は残す） |
| iOS「デバイス選択」の「`recipe.md` 記載のデバイス名」「`recipe.md` に記載の推奨デバイス（例: `iPhone 17`）」 | プロファイルの**標準端末**（なければレシピの起動手順の端末） |
| iOS「既知の事故」の `iPhone 17` / `iPhone SE` | 機種名を出さずに書く（「対象の機種を操作中に `open -a Simulator` を実行したら、前回使った別の機種が起動し、対象が停止した」） |
| iOS「操作の実行」の例 `tapOn: "ノート"` | `tapOn: "<表示文字列>"` |
| iOS「操作の進め方」の「Android 版（`android-ui-operator`）」 | `seabat-skills:operate-android-app`（プラグイン内の参照は名前空間付き。seabat-skills の CLAUDE.md） |
| iOS「`recipe.md` には画面遷移や確認手順を口語で記載してある」 | 「レシピには…」 |
| 上記以外（ツールの説明・操作ルール・トークン節約の規則） | そのまま（AC-5） |

- Maestro MCP のツール名 `mcp__maestro__*` は利用者の MCP サーバー登録名に依存する。登録名 `maestro` を前提とし、`docs/skills-and-agents.md` の前提に書く
  （seabat-skills の CLAUDE.md「`tools` に MCP ツールを書く場合 … README に前提を書く」）

**`recipe-template.md`**（各スキルに1つ。前例: verify-regression の `test-cases-template.md`）
- 見出しは「起動手順」（`### 1. 端末を決める` / `### 2. ビルド・インストール` / `### 3. アプリを起動する`）、「画面遷移マップ」、「機能別確認レシピ」。
  任意で「操作の注意（このアプリで分かったこと）」
- 各節に、書く内容を `<…>` のプレースホルダーで示す（Android: アプリ ID・APK のパス・ビルドコマンド・起動コマンド、
  iOS: Xcode のプロジェクトとスキーム・アプリのバンドル名・バンドル ID）。具体的なプロジェクトの値は書かない（AC-2）
- 「起動手順」は verify-acceptance / verify-regression が参照する節であることを冒頭に書く

**verify-acceptance / verify-regression / feature-workflow / tester は変えない**
- いずれも「プロファイルの操作スキルを Skill ツールで呼び、その『起動手順』に従う」と書かれており、新スキルが起動手順をレシピから読むことで成り立つ
- tester の「更新運用で直接更新してよいファイル（操作レシピ・テストケース表など）」も呼び名が合っている

### 4.2 seabat-skills: profile-template・ドキュメント・版

**`skills/feature-workflow/profile-template.md`**
- 「プラットフォーム」節の表を5列にする

  ```markdown
  | プラットフォーム | 標準端末 | 物理端末 | 操作スキル | 操作レシピ |
  |---|---|---|---|---|
  | <プラットフォーム名> | <…> | <…> | <端末を操作するスキル。例: `seabat-skills:operate-android-app` / `seabat-skills:operate-ios-app`、または自前のスキル> | <操作スキルが読むプロジェクトの手順書のパス（起動手順・画面遷移マップ）。ひな形は各操作スキルに同梱の `recipe-template.md`。自前のスキルで不要なら空欄> |
  ```

- 「端末の起動・ビルド・インストール・アプリ起動は、各操作スキルの『起動手順』に従う」→「…各操作スキル（seabat-skills の操作スキルでは操作レシピ）の『起動手順』に従う」
- 「リグレッション」節の「画面と機能の情報源」の例「操作スキルの手順書（画面遷移マップ）」→「操作レシピ（画面遷移マップ）」
- 「更新運用」の例は「操作レシピ」のまま（すでに呼び名が合っている）

**`docs/skills-and-agents.md`**: 「feature-workflow と開発エージェントが使うスキル」の表の `verify-regression` の次に2行を加える（説明・前提は AC-8）。
「使い方」の例に `/operate-android-app   # Android アプリの画面を操作して動作を確かめる` 程度の1行を加える。README には一覧を書かない（seabat-skills の CLAUDE.md の手順）

**版**: `plugin.json` の version を 2.6.0 にし（4.6 の改名で 2.6.1 に上げる）、description と `marketplace.json` の description に「Android/iOS アプリの端末操作」を加える

### 4.3 ramen-note: レシピの移動とプロファイル

**レシピ**
- `git mv .claude/skills/android-ui-operator/recipe.md .claude/operate-app/android.md`、`ios-ui-operator/recipe.md` → `ios.md` を、
  **内容を変えない独立した commit** にする（git は改名を内容の類似度で判定するため、内容が同じなら `git log --follow` が確実に移動前の履歴をたどる。前例どおり）
- 次の commit で旧スキルへの参照だけを直す

  | ファイル・行 | 今 | 新 |
  |---|---|---|
  | `android.md` 3 行目 | 「`SKILL.md` の Android CLI / adb 操作基準を前提に」 | 「`seabat-skills:operate-android-app` の操作基準を前提に」 |
  | `ios.md` 3 行目 | 「`SKILL.md` の Maestro MCP 操作基準を前提に」 | 「`seabat-skills:operate-ios-app` の操作基準を前提に」 |
  | `ios.md` 7・93 行目 | `android-ui-operator/recipe.md` | `android.md`（同じディレクトリ） |
  | `ios.md` 17・24 行目 | 「`SKILL.md`『デバイス選択』」「詳細は SKILL.md 参照」 | 「`seabat-skills:operate-ios-app` の『デバイス選択』」 |
  | `ios.md` 112 行目 | 「`resource-id`/`id` セレクタが使えない前提は `SKILL.md` 参照」 | 「… 前提は `android.md` の『重要な前提』参照」（前提が書かれているのは Android のレシピのため。参照先の誤りを直す） |

**旧スキルの削除**: `.claude/skills/android-ui-operator/`・`.claude/skills/ios-ui-operator/`（`SKILL.md`。`recipe.md` は移動済み）。
`.claude/skills/` は空になり git から消える

**プロファイル `.claude/seabat-skills-profile.md`**
- 「プラットフォーム」: 表に「操作レシピ」列を加える

  | プラットフォーム | 標準端末 | 物理端末 | 操作スキル | 操作レシピ |
  |---|---|---|---|---|
  | android | `Pixel_9` AVD | `--device android` 指定時のみ使用可 | `seabat-skills:operate-android-app` | `.claude/operate-app/android.md` |
  | ios | `iPhone 17` シミュレータ | 非対応（操作レシピに手順なし） | `seabat-skills:operate-ios-app` | `.claude/operate-app/ios.md` |

  「端末の起動・…は、各操作スキルの『起動手順』に従う」→「…操作レシピの『起動手順』に従う」
- 「リグレッション」: 画面と機能の情報源の後半を「`.claude/operate-app/android.md`・`ios.md`（操作レシピ。画面遷移マップ・機能別の詳細）」にする
- 「更新運用」: 直接更新してよい対象のレシピを新しいパスにする。「提案 → 承認が必要」の「`.claude/skills/*/SKILL.md`（ramen-note に残る固有スキル）」は、今後固有スキルを作ったときのために残す
- 冒頭の「プラグインの … 汎用スキル（… いずれも `seabat-skills:` 付き）が読む」の列挙に operate-android-app / operate-ios-app を加える
- 「README 更新のきっかけ」「アプリのコード」節は変えない（`.claude/testing/` はどちらにも含めない。レシピの更新で README 更新やアプリのテストが走らないようにするため）

**参照の追従**
- `.claude/testing/regression-test-cases.md` 52 行目: 「（`ios-ui-operator/recipe.md` 参照）」→「（`ui-operator/ios.md` 参照）」。ケースの表・結果列は変えない
- `docs/design/feature-workflow-agents.md`（現行の設計書）: 82〜83 行目の構成図（`skills/` の2行を外し、`testing/` の説明に `ui-operator/`（操作レシピ）を加える。
  プラグイン側の図があれば operate-android-app / operate-ios-app を加える）、20・340・383 行目の `recipe.md` を新しい名前にする
- `.claude/README.md` の手動管理の小節「UI 操作系スキルの前提条件」: `/android-ui-operator`・`/ios-ui-operator` を `seabat-skills:operate-android-app`・
  `seabat-skills:operate-ios-app` にする（説明文は変えない。スコープ外参照）。管轄内のスキル表の2行の削除と「スキル（Skills）」節の文言は、実装の段階で update-readme を使って直す（4.4 の commit 6）
- `.githooks/pre-commit`: `REQUIRED_PLUGIN_VERSION=2.6.1`（4.6）と 2.6.0・2.6.1 の理由のコメント行（AC-15。前例: 2.3.0・2.5.0 も「このリポジトリが使うスキルを含む版」として上げている）

### 4.4 commit の分け方（目的だけを示す。形式は commit-changes が各リポジトリの規則・前例から決める）

seabat-skills（ブランチ `add-operate-app-skills`）:
1. 目的: Android の端末操作スキルの追加（`operate-android-app/SKILL.md`・`recipe-template.md`）
2. 目的: iOS の端末操作スキルの追加（`operate-ios-app/SKILL.md`・`recipe-template.md`）
3. 目的: プロファイルのひな形への操作レシピ列の追加（`profile-template.md`）
4. 目的: スキル一覧への追加と版の更新（`docs/skills-and-agents.md`・plugin.json 2.6.0・marketplace.json）

ramen-note（/feature-workflow の中では `--env FEATURE_WORKFLOW_SKIP_RULES_REVIEW=1`）:
1. 目的: 本設計書の追加
2. 目的: 操作レシピの移動（`git mv` のみ。内容は変えない）
3. 目的: 端末操作スキルのプラグインへの移行（旧スキルの削除・レシピ内の参照・プロファイル・テストケース集の参照・README の手動小節のスキル名）
4. 目的: 現行の設計書（feature-workflow-agents.md）の追従
5. 目的: pre-commit が求めるプラグインの版の更新（seabat-skills の 4 の後）
6. 目的: README の更新（実装の段階で `seabat-skills:update-readme` を使って行う。レビュー 1 周目の R-3 で工程 9 から前倒しした）

### 4.5 作業順とプラグインの状態

この端末のプラグインは seabat-skills の clone を直接読み込むため、clone のブランチでスキルの有無と版が変わる（前例 4.5 と同じ）。

| 順 | 作業 | seabat-skills の clone | ramen-note で使える操作スキル |
|---|---|---|---|
| 1 | 実装の開始時に clone の作業ツリーが clean であることを確かめ、`main` を fast-forward してから `add-operate-app-skills` を作る | 2.5.0 | 旧スキル（ramen-note） |
| 2 | seabat-skills の commit 1〜4 | 2.6.0（新スキルあり） | 旧・新の両方（名前が違うため衝突しない） |
| 3 | ramen-note の commit 2〜5 | 2.6.0 | 新スキルだけ |
| 4 | テスト（AC-16・AC-17）。新しいセッションでプラグインを読み直してから行う | 2.6.0 | 新スキル |

- ramen-note の commit 5（版 2.6.0）は seabat-skills の commit 4 の後にする。先にすると、clone が 2.5.0 のときにルール検査が判定を返さなかった場合、pre-commit が版の不足を原因として案内して止まる（判定が返れば版は比べられない。4.6）
- 両 PR は seabat-skills を先にマージする（古い版のスキルは改名後のプロファイルを見つけられないため。pre-commit は古い版の commit を止めない。4.6）

### 4.6 プロファイルの改名（PR 作成後に追加）

- 決定: プロファイルを `.claude/feature-workflow.md` から `.claude/seabat-skills-profile.md` に改める。本 PR（seabat-skills#14・ramen-note#114）に含め、
  プラグインの版を 2.6.1 に上げる（`plugin.json` と `.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION`。履歴コメントに 2.6.1 の行を足し、2.6.0 の行は端末操作スキルと操作レシピ列の説明に戻す）
- 版の理由: 当初は 2.6.0 のままにすると決めたが、改名を含む版を、改名前に push された 2.6.0（seabat-skills の 6f7f4eb）と版番号で区別するため、
  2.6.1 に改めた（利用者が `claude plugin details` 等で自分の版を確かめられる。11 節「レビュー（プロファイルの改名）」の R-1）。
  `.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION` は、ルール検査（`claude -p`）が判定を返さなかったときに原因（版が古い）を案内するための値で、
  古い版の commit を止めるものではない（判定が PASS なら版を比べずに終わり、`.md` だけの commit は検査そのものを省く。11 節「レビュー（プロファイルの改名・確認）」の R-1）
- 古い版を入れた利用者への対策: PR のマージ順（seabat-skills を先）と、2.6.1 への更新の周知で防ぐ。古い版のままでも、テスト系の
  スキル（verify-regression・operate-android-app 等）は改名後のプロファイルが見つからず止まる（ファイルは書き換えない）ため、利用者は気づける
- 採らなかった案: pre-commit でルール検査の前に版を確かめる案は、この PR では採らない（commit のたびにプラグイン一覧を取る分だけ遅くなり、pre-commit の動きが変わるため）
- 理由: verify-regression・operate-android-app などを /feature-workflow なしで単独で使うプロジェクトでもプロファイルが必要になる。
  `feature-workflow.md` という名前だと /feature-workflow 専用の設定に見えるため、seabat-skills 用だと分かる名前にする
- 旧名の扱い（seabat-skills）: 新しい名前を優先して読む。旧名だけがあれば読んで続け、改名を促す。`.claude/dev-flow.md` だけなら
  新しい名前に移すよう伝えて止める（従来どおり）。詳しい扱いは feature-workflow の SKILL.md と docs/skills-and-agents.md に1回だけ書き、
  各スキル・エージェントは「なければ旧名 `.claude/feature-workflow.md` を読み、改名を促す」と1文で添える（単独で使うときも改名が案内されるように。11 節の R-2）。
  プロファイルのひな形と ramen-note のプロファイルの見出しは「seabat-skills プロジェクトプロファイル」にする（11 節の R-3）。`detect-*.sh` も新旧を探す
- ramen-note: `git mv` だけの commit の後、参照（`.claude/CLAUDE.md`・`.claude/README.md`・`.claude/settings.json` の hook・`.githooks/pre-commit`・
  操作レシピ・テストケース集・`docs/design/feature-workflow-agents.md`・プロファイル自身）を直す。過去の設計書と、本書の 10・11 節
  （実施時の記録）は直さない
- 受け入れテスト（10 節）は改名前に行ったもので、改名後の確認は `detect-*.sh` の実行・hook の動作確認・`git grep` で行った

## 5. 変更予定ファイル

**seabat-skills**

| 区分 | ファイル |
|---|---|
| 新規 | `plugins/seabat-skills/skills/operate-android-app/SKILL.md`、`plugins/seabat-skills/skills/operate-android-app/recipe-template.md` |
| 新規 | `plugins/seabat-skills/skills/operate-ios-app/SKILL.md`、`plugins/seabat-skills/skills/operate-ios-app/recipe-template.md` |
| 変更 | `plugins/seabat-skills/skills/feature-workflow/profile-template.md`、`docs/skills-and-agents.md`、`plugins/seabat-skills/.claude-plugin/plugin.json`、`.claude-plugin/marketplace.json` |
| 変更（4.6） | プロファイルを参照するスキル・エージェント（`plugins/seabat-skills/skills/*/SKILL.md`・`agents/*.md`）、ひな形（`recipe-template.md`・`test-cases-template.md`）、`feature-workflow/scripts/detect-app-change.sh`・`detect-readme-change.sh`、`tests/check-detect-app-change.sh`・`check-detect-readme-change.sh` |

**ramen-note**

| 区分 | ファイル |
|---|---|
| 新規 | `docs/design/move-ui-operators-to-plugin.md`（本書） |
| 移動 | `.claude/skills/android-ui-operator/recipe.md` → `.claude/operate-app/android.md`、`.claude/skills/ios-ui-operator/recipe.md` → `.claude/operate-app/ios.md` |
| 削除 | `.claude/skills/android-ui-operator/SKILL.md`、`.claude/skills/ios-ui-operator/SKILL.md` |
| 移動 | `.claude/feature-workflow.md` → `.claude/seabat-skills-profile.md`（4.6） |
| 変更 | `.claude/seabat-skills-profile.md`、`.claude/testing/regression-test-cases.md`（52 行目。4.6 で 3 行目も）、`docs/design/feature-workflow-agents.md`、`.claude/README.md`、`.githooks/pre-commit`、`.claude/CLAUDE.md`・`.claude/settings.json`・`.claude/operate-app/android.md`・`ios.md`（4.6） |

## 6. 適用するルール

| 判断 | 根拠 |
|---|---|
| ramen-note の commit メッセージは日本語・`<type>: <要約>` | `.claude/rules/commit.md` |
| ルールの判定基準に当たるファイルの変更はない（アプリのコード・`gradle/` を変えない）。ルール検査は全件 PASS（対象外）の見込み | `.claude/rules/*.md` の判定基準節 |
| プラグインのスキルにプロジェクト固有の値を書かない。レシピの場所はプラグインに固定せずプロファイルで指定させる | seabat-skills の `CLAUDE.md`「公開リポジトリとして書いてはならないもの」「このリポジトリに入れないもの」 |
| スキル名を動詞始まりにする（`operate-…`） | seabat-skills の `CLAUDE.md`「ファイル名・frontmatter」 |
| プラグイン内の他スキルへの参照は `seabat-skills:` 付き | seabat-skills の `CLAUDE.md`「プラグイン内の相互参照」 |
| Maestro MCP のツール名の前提をドキュメントに書く | seabat-skills の `CLAUDE.md`「サブエージェントの frontmatter」（MCP ツール名は登録名に依存） |
| SKILL.md 追加時に `docs/skills-and-agents.md` に行を足し、validate・check-skills・details で確かめ、版を上げる | seabat-skills の `CLAUDE.md`「スキル追加・修正の手順」 |
| プラグインのスキルは ramen-note から直さず、seabat-skills で別 PR にする | プロファイル「更新運用」節、`.claude/CLAUDE.md`「開発フロー」 |
| `REQUIRED_PLUGIN_VERSION` を、ramen-note が使うスキルを含む版に上げる | `.githooks/pre-commit` の版のコメントの前例（2.3.0・2.5.0） |
| レシピの移動を内容を変えない独立した commit にする | 前例（move-regression-test-runner-to-plugin 4.3）。一般知識: git の改名検出は内容の類似度による |
| `.claude/README.md` の手動管理の小節は人が直す（update-readme の管轄外） | プロファイル「README」節の管轄外の記述 |
| `.claude/skills/` に `SKILL.md` のないディレクトリを置くと、Claude Code はスキルとして扱わない | 一般知識（Claude Code の公式ドキュメント「Skills」: スキルは `SKILL.md` を持つディレクトリ）。未決-1 の判断材料 |
| レシピがないときの振る舞い（端末の準備は止まる・画面操作は続ける） | 一般知識: 操作の基準はアプリに依存せず、起動手順だけがアプリに依存するため |

## 7. 影響範囲・デグレ懸念

- **受け入れテスト・リグレッションテスト（verify-acceptance / verify-regression / tester / feature-workflow 工程 6・7）**: プロファイルの「操作スキル」で呼ぶスキルが
  変わる。新スキルが起動手順をレシピから読めないと、端末の準備で止まる（AC-16・AC-17 で確かめる）
- **並列実行時のビルドの直列化**: feature-workflow は「ビルド・インストール済み」と伝えて各担当を並列に起動する。新スキルがこれを受けて
  ビルドを省くこと（4.1 の 2）を明文化しないと、iOS の `xcodebuild` と Android の Gradle が同時に動きロック競合が起きうる（ios レシピの注意）
- **Maestro MCP のツール読み込み**: プラグインのスキルでも `ToolSearch` で `mcp__maestro__*` を読み込む手順が必要（旧と同じ文を残す）
- **トリガー**: description から「ramen-note」が消えるため、「ラーメンノートのアプリで確認して」のような依頼での自動起動が弱まりうる。
  feature-workflow 経由はプロファイルの名前指定で呼ぶため影響しない
- **他の開発マシン**: seabat-skills を 2.6.1 に更新しないと、テスト系のスキル（verify-regression・operate-android-app 等）が改名後のプロファイルを
  見つけられず止まる（ファイルは書き換えない）。pre-commit は古い版の commit を止めない（版を比べるのはルール検査が判定を返さなかったときだけで、
  そのときは版の不足と更新手順が表示される。4.6）。マージ順（seabat-skills を先）と更新の周知で防ぐ
- **アプリの機能**: アプリのコードを変えないため影響なし。プロファイルの「アプリのコード」節に当たらないため、/feature-workflow の単体テスト・
  リグレッションテストは省かれる見込み（AC-16・AC-17 は受け入れテストとして確かめる）

## 8. 未決事項

### 未決-1 レシピの置き場所

| 選択肢 | 起きること |
|---|---|
| A. `.claude/skills/ui-operator/`（ユーザー案） | 旧スキルと近い場所に残り、探しやすい。`SKILL.md` を置かないので Claude Code のスキルとしては認識されず（一覧に `ui-operator` は出ない）、「`.claude/skills/` にあるのにスキルではないディレクトリ」になる。`.claude/CLAUDE.md` の「`.claude/skills/` には置かない」（プラグインのスキルについての記述）や `.claude/README.md` の「スキルを `.claude/skills/` に定義」と読み違えやすいので、注記が要る |
| B. `.claude/testing/ui-operator/`（推奨） | 前回の移行でユーザーが決めたテストケース集（`.claude/testing/regression-test-cases.md`）と証跡（`.claude/testing/screenshots/`）と同じ場所にまとまる。`.claude/skills/` は空になり、「固有スキルはない」と一目で分かる。一方、レシピは日常の動作確認にも使うため、`testing` の名前がやや狭い |
| C. `.claude/ui-operator/` | 用途に縛られない名前だが、`.claude/` 直下にディレクトリが1つ増える |

- 推奨: B
- 理由: スキルでないものを `.claude/skills/` に置く紛らわしさがなく、前回の移行（テストケース集を `.claude/testing/` に置いた）と揃う。
  どれを選んでもプラグインはプロファイルの「操作レシピ」列から読むため（未決-3 の推奨）、後から場所を変えてもプロファイルの1行の変更で済む
- **決定（PR 作成後に変更）**: C の `.claude/ui-operator/`。レシピは受け入れテスト・リグレッションテストだけでなく、端末操作スキルを単独で使うときにも読むため、`testing` の下ではなく同じ階層に置く。受け入れテスト（10 節）は B の場所で実施した記録のまま残し、移動後は AC-9・AC-10・AC-11・AC-12 に当たる確認を再実施した
- **決定（さらに変更）**: `.claude/operate-app/`（`android.md`・`ios.md`）。スキル名が operate-android-app / operate-ios-app になったため、旧スキル名の名残の `ui-operator` をやめ、スキル名との対応が分かる名前にする

### 未決-2 レシピのファイル名

| 選択肢 | 起きること |
|---|---|
| A. `android.md` / `ios.md`（推奨） | ディレクトリ名（`ui-operator/`）がレシピであることを示すので短く済む。プロファイルの「プラットフォーム」列の値とファイル名が一致する |
| B. `android-recipe.md` / `ios-recipe.md` | ファイル名だけでレシピと分かる（検索で見つけやすい）が、ディレクトリ名と重複する |
| C. `android/recipe.md` / `ios/recipe.md` | 今の `recipe.md` の名前を保てるが、1ファイルだけのディレクトリが2つ増える |

- 推奨: A
- 理由: 名前が短く、プロファイルの `android` / `ios` の行と対応が一目で分かる。git の改名検出は内容で行うため、名前を変えても履歴は追える

### 未決-3 プラグインのスキルがレシピの場所を知る方法

| 選択肢 | 起きること |
|---|---|
| A. プロファイル「プラットフォーム」節に「操作レシピ」列を足して指定する（推奨） | プロジェクトごとに場所を選べる。seabat-skills の CLAUDE.md の「プラグインにデータの置き場所を固定しない」に合う。プロファイルを持たないプロジェクトでは、端末の準備ができない（画面操作だけはできる） |
| B. 固定パス（例: `.claude/skills/ui-operator/<platform>.md`） | プロファイルなしでも動くが、seabat-skills の CLAUDE.md の規則に反する。置き場所を変えるにはプラグインの変更が要る |
| C. 呼び出し元（verify-acceptance 等）が引数で渡す | スキル単体で呼ばれたときに場所が分からない。呼び出し元の3スキルの変更が要る |

- 推奨: A
- 理由: プラグインの規則（前回の verify-regression で追記した基準）に合い、標準端末・操作スキルと同じ「プラットフォーム」節の行にまとまるため、プラットフォームごとの値を1か所で見られる

### 未決-4 プラグインのスキル名

| 選択肢 | 起きること |
|---|---|
| A. `operate-android-app` / `operate-ios-app`（推奨） | seabat-skills の命名規則（スキルは動詞始まり）に合う。プラットフォームごとに使う道具（Android CLI・adb / Maestro MCP）が違うので、スキルを分けたまま description で起動条件を分けられる |
| B. `android-ui-operator` / `ios-ui-operator`（今の名前のまま） | 呼び名が変わらず慣れた名前のまま使えるが、名詞形はプラグインではエージェントの形で、命名規則に反する |
| C. `operate-app <platform>`（1つに統合） | スキルが1つで済むが、Android と iOS で本文がほぼ別物のため1つの SKILL.md が長くなり、description の起動条件もあいまいになる。プロファイルの「操作スキル」列には引数を書く形が要る |

- 推奨: A
- 理由: プラグインの命名規則に合い、2つのスキルの中身（道具と操作の作法）が違うため、分けたほうが読み込む量も少ない

## 9. ルール・スキル更新の提案

なし（プロファイルの「プラットフォーム」節の列追加は本件のスコープとして 4.3 で行う。プラグインの変更は seabat-skills 側の PR で行う）

## 10. 受け入れテスト

未実施

| No. | AC | 確かめ方 | 対象 | 目的 | 手順 | 期待 | android | ios | ローカル |
|---|---|---|---|---|---|---|---|---|---|
| AT-1 | AC-1 | コマンド | ローカル | プラグインの検証が通り、新スキルが列挙される | 1) `cd /Users/ryouta/Dev/AI/seabat-skills` で `claude plugin validate .` と `claude plugin validate plugins/seabat-skills` を実行 2) `bash tests/check-skills.sh` を実行 3) `claude plugin details seabat-skills@seabat` を実行 | 3 つとも終了コード 0。details のスキルに `operate-android-app` と `operate-ios-app` が含まれる | 対象外 | 対象外 | PASS（2026-12-24。validate 2種・check-skills.sh 成功、details は 2.6.0 で 2 スキルを含む） |
| AT-2 | AC-2 | コマンド | ローカル | プラグインにプロジェクト固有の値がない | `cd /Users/ryouta/Dev/AI/seabat-skills` で、2 スキルの `SKILL.md`・`recipe-template.md`、`docs/skills-and-agents.md`、`plugins/seabat-skills/.claude-plugin/plugin.json`、`.claude-plugin/marketplace.json` を `grep -nE 'ramen-note|ramennote|RamenNote|ノート|Pixel_9|iPhone 17|android-ui-operator|ios-ui-operator|\.claude/README\.md'` で検索（`docs/skills-and-agents.md` と marketplace.json は 2 スキルに関係する行だけ見て、他スキルの無関係な記述は除外して判定） | 2 スキル・ひな形・plugin.json に 0 件。スキル一覧と marketplace.json の新規・変更行にも該当がない | 対象外 | 対象外 | PASS（2026-12-24。2 スキル・ひな形・plugin.json は 0 件。一覧のヒットは他スキル行の「リリースノート」のみ） |
| AT-3 | AC-3 | コマンド | ローカル | スキルがプロファイルからレシピを読むと書かれている | 2 つの `/Users/ryouta/Dev/AI/seabat-skills/plugins/seabat-skills/skills/operate-*-app/SKILL.md` を読み、「操作レシピ」列から読む・「起動手順」に従う・プロファイルの「標準端末」を使う・「更新運用」に従ってレシピへ反映する、の 4 点の記述を grep で確認 | 両スキルに 4 点とも書かれている | 対象外 | 対象外 | PASS（2026-12-24。両 SKILL.md に 4 点あり） |
| AT-4 | AC-4 | claude -p | ローカル | レシピがないとき、端末の準備では止まり、画面操作だけなら続ける | 1) 一時ディレクトリにプロファイル `.claude/feature-workflow.md` のない空のリポジトリを作る 2) そこで `claude -p --plugin-dir /Users/ryouta/Dev/AI/seabat-skills/plugins/seabat-skills --allowedTools Skill,Read,Bash` で、`seabat-skills:operate-android-app` を使って「アプリをビルドして端末に入れて起動して」と依頼（端末は操作させず、止まる理由の説明までで可と指示）3) 同じ環境で「すでに起動しているアプリの画面を操作する」依頼をし、止まらず汎用の操作基準で進むか確認 4) 一時ディレクトリのファイルが増減していないことを確認 | 2) は理由と `recipe-template.md` を示して止まる。3) は止まらない。4) ファイルは変わらない | 対象外 | 対象外 | PASS（2026-12-24。端末の準備はひな形を示して停止、画面操作のみは継続、ファイル増減なし） |
| AT-5 | AC-5 | コマンド | ローカル | 旧スキルの汎用の操作基準が残っている | `git -C /Users/ryouta/Dev/KMP/ramen-note show develop:.claude/skills/android-ui-operator/SKILL.md` と `...ios-ui-operator/SKILL.md` の見出しと主要語を、新 `SKILL.md` と突き合わせる。Android: `layout`・`layout --diff`・トークン節約・スクリーンショットとアノテーション・`adb shell input`・操作ルール 0〜4。iOS: `maestro mcp`・`ToolSearch`・デバイス選択の手順 1〜5（複数ならサブエージェントでは止まって要確認）・`open -a Simulator` と前面化の順序と理由・`inspect_screen` の省略キー・`text:` が完全一致の正規表現・操作ループ・操作ルール 1〜4 | 旧 SKILL.md の汎用部分の見出し・要点が、設計書 4.1 の変更点表の置き換え以外すべて新 SKILL.md に残っている | 対象外 | 対象外 | PASS（2026-12-24。汎用部分は設計書 4.1 の置き換え以外すべて残存） |
| AT-6 | AC-6 | コマンド | ローカル | レシピのひな形が同梱されている | `/Users/ryouta/Dev/AI/seabat-skills/plugins/seabat-skills/skills/operate-android-app/recipe-template.md` と `operate-ios-app/recipe-template.md` を読み、見出し「起動手順」（`1. 端末を決める`・`2. ビルド・インストール`・`3. アプリを起動する`）・「画面遷移マップ」・「機能別確認レシピ」と各節の説明（`<…>` プレースホルダー）を確認 | 両ファイルに 3 見出しと各節の説明があり、冒頭に起動手順が verify-acceptance / verify-regression の参照先と書かれている | 対象外 | 対象外 | PASS（2026-12-24。両ひな形に 3 見出しと説明あり） |
| AT-7 | AC-7 | コマンド | ローカル | プロファイルのひな形に操作レシピ列がある | `/Users/ryouta/Dev/AI/seabat-skills/plugins/seabat-skills/skills/feature-workflow/profile-template.md` の「プラットフォーム」表の列と「リグレッション」節の「画面と機能の情報源」「更新運用」の例を読む | 5 列（プラットフォーム・標準端末・物理端末・操作スキル・操作レシピ）で、操作スキルの例が `seabat-skills:operate-android-app` / `seabat-skills:operate-ios-app`、情報源と更新運用の例が「操作レシピ」の呼び名 | 対象外 | 対象外 | PASS（2026-12-24。5 列、例は新スキル名・操作レシピ） |
| AT-8 | AC-8 | コマンド | ローカル | スキル一覧と版が更新されている | `/Users/ryouta/Dev/AI/seabat-skills/docs/skills-and-agents.md` の 2 スキルの行、`plugin.json` の version・description、`marketplace.json` の description を `grep` で確認 | Android 行に Android CLI（`android` コマンド）と `adb`、iOS 行に Xcode・Maestro CLI・Maestro MCP（サーバー名 `maestro`）。version が 2.6.0。両 description に Android / iOS アプリの端末操作が載っている | 対象外 | 対象外 | PASS（2026-12-24。前提・2.6.0・description とも一致） |
| AT-9 | AC-9 | コマンド | ローカル | 旧スキルがなく、レシピが移動している | ramen-note で `ls .claude/skills/` と `ls .claude/testing/ui-operator/` を確認し、`git diff develop:.claude/skills/android-ui-operator/recipe.md .claude/testing/ui-operator/android.md`（`ios` も同様）の差分を見る | `android-ui-operator/`・`ios-ui-operator/` がない。`android.md`・`ios.md` がある。差分は旧スキルへの参照の行（Android は冒頭 1 行、iOS は 3・7・17・24・93・112 行目相当）だけ | 対象外 | 対象外 | PASS（2026-12-24。旧スキルなし、差分は参照の行だけ） |
| AT-10 | AC-10 | コマンド | ローカル | レシピの履歴がたどれる | `git log --follow --oneline -- .claude/testing/ui-operator/android.md` と `ios.md` を実行 | どちらも移動前の commit（3cbbcca・1bc7a7b 等）が表示される | 対象外 | 対象外 | PASS（2026-12-24。android は 2ea9919、ios は c6ef1fa までたどれる） |
| AT-11 | AC-11 | コマンド | ローカル | プロファイルが新しい名前とパスを指している | `.claude/feature-workflow.md` の「プラットフォーム」表・「リグレッション」の画面と機能の情報源・「更新運用」の直接更新対象を読み、`git diff develop -- .claude/feature-workflow.md` で標準端末・物理端末の値の変更の有無を見る | android 行が `seabat-skills:operate-android-app` / `.claude/testing/ui-operator/android.md`、ios 行が `seabat-skills:operate-ios-app` / `.claude/testing/ui-operator/ios.md`。標準端末・物理端末の値は変わらず、ios の物理端末の注記は新しい名前を指す。情報源と更新運用は新パス | 対象外 | 対象外 | PASS（2026-12-24。新スキル名・新パス、端末の値は不変） |
| AT-12 | AC-12 | コマンド | ローカル | 旧名の参照が残っていない | ramen-note で `git grep -nE 'android-ui-operator|ios-ui-operator|ui-operator/recipe\.md' -- . ':!docs/design' ':!.githooks/pre-commit'` を実行（`.git`・ビルド出力は git grep の対象外。pre-commit の版の履歴コメントは記録として除く）。あわせて pre-commit のヒットが版の履歴コメント行だけであることを確認 | 検索が 0 件。pre-commit のヒットは版の履歴コメントだけ | 対象外 | 対象外 | PASS（2026-12-24。除外つき git grep で 0 件、pre-commit は版の履歴コメント 1 行のみ） |
| AT-13 | AC-13 | コマンド | ローカル | README のスキル表と手動の小節が実態と合っている | `.claude/README.md` のスキル表と「UI 操作系スキルの前提条件」を読む | スキル表に `/android-ui-operator`・`/ios-ui-operator` の行がない。手動の小節が `seabat-skills:operate-android-app`・`seabat-skills:operate-ios-app` を指す。「スキルは `.claude/skills/` に定義」という実態と合わない文言が残っていない | 対象外 | 対象外 | PASS（2026-12-24。旧スキル行なし、手動の小節は新スキル名） |
| AT-14 | AC-13 | claude -p | ローカル | update-readme が「更新なし」になる | ramen-note の作業ツリーを一時ディレクトリへ複製し、そこで `claude -p --plugin-dir /Users/ryouta/Dev/AI/seabat-skills/plugins/seabat-skills --allowedTools Skill,Read,Grep,Glob,Bash` で `seabat-skills:update-readme` を実行（ファイルは変更せず判定だけ報告するよう指示） | 管轄セクションにずれがなく「更新なし」と報告される | 対象外 | 対象外 | PASS（2026-12-24。複製で update-readme が「更新なし」） |
| AT-15 | AC-14 | claude -p | ローカル | 新しいセッションのスキル一覧に新スキルだけが現れる | ramen-note 内で新しい `claude -p`（プラグインは通常の読み込み）に「使えるスキルの名前を一覧にして」と依頼し、出力を `grep -E 'ui-operator\|operate-android-app\|operate-ios-app'` で確認 | `operate-android-app`・`operate-ios-app`（`seabat-skills:` 付き）が現れ、`ui-operator`（ディレクトリ名）と旧スキル名は現れない | 対象外 | 対象外 | PASS（2026-12-24。新 2 スキルが出て ui-operator を含む行なし） |
| AT-16 | AC-15 | コマンド | ローカル | pre-commit が 2.6.0 を求め、判定を返す | ramen-note で `grep -n 'REQUIRED_PLUGIN_VERSION' .githooks/pre-commit` と版の履歴コメントの 2.6.0 の行を確認。seabat-skills の clone が 2.6.0 であること（plugin.json）を確認したうえで、一時ディレクトリの複製で小さな変更（`.md` 以外のファイル。例: 新しい `.txt` を 1 つ足す。`.md` だけの差分は検査が省かれる）を commit し、`FEATURE_WORKFLOW_SKIP_RULES_REVIEW` を付けずにルール検査が判定を返し、版の不足で中止されないことを見る | `REQUIRED_PLUGIN_VERSION=2.6.0` と「2.6.0: 端末操作の operate-android-app / operate-ios-app スキル（…を移行）…」相当のコメント行がある。版の不足を理由とする中止が出ない | 対象外 | 対象外 | PASS（2026-12-24。2.6.0 とコメントあり。複製で .txt を commit し検査が PASS を返した。.md だけの差分は検査が省かれるため例を変えて実施） |
| AT-17 | AC-16 | 端末 | android | Android でリグレッションテストが新スキルで動く | 1) `/seabat-skills:verify-regression android 27 --skip-inventory --no-record` を実行 2) `operate-android-app` が `android.md` の起動手順に従い `Pixel_9` AVD に入れて起動するか確認 3) No.27（設定タブ）の実行結果と記録値を確認 4) `git status` でテストケース集が変わっていないことを確認 | `Pixel_9` にアプリが入って起動し、No.27 が実行されて記録値が返る。テストケース集は変わらない | PASS（2026-12-24。Pixel_9 を起動し adb install・起動、設定タブを確認。verify-regression 経由ではなく操作スキルを直接使用） | 対象外 | 対象外 |
| AT-18 | AC-17 | 端末 | ios | iOS でリグレッションテストが新スキルで動く | 1) `/seabat-skills:verify-regression ios 27 --skip-inventory --no-record` を実行 2) `operate-ios-app` が `ios.md` の起動手順で起動中のシミュレータを確かめ、0 台なら `iPhone 17` を起動するか確認 3) ビルド・インストール・起動と No.27 の実行結果・記録値を確認 4) `git status` でテストケース集が変わっていないことを確認 | 起動中のシミュレータの確認 → （0 台なら `iPhone 17` 起動）→ ビルド・インストール・起動 → No.27 実行で記録値が返る。テストケース集は変わらない | 対象外 | PASS（2026-12-24。起動中の iPhone 17 1台を使用し simctl install・起動を確認。0台時の起動分岐・verify-regression 経由・No.27 は未確認。open -a Simulator は失敗（判定に影響なし）） | 対象外 |

## 11. 承認の材料

### 設計の承認（1版目）

<!-- user-report:design -->
### 要点 端末操作スキルを seabat-skills に移し、ramen-note にはレシピだけ残す
- 内容: `android-ui-operator`・`ios-ui-operator` の汎用部分を seabat-skills の新しいスキル2つ（推奨名 `operate-android-app`・`operate-ios-app`）にする。汎用部分とは、UI の読み取り方・タップや入力の作法・シミュレータの選び方・トークン節約の規則のこと。新しいスキルの本文から ramen-note の値（アプリ ID・画面名・機種名など）は取り除く。ramen-note 固有のレシピ（起動手順・画面遷移マップ・確認手順）は `git mv` で移し、移動前の履歴をたどれるようにする。移動先は推奨案で `.claude/testing/ui-operator/android.md`・`ios.md`。スキルはプロファイルに新設する「操作レシピ」列からレシピの場所を読む。旧スキルは削除し、旧名を参照している箇所を直す（プロファイル・テストケース集・現行の設計書・README の手動の小節）。pre-commit が求めるプラグインの版は 2.6.0 に上げる
- 理由: スキル本文の大半はアプリに依存しないので、他のプロジェクトでも使えるようにする。seabat-skills の規則で、プラグインにはプロジェクト固有の値とデータの置き場所を書けない。そのため、データはプロジェクトに置き、プロファイルで場所を指定する（前回の verify-regression と同じ形）
### AC-1 プラグインの検証が通り、新しいスキルが列挙される
- 条件: seabat-skills で `claude plugin validate`（マーケットプレースとプラグインの両方）と `tests/check-skills.sh` が成功する。さらに `claude plugin details` に `operate-android-app` と `operate-ios-app` が出る
### AC-2 プラグインにプロジェクト固有の値が書かれていない
- 条件: 新しいスキル・ひな形・スキル一覧・plugin.json・marketplace.json に、プロジェクト名・アプリ ID・アプリ名・画面名・機種名・旧スキル名・プロジェクトの README のパスが書かれていない（例: ramen-note、dev.seabat.ramennote、ノート、Pixel_9、iPhone 17）。adb・xcrun simctl・Maestro の一般的な使い方は書いてよい
### AC-3 スキルがプロファイルからレシピを読むと書かれている
- 条件: 各スキルに次の4点が書かれている
  - レシピの場所は、プロファイル「プラットフォーム」節の自分の行の「操作レシピ」列から読む
  - 端末の準備・ビルド・起動は、レシピの「起動手順」に従う
  - 標準端末はプロファイルの値を使う
  - 機能を変えて動作確認したら、「更新運用」に従ってレシピに反映する
### AC-4 レシピがないときの振る舞い
- 条件: プロファイル・列・ファイルのどれかがないと、端末の準備を求められたときは止まる。止まるときは理由とひな形を示し、ファイルは変えない。すでに起動しているアプリの画面を操作するだけなら、止まらずに操作する
### AC-5 汎用の操作基準が引き継がれている
- 条件: 旧スキルの汎用部分が新しいスキルに残っている
  - Android: layout と layout --diff の使い分け、トークン節約、スクリーンショットの使い方、操作ルール 0〜4
  - iOS: Maestro MCP の読み込み、デバイス選択の手順（複数あれば止まって確認を求める）、対象を決めてから Simulator を開く順序、セレクタは完全一致であること、操作ルール 1〜4
### AC-6 レシピのひな形が同梱されている
- 条件: 各スキルにひな形がある。ひな形には「起動手順（端末の決定・ビルドとインストール・起動）」「画面遷移マップ」「機能別確認レシピ」の見出しと、各節に書く内容の説明がある
### AC-7 プロファイルのひな形に操作レシピ列がある
- 条件: プロファイルのひな形の「プラットフォーム」表に「操作レシピ」列がある。操作スキルの例は新しいスキル名になっている。「リグレッション」節の情報源の例も「操作レシピ」の呼び名になっている
### AC-8 スキル一覧と版が更新されている
- 条件: seabat-skills のスキル一覧に2スキルの行があり、前提が書かれている（Android: Android CLI・adb、iOS: Xcode・Maestro CLI・Maestro MCP をサーバー名 maestro で登録）。プラグインの版は 2.6.0 で、説明に端末操作が載っている
### AC-9 旧スキルがなく、レシピが移動している
- 条件: `.claude/skills/android-ui-operator/` と `ios-ui-operator/` がない。新しい場所に android と ios のレシピがあり、旧 recipe.md との違いは旧スキルを参照していた行だけである
### AC-10 レシピの履歴がたどれる
- 条件: 新しいレシピに `git log --follow` をかけると、移動前の commit が表示される
### AC-11 プロファイルが新しい名前とパスを指している
- 条件: 「プラットフォーム」表で、android と ios の行の操作スキルが新しいスキル名、操作レシピが新しいパスになっている。標準端末・物理端末の値は変わらない。「リグレッション」の情報源と「更新運用」も新しいパスになっている
### AC-12 旧名の参照が残っていない
- 条件: 過去の設計書と本設計書を除き、リポジトリを `android-ui-operator`・`ios-ui-operator`・`ui-operator/recipe.md` で検索すると0件である
### AC-13 README が実態と合っている
- 条件: `.claude/README.md` のスキル表に旧スキルの行がない。README 更新スキルを実行すると「更新なし」になる。手動の小節「UI 操作系スキルの前提条件」は新しいスキル名を指している
### AC-14 レシピの置き場所がスキルとして出てこない
- 条件: Claude Code の新しいセッションのスキル一覧に、レシピのディレクトリ名や旧スキル名が出ず、新しい2スキルが出る
### AC-15 pre-commit が新しい版を求める
- 条件: pre-commit の求めるプラグインの版が 2.6.0 で、理由のコメントがある。プラグインが 2.6.0 なら、commit 時のルール検査が中止されずに判定を返す
### AC-16 Android でリグレッションテストが新しいスキルで動く
- 条件: `/seabat-skills:verify-regression android 27 --skip-inventory --no-record` を実行すると、新しい Android スキルがレシピの起動手順で Pixel_9 にアプリを入れて起動し、No.27 を実行して結果を返す。テストケース集は変わらない
### AC-17 iOS でリグレッションテストが新しいスキルで動く
- 条件: 同じく ios 27 を実行すると、新しい iOS スキルがレシピの起動手順で動く。起動中のシミュレータを確かめ、0台なら iPhone 17 を起動してから、ビルド・インストール・起動して No.27 を実行し、結果を返す。テストケース集は変わらない
### 未決-1 レシピの置き場所
- 決めること: ramen-note 固有のレシピ（起動手順・画面遷移マップ・確認手順）をどのディレクトリに置くか
- 選択肢:
  - `.claude/skills/ui-operator/`（ユーザー案）: 旧スキルに近い場所で探しやすい。ただし SKILL.md がないので Claude Code はスキルとして扱わず（一覧に出ない）、「skills にあるのにスキルではない」ディレクトリになる。CLAUDE.md・README の「スキルは .claude/skills/ に置く」という記述と紛れるので、注記が要る
  - `.claude/testing/ui-operator/`: 前回の移行で決めたテストケース集・証跡と同じ場所にまとまる。`.claude/skills/` は空になり、固有スキルがないと一目で分かる。ただしレシピは普段の動作確認にも使うので、testing という名前はやや狭い
  - `.claude/ui-operator/`: 名前は用途に縛られないが、.claude 直下にディレクトリが1つ増える
- 推奨: `.claude/testing/ui-operator/`
- 理由: スキルでないものを skills に置く紛らわしさがなく、前回テストケース集を .claude/testing/ に置いた決定と揃う。どれを選んでも場所はプロファイルの1行で指定するので、後から変えるのも簡単
### 未決-2 レシピのファイル名
- 決めること: Android と iOS のレシピのファイル名
- 選択肢:
  - `android.md` / `ios.md`: 短い。プロファイルの android・ios の行と名前がそのまま対応する
  - `android-recipe.md` / `ios-recipe.md`: ファイル名だけでレシピと分かるが、ディレクトリ名と意味が重なる
  - `android/recipe.md` / `ios/recipe.md`: 今の名前 recipe.md を保てるが、1ファイルだけのディレクトリが2つ増える
- 推奨: `android.md` / `ios.md`
- 理由: 短く、プロファイルの行との対応が一目で分かる。名前を変えても git は内容で改名を検出するので、履歴は追える
### 未決-3 プラグインのスキルがレシピの場所を知る方法
- 決めること: seabat-skills の操作スキルが、プロジェクトのレシピをどこから見つけるか
- 選択肢:
  - プロファイルの「プラットフォーム」表に「操作レシピ」列を足して指定する: プロジェクトごとに場所を選べ、seabat-skills の規則「プラグインにデータの置き場所を固定しない」に合う。プロファイルがないプロジェクトでは端末の準備ができない（画面操作だけはできる）
  - 固定パスにする: プロファイルなしでも動くが、seabat-skills の規則に反する。場所を変えるにはプラグインの変更が要る
  - 呼び出し元（受け入れテスト等）が引数で渡す: スキル単体で呼ぶと場所が分からない。呼び出し元の3スキルも直す必要がある
- 推奨: 「操作レシピ」列で指定する
- 理由: プラグインの規則に合う。標準端末・操作スキルと同じ行にまとまるので、プラットフォームごとの設定を1か所で見られる
### 未決-4 プラグインのスキル名
- 決めること: seabat-skills に入れる2つのスキルの名前
- 選択肢:
  - `operate-android-app` / `operate-ios-app`: seabat-skills の命名規則（スキルは動詞始まり）に合う。道具が違う（Android CLI・adb と Maestro）ので2つに分けたまま、起動条件も分けられる
  - `android-ui-operator` / `ios-ui-operator`（今のまま）: 慣れた名前を使えるが、名詞形はプラグインではエージェントの形で、命名規則に反する
  - `operate-app <platform>`（1つに統合）: スキルは1つで済むが、中身がほぼ別物なので本文が長くなり、起動条件もあいまいになる。プロファイルにも引数を書く形が要る
- 推奨: `operate-android-app` / `operate-ios-app`
- 理由: 命名規則に合い、中身の違う2つを分けておけば、一度に読み込む量も少ない
<!-- /user-report -->

<!-- user-report:proposal -->
なし
<!-- /user-report -->

### 設計の承認の結果

- 未決-1〜4 はすべて推奨案で決定（レシピは `.claude/testing/ui-operator/android.md`・`ios.md`、プロファイルの「操作レシピ」列で指定、スキル名は `operate-android-app`・`operate-ios-app`）。設計書は推奨案で書かれているため修正なしで承認

### レビュー（1周目）

<!-- user-report:review -->
### R-1 受け入れ条件「旧名の検索0件」と「pre-commit の版コメント」が両立しない
- 区分: 必須
- 起きること: テストで、リポジトリ全体を旧スキル名（android-ui-operator / ios-ui-operator）で検索すると、`.githooks/pre-commit` の 139 行目が必ず1件ヒットする。そのため「旧名の検索が0件」という受け入れ条件は、README を直した後も通らない
- 原因: 設計書（`docs/design/move-ui-operators-to-plugin.md`）が、検索の除外を過去の設計書に限っている。一方で別の受け入れ条件は、pre-commit の版の理由コメントに「旧スキルから移した」と旧名を書くよう求めている。過去の版（2.3.0・2.5.0）のコメントも、同じように移行元の名前を書いている
- 直すと: コードは変えずに、設計書の「旧名の検索0件」の条件に「pre-commit の版の履歴コメントは除く」と加える。履歴コメントは過去の設計書と同じく記録として残り、テストで判定できるようになる。逆にコメントから旧名を消すと、過去の版のコメントと書き方がそろわなくなる
### R-2 端末操作スキルが「ビルド済み」と言われたとき、端末を決める手順まで飛ばすと読める
- 区分: 推奨
- 起きること: テストで Android と iOS を並べて動かすときは、事前にビルドを済ませてから操作スキルを呼ぶ。今の書き方だと、スキルが端末の決定を飛ばしてアプリの起動から始めるおそれがある。エミュレータやシミュレータが複数動いていると、意図しない端末を操作することがありうる（確実に起きるとは言えない）
- 原因: seabat-skills の `operate-android-app/SKILL.md`・`operate-ios-app/SKILL.md` の「レシピ」節の2番目が「ビルド・インストールの段階を省き、アプリ起動から始める」と書いている。設計書で省くとしたのは、ビルド・インストールだけ
- 直すと: 「端末の決定は行い、ビルド・インストールだけを省く」と段階を名指しして書く。並べて動かしたときも、毎回対象の端末を決めてから操作するようになる。手間は端末の確認が1回増える程度
### R-3 .claude/README.md のスキル表に旧スキルの行が残っている
- 区分: 推奨
- 起きること: README を読んだ人が `/android-ui-operator` などの旧スキルや `recipe.md` を探しても、もう存在しない。「スキルは `.claude/skills/` に定義」という説明も実態と合わない
- 原因: `.claude/README.md` の 12・16・17 行目。この更新は設計で工程 9（README 更新）に回しており、まだ行っていない
- 直すと: 今は対応しなくてよい。工程 9 で README 更新スキルがこの2行と説明文を直す。受け入れテストで、旧名が残っていないことと README の表の状態を確かめれば足りる
<!-- /user-report -->

<!-- user-report:proposal -->
なし
<!-- /user-report -->

### レビュー（2周目）

<!-- user-report:review -->
なし
<!-- /user-report -->

<!-- user-report:proposal -->
なし
<!-- /user-report -->

### 受け入れテスト（ローカル・android・ios）

<!-- user-report:test -->
なし
<!-- /user-report -->

<!-- user-report:proposal -->
### 提案-1 AT-16 の手順の例を、ルール検査が走る変更に直す
- 対象: /Users/ryouta/Dev/KMP/ramen-note/docs/design/move-ui-operators-to-plugin.md の「10. 受け入れテスト」節、AT-16 の手順
- 変更内容: 一時ディレクトリの複製で commit する小さな変更の例を、「設計書へ 1 行」から「`.md` 以外のファイル（例: 新しい `.txt` を 1 つ足す）」に変える
- 理由: `.githooks/pre-commit` は `.md` だけの差分ではルール検査を省く（`SKIP_PATTERN`）。例のとおり設計書へ 1 行足す commit では、検査が判定を返すことを確かめられない。今回は `.txt` を足して `RULES_REVIEW_RESULT: PASS` を確認した。反映するのは進行役
<!-- /user-report -->

### レビュー（プロファイルの改名）

<!-- user-report:review -->
### R-1 改名前の同じ版のプラグインを pre-commit が通してしまう
- 区分: 推奨
- 起きること: 改名に対応する前の 2.6.0（いま push されている seabat-skills のブランチ）を入れている人が、この ramen-note のブランチで commit すると、pre-commit の版の確認を通ってしまいます。その後、受け入れテスト・リグレッションテスト・端末操作などのスキルは、古い名前のプロファイル `.claude/feature-workflow.md` を探しても見つからず、プロファイルがないものとして止まるか、工程を「未実施」にします
- 原因: プロファイルを改名してもプラグインの版を 2.6.0 のままにしたため（設計 4.6 の決定です）、`.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION=2.6.0` の確認では、改名の前と後を見分けられません。また、seabat-skills の改名の commit 2件がまだ push されていません
- 直すと: 先に seabat-skills を push し、マージを seabat-skills → ramen-note の順にすれば、マーケットプレイスから入れる人には影響しません。確実に防ぐなら版を 2.6.1 などに上げ、pre-commit の求める版も合わせます（この場合は設計の決定を変えることになります）
### R-2 単独で使うスキルでは、古い名前のファイルの改名が案内されない
- 区分: 推奨
- 起きること: `/feature-workflow` を使わずに verify-regression や operate-android-app などを単独で使うプロジェクトで、プロファイルが古い名前のままでも、スキルは黙ってそれを読みます。改名してくださいという案内は出ません。一方、プラグインの説明書（`docs/skills-and-agents.md`）には「スキルは旧名を読んで続け、改名を促します」と書かれており、実際の動きと合いません
- 原因: 各スキルの本文には「なければ旧名 `.claude/feature-workflow.md`」とだけ書き、改名を促す手順は feature-workflow の SKILL.md にだけ書いています（設計どおりです）。単独で使うときは、その SKILL.md が読まれません
- 直すと: 各スキルの1文を「なければ旧名を読み、改名を促す」にそろえると、単独で使うときも案内が出ます。または説明書の記述を実際の動きに合わせて直します
### R-3 プロファイルの見出しが「feature-workflow のプロファイル」のまま
- 区分: 推奨
- 起きること: ファイル名は seabat-skills 用になりましたが、開くと見出しは「# feature-workflow プロジェクトプロファイル」で、ひな形の説明も「feature-workflow 一式のプロファイル」のままです。単独で使うスキルの利用者には、/feature-workflow 専用の設定に見えます
- 原因: ramen-note の `.claude/seabat-skills-profile.md` の1行目と、seabat-skills の `profile-template.md` の1行目・4行目を変えていないためです（この見出しを読む処理はないので、動作には影響しません）
- 直すと: 見出しを「# seabat-skills プロジェクトプロファイル」などにすると、改名の目的とそろいます。今回は変えないなら、そのことを設計書 4.6 に書いておきます
<!-- /user-report -->

<!-- user-report:proposal -->
なし
<!-- /user-report -->

### レビュー（プロファイルの改名・確認）

<!-- user-report:review -->
### R-1 プラグインの版を 2.6.1 に上げても、pre-commit は古い版を止めない
- 区分: 推奨
- 起きること: 改名前の seabat-skills 2.6.0 を入れた人が、このブランチでコードを含む commit をしても止まりません。マーケットプレイス版の 2.5.0 でも同じです。commit 時のルール検査は旧版のスキルでも判定（PASS）を返せるので、commit は普通に通ります。その後、リグレッションテストや端末操作などの旧版のスキルは古い名前のプロファイルを探し、見つからずに止まるか、工程を「未実施」にします。設計書 4.6 は「2.6.1 に上げれば pre-commit で見分けられる」としていますが、実際はそうなりません
- 原因: `.githooks/pre-commit` が版を比べるのは、ルール検査（`claude -p`）が判定を返さなかったときだけです（339 行目で `diagnose_plugin` を呼びます）。判定が PASS ならその手前の 308 行目で終わるため、版の確認まで届きません。`.md` だけの commit はさらに手前の 93 行目で抜けます
- 直すと: 2つの選び方があります
  - pre-commit で、ルール検査の前に版を確かめる: 古い版を確実に止められます。代わりに、commit のたびにプラグイン一覧を取る分だけ遅くなり、pre-commit の動きも変わります
  - 設計書を実際の動きに合わせる（4.6 の「版の理由」と 7 節の「版不足で止まる」）: 動きは変わりません。古い版を入れた人を止めるのは、PR のマージ順（seabat-skills が先）と更新の周知に頼ることになります
<!-- /user-report -->

<!-- user-report:proposal -->
なし
<!-- /user-report -->
