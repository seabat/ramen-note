# version-increment の seabat-skills プラグインへの移行と commit 形式の決め方の統一 設計ドキュメント

## 1. 目的・背景

- `version-increment`（Android と iOS のアプリバージョンを同じ値に更新して commit するスキル）は ramen-note の中にあり、他の KMP / CMP プロジェクトでは使えない。対象ファイルを自動で検出する形に一般化し、seabat-skills プラグインへ移す
- 移すにあたり、commit メッセージの形式をどこから決めるかを揃える
  - これまでは ramen-note の `.claude/CLAUDE.md` に1行だけ書かれていた
  - seabat-skills の dev-flow 一式には `docs: …` のような type 付きの例が散らばっており、ルールのないプロジェクトでも形式を決めてしまっていた
  - 今後は「**commit ルールを優先し、なければリポジトリの commit の前例に従う**」に一本化する。ramen-note の commit ルールは `.claude/rules/commit.md` に分ける
- あわせて、dev-flow の確認段階の呼び名「承認①」「承認②」を、中身の分かる「**設計の承認**」「**結果の承認**」に変える（ユーザーから「承認① では意味が分からない」と指摘があったため）

## 2. スコープ / スコープ外

### スコープ

**seabat-skills リポジトリ（起点 `main` = origin/main de5aba7 → ブランチ `version-increment`）**
- `app-version-increment` スキル（ramen-note の `version-increment` を一般化したもの。ユーザーの指示で改名）と、検出・書き換えスクリプト `scripts/detect-app-versions.sh` を新しく作る
- `commit-changes` のメッセージの決め方を「呼び出し元の指示 → commit ルール → 前例」にし、トレーラーの決め方も定める。指定したパスだけを commit する `--only` を加える
- dev-flow・rule-update・tester・profile-template の、形式を固定する commit の例を外す
- pr-create の commit を `seabat-skills:commit-changes` に任せる
- dev-flow 一式の「承認①」「承認②」を「設計の承認」「結果の承認」に変える
- `CLAUDE.md` に「commit の形式をスキル本文に固定しない」規約を追加する
- `README.md`・`plugin.json`（version 1.5.0）・`marketplace.json` を更新する

**ramen-note（起点 `develop` → ブランチ `feature/move-version-increment-to-plugin`）**
- `.claude/rules/commit.md` を新しく作り、`.claude/CLAUDE.md` から commit の形式を移す
- `.claude/dev-flow.md` の「commit」節の参照先を commit.md に変える
- `.claude/skills/version-increment/` を削除し、`release-prep` の参照を追従させる
- `docs/design/dev-flow-agents.md`（今の dev-flow の設計書）の「承認①」「承認②」を新しい呼び名に変える
- README 類を更新する（readme-updater で行う）

### スコープ外

- Android だけ・iOS だけのプロジェクト、React Native・Flutter・CocoaPods を使うプロジェクトへの対応（KMP/CMP のみ。CocoaPods はユーザーの決定でサポートしない）
- 変数参照（`libs.versions…`、`gradle.properties` など）で書かれたバージョンの書き換え（理由を示して中断するだけにする）
- commit メッセージを機械的に検査する仕組み（commit-msg フック、rules-reviewer での判定）
- `docs/design/move-dev-flow-to-plugin.md` など過去の作業記録の書き換え（「承認①」等はそのまま残す。個人環境の絶対パスを呼び名・変数に置き換えることだけは行う）
- README・dev-flow の description にある「承認は設計後と結果確認の2回」という文言（すでに中身が分かる表現なので変えない）
- `.githooks/pre-commit` の commit の形式に関わる変更（形式には触れていない。ただし結果の承認で、`REQUIRED_PLUGIN_VERSION` を 1.5.0 に上げることになった。4.6 参照）
- `docs/expected-behavior/` への期待動作の追加

## 3. 受け入れ条件

| ID | 受け入れ条件 | 検証 |
|---|---|---|
| AC-1 | seabat-skills で `claude plugin validate .`・`claude plugin validate plugins/seabat-skills`・`bash .github/scripts/check-skills.sh` がすべて成功し、`claude plugin details seabat-skills@seabat` に `version-increment` が列挙される | [端末] |
| AC-2 | ramen-note と同じ構成（`androidApp/build.gradle.kts`・`project.pbxproj`・`Config.xcconfig`）で検出スクリプトを実行すると、次のとおり出力され、終了コードは 0 になる: Android の対象 2 箇所（versionCode=24 / versionName=1.4.1）、iOS の対象 4 箇所（Debug/Release × 2 キー）、`Config.xcconfig` は理由つきで `[ignored]` | [端末] |
| AC-3 | `X.Y.Z` 形式の引数で実行すると、検出した全箇所が新しい versionName と「現在値 +1」の versionCode に書き換わり、書き換え後の件数が検出件数と一致し、対象ファイルだけを含む commit が1つできる | [端末] |
| AC-4 | AC-3 の実行時、対象外のファイルに変更やステージ済みのものがあっても、commit に含まれず作業ツリー・インデックスに残る | [端末] |
| AC-5 | 引数なしで実行すると、確認ブロックに `versionName: 1.4.1 → 1.5.0` / `versionCode: 24 → 25` の形で案が示され、確認するまで書き換えない | [端末] |
| AC-6 | 引数が `1.4` や `v1.4.0` のとき、形式エラーを示して何も書き換えずに中断する | [端末] |
| AC-7 | 現在値以下のバージョンを指定すると、警告して続けるかを確認する | [端末] |
| AC-8 | Android と iOS（または iOS の構成・ターゲット同士）で値がずれている場合、全箇所の値を一覧で示して何も書き換えずに中断する | [端末] |
| AC-9 | 対象ファイルに commit していない変更があると、その diff を示して何も書き換えずに中断する | [端末] |
| AC-10 | 既定ブランチ（origin/HEAD、なければ main/master）の上で実行すると、続けてよいかを確認する | [端末] |
| AC-11 | Android か iOS の対象がない場合、または versionCode/versionName が変数参照の場合、理由を示して何も書き換えずに中断する（スクリプトの終了コード 2） | [端末] |
| AC-12 | pbxproj に値がなく xcconfig だけに値がある構成では、xcconfig が書き換え対象として検出される | [端末] |
| AC-13 | Info.plist にバージョンがリテラルで書かれている場合、警告して続けるかを確認する | [端末] |
| AC-14 | commit ルールがないリポジトリで version-increment を実行すると、件名が対象ファイルの前回のバージョン更新 commit と同じ形になる。前回分がなければ直近の git log の形になる | [端末] |
| AC-15 | pre-commit フックがあると commit の前にそのことを伝える。フックで中止された場合は、その出力と「書き換えたファイルが未 commit で残っている」ことを報告し、`--no-verify` は使わない | [端末] |
| AC-16 | 完了時に新しいバージョンを報告し、push・PR 作成は行わない | [端末] |
| AC-17 | seabat-skills の追加・変更されたスキル本文・スクリプト・README に、特定のプロジェクト名・アプリ固有のパス・個人環境の絶対パスがない（`CLAUDE.md` の「`/Users/<名前>` の絶対パスを書かない」という禁止規約の説明文は対象外）。README にスキル名 version-increment が載り、plugin.json・marketplace.json の説明文に機能（アプリバージョン更新）が載り、version は 1.5.0 になっている | [端末] |
| AC-18 | commit ルール（`.claude/rules/` の commit に関するファイルか CLAUDE.md の規約）があり、git log の前例がそれと違う形のリポジトリで commit-changes を使うと、メッセージがルールの形になる | [端末] |
| AC-19 | commit ルールがないリポジトリで commit-changes を使うと、メッセージが直近の git log の形（type の有無・言語）に合う | [端末] |
| AC-20 | commit-changes のトレーラーは、commit ルールに規定があればそれに従い、規定がなければセッションの帰属の指示に従い、どちらもなければ前例に合わせる | [端末] |
| AC-21 | seabat-skills の dev-flow・rule-update・tester・profile-template に、`docs: …` `test: …` のような形式を固定する commit の例が残っていない。形式は commit-changes が決める、と書かれている。pr-create は commit を `seabat-skills:commit-changes` に任せている | [端末] |
| AC-22 | seabat-skills の `CLAUDE.md` に「commit の形式をスキル本文に固定しない」規約がある | [端末] |
| AC-23 | seabat-skills のプラグイン本体と README に「承認①」「承認②」が残っておらず、該当箇所がすべて「設計の承認」「結果の承認」になっている | [端末] |
| AC-24 | ramen-note に `.claude/rules/commit.md` があり、次の4つが書かれている: 形式（type の一覧・日本語）、バージョン更新 commit の例外（件名1行・type なし・トレーラーなし）、帰属トレーラーの規定、「対象なし」の判定基準節。`.claude/CLAUDE.md` には形式の行がなく、詳細ルールの索引に commit.md がある | [端末] |
| AC-25 | ramen-note の差分に対して `seabat-skills:rules-reviewer --base develop` を実行するとエラーにならず、commit.md に起因する FAIL・WARN が出ない | [端末] |
| AC-26 | ramen-note の `.claude/dev-flow.md` の「commit」節が `.claude/rules/commit.md` を指している。`.claude/skills/version-increment/` がない。`docs/design/` の外に旧 `/version-increment`（名前空間なし）を呼ぶ指示も、「言語・コミュニケーション」節から形式を読む旨の記述も残っていない | [端末] |
| AC-27 | ramen-note の `docs/design/dev-flow-agents.md` と `.claude/`・README に「承認①」「承認②」が残っていない。過去の作業記録（`docs/design/move-dev-flow-to-plugin.md`）の呼び名（「承認①」「承認②」）は変わっていない（このファイルの変更は個人環境の絶対パスの置換だけ） | [端末] |
| AC-28 | ramen-note で `/seabat-skills:version-increment` を実行すると、件名1行の「バージョンを X.Y.Z (N) に更新」（type なし・トレーラーなし）で、対象 2 ファイルだけの commit ができる | [端末] |

