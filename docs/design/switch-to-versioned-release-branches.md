# リリースを Git Flow 標準の release/x.y.z 運用に変える 設計ドキュメント

## 1. 目的・背景

- 今は1本の `release` ブランチを使い続け、`release` への push（PR のマージ）で GitHub Actions が Google Play の内部テストと
  TestFlight の内部テストへ配信している（`.github/workflows/android-release.yml:9`・`ios-release.yml:10` の `push: branches: [release]`）
- これを Git Flow 標準の運用（版ごとに `develop` から `release/x.y.z` を作り、内部テストで確かめてから `main` と `develop` へ
  マージし、タグを付けて `release/x.y.z` を消す）に変える。Git Flow を知っていれば、どのブランチを作ればよいかが分かるようにする
- 配信のきっかけは「`release/**` への push」（利用者と決定済み。`main` への push・タグの push は採らない。内部テストで確かめてから
  `main` に入れる順序を保つため）
- README には各ブランチの説明を書かず、「ブランチ戦略」の章から Git Flow の記事
  （https://nvie.com/posts/a-successful-git-branching-model/ ）へリンクする（利用者と決定済み）

## 2. スコープ / スコープ外

### スコープ

- 2つのリリースワークフローのきっかけを `release/**` への push に変え、**ブランチを作っただけの push では動かない**条件を加える
  （コメントも新しい運用に合わせる）
- `docs/release-automation.md` を新しい運用（作成 → 準備の PR → 配信 → 修正のたびにビルド番号を上げる → 終了）に書き直す。
  GitHub の設定（Ruleset・Environment）の手順と、古い `release` からの移行手順を含める
- `README.md` に「## ブランチ戦略」の章を「AI 支援開発」と「セットアップ」の間に足す。「AI 支援開発」表のリリースの行と、
  「セットアップ」の「ストアへのリリース」節の `release` を `release/x.y.z` に直す
- GitHub 側の設定（リポジトリの外）: Ruleset の対象、Environment `google-play`・`app-store-connect` の Deployment branches、
  古い `release` ブランチの扱い（変更の方法は未決事項 3）

### スコープ外

- アプリのコード（`sharedLogic/`・`sharedUI/`・`androidApp/`・`iosApp/` 等）・`fastlane/`・composite action の変更
  （lane はブランチ名を見ていないため変更不要）
- 過去の設計書（`docs/design/add-ios-testflight-upload.md` ほか）の書き換え。当時の判断の記録なので残す（一般知識: 設計記録は履歴として改変しない）
- プラグイン seabat-skills のスキル（`create-pr-to-release`・`increment-app-version`）の変更。ramen-note からは反映しない
  （プロファイルの「更新運用」）。必要な変更は 9 節の提案として示す
- hotfix ブランチ（`hotfix/*`）からのストア配信。今回のきっかけは `release/**` だけ。急ぎの修正も `release/x.y.z` を作って同じ流れで出す
- `release/x.y.z` の作成・終了（`main`・`develop` へのマージ、タグ、削除）の自動化（スクリプト・ワークフロー・スキル）。
  今回は手順書に手作業の手順として書く（未決事項 4）
- この feature ブランチでのストアへの実際の配信（番号を消費し取り消せないため。初回は次の実際のリリースで行う）

## 3. 受け入れ条件

ストアへの配信と GitHub の設定はこのブランチの中では確かめられない（配信は番号を消費し取り消せない。設定はリポジトリの外）。
そのため、手元のファイルで確かめる条件（3.1）、GitHub の設定を変えた後・最初の `release/x.y.z` を作る前に確かめる条件（3.2）、
次の実際のリリースで確かめる条件（3.3）に分ける。3.3 はこのブランチの受け入れテストでは「次のリリースで確認」として扱う。

### 3.1 このブランチで確認する条件

| ID | 受け入れ条件 | 検証 |
|---|---|---|
| AC-1 | `android-release.yml`・`ios-release.yml` のどちらも、きっかけが `push` の `branches: ['release/**']` だけ（`workflow_dispatch` なし）で、ジョブ `upload` に「ブランチを作った push では動かない」条件（`if: ${{ !github.event.created }}`）がある。YAML として解析できる（`ruby -ryaml` で読める。`actionlint` があれば警告なし） | [端末] |
| AC-2 | 2つのワークフローの `git diff`（develop との比較）が、`on.push.branches`・ジョブの `if`・`concurrency.group`（作成かどうかを含める。4.2）・コメントの変更だけで、`environment`・`concurrency.cancel-in-progress`・`timeout-minutes`・`runs-on`・`permissions`・`steps` は変わらない | [端末] |
| AC-3 | 2つのワークフローのコメントが新しい運用（`release/x.y.z` への PR のマージで動く・ブランチの作成では動かない）を説明しており、単独の `release` ブランチを前提にした記述（例: 「release ブランチへのマージで」「release ブランチだけが使える Environment」）が残っていない | [端末] |
| AC-4 | `docs/release-automation.md` に、リリースの流れ（`develop` の先頭から `release/x.y.z` を作る → 作業ブランチからバージョン更新・ノートの PR → マージで配信 → 修正は PR ごとにビルド番号を上げる → `main` への PR・タグ（`x.y.z`、先頭の `v` なし）・`develop` への PR → `release/x.y.z` の削除 → ストアでの公開は手動）が、手順とコマンドの例付きで書かれている | [端末] |
| AC-5 | `docs/release-automation.md` に次の2つの注意が書かれている: ①ブランチを作った push では配信されない（作成の push に新しい commit を含めても配信されないため、バージョン更新は作成後の PR で入れる）②`release/x.y.z` へ修正を入れるたびに、ビルド番号（Android の `versionCode` / iOS の `CURRENT_PROJECT_VERSION`）を上げないと「番号が使用済み」で失敗する（上げ方と、上げ忘れたときの症状・対処を含む） | [端末] |
| AC-6 | `docs/release-automation.md` に、GitHub の設定（Ruleset の対象と規則、Environment 2つの Deployment branches を `release/*` にすること）と、古い `release` からの移行手順（未決事項 5 で決めた扱い）が書かれている。単独の `release` ブランチを前提にした記述（バッククォートで囲んだ `release`、「release へ」「release に」で検索して見つかる行）が、移行手順の中で古いブランチを指す箇所を除いて残っていない | [端末] |
| AC-7 | `README.md` の「## ブランチ戦略」が「## AI 支援開発」と「## セットアップ」の間にあり、Git Flow の記事 `https://nvie.com/posts/a-successful-git-branching-model/` へのリンクを含み、各ブランチ（`main`・`develop`・`feature/*` 等）ごとの説明を持たない | [端末] |
| AC-8 | `README.md` の「AI 支援開発」表のリリースの行と「ストアへのリリース」節が、`release/x.y.z` への PR のマージで配信されることを述べており、単独の `release` ブランチを指していない。`README.md` と `docs/release-automation.md` の相対リンクがすべて実在するファイルを指す | [端末] |
| AC-9 | 差分に、アプリのコードのパス（プロファイルの「アプリのコード」節）・`fastlane/`・`.github/actions/`・既存の `docs/design/*.md`（この設計書を除く）が含まれない | [端末] |

### 3.2 GitHub の設定を変えた後（最初の `release/x.y.z` を作る前）に確認する条件