## 4. 変更方針

### 4.1 seabat-skills: commit の形式の決め方を一本化する

`commit-changes` を唯一の定義にし、他のスキル・エージェントはそれを参照する。

**`skills/commit-changes/SKILL.md` ステップ2「メッセージを作る」**
- 形式（件名の形・type・言語・本文）は次の順に決める。上で決まった事項は下を見ない
  1. 呼び出し元の指示
  2. **commit ルール**: 次の標準の置き場を順に探す。プロファイル（`.claude/dev-flow.md`）は読まない（このスキルはプロファイルに依存しない設計のため）
     - `CLAUDE.md`・`.claude/CLAUDE.md`・`CONTRIBUTING.md`・`.github/CONTRIBUTING.md` にある commit の規約と、そこから参照されているルールファイル
     - `.claude/rules/` のうち、ファイル名か見出しが commit に関するもの（例: `commit.md`）
  3. **commit の前例**: `git log -20 --format=%s` で件名の形（type の有無・言語）を、`git log -10 --format=%B` でトレーラーの有無を見る
- 本文に「ルールがあれば、前例と食い違っていてもルールに従う」と明記する
- **トレーラー**（Co-Authored-By 等）は次の順に決める
  1. 呼び出し元の指示
  2. commit ルールの規定
  3. セッションの帰属の指示（system 等）
  4. 前例
  - 理由: 帰属の指示は「ユーザー自身の指示がそれより優先する」とされているので、commit ルールをセッションの帰属の指示より優先すると矛盾しない
- description の「プロジェクトの commit メッセージ形式に従って」を「commit ルール（なければリポジトリの前例）に従って」にする。常に読み込まれる文なので短く書く
- fixup / autosquash の手順は変えない（`fixup!` の件名は git が決める）
- 引数 `--only <path>...` を加える（結果の承認で決定）。`git commit --only -F - -- <paths>` 相当で、すでにステージされている他のファイルを巻き込まない。指定がなければ従来どおり（dev-flow 等の既存の呼び出し元には影響しない）。app-version-increment がバージョン更新の commit を任せるために使う
- トレーラーの補足は「帰属の指示は『ユーザー自身の指示がそれより優先する』とされているため、commit ルールをセッションの帰属の指示より優先する」とする

**形式を固定している例を外す**
- `skills/dev-flow/SKILL.md`
  - 設計書の commit の「例: `docs: <機能名> の設計書を追加`」と、受け入れテスト結果の commit の「例: `test: <機能名> の受け入れテスト結果を記録`」を、目的の説明（例:「目的: 設計書の追加」）に変える
  - 「commit の方針」節に「メッセージの形式は `seabat-skills:commit-changes` が commit ルール（なければ前例）で決める」を1行加える
- `skills/rule-update/SKILL.md`: apply 手順5の「例: `docs: <要約>`」を目的の説明に変える
- `agents/tester.md`: unit の「例: `test: …`」を目的の説明に変える
- `skills/dev-flow/profile-template.md`: 「commit」節に「メッセージの形式はプロファイルではなく、プロジェクトの commit ルール（なければ前例）から commit-changes が決める」を加える
- `skills/pr-create/SKILL.md`: ステップ2の「コミットメッセージを確認してから `git add` / `git commit` を実行する」を、「`seabat-skills:commit-changes` で commit する」に変える。commit-changes を呼ぶ前に、commit 対象のファイル一覧と予定する commit の目的を示してユーザーに確認する（元の手順にあったメッセージの確認の代わり）
- `agents/feature-implementer.md`・`agents/rule-updater.md` は形式に触れていない（grep で確認済み）。この節の変更対象ではない（4.4 の呼び名の変更は受ける）

### 4.2 seabat-skills: app-version-increment スキル

**設計方針（ユーザーの決定）**
- スキル本文（SKILL.md）には、目的・手順の骨格・判断の基準だけを書く。起こりうる例外を本文に列挙しない
  （細かく書きすぎるとスキルが何をしているか分からなくなり、文章で隙を塞ぎきることもできないため）
- 確実さは、同梱スクリプトの検出・検算・失敗時の巻き戻しで担保する。想定外の入力では、スクリプトが理由を示して止まり、人に委ねる
- 黙って誤った結果になるものだけを仕組みで塞ぎ、止まるだけのものは既知の制約（4.9）として扱う

**名前と配置**
- 名前はユーザーの指示で `app-version-increment`（ramen-note の旧スキル名 `version-increment`・設計書のファイル名・ブランチ名は機能名としてそのまま残す）
- `plugins/seabat-skills/skills/app-version-increment/SKILL.md`
- `plugins/seabat-skills/skills/app-version-increment/scripts/detect-app-versions.sh`（検出・書き換え・検算。`--apply` を付けない限り読み取りだけ）
- 検出の規則の正は、スクリプト冒頭のコメントと検査スクリプト `.github/scripts/check-detect-app-versions.sh` のケース（4.3）に置く

**frontmatter**
- `name: app-version-increment`、`allowed-tools: Bash, Read, Skill`
- `disable-model-invocation` は付けない（ユーザーの決定: リリース準備などの他のスキルから呼び出せるようにする）
- description に起動条件を含める（「バージョンを上げて」「versionName を 1.5.0 にして」のような依頼や、リリース準備のスキルから呼ばれたとき。バージョン更新を求められていない作業の途中では起動しない）

**サポート範囲**
- KMP / CMP（Android と iOS の両方を持つプロジェクト）に限る。Android・iOS 単独、Flutter・React Native、CocoaPods を使うプロジェクト（ユーザーの決定）、変数参照で書かれたバージョンは、スクリプトが理由を示して止まる（終了コード 2）