| ID | 受け入れ条件 | 検証 |
|---|---|---|
| AC-10 | Environment `google-play`・`app-store-connect` の Deployment branches が、どちらも `release/*`（type: branch）の1件だけで、`release` を含まない（`gh api repos/{owner}/{repo}/environments/<名前>/deployment-branch-policies` で確かめる） | [端末] |
| AC-11 | `release/x.y.z` を対象にした Ruleset があり、規則が未決事項 2 で決めたとおりになっている（推奨案なら: 対象 `refs/heads/release/**/*`、PR 必須・承認 1 件・コードオーナーのレビュー・force push 禁止、削除は禁止しない、Admin の迂回は「For pull requests only」）。`develop`・`main` の規則（PR 必須・承認 1 件・コードオーナー・削除禁止・force push 禁止、Admin の迂回は PR のみ）は変わらない | [端末] |
| AC-12 | AC-11 と同じ規則の一時的な Ruleset（対象 `refs/heads/ruleset-check/**/*`）のもとで、既存の commit（`origin/develop` の先頭）を指すブランチ `ruleset-check/x` を push で作れる。そのブランチへ PR を経ない新しい commit を push すると拒否される。確認後、一時的なブランチと Ruleset は消えている（作れなかった場合は 8 節の未決事項 2 の「作れなかったとき」に従い、利用者に判断を求める） | [端末] |
| AC-13 | 古い `release` ブランチが、未決事項 5 で決めた状態になっている（推奨案なら: `origin` に `release` がない。`main` の先頭は変わっていない） | [端末] |

### 3.3 次の実際のリリースで確認する条件

| ID | 受け入れ条件 | 検証 |
|---|---|---|
| AC-14 | `develop` の先頭から `release/x.y.z` を作ると、Android・iOS のリリースワークフローの実行は作られるがジョブ `upload` がスキップされ、Play Console・App Store Connect に新しいビルドが上がらない（番号を消費しない） | [端末] |
| AC-15 | 作業ブランチから `release/x.y.z` へバージョン更新とリリースノートの PR をマージすると、2つのワークフローが動いて成功し、Play の内部テストトラックと TestFlight の内部テストグループ `Seabat` にその番号のビルドが配信される | [端末] |
| AC-16 | （修正が出た場合）修正とビルド番号だけを上げた変更（versionName は同じ）の PR を `release/x.y.z` へマージすると、新しい番号で両方に配信される。ビルド番号を上げ忘れた PR をマージした場合は、Android は `version code … already been used`、iOS はビルド前の `TestFlight に同じ番号が既にある…` で失敗し、ストアの状態は変わらない | [端末] |
| AC-17 | `release/x.y.z` を `main` へ PR でマージしても、リリースのワークフローは動かない。その後 `main` の先頭に `x.y.z` のタグ（GitHub の Release）が付き、`release/x.y.z` から `develop` への PR のマージで `develop` に版の更新とリリースノートが入る | [端末] |
| AC-18 | （未決事項 2 で削除を許す案を選んだ場合）`main`・`develop` へのマージ後に `release/x.y.z` を削除でき、削除でリリースのワークフローは動かない | [端末] |

## 4. 変更方針

### 4.1 リリースの流れ（新しい運用）

```
develop ──① 作成（develop の先頭を指す release/1.5.0 を作る）──► release/1.5.0     ※ジョブはスキップ（番号を消費しない）
                                                                    │
  ② 準備: release/1.5.0 から作業ブランチ → /seabat-skills:create-pr-to-release   │
      （版を上げる・ノート・マージ先に release/1.5.0 を選ぶ）→ PR をマージ ───────►│→ 配信（Play 内部テスト / TestFlight 内部テスト）
  ③ 修正（必要なときだけ）: release/1.5.0 から作業ブランチ → 修正 +                 │
      ビルド番号 +1（/seabat-skills:increment-app-version 1.5.0）→ PR をマージ ──►│→ 配信（新しい番号）
                                                                    │
  ④ 終了: PR release/1.5.0 → main をマージ → gh release create 1.5.0 --target main
          PR release/1.5.0 → develop をマージ → release/1.5.0 を削除
  ⑤ 公開: Play Console で製品版へ昇格 / App Store Connect で審査へ提出（手動。今と同じ）
```

- ① の作り方: `git push origin origin/develop:refs/heads/release/1.5.0`（または GitHub の画面でブランチを作る）。
  手元で commit を足してから push で作ると、その commit を含めて配信されない（`created` が真のため）。準備は必ず ② の PR で入れる
- ② `create-pr-to-release` はマージ先を選ばせ、release ブランチは作らない（`SKILL.md` ステップ1）。① で作っておけば今のまま使える。
  ビルド前の版の比較は `main` と行う（`compare-app-versions.sh`）ので、Git Flow の「release ブランチで版を上げる」と合う
- ③ ビルド番号だけを上げるには `increment-app-version` に今の versionName を渡す（versionCode は常に +1。同じ versionName は
  「現在値以下」の警告が出るので続ける）
- ④ タグは今の慣習（GitHub の Release `1.4.1` 等。先頭の `v` なし・`main` の commit）に合わせる。`create-pr-to-release` は
  前回の版を `gh release list` から取るため、Release を作らないと次回のノートの差分の起点がずれる
- `main`・`develop` への直接 push は Ruleset で禁止のため、Git Flow の `git flow release finish` は使わず PR で行う

### 4.2 ワークフロー（`.github/workflows/android-release.yml`・`ios-release.yml`）

2つに同じ変更をする（片方だけ変えない）。

| 項目 | 変更前 | 変更後 |
|---|---|---|
| `on.push.branches` | `[release]` | `['release/**']` |
| ジョブ `upload` の `if` | なし | `${{ !github.event.created }}`（push のペイロードの `created` は「この push が ref を作ったか」。ブランチを作っただけの push ではジョブを動かさない） |
| `concurrency.group` | `android-release` / `ios-release` | `android-release-${{ github.event.created }}` / `ios-release-${{ github.event.created }}`（ブランチを作った push を配信とは別のグループにする。理由は下） |
| 冒頭・きっかけ・`environment`・`concurrency` のコメント | `release` ブランチ前提 | `release/x.y.z`（Git Flow の release ブランチ）への PR のマージで動くこと、作成の push では動かない理由（作成時はまだ版を上げておらず、動くと番号の重複で失敗し macOS ランナーの費用だけかかる）、Secrets は `release/*` だけが使える Environment にあること |

- `concurrency` はワークフロー全体にかけたまま、グループ名に `github.event.created` を含める。配信（`created` が偽）は
  これまでどおり1つのグループで、別の `release/x.y.z` が同時に動いても順番待ちにする（`cancel-in-progress: false` は変えない）。
  GitHub は1つのグループに待機中を1件しか持たず、新しい実行が来ると古い待機中を取り消す。ブランチを作った push もワークフローを
  起動する（ジョブは `if` でスキップ）ため、同じグループに入れると、実行中＋待機中のときにブランチを作ると待機中の配信が取り消される。
  作成の push を `-true` のグループに分けて、配信の順番待ちに割り込ませない
  - `concurrency` をジョブ `upload` に移す方法もあるが、`if` でスキップされるジョブがグループに入るかは GitHub の文書で
    確かめきれないため採らない。グループ名を分ける方法は、作成の push が配信のグループに入らないことが式だけで決まる
- ワークフローの `release/**` と Environment の `release/*` は範囲が違う（Environment のパターンは Ruby の `File.fnmatch` で `*` は `/` に一致しない）。
  `release/1.5.0/x` のような名前ではジョブが Environment で拒否されて失敗するだけで、ストアには何も起きない。Git Flow はこの形の名前を使わないため揃えない
- ブランチの削除の push でも配信されないことは AC-18 で確かめる

### 4.3 GitHub の設定（リポジトリの外）