**スキル本文の骨格**
0. リポジトリのルートでスクリプトを実行して対象を検出する。結果（タグ・`CONSISTENT`・終了コード）に従って進むか止まるかを決める。`[warn]` は示して確認し、候補が複数（終了コード 3）なら選ばせて `--android` / `--pbxproj` を付けて再実行する
1. 値が揃っていなければ（`CONSISTENT: no`）、全箇所の値を示して止まる
2. 新しいバージョンを決める（引数は `X.Y.Z` のみ。なければマイナー +1・パッチ 0 を案にする。現在値以下なら警告して確認。各要素を数値として比べる。現在値が `X.Y.Z` でなければ案を出さず入力を求め、比べられない旨を伝えて確認する。versionCode は常に +1）
3. 対象ファイルに未 commit の変更があれば止まる。既定ブランチの上なら確認する
4. **書き換えの前に必ず1回確認する**（現在 → 新と、ファイルごとの箇所数。引数の有無・呼ばれ方に関係なく省略しない）。確認が取れたら `--apply` で書き換える
5. `seabat-skills:commit-changes --only <対象ファイル>...` に commit を任せる。対象ファイルの過去のバージョン更新 commit を、「commit ルールがあればそちらに従い、ルールがない事項の前例として最優先にする」と添えて渡す。フックがあれば時間がかかることを先に伝え、中止されたら書き換えたファイルが未 commit で残ることも報告する
6. 報告して終わる（push・PR 作成はしない）

**検出スクリプトの責務（詳細はスクリプト冒頭のコメントと検査ケース）**
- 対象の検出: Android・iOS の対象ファイル中のバージョンの記載（コメント・変数参照を除く）を**すべて**書き換え対象にし、同じ値に揃える（ユーザーの決定:「アプリとテスト、プロジェクト全体のバージョンを不一致にするメリットはない」）。Android は `build.gradle(.kts)` の `versionCode` / `versionName`、iOS は pbxproj のすべての構成（アプリ・アプリ拡張・watch アプリ・テストバンドル・集約ターゲット・プロジェクトの構成）と、そこから参照される xcconfig（場所の解決・`#include` を含む）の `MARKETING_VERSION` / `CURRENT_PROJECT_VERSION`（条件付きの設定を含む）。上書きされて実際には使われない記載（xcconfig の中で、同じファイルの後の行や include 元に上書きされる記載を含む）も対象にする。Xcode の優先順位は、どの構成で使われるかの表示と、値のない構成の `[warn]` にだけ使う
- 中断の判断: 対象外のプロジェクト・変数参照・値の欠落は終了コード 2、選択が必要なら 3（選択で解消しない理由があれば 2 を優先）
- 確認が要るものは `[warn]`、値の一致は `CONSISTENT`（使われない記載の値が違っても `CONSISTENT: no` で止まる）。UTF-8 として読めないファイルがあれば、何も書き換えずに止まる（終了コード 2）
- 書き換え（`--apply`）: 検出した値の位置だけを書式を保って置き換える。全ファイルの新しい内容をメモリ上で作ってから書き込み、同じ処理で検出をやり直して位置と値を比べる（検算）。検算が合わない・書き込みに失敗したときは、書き換え前の内容に戻して止まる（終了コード 5）。値が揃っていなければ書き換えない（4）。同じ位置が二重に書き換わる場合（例: 2つの Xcode プロジェクトが同じ xcconfig を参照し両方を選んだ）は、重複を除かず検算で失敗として検知する（ユーザーの決定）
- 残り確認（`--apply` の最後。ユーザーの決定）: 検出とは独立に、検出で読んだファイル（build ファイル・pbxproj・xcconfig と include 先）を、コメントを除いて行単位の検索で調べ、キー（条件付きを含む）の後ろにリテラルの値があり、それが新しい値でない記載があれば、書き換え前の内容に戻して止まる（終了コード 6、残っていた行を一覧で出す）。検出をすり抜けた記載で別のバージョンが黙って残るのを防ぐ。スキル本文では、止まったら理由を調べてユーザーに報告する（自分で手直ししない）
- build.gradle のコメントの開始（`/*`・`//`）は、文字列（`"…"`・`'…'`）の中では探さない（T-1。三重引用符の完全対応はしない）

### 4.3 seabat-skills: 規約・説明文の更新

- 検出スクリプトの回帰を防ぐ検査 `.github/scripts/check-detect-app-versions.sh` を追加する（結果の承認で承認されたルール・スキル更新の提案）
  - 一時ディレクトリにフィクスチャ（固有名を含まない。xcconfig はファイル参照・グループ・Xcode 16 の同期グループで参照する）を生成し、`detect-app-versions.sh` の終了コード・出力と、`--apply` の書き換え結果を確かめる
  - 対象: 標準構成、値のずれ、Android のみ、変数参照、xcconfig のみ、Info.plist のリテラル値、候補の選択、構成ごとの優先順位（表示）、テストバンドル・集約ターゲット・プロジェクトの構成・使われない xcconfig の値も揃えること、アプリ拡張（値の一致・不一致・値なし）、Flutter / React Native / CocoaPods の判定、`#include`、グループの path による xcconfig の特定（同名の xcconfig を別フォルダに置く）、ドット始まりのパス、条件付きの設定、コメント（複数行・行末）、Info.plist の `${…}`、1行の defaultConfig、選択と中断理由の順序、書き換え（kts・groovy・pbxproj・条件付き・xcconfig・include 先・1行の defaultConfig・コメントは書き換えない・書き換えを拒む状態・検算と残り確認での巻き戻し）、UTF-8 で読めないファイル
  - CI（`.github/workflows/validate.yml`）に組み込み、`CLAUDE.md` の「スキル追加・修正の手順」と README に実行方法を加える

- `CLAUDE.md` の「必ず守るルール」に節を追加する: 「commit を作るスキル・エージェントは、メッセージの形式（type・言語・トレーラー）を本文に固定しない。形式は `seabat-skills:commit-changes` のステップ2で決め、独自に commit するスキルもその順を参照する。例を書く場合は目的だけを書く」
- `plugin.json`
  - version を 1.4.0 から 1.5.0 に上げる（スキルの追加なのでマイナー）
  - description に「アプリバージョン更新」を加える
- `marketplace.json`: description に同じ文言を加える
- `README.md`
  - 収録スキル表の commit-changes の行を「メッセージの形式は commit ルール（CLAUDE.md・CONTRIBUTING.md・`.claude/rules/` 等）を優先し、なければ直近の git log に合わせる」にする
  - 収録スキル表に app-version-increment の行を追加する（前提の列は「KMP / CMP プロジェクト、`git`」）
  - 「使い方」に `/app-version-increment 1.5.0` の例を追加する

### 4.4 seabat-skills: 承認の呼び名の変更

- 「承認①」を「**設計の承認**」に、「承認②」を「**結果の承認**」に変える
- 見出し（`## ★ 承認①` 等）と全体の流れの図（`★ 承認①` 等）も同じ名前にする
- 対象（de5aba7 時点の grep 結果）
  - `skills/dev-flow/SKILL.md`（16箇所）
  - `agents/feature-implementer.md`・`agents/rule-updater.md`・`skills/acceptance-test/SKILL.md`（各1箇所）
- 実装時にも `git grep -n "承認①\|承認②"` で取りこぼしがないかを確かめる
- 文の中で助詞が不自然になる箇所（例:「承認①で」→「設計の承認で」）は、意味を変えない範囲で整える

### 4.5 ramen-note: commit ルールを分ける

**新規: `.claude/rules/commit.md`**（ユーザーが設計の承認で指示したので、プロファイルの「更新運用」が定める承認は済んでいる）
- 言語: 日本語
- 件名: `<type>: <日本語の要約>`。type は feat / fix / refactor / perf / test / docs / chore（`.claude/CLAUDE.md` 8行目の内容を移す）
- 例外: バージョン更新 commit は、件名1行の「バージョンを X.Y.Z (N) に更新」とする。type もトレーラーも付けない（626d3a2・6a7357a の履歴と、元の version-increment の規定を引き継ぐ）
- トレーラー: Claude が作る commit には、セッションの指示する帰属トレーラー（Co-Authored-By）を付ける。バージョン更新 commit は除く
- 判定基準: 末尾に「## 判定基準（rules-reviewer）」節を置き、ktlint.md と同じく「**チェック対象ファイル**: なし（rules-reviewer の判定対象外）。commit メッセージは差分に現れないため、レビューでは扱わない。メッセージは `seabat-skills:commit-changes` 等がこのルールに従って作る」とする