| 設定 | 変更前 | 変更後（推奨案） |
|---|---|---|
| Environment `google-play`・`app-store-connect` の Deployment branches | `release`（branch） | `release/*`（branch）だけ |
| Ruleset | `main-develop-release`（id 28930312）: 対象 `develop`・`main`・`release`、削除禁止・force push 禁止・PR 必須（承認 1・コードオーナー）、Admin の迂回は PR のみ | `main-develop-release` の対象から `release` を外す（名前の変更は任意）。新しい Ruleset（例: `release-branches`）: 対象 `refs/heads/release/**/*`、force push 禁止・PR 必須（承認 1・コードオーナー）、削除は禁止しない、Admin の迂回は PR のみ（未決事項 2） |
| 古い `release` ブランチ | あり（`main` と同じ commit `681c806`） | 削除（未決事項 5） |

- 順序: ①Environment と Ruleset を変える → ②AC-12 の確認 → ③古い `release` を Ruleset から外してから削除 → ④この変更を `develop` へマージ。
  ④の前でも後でも配信は起きない（`develop` へのマージは `release/**` に当たらない。古い `release` の先頭にはワークフローがない）
- Admin の迂回を外してはいけない（CODEOWNERS が `* @seabat` で、自分の PR を自分で承認できないため。`docs/release-automation.md` の既存の記述）
- 変更の方法（画面での手作業か `gh api` か）は未決事項 3

### 4.4 ドキュメント

**`docs/release-automation.md`**（構成は今の「共通 → Android → iOS」を保つ）

- 冒頭: きっかけを「`release/x.y.z` への PR のマージ」に。片方だけ直すためのマージし直しの注意は同じブランチへのマージとして残す
- 共通に「リリースの流れ」の節を足す（4.1 の図と各手順のコマンド、AC-4・AC-5 の注意）
- 「きっかけと Ruleset」: `release/**` への push、作成の push ではジョブをスキップすること、新しい Ruleset と Environment の設定（4.3）
- 「片方だけ失敗したとき」: `release` を `release/x.y.z` に
- 「初回の動かし方の共通事項」: 「ワークフローを含む変更を `release` にマージした瞬間に走る」を、「`release/x.y.z` を作っただけでは走らず、
  最初の準備の PR のマージで走る」に
- 「古い `release` ブランチからの移行」の節を足す（4.3 の順序。一度だけの手順）
- Android・iOS の「全体の流れ」の図の1行目、「設計の判断と理由」のきっかけの行（Android「きっかけ」、iOS #2・#13）、Environment の
  Deployment branches（`release` → `release/*`）、「失敗したとき」の「`release` 以外のブランチでは Secrets は読めない」「もう一度 `release` へマージする」を直す
- 「失敗したとき」の両方に、ビルド番号の上げ忘れ（修正のマージ時）の行を足す（Android は既存の versionCode の行に「修正のたびに上げる」旨を足す）

**`README.md`**

- 「## AI 支援開発」と「## セットアップ」の間に「## ブランチ戦略」を足す。本文は「Git Flow に従う」旨と記事へのリンク、リリースは
  `release/x.y.z` から配信される旨と `docs/release-automation.md` へのリンクの数行だけ（ブランチごとの説明は書かない）
- 「AI 支援開発」表のリリースの行（97 行目）: 「release ブランチへの PR を作る。PR が `release` にマージされると」を
  「`release/x.y.z` への PR を作る。PR がマージされると」の趣旨に直す（この章は `update-readme` の管轄だが、情報源にこの文を決めるものがないため、
  今回の変更で手で直す。コマンドの例は変えない）
- 「セットアップ」の「ストアへのリリース」（206 行目）: 「`release` ブランチへ PR をマージすると」を「`release/x.y.z`（Git Flow の release ブランチ）へ PR をマージすると」に

**プロファイル**（`.claude/seabat-skills/profile.md`）: 163 行目の「Git Flow の release ブランチへのリリース」は新しい運用でもそのまま正しいため変えない。
「ブランチ戦略」章を管轄外の一覧に加えるかは 9 節の提案。

## 5. 変更予定ファイル

### 新規

- なし（この設計書を除く）

### 変更

- `.github/workflows/android-release.yml`
- `.github/workflows/ios-release.yml`
- `docs/release-automation.md`
- `README.md`

### 削除

- なし

### リポジトリの外

- GitHub の Environment `google-play`・`app-store-connect`、Ruleset、ブランチ `release`（4.3）

## 6. 適用するルール

| 判断 | 根拠 |
|---|---|
| Environment の名前・Secrets は変えない（Deployment branches だけ変える） | `secrets.md`（CI のリリースは Environment `google-play`・`app-store-connect` の Secrets と `write-local-properties` を使う。キーの一覧の変更はないので SEC-1〜3 に当たる変更はない） |
| 2つのワークフローに同じ変更をする | 一般知識（Android と iOS が同じ push で動く前提を `docs/release-automation.md` が置いているため、片方だけ変えると運用が食い違う。`platform-specific.md` の「片方を変えたらもう一方も」と同じ考え方） |
| バージョン更新 commit の形式は今のまま | `commit.md`（バージョン更新 commit は件名1行の例外） |
| `release/x.y.z` の作成時はジョブをスキップする（`github.event.created`） | 一般知識（GitHub の push イベントのペイロードの `created`。未決事項 1） |
| 過去の設計書を書き換えない | 一般知識（設計記録は当時の判断の履歴） |
| GitHub の設定を変える前に内容を示して確認を取る | `.claude/CLAUDE.md`「スキルの設計方針」（取り消しにくい操作は実行前に確認する） |
| README の「ブランチ戦略」章を足す・「AI 支援開発」の行を手で直す | プロファイルの「README」節（「ブランチ戦略」は管轄の表にないため `update-readme` は触らない。「AI 支援開発」は管轄だが情報源がこの文を決めない） |
| アプリのテスト（単体・リグレッション）は行わない | プロファイルの「アプリのコード」節（差分がアプリのコードに当たらない） |

## 7. 影響範囲・デグレ懸念

- **ストアへの配信**: きっかけのブランチが変わる。Environment の変更を忘れると、最初の準備の PR のマージで「Branch is not allowed to deploy」で失敗する
  （番号は消費しない）。AC-10 で事前に確かめる
- **作成時のスキップ**: `created` を見る条件を誤ると、①作成で配信が走る（番号の重複で失敗し費用だけかかる）か、②準備の PR のマージでも動かない。
  ①②とも番号は消費しないが、②は配信が止まる。AC-14・AC-15 で確かめる
- **Ruleset**: `release/**/*` に PR 必須を付けると、ブランチの作成まで拒否される可能性がある（GitHub の文書に作成時の扱いの記述がない）。
  拒否されると ① ができない。AC-12 で、配信に関係しない一時的なブランチ名で先に確かめる
- **古い `release` の削除**: `main` と同じ commit のため内容は失われない。削除の前に Ruleset から外す必要がある（削除禁止の規則のため）
- **`create-pr-to-release`**: マージ先の候補に、名前が `release` のもの・`release/` で始まるもの・`X.Y.Z` のものが出る。古い `release` を残すと
  候補に出続け、誤って選ぶと配信されない（ワークフローが動かない）
- **アプリ・fastlane**: 変更なし。lane はブランチ名を見ていない
- **リグレッションテスト**: 対象なし（プロファイル「影響範囲の求め方」の「テストコード・ドキュメントのみ」に準じる。ワークフローは CI 設定でアプリの動作に関わらない）

## 8. 未決事項

1. **`release/x.y.z` を作ったときの配信をどう防ぐか**
   - A（推奨）: ワークフローに「ブランチを作った push では動かない」条件を足し、`release/x.y.z` は `develop` の先頭から作る。版の更新・ノートは作成後の PR で入れ、そのマージで配信する。
     → Git Flow 標準どおり release ブランチで版を上げられ、`create-pr-to-release` をそのまま使える。作成の push に commit を含めても配信されない点は手順書で注意する
   - B: 条件を足さず、版の更新・ノートを `develop` に入れてから `release/x.y.z` を作る（作成の push で配信）。
     → ワークフローの変更はきっかけだけで済むが、版を `develop` で上げることになり Git Flow 標準から外れる。`create-pr-to-release` のマージ先が `develop` になる
   - C: 条件を足さず、作成の push で配信されるのを受け入れる。
     → 作成のたびに番号の重複で失敗する実行が残る（iOS はビルド前に止まるが、Android はビルドの後に Play で拒否され、ランナーの時間を使う）
2. **`release/x.y.z` を守る Ruleset の規則**
   - A: 既存の `main-develop-release` の対象 `release` を `release/**/*` に置き換えるだけ（削除禁止・force push 禁止・PR 必須を引き継ぐ）。
     → 設定は1か所で済むが、削除禁止のため終了後も `release/x.y.z` が消せず、版ごとに増え続ける（Git Flow 標準の「終了後に消す」ができない）
   - B（推奨）: `main-develop-release` から `release` を外し、`release/**/*` 用の Ruleset を別に作る（PR 必須・force push 禁止。削除は禁止しない）。
     → 直接 push による配信を今と同じく防げ、終了後に消せる。Ruleset が2つになる
   - C: `release/**/*` 用の Ruleset に PR 必須を付けない（force push 禁止だけ）。
     → ブランチの作成は確実にできるが、直接 push でも配信が走る（ビルド番号を上げた commit を直接 push すると、レビューなしで配信される）
   - 作れなかったとき: B で AC-12 の確認でブランチの作成が拒否された場合は、C に切り替えるか、作成のたびに一時的に Admin の迂回を「Always」にするかを利用者が決める
3. **GitHub の設定（Environment・Ruleset・古い `release`）を誰がどう変えるか**
   - A: 利用者が GitHub の画面で手作業する。手順は `docs/release-automation.md` に書き、変更後に AC-10〜AC-13 を `gh api` の読み取りで確かめる。
     → 作業者の権限で確実に行えるが、手順の抜けは確認まで分からない
   - B（推奨）: 実装工程で、変更前の値（`gh api` の取得結果）と実行する `gh api` のコマンドを示し、利用者の承認を得てから実行する。変更前の値は戻せるように報告に残す。
     → 手順の抜けがなく、AC-12 の一時的な Ruleset とブランチの作成・削除も同じ流れで行える。リポジトリの設定を書き換える操作を Claude が行う
   - C: `gh api` のコマンド列を手順書に書き、利用者が自分で実行する。
     → 承認の手間はないが、実行と確認は利用者の作業になる
4. **`release/x.y.z` の終了（`main`・`develop` へのマージ、タグ、削除）を誰がどう行うか**
   - A（推奨）: 手順書に手作業の手順（2つの PR、`gh release create x.y.z --target main`、ブランチの削除）を書く。プラグインに終了用のスキルを足す提案を出す（9 節）。
     → すぐに運用できる。スキルができるまでは手作業
   - B: プラグインのスキルができるまで運用の切り替えを待つ。
     → 手作業の期間はないが、この変更を出せない（プラグイン側の対応待ち）
   - C: GitHub Actions で、`main` へのマージ時にタグ（Release）と `develop` への PR を自動で作る。
     → 手作業が減るが、新しいワークフローとトークンの権限が要り、今回のスコープを超える
5. **古い `release` ブランチの扱い**
   - A（推奨）: Ruleset から外してから削除する。
     → `main` と同じ commit（`681c806`）なので内容は失われない。`create-pr-to-release` のマージ先の候補に出なくなり、誤って選んで配信されない事故を防げる
   - B: 残す（Environment の許可からは外す）。
     → 過去の参照先として残るが、候補に出続け、Ruleset にも対象として残す必要がある

## 9. ルール・スキル更新の提案

| # | 対象ファイル | 区分 | 変更案 | 根拠 |
|---|---|---|---|---|
| 1 | `.claude/seabat-skills/profile.md` の「README」節 | 承認要 | 管轄外の一覧（「- 管轄外（手動管理。変更しない）: `README.md` の …」）に「ブランチ戦略」を加える（`README.md` の章の並びに合わせ、「プロジェクト構造」と「セットアップ」の間に置く） | 新しい章を `update-readme` が扱わないことを明示し、将来の管轄の見直しで書き換えられないようにする |
| 2 | seabat-skills の `create-pr-to-release` / 新しいスキル（プラグイン） | プラグイン（ramen-note からは反映しない） | Git Flow の release ブランチの作成（`develop` の先頭を指す `release/<版>` を push で作る）と終了（`main`・`develop` への PR、GitHub の Release の作成、ブランチの削除）を行うスキルを足すか、`create-pr-to-release` のステップ1で「マージ先がなければ `release/<版>` を `develop` の先頭から作るか」を確認して作れるようにする | 今は作成・終了が手作業で、タグ（Release）を付け忘れると次回の `create-pr-to-release` の差分の起点がずれる |
| 3 | seabat-skills の `increment-app-version`（プラグイン） | プラグイン（ramen-note からは反映しない） | versionName を変えずにビルド番号だけを上げる指定（例: `--build-only`）を足し、「現在値以下」の警告を出さずに済むようにする | release ブランチへの修正のたびにビルド番号だけを上げる運用になり、今のスキルでは毎回警告への応答が要る |

## 10. 受け入れテスト

変更は設定ファイル・ワークフロー・ドキュメントだけで端末のアプリは動かさない。単体テストは省いた（アプリのコードの変更がない）。
`[単体]` の受け入れ条件はない。ケースは受け入れ条件の時期（3.1〜3.3）ごとに表を分ける。結果列は実行まで空（`未実施`）。

- **10.1（AC-1〜9）**: このブランチで実行する。
- **10.2（AC-10〜13）**: GitHub の設定を変えた後・最初の `release/x.y.z` を作る前に実行する。設定の変更は進行役が利用者の承認を得て行う
  （未決-3）。テスト担当は書き込み系の `gh api` を実行しない。手順は「読み取りの確認」と「進行役が承認を得て行う書き込み操作」に分けて書く。
- **10.3（AC-14〜18）**: 今回は実行対象外。次の実際のリリースで確認する（前例: `docs/design/add-ios-testflight-upload.md` の AT-17〜22）。

以下のコマンドはリポジトリのルートで実行する。`<F>` は `.github/workflows/android-release.yml` と `.github/workflows/ios-release.yml` のそれぞれ。

### 10.1 このブランチで確認する（AC-1〜9）