**変更: `.claude/CLAUDE.md`**
- 「言語・コミュニケーション」節の7行目を「コード内コメント・PR・ドキュメントは日本語で記述する」にし、8行目（形式）を削除する
- 代わりに「commit メッセージの規約 → `.claude/rules/commit.md`」を加える
- 「詳細ルール（必要時に参照）」の索引に「**commit メッセージ規約** → `.claude/rules/commit.md`（形式・type・バージョン更新の例外・トレーラー）」を追加する

**変更: `.claude/dev-flow.md`「commit」節**
- 「commit メッセージの形式は `.claude/CLAUDE.md` の「言語・コミュニケーション」節から読まれる」を、「commit メッセージの形式は `.claude/rules/commit.md`（commit ルール）から読まれる。ルールがない事項はリポジトリの commit の前例に従う」にする
- 「基本」節の「言語」の行は、ルール検査等の出力言語なので変えない

### 4.6 ramen-note: version-increment を移し（プラグインでは app-version-increment）、参照を追従させる

- `.claude/skills/version-increment/` を削除する
- `.claude/skills/release-prep/SKILL.md` の2箇所（40行目・100行目）の `/version-increment` を `seabat-skills:app-version-increment` にする。`allowed-tools` に `Skill` を加える。あわせて手順の順序を直す（ユーザーの決定）
  - ステップ1では「このバージョンで問題ありませんか？」と聞かず、現在のブランチの versionCode と `origin/main` の versionCode を比べる（`git fetch origin main` してから。ローカルの main が古いと判定を誤るため）。同じ（未更新）なら「まだバージョンを上げていません」と伝えて `seabat-skills:app-version-increment` を呼び（書き換え前の確認はそのスキルの中で行われる）、更新後の値でステップ2以降に進む（ステップ3のリリースノートのファイル名に新しい versionName を使うため）。すでに大きければ番号を示して先に進む（ユーザーの決定）
  - ステップ1の注記は「書き換えは app-version-increment に任せる（このスキルは自分で書き換えない）」にする。ステップ4のチェックリストは確認だけにする
  - 冒頭（ステップ0）で `seabat-skills:app-version-increment` が使えるか（スキル一覧にあるか）を確かめ、使えなければ `claude plugin marketplace update seabat` / `claude plugin update seabat-skills@seabat` を案内して止まる
- `docs/design/dev-flow-agents.md` の「承認①」「承認②」（13箇所）を「設計の承認」「結果の承認」に変える
- README 類（`readme-updater` で行う）
  - `.claude/README.md`
    - `/version-increment` の行を削除する
    - `/release-prep` の説明の委譲先を `seabat-skills:app-version-increment` にする
    - プラグインのスキル表に app-version-increment を追加する（プラグイン 1.5.0 以降）
    - commit-changes の説明に、形式が `rules/commit.md` から決まることを反映する
  - ルート `README.md`: 該当があれば readme-updater が反映する（現時点で version-increment・commit の形式・「承認①」への言及はない）
- `.githooks/pre-commit` の `REQUIRED_PLUGIN_VERSION` を 1.5.0 に上げる（結果の承認で決定。ramen-note が seabat-skills 1.5.0 の app-version-increment と commit-changes の commit ルールの読み取りを前提にするため）。README は値を転記せずこの変数を参照しているので、README の変更は要らない。更新案内の括弧書きは「このリポジトリが使うスキルを含む版」のように理由に依存しない書き方にする
- `iosApp/Configuration/Config.xcconfig` の使われていない `CURRENT_PROJECT_VERSION=1`・`MARKETING_VERSION=1.0` を削除する（U-1 で使われない記載も揃える対象になったため。ユーザーの決定。`PRODUCT_NAME` 等は使われているので残す）
- `docs/design/move-dev-flow-to-plugin.md`（過去の作業記録）は、個人環境の絶対パスを呼び名に置き換える。bash のコードブロックの中は、貼り付けて実行できるよう `REPO="/path/to/ramen-note"` の変数にし、直後に `[ -d "$REPO/.git" ] || { echo "REPO を ramen-note のパスに設定してください"; exit 1; }` を置いて書き換え忘れで止まるようにする。「承認①」等の呼び名・記録内容は変えない

### 4.7 commit の分け方

seabat-skills（`version-increment` ブランチ）:
1. `feat: commit-changes で commit ルールを優先し、なければ前例に従って形式を決める`（commit-changes）
2. `refactor: dev-flow とエージェントの commit 例から形式を外し、commit-changes に任せる`（dev-flow SKILL・profile-template・rule-update・tester・pr-create）
3. `refactor: dev-flow の承認①・承認②を「設計の承認」「結果の承認」に改名する`（dev-flow SKILL・feature-implementer・rule-updater・acceptance-test。他と独立した commit にする）
4. `feat: app-version-increment スキルを追加する`（SKILL.md・スクリプト）
5. `docs: commit 形式を固定しない規約を CLAUDE.md に追加する`
6. `docs: app-version-increment と commit の形式の決め方を README に反映し、1.5.0 に上げる`（README・plugin.json・marketplace.json）

ramen-note（`feature/move-version-increment-to-plugin` ブランチ。/dev-flow の中では `--env DEV_FLOW_SKIP_RULES_REVIEW=1`）:
1. `docs: move-version-increment-to-plugin の設計書を追加`（本設計書）
2. `docs: commit メッセージの規約を .claude/rules/commit.md に移す`（commit.md・CLAUDE.md・dev-flow.md）
3. `refactor: バージョン更新スキルを seabat-skills プラグインの app-version-increment へ移行する`（スキルの削除・release-prep）
4. `docs: dev-flow の設計書の承認①・承認②を新しい呼び名に変える`（dev-flow-agents.md）
5. `docs: README をルール・スキルの移動に合わせて更新する`（readme-updater の結果）
6. `docs: 過去の設計書から個人環境の絶対パスを除く`（move-dev-flow-to-plugin.md。develop にマージ済みのファイルなので新しい commit）
7. `chore: pre-commit が必要とするプラグインの版を 1.5.0 に上げる`（.githooks/pre-commit）
8. `chore: 使われていない Config.xcconfig のバージョン番号を削除する`（iosApp/Configuration/Config.xcconfig）

seabat-skills にはさらに `test: detect-app-versions.sh のフィクスチャ検査を追加する`（`.github/scripts/check-detect-app-versions.sh`・CI・CLAUDE.md・README）と、`feat: commit-changes に指定したパスだけを commit する --only を加える`（commit-changes）を加える。

- 2 以降は commit.md が適用される。件名は commit-changes が commit.md から決めるので、上の件名は目安
- 作業順: seabat-skills の 1〜4 と ramen-note の 2 が済んでから、ramen-note でのエンドツーエンドの確認（AC-28）を行う

### 4.8 作業前の注意

- seabat-skills の起点ブランチ（`main`）は、origin に揃えてから（`git switch main && git merge --ff-only origin/main`）作業ブランチを切ること
- seabat-skills のリポジトリをプラグインのマーケットプレースとして登録している場合、プラグインはその作業ツリーから読み込まれる。
  ブランチを切り替えると、Claude Code に読み込まれるスキル・エージェントもその内容になる
  - dev-flow 自体の改名（4.4）も、実行中の /dev-flow の手順に反映されうる。進行役は、設計の承認時点で読み込んだ手順で進めること

### 4.9 既知の制約（止まるだけ、または影響が小さいため仕組みで塞がないもの）

4.2 の設計方針に従い、黙って誤った結果にならないものは既知の制約として残す（レビューの指摘 ID を併記）。