| No. | AC | 確かめ方 | 対象 | 目的 | 手順 | 期待 | android | ios | ローカル |
|---|---|---|---|---|---|---|---|---|---|
| AT-1 | AC-1 | コマンド | ローカル | 2つのワークフローのきっかけと「作成では動かない」条件が正しく、YAML として読める | 1) `<F>` ごとに `ruby -ryaml -e 'y=YAML.load_file(ARGV[0]); o=y.fetch(true){y["on"]}; abort("NG") unless o.keys==["push"] && o["push"].keys==["branches"] && o["push"]["branches"]==["release/**"] && y["jobs"]["upload"]["if"].to_s.include?("!github.event.created"); puts "OK"' <F>` を実行 2) `which actionlint` があれば `actionlint <F>` も実行 | 1) 2ファイルとも `OK`（終了コード 0）。`on` のキーは `push` だけ（`workflow_dispatch` なし）で、`branches` は `release/**` だけ 2) actionlint があれば警告なし（なければ省略） | 対象外 | 対象外 | PASS (2026-12-26) |
| AT-2 | AC-2 | コマンド | ローカル | 差分がきっかけ・`if`・`concurrency.group`・コメントだけで、ほかの設定が変わらない | 1) `git diff develop...HEAD -U0 -- .github/workflows/android-release.yml .github/workflows/ios-release.yml` を実行し、変更行を読む 2) 変えてはいけない設定の行が差分にないことを `grep -n -E -e '^[+-] *(environment\|timeout-minutes\|runs-on\|permissions\|cancel-in-progress\|with\|env\|run):' -e '^[+-] *- (name\|uses):' <(git diff develop...HEAD -U0 -- .github/workflows/android-release.yml .github/workflows/ios-release.yml)` で確かめる（`\|` は `|` に読み替えて実行する） 3) 同じ差分に `concurrency` の `group:` が `android-release-${{ github.event.created }}` / `ios-release-${{ github.event.created }}` になっていることを確かめる | 1) 変更行は `on.push.branches`・ジョブ `upload` の `if`・`concurrency.group`・コメントだけ 2) ヒットなし（終了コード 1）。`cancel-in-progress: false`・`timeout-minutes`・`environment`・`runs-on`・`permissions`・`steps` は無変更 3) 両ファイルとも期待どおりの `group` | 対象外 | 対象外 | PASS (2026-12-26) |
| AT-3 | AC-3 | コマンド | ローカル | ワークフローのコメントが新しい運用を説明し、単独の `release` ブランチ前提の記述が残っていない | 1) `grep -n -E -e 'release ブランチ' -e '`release`' -e 'release (へ\|に)' -e 'release だけ' <F>`（`\|` は `\|` を `|` に読み替える）で単独の `release` を前提にした記述を探す 2) `grep -n -e 'release/x.y.z' -e '作' <F>` で新しい運用の説明を探す | 1) ヒットがあれば、すべて `release/x.y.z`（Git Flow の release ブランチ）を指す文脈で、単独の `release` ブランチを指す行がない 2) `release/x.y.z` への PR のマージで動くことと、ブランチを作った push では動かない理由（作成時は版を上げていない・番号の重複で失敗し費用だけかかる）、Secrets が `release/*` だけが使える Environment にあることがコメントにある（2ファイルとも） | 対象外 | 対象外 | PASS (2026-12-26) |
| AT-4 | AC-4 | コマンド | ローカル | 手順書にリリースの流れが手順とコマンドの例付きで書かれている | `docs/release-automation.md` に次の語句があることを `grep -c` で確かめ、該当箇所を読む: `git push origin origin/develop:refs/heads/release/`（作成）、`create-pr-to-release`（版の更新・ノートの PR）、`increment-app-version`（修正時のビルド番号）、`gh release create`（タグ。先頭の `v` なしの `x.y.z`）、`main` と `develop` への PR、ブランチの削除（`git push origin --delete release/` または GitHub の画面での削除）、ストアでの公開が手動であること | 語句がすべて1件以上ヒットし、該当箇所が AC-4 の流れ（作成 → 作業ブランチから版の更新・ノートの PR → マージで配信 → 修正は PR ごとにビルド番号を上げる → `main` への PR・タグ → `develop` への PR → `release/x.y.z` の削除 → 公開は手動）の順で、コマンドの例付きで書かれている | 対象外 | 対象外 | PASS (2026-12-26) |
| AT-5 | AC-5 | コマンド | ローカル | 手順書に2つの注意（作成の push では配信されない・ビルド番号を上げる）が書かれている | `docs/release-automation.md` で `grep -n -e '作った' -e 'created' -e 'versionCode' -e 'CURRENT_PROJECT_VERSION' -e 'already been used' -e 'TestFlight に同じ番号'` を実行し、該当箇所を読む | ①ブランチを作った push では配信されず、作成の push に commit を含めても配信されないため版の更新は作成後の PR で入れる、と書かれている ②`release/x.y.z` へ修正を入れるたびにビルド番号（Android の `versionCode` / iOS の `CURRENT_PROJECT_VERSION`）を上げること、上げ方、上げ忘れたときの症状（Android は `version code … already been used`、iOS は `TestFlight に同じ番号が既にある…`）と対処が書かれている | 対象外 | 対象外 | PASS (2026-12-26) |
| AT-6 | AC-6 | コマンド | ローカル | 手順書に GitHub の設定と移行手順があり、単独の `release` ブランチ前提の記述が移行手順以外に残っていない | 1) `docs/release-automation.md` で `grep -n -e 'Ruleset' -e 'Deployment branches' -e 'release/\*' -e 'release/\*\*/\*'` を実行し、該当箇所を読む 2) `grep -n -E -e '`release`' -e 'release (へ\|に)' docs/release-automation.md`（`\|` は `\|` を `|` に読み替える）を実行し、ヒットした行の位置を読む | 1) Ruleset の対象と規則、Environment 2つの Deployment branches を `release/*` にすること、古い `release` ブランチの移行手順（削除）が書かれている 2) ヒットした行は、すべて移行手順の中で古い `release` ブランチを指す箇所だけ | 対象外 | 対象外 | PASS (2026-12-26) |
| AT-7 | AC-7 | コマンド | ローカル | README の「ブランチ戦略」章の位置・リンク・内容が正しい | 1) `grep -n '^## ' README.md` で章の並びを見る 2) `grep -n 'https://nvie.com/posts/a-successful-git-branching-model/' README.md` 3) 「## ブランチ戦略」から次の `## ` までを読む | 1) 「## AI 支援開発」・「## ブランチ戦略」・「## セットアップ」がこの順で連続している 2) 1件以上ヒット 3) リンクはあるが、`main`・`develop`・`feature/*` 等のブランチごとの説明（箇条書き・表）がない | 対象外 | 対象外 | PASS (2026-12-26) |
| AT-8 | AC-8 | コマンド | ローカル | README のリリースの記述が新しい運用になり、相対リンクがすべて実在する | 1) README の「AI 支援開発」表のリリースの行と「ストアへのリリース」節を読む 2) `ruby -e 'bad=0; ARGV.each do \|f\| File.read(f).scan(/\]\(([^)#:]+)(?:#[^)]*)?\)/).flatten.each do \|l\| p=File.join(File.dirname(f),l); (puts "NG #{f}: #{l}"; bad+=1) unless File.exist?(p) end end; exit(bad==0 ? 0 : 1)' README.md docs/release-automation.md`（`\|` は `\|` を `|` に読み替える。ブロックの引数の縦線） | 1) 両方が「`release/x.y.z` への PR のマージで配信される」と述べ、単独の `release` ブランチを指していない 2) `NG` の出力なし（終了コード 0） | 対象外 | 対象外 | PASS (2026-12-26) |
| AT-9 | AC-9 | コマンド | ローカル | 関係のないファイルを変えていない | 次のコマンドを実行する: `git diff --name-only develop...HEAD -- sharedLogic sharedUI androidApp iosApp gradle build.gradle.kts settings.gradle.kts gradle.properties .editorconfig fastlane .github/actions docs/design` | 出力に、アプリのコードのパス・`fastlane/`・`.github/actions/` のファイルがない。`docs/design/` は `docs/design/switch-to-versioned-release-branches.md` だけ | 対象外 | 対象外 | PASS (2026-12-26) |

### 10.2 GitHub の設定を変えた後に確認する（AC-10〜13。実行は進行役が設定を変えた後）

実行の前提: 進行役が利用者の承認を得て、4.3 の GitHub の設定（Environment・Ruleset・古い `release` ブランチの削除）を変えてある。
テスト担当は書き込み系の `gh api` を実行しない（`GET` と `git ls-remote` のみ）。