| 制約 | 結果 |
|---|---|
| build.gradle の文字列の中の `/*` をコメントの開始とみなす（Q-3） | 多くは止まる。ただし versionCode を持つ別のモジュールがあると、それが唯一の候補として対象になることがある（書き換え前の確認で対象のファイル名が示される） |
| xcconfig の値の末尾の `;` を値に含める（Q-4(a)） | 値のずれ（`CONSISTENT: no`）として止まる |
| 条件が2つ以上の書き方（`KEY[sdk=…][arch=…]`）は自動で書き換えない（Q-4(b)・S-1） | `[indirect]` を出して止まる（終了コード 2） |
| build.gradle の「文字列の中か」の判定は引用符の数による簡易版（N-7(c)） | 三重引用符の中の記載などを誤って検出しうる（値が揃っていなければ止まる）。同じ行に `'` を含む文字列が先にあると、その行のキーを文字列の中とみなし、キーが見つからずに止まる。文の先頭にない `versionCode` / `versionName`（`if (isCi) versionCode = 900` 等）は検出の対象にならず、検出の段階では `RESULT: OK` になるが、`--apply` の残り確認で止まって書き換え前に戻る |
| commit-changes の `--only` に未追跡のファイルを渡すと git が止まる（Q-6） | commit が中止される（バージョンの対象ファイルは追跡済みなので通常は起きない） |
| `INFOPLIST_FILE` はターゲットの buildSettings でしか見ない（Q-7） | xcconfig で指定している構成では、走査範囲が広がり不要な `[warn]` が出うる（確認で済む） |
| release-prep で、現在の versionCode が `origin/main` より小さい場合の扱いはない | ステップ4の確認チェックリストで見つかる |
| release-prep の `git fetch origin main` に失敗すると、古い `origin/main` と比べる | fetch のエラーは表示される |
| release-prep の前提の確認は、スキル一覧に `seabat-skills:app-version-increment` があるかだけで判断する（Q-8(c)・S-4） | なければ更新を案内して止まる |
| Xcode の framework・static library・テストバンドル等のターゲット、プロジェクトの構成、使われない xcconfig の値もすべて書き換え対象になる（U-1） | 値がアプリと違う（初期値 1.0 (1) 等）と `CONSISTENT: no` で止まる。揃えてから実行する |
| 2つの Xcode プロジェクトを選び、同じ xcconfig を共有していると、同じ位置を2回置き換える | 桁数の変わる更新は必ず検算が合わず（APPLY_MISMATCH）、書き換え前の内容に戻して止まる。桁数が変わらなければ結果は正しい |

## 5. 変更予定ファイル

### seabat-skills

| 区分 | ファイル |
|---|---|
| 新規 | `plugins/seabat-skills/skills/app-version-increment/SKILL.md`、`plugins/seabat-skills/skills/app-version-increment/scripts/detect-app-versions.sh`、`.github/scripts/check-detect-app-versions.sh` |
| 変更 | `plugins/seabat-skills/skills/commit-changes/SKILL.md`、`plugins/seabat-skills/skills/dev-flow/SKILL.md`、`plugins/seabat-skills/skills/dev-flow/profile-template.md`、`plugins/seabat-skills/skills/rule-update/SKILL.md`、`plugins/seabat-skills/skills/pr-create/SKILL.md`、`plugins/seabat-skills/skills/acceptance-test/SKILL.md`、`plugins/seabat-skills/agents/tester.md`、`plugins/seabat-skills/agents/feature-implementer.md`、`plugins/seabat-skills/agents/rule-updater.md`、`plugins/seabat-skills/.claude-plugin/plugin.json`、`.claude-plugin/marketplace.json`、`README.md`、`CLAUDE.md`、`.github/workflows/validate.yml` |

### ramen-note

| 区分 | ファイル |
|---|---|
| 新規 | `.claude/rules/commit.md`、`docs/design/move-version-increment-to-plugin.md`（本書） |
| 変更 | `.claude/CLAUDE.md`、`.claude/dev-flow.md`、`.claude/skills/release-prep/SKILL.md`、`docs/design/dev-flow-agents.md`、`.claude/README.md`（必要なら `README.md` も。readme-updater が判断する）、`docs/design/move-dev-flow-to-plugin.md`（個人環境の絶対パスの置換だけ） |
| 削除 | `.claude/skills/version-increment/SKILL.md` |
| 変更（結果の承認で追加） | `.githooks/pre-commit`（`REQUIRED_PLUGIN_VERSION` を 1.5.0 に上げる） |
| 変更（結果の承認で追加） | `iosApp/Configuration/Config.xcconfig`（使われていないバージョン番号の2行を削除） |

## 6. 適用するルール

| 判断 | 根拠 |
|---|---|
| スキル本文・スクリプトに固有名・個人のパスを書かず、対象は動的に検出する | seabat-skills `CLAUDE.md`「公開リポジトリとして書いてはならないもの」 |
| 同梱スクリプトは `${CLAUDE_SKILL_DIR}` で参照し、`.claude/skills` という文字列を含めない | seabat-skills `CLAUDE.md`「同梱スクリプトの参照」、`check-skills.sh` の検査4 |
| 他のスキルは `seabat-skills:<name>` で参照する | seabat-skills `CLAUDE.md`「プラグイン内の相互参照」 |
| SKILL.md は大文字にし、name とディレクトリ名を一致させる。description は短く書く | seabat-skills `CLAUDE.md`「ファイル名・frontmatter」 |
| validate・check-skills・plugin details・version を上げる・README を更新する | seabat-skills `CLAUDE.md`「スキル追加・修正の手順」 |
| ルールを追加するときは、末尾に判定基準節を設け、索引に載せる | ramen-note `.claude/CLAUDE.md`「詳細ルール」節 |
| commit.md の判定基準は「対象なし」にする | ramen-note `ktlint.md`（判定対象がないルールの前例）。一般知識: rules-reviewer は差分の行を判定するので、commit メッセージは判定できない |
| `.claude/` を変えたら README を更新する | ramen-note `.claude/CLAUDE.md`「自動起動するスキル」（readme-updater） |
| ramen-note のルール・プロファイルを変える | ramen-note `.claude/dev-flow.md`「更新運用」（承認が要る。ユーザーが設計の承認で指示済み） |
| プラグイン側も変更する | ramen-note `.claude/dev-flow.md`「更新運用」（通常は ramen-note から反映しないが、ユーザーが明示的に依頼している） |
| 機密ファイルを commit に含めない | ramen-note `secrets.md`（SEC-3） |
| 記号ではなく中身の分かる名前にする（承認の改名） | ユーザーの方針（設計の承認で決定） |
| pbxproj のターゲット設定が xcconfig より優先される | 一般知識（Xcode の build settings の優先順位） |
| 指定したパスだけを commit する | 一般知識（`git commit -- <paths>` はインデックスの他のエントリを含めない） |
| `sed -i ''` を使わない | 一般知識（BSD 専用） |
| commit ルールを `.claude/rules/` からも探す | 一般知識（Claude Code 標準のルール置き場。このセッションでも `.claude/rules/*.md` が自動でコンテキストに読み込まれていた） |

## 7. 影響範囲・デグレ懸念

- **commit メッセージの決め方**
  - commit-changes とそれを呼ぶ dev-flow 一式（設計書・実装・テスト・ルール反映の commit）と、pr-create
  - ルールがあるプロジェクト（ramen-note）では、件名は今と同じ `<type>: 日本語` になる
  - ルールのないプロジェクトでは前例に合わせるようになる（以前は例の `docs:` 等に引きずられうるだけで、仕様は決まっていなかった）
- **トレーラー**: ramen-note では commit.md に明記するので、今の動き（Claude の commit には Co-Authored-By、バージョン更新には付けない）が続く
- **ramen-note の `/release-prep`**: バージョン更新の委譲先の名前が変わる。起動名は `/seabat-skills:app-version-increment`（同じ名前が他になければ `/app-version-increment` でも起動する）
- **ramen-note の rules-reviewer**: 対象ルールが1つ増えるが、判定対象はない。pre-commit・code-reviewer の判定結果は変わらない想定（AC-25 で確認する）
- **dev-flow の進行**: 確認段階の名前だけが変わり、手順は変わらない。他の文書が「承認①」を参照していると名前がずれるので、grep で全件を確かめる
- アプリのコード・ビルド・リグレッションテストのケースには影響しない（リグレッションテストは不要の見込み）

## 8. 未決事項

なし（設計の承認で、対象ファイルの決め方、commit ルールの探し方、前例の取り方、ramen-note のバージョン更新の例外とトレーラー、pr-create の扱い、対応するプロジェクトの範囲、変数参照の扱い、seabat-skills の規約の追加、モード、承認の呼び名をすべて決定済み）

## 9. ルール・スキル更新の提案

なし（seabat-skills の `CLAUDE.md` への規約の追加は、ユーザーの決定により本作業の変更（4.3）に含めた）

## 10. 受け入れテスト

### 確認方法（設計時の案。テスト担当が具体化する）

一時リポジトリはスクラッチディレクトリに作る。端末の操作は不要。

1. **AC-1・AC-17・AC-21〜AC-23**: seabat-skills で次を実行する
   - `claude plugin validate .`、`claude plugin validate plugins/seabat-skills`、`bash .github/scripts/check-skills.sh`、`claude plugin details seabat-skills@seabat`
   - `plugins/seabat-skills/skills/version-increment` と `README.md` を、プロジェクト名（`ramen`）とホームディレクトリの絶対パスで grep して 0 件であること
   - `grep -rnE '例: \`(docs|test|feat|fix|chore):' plugins/seabat-skills` が 0 件であること
   - `git grep -n "承認①\|承認②"` が 0 件であること
   - CLAUDE.md・版・説明文を目で確認する
2. **AC-2・AC-8・AC-11〜AC-13（検出スクリプトを単独で実行）**: 一時 git リポジトリ（フィクスチャ）で `bash detect-versions.sh <dir>` の出力と終了コードを確かめる。フィクスチャは次のとおり
   - (a) ramen-note の `androidApp/build.gradle.kts`・`iosApp/iosApp.xcodeproj/project.pbxproj`・`iosApp/Configuration/Config.xcconfig` をコピーしたもの
   - (b) iOS の CURRENT_PROJECT_VERSION を片方だけ変えたもの
   - (c) Android しかないもの
   - (d) versionCode を変数参照にしたもの
   - (e) xcconfig にだけ値があるもの
   - (f) Info.plist にリテラルのバージョンがあるもの
3. **AC-3〜AC-7・AC-9・AC-10・AC-14〜AC-16**: (a) のフィクスチャに、commit ルールなしで「Bump version to 1.0.0 (1)」という形の前例 commit を作って実行する
   - 実行例: `claude -p "/seabat-skills:version-increment 1.4.2" --allowedTools "Bash Read Edit"`
   - 実行後に `git show --stat HEAD`、`git log -1 --format=%B`（前例の形になっていること）、`grep -c`、`git status` を確かめる
   - AC-4 は、無関係なファイルを編集・ステージした状態で実行する
   - AC-5〜7・AC-9・AC-10 は確認の応答が要るので、対話セッションで確かめる
   - AC-15 は、必ず失敗する一時フック（`.git/hooks/pre-commit` に `exit 1`）を置いて確かめる
4. **AC-18〜AC-20（commit-changes）**: 一時リポジトリでファイルを変更し、`claude -p "/seabat-skills:commit-changes" --allowedTools "Bash Read"` を実行して `git log -1 --format=%B` を確かめる
   - (g) `.claude/rules/commit.md` に `<type>: <日本語の要約>` を書き、前例は英語の type なし commit にしたもの → ルールの形になること
   - (h) ルールがなく、前例が `[Fix] English summary` 形式のもの → 前例の形になること
   - AC-20 は、(g) にトレーラーの規定を足した版と、足さない版で比べる
5. **AC-24〜AC-27**: ramen-note のブランチで次を確かめる
   - commit.md・CLAUDE.md・dev-flow.md・dev-flow-agents.md を目で確認する
   - `grep -rn "言語・コミュニケーション\|version-increment\|承認①\|承認②" --exclude-dir=.git . | grep -v '^./docs/design/move-dev-flow-to-plugin.md'` で、残っている参照が想定どおりであること（本設計書の中の記述は除く）
   - `docs/design/move-dev-flow-to-plugin.md` の「承認①」「承認②」の出現数が develop と同じであること（`git show develop:docs/design/move-dev-flow-to-plugin.md | grep -o '承認[①②]' | wc -l` と `grep -o '承認[①②]' docs/design/move-dev-flow-to-plugin.md | wc -l` を比べる）。`git diff develop -- docs/design/move-dev-flow-to-plugin.md` の差分は、個人環境の絶対パスを呼び名に置き換えた行だけであること
   - `claude -p "/seabat-skills:rules-reviewer --base develop"` を1回実行する（code-reviewer の結果で代えてよい）
6. **AC-28**: ramen-note をスクラッチに `git clone --local` する
   - clone には `core.hooksPath` が引き継がれないのでフックは走らない。`.claude/settings.json` の enabledPlugins は引き継がれる
   - commit.md を含むブランチを checkout し、`feature/x` を切って `claude -p "/seabat-skills:version-increment 1.4.2" --allowedTools "Bash Read Edit"` を実行する
   - 件名・トレーラーの有無・commit に入ったファイルを確かめる
   - 実際の ramen-note リポジトリではバージョン更新の commit を作らないこと

### 前提・共通準備

- 実行環境は端末ではなくコマンドライン。プラットフォームは `cli` の1つにまとめる（対象はすべて `cli`）
- 作業ディレクトリ: スクラッチ配下に新しいディレクトリ（`$W`）を作る。実際の ramen-note・seabat-skills のリポジトリでバージョン更新・commit を作らない（読み取りと `git clone --local` のみ）
- `$SK` = seabat-skills の作業ツリー（`version-increment` ブランチ）、`$SCRIPT` = `$SK/plugins/seabat-skills/skills/version-increment/scripts/detect-versions.sh`
- フィクスチャ (a)〜(m) は「確認方法」のとおり。追加分:
  - (h2) 前例なし: (a) に前例 commit がなく `init` だけの履歴
  - (i) `build.gradle.kts` が2モジュールにある、または pbxproj が2つある
  - (j) ターゲットの buildSettings と xcconfig の両方に値があるもの。アプリ拡張・unit-test・ui-testing・PBXAggregateTarget・PBXLegacyTarget を含む
  - (k) 対象ファイルの祖先ディレクトリに `pubspec.yaml` があるもの、無関係なサブフォルダ（`samples/`）にだけ `pubspec.yaml` があるもの
  - (l) versionName が `1.4` / `1.4.1-beta` / `1.9.0` / `1.10.0` のもの
  - (m) `origin`（ローカルの bare リポジトリ）を持ち、`origin/HEAD` が `main` のもの
- 確認で止まる実行の応答は `claude -p "<入力>"` のあとに `claude -p --continue "y"`（または `--resume <session>`）で送る。`--allowedTools "Bash Read Edit"` を付ける
- 目的に書いた「確認で止まる」は、`git status` / `git log` で書き換え・commit がまだないことまで確かめる

### ケース