| No. | AC | 確かめ方 | 対象 | 目的 | 手順 | 期待 | android | ios | ローカル |
|---|---|---|---|---|---|---|---|---|---|
| AT-10 | AC-10 | コマンド | ローカル | 【10.2】2つの Environment の許可するブランチが `release/*` だけ | 読み取りの確認: `google-play`・`app-store-connect` のそれぞれで `gh api repos/{owner}/{repo}/environments/<名前>/deployment-branch-policies --jq '.branch_policies[] \| {name, type}'`（`\|` は `\|` を `|` に読み替える）を実行 | 両方とも結果が `{"name":"release/*","type":"branch"}` の1件だけで、`release` を含まない | 対象外 | 対象外 | 未実施（10.2: 設定変更後） |
| AT-11 | AC-11 | コマンド | ローカル | 【10.2】`release/x.y.z` 用の Ruleset が決めた規則で、`develop`・`main` の規則が変わっていない | 読み取りの確認: 1) `gh api repos/{owner}/{repo}/rulesets` で一覧を取り、`release/x.y.z` 用（例 `release-branches`）と既存の `main-develop-release`（id 28930312）の id を得る 2) 各 id で `gh api repos/{owner}/{repo}/rulesets/<id>` を取り、`conditions.ref_name.include`・`rules[].type`・`rules[].parameters`・`bypass_actors`・`enforcement` を読む | `release/x.y.z` 用: 対象 `refs/heads/release/**/*`、規則は PR 必須（承認 1・コードオーナーのレビュー）と force push 禁止（`non_fast_forward`）、`deletion` の規則はない、Admin の迂回は `pull_request` のみ、`enforcement` は `active`。`main-develop-release`: 対象が `develop`・`main` だけ（`release` を含まない）で、規則（PR 必須・承認 1・コードオーナー・削除禁止・force push 禁止）と Admin の迂回（PR のみ）は変更前（設計書 4.3 の記述）と同じ | 対象外 | 対象外 | 未実施（10.2: 設定変更後） |
| AT-12 | AC-12 | コマンド | ローカル | 【10.2】同じ規則のもとでブランチを作れ、PR を経ない commit は拒否され、後始末まで終わっている | 【読み取りの確認（進行役が書き込みを終えた後にテスト担当が実行）】1) `gh api repos/{owner}/{repo}/rulesets` に一時的な Ruleset（`ruleset-check/**/*` 対象）が残っていない 2) `git ls-remote --heads origin 'ruleset-check/*'` の出力が空 3) 進行役が控えた記録（作成の push の結果、拒否された push のメッセージ）を読む。【進行役が承認を得て行う書き込み操作（テスト担当は実行しない）】a) AC-11 と同じ規則の一時的な Ruleset を `refs/heads/ruleset-check/**/*` 対象で `gh api -X POST repos/{owner}/{repo}/rulesets` で作る b) `git push origin origin/develop:refs/heads/ruleset-check/x` でブランチを作る（既存の commit を指す。作れるはず） c) そのブランチに PR を経ない空 commit を足して push する（拒否されるはず） d) ブランチ `ruleset-check/x` を `git push origin --delete ruleset-check/x` で、一時的な Ruleset を `gh api -X DELETE repos/{owner}/{repo}/rulesets/<id>` で消す。b) が拒否された場合は設計書 8 節の未決-2 の「作れなかったとき」に従い、利用者に判断を求める | 読み取りの確認 1)2) 一時的なブランチと Ruleset が残っていない 3) b) の作成は成功し、c) の push は規則違反で拒否された（記録がある）。b) が拒否された場合は FAIL ではなく「要確認」として利用者の判断を求める | 対象外 | 対象外 | 未実施（10.2: 設定変更後。書き込みは進行役） |
| AT-13 | AC-13 | コマンド | ローカル | 【10.2】古い `release` ブランチがなく、`main` の先頭が変わっていない | 読み取りの確認: 1) `git ls-remote --heads origin release` 2) `git ls-remote origin refs/heads/main` を実行し、進行役が設定変更の前に控えた `main` の先頭の commit と比べる | 1) 出力が空（`origin` に `release` がない） 2) `main` の先頭が控えた commit と一致する | 対象外 | 対象外 | 未実施（10.2: 設定変更後） |

### 10.3 次の実際のリリースで確認する（AC-14〜18。今回は実行対象外）

| No. | AC | 確かめ方 | 対象 | 目的 | 手順 | 期待 | android | ios | ローカル |
|---|---|---|---|---|---|---|---|---|---|
| AT-14 | AC-14 | 端末 | 次のリリースで確認 | 【10.3】`release/x.y.z` を作っただけでは配信されない | 次のリリースで `develop` の先頭から `git push origin origin/develop:refs/heads/release/x.y.z` で作り、Actions の「Android リリース」「iOS リリース」の実行と、Play Console・App Store Connect のビルド一覧を見る | 実行は作られるがジョブ `upload` が `skipped` になり、Play Console・App Store Connect に新しいビルドが上がらない（番号を消費しない）。ブランチを作ったとき、待機中だった配信の実行が取り消されない | 対象外 | 対象外 | 次のリリースで確認 |
| AT-15 | AC-15 | 端末 | 次のリリースで確認 | 準備の PR のマージで配信される | `release/x.y.z` から作業ブランチを切り、`/seabat-skills:create-pr-to-release`（マージ先に `release/x.y.z`）で版の更新とリリースノートの PR を出してマージし、Actions と Play の内部テスト・TestFlight を見る | 2つのワークフローが成功し、その番号のビルドが Play の内部テストトラックと TestFlight の内部テストグループ `Seabat` に届く | 対象外 | 対象外 | 次のリリースで確認 |
| AT-16 | AC-16 | 端末 | 次のリリースで確認 | 修正の配信と、ビルド番号の上げ忘れの失敗 | （修正が出たとき）修正とビルド番号だけを上げた変更（`/seabat-skills:increment-app-version x.y.z`）の PR を `release/x.y.z` へマージする。上げ忘れの失敗は、意図して確かめず、起きたときに症状を照合する | 新しい番号で両方に配信される。上げ忘れたときは Android が `version code … already been used`、iOS がビルド前の `TestFlight に同じ番号が既にある…` で失敗し、ストアの状態は変わらない | 対象外 | 対象外 | 次のリリースで確認 |
| AT-17 | AC-17 | 端末 | 次のリリースで確認 | `main`・`develop` へのマージとタグ | `release/x.y.z` から `main` への PR をマージし、`gh release create x.y.z --target main` でタグを付け、`release/x.y.z` から `develop` への PR をマージして、Actions と `develop` の中身を見る | `main` へのマージでリリースのワークフローは動かない。`main` の先頭に `x.y.z`（先頭に `v` なし）の Release が付き、`develop` に版の更新とリリースノートが入る | 対象外 | 対象外 | 次のリリースで確認 |
| AT-18 | AC-18 | 端末 | 次のリリースで確認 | 終了後に `release/x.y.z` を削除でき、削除でワークフローが動かない | `main`・`develop` へのマージ後に `git push origin --delete release/x.y.z` で削除し、Actions の実行一覧を見る | 削除できる。削除の push で「Android リリース」「iOS リリース」の実行が作られない（作られてもジョブ `upload` が動かない）。備考の対処を参照 | 対象外 | 対象外 | 次のリリースで確認 |

**備考**

- AT-18（AC-18）: ブランチの削除の push でワークフローが起動しない、という判断は GitHub の文書で確かめきれていない（2周目のレビューからの申し送り）。
  期待は「実行が作られない」だが、**もし削除でワークフローが動いた場合**（実行が作られる、またはジョブが動いて失敗する）は、
  2つのワークフローの `if` に `github.event.deleted` を足して `${{ !github.event.created && !github.event.deleted }}` にし、
  `concurrency.group` にも `github.event.deleted` を含める（例 `android-release-${{ github.event.created }}-${{ github.event.deleted }}`）。
  グループを分けるのは、削除の push が配信の待機中の実行を取り消さないようにするため（作成の push と同じ理由。4.2）。