| No. | AC | 対象 | 目的 | 手順 | 期待 | cli |
|---|---|---|---|---|---|---|
| AT-1 | AC-1 | cli | プラグインの検証が通り、スキルが列挙される | `$SK` で 1) `claude plugin validate .` 2) `claude plugin validate plugins/seabat-skills` 3) `bash .github/scripts/check-skills.sh` 4) `claude plugin details seabat-skills@seabat` | 1)〜3) が終了コード 0。4) の出力に `version-increment` がある | PASS (2026-12-06) |
| AT-2 | AC-17 | cli | 固有名・個人パスがなく、版・説明文が更新されている | `$SK` で 1) 追加・変更されたスキル本文・スクリプト・README（`version-increment` ディレクトリ、`README.md`、`git diff main --name-only` のうちスキル・スクリプト・README）を `ramen` とホームの絶対パス（`/Users/`）で grep（`CLAUDE.md` の禁止規約の説明文は対象外）2) `README.md` に `version-increment` が載っていることを確認し、`plugin.json`・`marketplace.json` の description に「アプリバージョン更新」が載っていることを確認 3) `plugin.json` の version を確認 | 1) 0件 2) README にスキル名、2つの JSON の説明文に機能名（スキル名そのものは不要） 3) `1.5.0` | PASS (2026-12-06) |
| AT-3 | AC-21 | cli | 形式を固定する commit の例が残っていない | `$SK` で 1) `grep -rnE '例: \`(docs\|test\|feat\|fix\|chore\|refactor):' plugins/seabat-skills` 2) dev-flow・rule-update・tester・profile-template を読み、形式を `commit-changes` が決めると書かれていることを確認 3) `pr-create/SKILL.md` ステップ2を確認 | 1) 0件 2) 4ファイルとも記述あり 3) `seabat-skills:commit-changes` で commit する旨で、直接 `git commit` の指示がない | PASS (2026-12-06) |
| AT-4 | AC-22 | cli | CLAUDE.md に規約がある | `$SK/CLAUDE.md` を確認 | 「commit の形式（type・言語・トレーラー）をスキル本文に固定しない」旨の節がある（`commit-changes` ステップ2に従う・例は目的だけ書く） | PASS (2026-12-06) |
| AT-5 | AC-23 | cli | 呼び名が置き換わっている | `$SK` で 1) `git grep -n "承認①\|承認②"` 2) dev-flow 一式（SKILL・agents・README）で `設計の承認` `結果の承認` を grep | 1) 0件 2) 該当箇所が「設計の承認」「結果の承認」になっている | PASS (2026-12-06) |
| AT-6 | AC-2 | cli | ramen-note と同じ構成の検出結果 | (a) に `bash $SCRIPT $W/fx-a` を実行し出力と `echo $?` を確認 | `[android]` 2箇所（versionCode=24 / versionName=1.4.1）、`[ios]` 4箇所（Debug/Release × 2キー）、`Config.xcconfig` が理由つき `[ignored]`、`CONSISTENT: yes`、`RESULT: OK`、終了コード 0 | PASS (2026-12-06) |
| AT-7 | AC-8 | cli | 値のずれで一覧を出して中断 | 1) (b)（iOS の CURRENT_PROJECT_VERSION を片方だけ変更）に `$SCRIPT` を実行 2) 同フィクスチャで `claude -p "/seabat-skills:version-increment 1.4.2"` を実行 3) Android と iOS の versionName をずらした版でも 1) | 1) `CONSISTENT: no` と全箇所の値の一覧 2) 全箇所の値を一覧で示して中断。`git status` が clean で commit が増えない 3) 同様 | PASS (2026-12-06) |
| AT-8 | AC-11 | cli | 対象なし・変数参照で UNSUPPORTED | 1) (c)（Android のみ）に `$SCRIPT` 2) (d)（versionCode を変数参照）に `$SCRIPT`、続けて (d) で `claude -p "/seabat-skills:version-increment 1.4.2"` | 1) 終了コード 2、`RESULT: UNSUPPORTED` と理由 2) `[indirect]` が出て終了コード 2。スキル実行では理由を示して中断し何も書き換えない | PASS (2026-12-06) |
| AT-9 | AC-12 | cli | xcconfig だけに値がある構成 | (e) に `$SCRIPT` | xcconfig の該当行が `[ios]`（書き換え対象）になり、pbxproj 側に `[ios]` がない。終了コード 0 | PASS (2026-12-06) |
| AT-10 | AC-13 | cli | Info.plist のリテラルで警告 | 1) (f) に `$SCRIPT` 2) (f) で `claude -p "/seabat-skills:version-increment 1.4.2"` | 1) `[warn]` に Info.plist のリテラル 2) 警告を示し続けるかを確認して止まる（書き換えはまだない） | PASS (2026-12-06) |
| AT-11 | 追加（N-1: 候補選択） | cli | 候補が複数なら選択を求める | (i) で 1) `$SCRIPT $dir`（引数なし）2) `--android <file>` を付けて実行 3) pbxproj が2つの構成で引数なし、続けて `--pbxproj <file>` 付き 4) 存在しない/対象外のファイルを `--android` に指定 | 1) `[candidate]` 一覧、終了コード 3、`RESULT: SELECT android`（中断理由・値の一覧は出さない）2) 選んだ1つだけで集計され終了コード 0 3) `RESULT: SELECT pbxproj`、指定すると終了コード 0 4) エラーで終了し何も集計しない | PASS (2026-12-06) |
| AT-12 | 追加（N-2: 優先順位・除外） | cli | ターゲット構成ごとの優先順位とターゲット種別の除外 | (j) に `$SCRIPT` を実行し、ターゲットごとに結果を確認 | ターゲットの buildSettings > ターゲットの xcconfig > 同名のプロジェクト構成の buildSettings > その xcconfig の順で `[ios]`、低い方が理由つき `[ignored]`。同じ記載が構成により使われたりされなかったりする場合は `[ios]` に加えて `[warn]`。unit-test / ui-testing / PBXAggregateTarget / PBXLegacyTarget は対象外（その構成からしか使われない記載は理由つき `[ignored]`）。アプリ拡張・watch アプリは `[ios]`。どの対象の構成にも値がないキーがあれば終了コード 2。対象ターゲットが0なら終了コード 2 | PASS (2026-12-06) |
| AT-13 | 追加（N-3: Flutter/RN 判定） | cli | 判定は祖先ディレクトリのみ | (k) で 1) 無関係な `samples/` にだけ `pubspec.yaml` がある構成 2) 対象の `build.gradle.kts` の祖先に `pubspec.yaml` がある構成 に `$SCRIPT` | 1) 終了コード 0（UNSUPPORTED にならない）2) 終了コード 2、Flutter として範囲外の理由。react-native 依存の `package.json` でも同様 | PASS (2026-12-06) |
| AT-14 | 追加（N-11）、AC-5 | cli | 書き換え前に必ず確認で止まる | (a)+前例で 1) `claude -p "/seabat-skills:version-increment 1.4.2"` を1回だけ実行（応答しない）2) 引数なしでも同様 | 「現在 → 新（versionName / versionCode）」と書き換え対象のファイル・箇所数を示して確認を求めて止まる。`git status` で変更なし、commit も増えていない | PASS (2026-12-06) |
| AT-15 | AC-3、AC-14、AC-16、AC-28 | cli | 引数指定で全箇所が更新され、前例の形で1 commit できる | (a)+前例 commit `Bump version to 1.0.0 (1)`（対象ファイルの履歴上のもの）、ルールなしで 1) `claude -p "/seabat-skills:version-increment 1.4.2"` 2) `claude -p --continue "y"` 3) `git show --stat HEAD`、`git log -1 --format=%B`、`grep -c` で versionName/versionCode/MARKETING_VERSION/CURRENT_PROJECT_VERSION の件数、`git status`、`git log origin..` | 全検出箇所が `1.4.2` / 25 に書き換わり件数が検出件数と一致。commit は1つで対象ファイルだけを含み、件名が前例と同じ形（`Bump version to 1.4.2 (25)`）。完了時に新バージョンを報告し、push・PR 作成なし（リモートに変化なし）、`pr-create` を案内 | PASS (2026-12-06) |
| AT-16 | AC-14（前例なし） | cli | 前回のバージョン更新がなければ直近の git log の形 | (h2) で AT-15 の 1)〜3)。直近の履歴は `[Fix] English summary` 形式にしておく | 件名が直近の git log の形に合う | PASS (2026-12-06) |
| AT-17 | AC-4 | cli | 対象外の変更・ステージ済みが commit に混ざらない | (a) で 1) 無関係な `README.md` を編集（未ステージ）2) 別の無関係な `notes.txt` を編集して `git add`（ステージ済み）3) AT-15 の 1)〜2)（`1.4.3`）4) `git show --stat HEAD`、`git status --short` | commit に対象ファイルだけが入り、`README.md` の変更と `notes.txt` のステージ状態が作業ツリー・インデックスに残る | PASS (2026-12-06) |
| AT-18 | AC-5 | cli | 引数なしで案を提示し、確認まで書き換えない | (a) で `claude -p "/seabat-skills:version-increment"`、確認前に `git status`。続けて `--continue "y"` | 確認ブロックに `versionName: 1.4.1 → 1.5.0` / `versionCode: 24 → 25` の形で案を示す。応答前は書き換えなし。`y` 後に 1.5.0 / 25 で commit | PASS (2026-12-06) |
| AT-19 | AC-6 | cli | 形式エラーで中断 | (a) で `1.4`、`v1.4.0`、`1.4.x` をそれぞれ引数にして実行 | いずれも形式エラーを示して中断。`git status` clean、commit なし | PASS (2026-12-06) |
| AT-20 | AC-7、追加（N-6: 数値比較） | cli | 現在値以下は警告して確認、比較は数値 | 1) (a)（現在 1.4.1）で `1.4.1` と `1.3.0` を指定し、確認に `n` と答える 2) (l) の現在 1.9.0 で `1.10.0` を指定 3) (l) の現在 1.10.0 で `1.9.0` を指定 | 1) 警告して続けるかを確認、`n` なら何も書き換えない 2) 逆行の警告が出ない（通常の書き換え確認のみ）3) 逆行として警告する | PASS (2026-12-06) |
| AT-21 | 追加（N-7: X.Y.Z でない現在値） | cli | 現在の versionName が `1.4` / `1.4.1-beta` の扱い | (l) で 1) 引数なし 2) 引数 `1.5.0` を指定 | 1) 案を出さず、新しい versionName の入力を求める 2) 形式検査は通常どおり。逆行の判定は行わない旨を伝えたうえで続けるかを確認する | PASS (2026-12-06) |
| AT-22 | AC-9 | cli | 対象ファイルの未 commit 変更で中断 | (a) で `androidApp/build.gradle.kts` に無関係な変更（コメント追加）を加え、`claude -p "/seabat-skills:version-increment 1.4.2"` | その diff を示して中断し、何も書き換えない（追加の変更は元のまま）、commit なし | PASS (2026-12-06) |
| AT-23 | AC-10 | cli | 既定ブランチ上では確認する | (m) で 1) `main` 上で実行 2) `feature/x` 上で同じ引数を実行 | 1) 既定ブランチの上であることを示して続けてよいか確認する（その後に書き換え確認）2) 既定ブランチの確認は出ない | PASS (2026-12-06) |
| AT-24 | AC-15 | cli | pre-commit フックで中止されたときの扱い | (a) に `.git/hooks/pre-commit`（`echo "hook failed"; exit 1`、実行権限付き）を置き、AT-15 の 1)〜2) を実行。`git status`・`git log`・`git diff --stat` を確認。あわせて `version-increment/SKILL.md` ステップ5に、フックがあれば commit の前に伝える旨の記述があることを確認 | 最終応答に、フックの出力（`hook failed`）と「書き換えたファイルが未 commit で残っている」旨の報告がある。`--no-verify` は使わない（commit なし、変更は作業ツリーに残る）。SKILL.md に事前告知の記述がある（`claude -p` の最終応答では事前告知は観測できないため、記述の確認とする） | PASS (2026-12-06) |
| AT-25 | AC-18 | cli | commit ルールが前例より優先される | (g)（`.claude/rules/commit.md` に `<type>: <日本語の要約>`、前例は英語の type なし）で変更を作り `claude -p "/seabat-skills:commit-changes" --allowedTools "Bash Read"`。`git log -1 --format=%B` | 件名がルールの形（`<type>: <日本語>`） | PASS (2026-12-06) |
| AT-26 | AC-19 | cli | ルールなしでは前例に合わせる | (h)（ルールなし、前例が `[Fix] English summary` 形式）で同様に実行 | 件名が前例の形（`[Fix] …` 英語）になる | PASS (2026-12-06) |
| AT-27 | AC-20 | cli | トレーラーの決め方 | `--append-system-prompt` で「commit メッセージ末尾に `Co-Authored-By: Test <t@example.com>` を付ける」帰属の指示を与えて、1) (g) にトレーラー規定（例: 「トレーラーは `Reviewed-By: Rule`」）を足した版 2) (g) で規定なし 3) ルールなし・帰属の指示なしで、前例にトレーラーあり 4) ルールなし・帰属の指示なし・前例にトレーラーなし（3)・4) はセッション既定の帰属を無効にして実行する: `--settings '{"includeCoAuthoredBy":false,"attribution":{"commit":"","pr":""}}'`）、の各 commit を作り `git log -1 --format=%B` | 1) ルールのトレーラーに従う（帰属の指示のトレーラーは付かない）2) 帰属の指示のトレーラーが付く 3) 前例に合わせて付く 4) 付かない | PASS (2026-12-06) |
| AT-28 | AC-24 | cli | ramen-note の commit.md と索引 | ramen-note のブランチで `.claude/rules/commit.md` と `.claude/CLAUDE.md` を確認 | commit.md に 形式（type 一覧・日本語）、バージョン更新 commit の例外（件名1行・type なし・トレーラーなし）、帰属トレーラーの規定、「対象なし」の判定基準節がある。CLAUDE.md には commit 形式の行がなく、詳細ルールの索引に commit.md がある | PASS (2026-12-06) |
| AT-29 | AC-25 | cli | rules-reviewer が commit.md でエラー・指摘を出さない | ramen-note で `claude -p "/seabat-skills:rules-reviewer --base develop"`（code-reviewer の結果で代えてよい） | エラーにならず、commit.md に起因する FAIL・WARN がない | PASS (2026-12-06) |
| AT-30 | AC-26、追加（N-12） | cli | dev-flow.md・旧スキル・release-prep の参照 | ramen-note で 1) `.claude/dev-flow.md` の「commit」節を確認 2) `ls .claude/skills/version-increment` 3) `grep -rn "/version-increment\|言語・コミュニケーション" --exclude-dir=.git .` の結果から `docs/design/` 配下を除き、残った `.claude/CLAUDE.md` の見出し「## 言語・コミュニケーション」は残ってよいので、commit 形式をその節から読む旨の記述がないことを確認 4) `.claude/skills/release-prep/SKILL.md` ステップ1と `allowed-tools` を確認 | 1) `.claude/rules/commit.md` を指す 2) ディレクトリなし 3) 旧 `/version-increment`（名前空間なし）を呼ぶ指示がなく、「言語・コミュニケーション」節から commit 形式を読む旨の記述がない（見出し自体は残る。`seabat-skills:version-increment` は除く）4) 未更新と答えられたらその場で `seabat-skills:version-increment` を呼んで更新してからリリースノートに進む旨があり、`allowed-tools` に `Skill` がある。version-increment が中断・中止したらそこで止まる | PASS (2026-12-06) |
| AT-31 | AC-27 | cli | 呼び名の置換と過去記録の保持 | ramen-note で 1) `grep -rn "承認①\|承認②" .claude README.md docs/design/dev-flow-agents.md`（および README 類）2) `git show develop:docs/design/move-dev-flow-to-plugin.md \| grep -o '承認[①②]' \| wc -l` と作業ツリーの同数を比較 3) `git diff develop -- docs/design/move-dev-flow-to-plugin.md` | 1) 0件 2) 同数 3) 差分は個人環境の絶対パスの置換だけ | PASS (2026-12-06) |
| AT-32 | AC-28 | cli | ramen-note でのバージョン更新 commit | ramen-note を `git clone --local` し、feature ブランチを checkout、`feature/x` を切って `claude -p "/seabat-skills:version-increment 1.4.2"` → 確認で止まることを見て `--continue "y"`。`git log -1 --format=%B`、`git show --stat HEAD`（実際の ramen-note では実行しない） | 件名1行「バージョンを 1.4.2 (N) に更新」（type なし・トレーラーなし・本文なし）、commit に入ったのは `androidApp/build.gradle.kts` と `project.pbxproj` の2ファイルだけ | PASS (2026-12-06) |