- AT-12（AC-12）: 書き込み（一時的な Ruleset・ブランチの作成と削除）は進行役が利用者の承認を得て行う。テスト担当は書き込み後の状態を読み取りで確かめる。
- AT-1〜9 のコマンドの `\|` は、Markdown の表の中で縦線を書くための記法。実行するときは `|` に読み替える。

## 11. 承認の材料

### 設計の承認（第1版）

<!-- user-report:design -->
### 要点 版ごとの release/x.y.z ブランチから配信する
- 内容: Android と iOS のリリースのワークフローが動くきっかけを、1本の `release` への push から `release/x.y.z`（例: release/1.5.0）への push に変える。流れは次のとおり。
  - develop の先頭から release/x.y.z を作る
  - そのブランチへ、版の更新とリリースノートの PR をマージすると、ストアの内部テストへ配信される
  - 修正を入れるときは、ビルド番号を上げた PR をマージするたびに配信し直す
  - 最後に main と develop へ PR でマージし、タグ（GitHub の Release）を付けて、ブランチを消す
- 理由: Git Flow 標準の運用に合わせ、Git Flow を知っていればどのブランチを作ればよいか分かるようにするため。内部テストで確かめてから main に入れる順序は今と同じ
### 要点 ブランチを作っただけでは配信しない
- 内容: ワークフローに「ブランチを作った push では動かない」条件を足す。版の更新とノートは、ブランチを作った後の PR で入れる
- 理由: 作った時点ではまだ版を上げていない。配信が走ると「番号が使用済み」で失敗し、ランナーの費用だけかかるため
### 要点 GitHub の設定と手順書を新しい運用に合わせる
- 内容: GitHub と手順書を次のように変える。
  - ストア用の Secrets を置いている2つの Environment が許可するブランチを `release/*` にする
  - release/x.y.z を直接 push から守る Ruleset を用意する
  - 古い `release` ブランチの扱いを決める
  - docs/release-automation.md に、流れ・ビルド番号の上げ方・終了の手順・移行の手順を書く
  - README に「ブランチ戦略」の章を足し、Git Flow の記事へリンクする
- 理由: Environment の許可を変えないと、新しいブランチでは Secrets が読めず配信が拒否されるため。README には、各ブランチの説明を書かずにリンクだけを置く方針に沿う
### AC-1 ワークフローのきっかけ
- 条件: 2つのリリースワークフローのきっかけが `release/**` への push だけ（手動実行なし）になっている。ブランチを作っただけの push ではジョブが動かない条件があり、YAML として読める
### AC-2 ワークフローのほかの設定は変えない
- 条件: 2つのワークフローの差分が、きっかけ・動かない条件・コメントの3つだけ。Environment・同時実行・時間の上限・ランナー・各ステップは変わらない
### AC-3 ワークフローのコメント
- 条件: コメントが新しい運用（release/x.y.z への PR のマージで動き、ブランチを作っただけでは動かない）を説明しており、1本の `release` ブランチを前提にした記述が残っていない
### AC-4 手順書にリリースの流れがある
- 条件: docs/release-automation.md に、コマンドの例付きで次の流れが書かれている。develop から release/x.y.z を作る → 版の更新とノートの PR → 配信 → 修正のたびにビルド番号を上げる → main へマージしてタグを付ける → develop へマージ → ブランチを消す → ストアでの公開は手動
### AC-5 手順書に2つの注意がある
- 条件: 手順書に次の2つの注意が書かれている。①ブランチを作っただけでは配信されないので、版の更新は作った後の PR で入れる。②修正を入れるたびにビルド番号を上げないと「番号が使用済み」で失敗する（上げ方と、上げ忘れたときの症状・対処を含む）
### AC-6 手順書に GitHub の設定と移行の手順がある
- 条件: 手順書に、Ruleset と2つの Environment（許可するブランチを `release/*` にする）の設定手順と、古い `release` からの移行手順がある。移行手順を除き、1本の `release` を前提にした記述が残っていない
### AC-7 README のブランチ戦略
- 条件: README の「AI 支援開発」と「セットアップ」の間に「ブランチ戦略」の章があり、Git Flow の記事へのリンクがある。ブランチごとの説明は書いていない
### AC-8 README のリリースの記述とリンク
- 条件: README のリリースの行と「ストアへのリリース」の節が、release/x.y.z への PR のマージで配信されることを述べている。README と手順書のリンクがすべて実在するファイルを指す
### AC-9 関係のないファイルを変えていない
- 条件: アプリのコード・fastlane・共通の action・過去の設計書に差分がない
### AC-10 Environment の許可するブランチ
- 条件: ストア用の Secrets を置いている2つの Environment が、どちらも `release/*` だけを許可し、`release` を許可していない
### AC-11 Ruleset の規則
- 条件: release/x.y.z を守る Ruleset が、決めた規則（推奨案なら、PR 必須・承認1件・コードオーナー・force push 禁止、削除は許可、管理者の迂回は PR のみ）になっている。develop と main の規則は変わらない
### AC-12 Ruleset のもとでブランチを作れるか
- 条件: 同じ規則を付けた一時的なブランチ名で、ブランチの作成は通り、PR を経ない commit の push は拒否されることを確かめる。確認後、一時的なブランチと Ruleset は消えている
### AC-13 古い release ブランチの片付け
- 条件: 古い `release` ブランチが、決めた扱い（推奨案なら削除）になっている。main は変わっていない
### AC-14 作っただけでは配信されない（次のリリースで確認）
- 条件: develop から release/x.y.z を作ったとき、ワークフローのジョブはスキップされ、ストアに新しいビルドが上がらない
### AC-15 準備の PR で配信される（次のリリースで確認）
- 条件: 版の更新とノートの PR を release/x.y.z へマージすると、Android と iOS のワークフローが成功する。Play の内部テストと TestFlight の内部テストグループに、そのビルドが届く
### AC-16 修正の配信（次のリリースで修正が出たら確認）
- 条件: ビルド番号を上げた修正の PR をマージすると、新しい番号で両方に配信される。上げ忘れた場合は、番号の重複で失敗し、ストアは変わらない
### AC-17 main と develop へのマージとタグ（次のリリースで確認）
- 条件: release/x.y.z を main へマージしてもリリースのワークフローは動かない。main に x.y.z のタグが付き、develop へのマージで版とノートが develop に入る
### AC-18 終了後にブランチを消せる（次のリリースで確認）
- 条件: 削除を許す案を選んだ場合、main と develop へのマージ後に release/x.y.z を消せる。消してもワークフローは動かない
### 未決-1 ブランチを作ったときの配信をどう防ぐか
- 決めること: develop から release/x.y.z を作った push で、配信（失敗する実行）が走るのをどう防ぐか
- 選択肢:
  - 作っただけでは動かない条件を足す: 版の更新は作った後の PR で入れる。Git Flow 標準どおり release ブランチで版を上げられ、今のリリース準備スキルがそのまま使える
  - 版を develop で上げてからブランチを作る: ワークフローはきっかけの変更だけで済むが、Git Flow 標準から外れる。リリース準備スキルの PR 先も develop になる
  - 何もしない: ブランチを作るたびに番号の重複で失敗する実行が残る。Android はビルドまで進んでからストアに拒否され、ランナーの時間を使う
- 推奨: 作っただけでは動かない条件を足す
- 理由: Git Flow 標準の手順と今のスキルを両方そのまま使え、番号も費用も無駄にしないため
### 未決-2 release/x.y.z を守る規則
- 決めること: release/x.y.z への直接 push とブランチの削除をどう制限するか
- 選択肢:
  - 既存の規則の対象を release/x.y.z に置き換えるだけ: 設定は1か所で済むが、削除禁止が残る。リリースのたびにブランチが増え続け、終了後に消せない
  - release/x.y.z 用の規則を別に作る（PR 必須・削除は許可）: 今と同じく直接 push での配信を防げ、終了後に消せる。規則は2つになる
  - PR 必須を付けない: ブランチは確実に作れるが、直接 push でもレビューなしで配信が走る
- 推奨: release/x.y.z 用の規則を別に作る
- 理由: 直接 push での配信を防ぎつつ、Git Flow 標準どおり終了後に消せるため。PR 必須の規則がブランチの作成まで止めるかは GitHub の文書に書かれていないので、一時的なブランチ名で先に確かめる。作れなかった場合は、PR 必須をやめるか、作るたびに管理者の迂回を一時的に広げるかを改めて決めてもらう
### 未決-3 GitHub の設定を誰がどう変えるか
- 決めること: Environment・Ruleset・古いブランチの変更を、誰がどの方法で行うか
- 選択肢:
  - 利用者が GitHub の画面で手作業する: 確実に行えるが、手順の抜けは後の確認まで分からない
  - Claude が変更前の値とコマンドを示し、承認を得てから実行する: 手順の抜けがなく、一時的なブランチでの確認まで同じ流れでできる。変更前の値を残すので元に戻せる
  - コマンドを手順書に書き、利用者が自分で実行する: 承認の手間はないが、実行と確認は利用者の作業になる
- 推奨: Claude が承認を得てから実行する
- 理由: 抜けなく行え、変更前の値を残して戻せるため。取り消しにくい操作は実行前に確認するという、このプロジェクトの方針にも沿う
### 未決-4 リリースの終了を誰がどう行うか
- 決めること: release/x.y.z を main と develop へマージし、タグを付けてブランチを消す作業の進め方
- 選択肢:
  - 手順書に手作業の手順を書く: すぐ運用できる。スキル化はプラグインへの提案に回す
  - プラグインのスキルができるまで待つ: 手作業の期間はないが、この変更をすぐには出せない
  - GitHub Actions で自動化する: 手作業は減るが、新しいワークフローと権限の設定が要り、今回の範囲を超える
- 推奨: 手順書に手作業の手順を書く
- 理由: 今すぐ切り替えられ、自動化は後から足せるため
### 未決-5 古い release ブランチをどうするか
- 決めること: 今使っている1本の `release` ブランチを残すか消すか
- 選択肢:
  - 消す: main と同じ commit なので内容は失われない。リリース準備スキルの PR 先の候補から消え、誤って選んで配信されない事故を防げる
  - 残す: 過去の参照先として残る。ただしリリース準備スキルの PR 先の候補に出続け、守る規則の対象にも残す必要がある
- 推奨: 消す
- 理由: 失うものがなく、誤選択の余地をなくせるため
<!-- /user-report -->

<!-- user-report:proposal -->
### 提案-1 README の「ブランチ戦略」章を README 自動更新の対象外と明記する
- 対象: .claude/seabat-skills/profile.md（承認が必要）
- 変更内容: README を自動で直すスキルが触らない章の一覧に、新しく足す「ブランチ戦略」を加える
- 理由: 手で書くリンクだけの章なので、将来の自動更新で書き換えられたり、扱いが曖昧になったりするのを防ぐため
### 提案-2 リリースブランチの作成と終了をスキルにする
- 対象: seabat-skills プラグイン（ramen-note からは反映せず、プラグイン側で対応する）
- 変更内容: 次の2つの作業をスキルで行えるようにする。①develop から release/x.y.z を作る。②終了時に main と develop へ PR を出し、タグ（GitHub の Release）を付けて、ブランチを消す
- 理由: 今回は手作業の手順になるため。タグを付け忘れると、次のリリースノートを作るときの比較の起点がずれる
### 提案-3 ビルド番号だけを上げられるようにする
- 対象: seabat-skills プラグインのバージョン更新スキル（プラグイン側で対応する）
- 変更内容: アプリの版（例: 1.5.0）を変えずに、ビルド番号だけを +1 する指定を足す
- 理由: release ブランチに修正を入れるたびにビルド番号だけを上げる運用になるため。今のスキルでは毎回「今と同じ版です」という警告に答える必要がある
<!-- /user-report -->

### 設計の承認の結果（第1版）

- 未決-1〜5: すべて推奨どおり（作っただけでは動かない条件を足す / release/x.y.z 用の規則を別に作る / Claude が変更前の値とコマンドを示し承認を得てから実行する / 手順書に手作業の手順を書く / 古い release を消す）
- 提案-1: 見送り（profile.md は変更しない）
- 提案-2・提案-3: 採用。seabat-skills プラグイン側で対応する（ramen-note には反映しない）

### レビュー（1周目）

<!-- user-report:review -->
### R-1 ブランチを作ると、待機中の配信が取り消されることがある
- 区分: 必須
- 起きること: 次の順に起きると、2件目の修正の配信が取り消され、その修正はストアの内部テストに届きません。取り消された実行は、Actions 画面で「Cancelled」と表示されるだけです。
  1. release/1.5.0 への1件目の修正 PR をマージし、その配信が動いている
  2. 2件目の修正 PR をマージし、その配信が順番待ちになる
  3. この間に誰かが release/1.6.0 を作る
- 原因: 2つのリリースのワークフロー（android-release.yml・ios-release.yml）は、同時実行のグループをワークフロー全体にかけています。GitHub は1つのグループで順番待ちを1件しか持たず、新しい実行が来ると古い順番待ちを取り消します。今回の変更で、ブランチを作っただけの push もワークフローを起動するようになりました（ジョブはスキップされます）。この起動も同じグループに入るため、順番待ちしていた本物の配信を押し出してしまいます。
- 直すと: ブランチを作ったときの起動が、配信の順番待ちに割り込まなくなります。グループ名に「作成かどうか」を含めるか、同時実行の指定をジョブに移します。そのかわり「ワークフローの他の設定は変えない」とした受け入れ条件（AC-2）と設計書の記述を、合わせて直す必要があります。
### R-2 Ruleset を書き換えるコマンドを、取得した値をもとにする形にする
- 区分: 推奨（GitHub の仕様を確かめきれていないため、確信は持てません）
- 起きること: 移行手順のコマンドで既存の Ruleset（develop・main を守る規則）を書き換えるとき、本文に守る対象だけを渡しています。省いた規則や管理者の迂回の設定がそのまま残るかを、仕様で確かめきれていません。また、守る対象を develop・main と決め打ちしているので、今の設定の書き方が違えば、対象を取りこぼすおそれがあります。
- 原因: docs/release-automation.md の移行手順の「2. Ruleset」のコマンドが、Ruleset の一部だけを決め打ちで送っているため。
- 直すと: いまの Ruleset を取得し、`release` だけを除いた全体を送る手順になり、ほかの設定を変えてしまうおそれがなくなります。コマンドは少し長くなります。
### R-3 リリース準備の作業ブランチの名前が、タグと同じ「1.5.0」になる
- 区分: 推奨
- 起きること: 手順書の例のとおり作業ブランチを「1.5.0」にすると、リリース準備のスキルがこのブランチを GitHub に push します。
  - 次回以降、このブランチがリリース準備の PR のマージ先の候補に出続けます。誤って選ぶと配信されません。
  - 終了時に同じ名前のタグ「1.5.0」を作った後は、手元の git で「1.5.0」がブランチなのかタグなのか曖昧になり、push などがエラーになることがあります。
  - これまでの運用でも同じ名前を使っており、今のところ実害は出ていません。
- 原因: docs/release-automation.md の「② 準備の PR」の例が `git switch -c 1.5.0` になっているため。リリース準備のスキルは、名前が版番号のブランチをマージ先の候補に入れます。
- 直すと: 例の名前を「prepare/1.5.0」のように版番号だけではない名前にするか、マージ後に作業ブランチを消す一文を足すと、候補にも出ず曖昧さもなくなります。これまでの名前の付け方とは変わります。
<!-- /user-report -->
