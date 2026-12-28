# リリースの自動化（Google Play 内部テスト / TestFlight 内部テスト）

Git Flow の release ブランチ `release/x.y.z`（例: `release/1.5.0`）への PR のマージをきっかけに、Android と iOS の
リリースビルドを作り、各ストアの**内部テスト**へ配信する仕組みの説明と、リリースの流れ・初回だけ必要な設定の手順。
ブランチの使い分けは Git Flow（[A successful Git branching model](https://nvie.com/posts/a-successful-git-branching-model/)）に従う。

| | Android | iOS |
|---|---|---|
| 配信先 | Google Play の内部テストトラック | TestFlight の内部テストグループ `Seabat` |
| ワークフロー | `.github/workflows/android-release.yml` | `.github/workflows/ios-release.yml` |
| lane | `fastlane/Fastfile` の `android internal` | `fastlane/Fastfile` の `ios internal` |
| Environment | `google-play` | `app-store-connect` |
| 公開の判断 | Play Console で製品版へ昇格（手動） | App Store Connect で審査へ提出（手動） |

どちらも内部テストまでを自動にし、公開の判断は人が行う。2つのワークフローは別ファイル・別の同時実行グループで、
互いの失敗・待ちに影響しない。ただし同じ `release/x.y.z` へのマージで両方が動くため、片方だけを直すためにマージし直すと、
成功済みのもう一方も同じ番号で動いて失敗する（共通の「片方だけ失敗したとき」）。

---

## 共通

### リリースの流れ

版ごとに `develop` の先頭から `release/x.y.z` を作り、内部テストで確かめてから `main` と `develop` へマージする。
以下は 1.5.0 の例（`x.y.z` は先頭に `v` を付けない。タグ・GitHub の Release も同じ形）。

```
develop ──① 作成（develop の先頭を指す release/1.5.0）──► release/1.5.0     ※ジョブはスキップ（番号を消費しない）
                                                             │
  ② 準備: 作業ブランチで版を上げ・ノートを置く → PR をマージ ─►│→ 配信（Play 内部テスト / TestFlight 内部テスト）
  ③ 修正（必要なときだけ）: 修正 + ビルド番号 +1 → PR をマージ ►│→ 配信（新しい番号）
                                                             │
  ④ 終了: PR release/1.5.0 → main・develop をマージ → GitHub の Release 1.5.0 を作る → release/1.5.0 を削除
  ⑤ 公開: Play Console で製品版へ昇格 / App Store Connect で審査へ提出（手動）
```

`main`・`develop` への直接 push は Ruleset で禁止しているため、`git flow release finish` は使わず、④は PR で行う。

#### ① release/x.y.z を作る

Claude Code で `/seabat-skills:start-release-branch 1.5.0` を実行する（版を省くと、前回の Release のマイナー +1 を案として示す）。
`develop` の先頭を指す `release/1.5.0` を、確認のうえ origin に作る。同名のブランチ・タグがある版や、前回より新しくない版では止まる。

スキルを使わない場合は、次のコマンドで作る（GitHub の画面で作ってもよい）。

```bash
git fetch origin
git push origin origin/develop:refs/heads/release/1.5.0   # develop の先頭を指すブランチを作る
```

⚠️ **ブランチを作った push では配信されない。** ワークフローのジョブ `upload` は、ブランチを作った push
（`github.event.created` が真）ではスキップする（作成時はまだ版を上げておらず、動くと「番号が使用済み」で失敗し、
ランナーの費用だけかかるため）。手元で commit を足してから push でブランチを作ると、**その commit を含めて配信されない**。
版の更新とノートは、必ず次の②の PR で入れる。

#### ② 準備の PR（版の更新とリリースノート）

`release/1.5.0` から作業ブランチを作り、`/seabat-skills:create-pr-to-release` で版を上げ・ノートを作り、マージ先に
`release/1.5.0` を選んで PR を作る。この PR のマージで、Android と iOS のワークフローが動いて内部テストへ配信する。

作業ブランチの名前は、版番号だけ（`1.5.0`）にも `release/` 始まりにもしない。版番号だけの名前は、終了時に作るタグ
`1.5.0` と同じ名前になって git の参照が曖昧になり、`create-pr-to-release` のマージ先の候補にも出続ける
（誤って選ぶと配信されない）。PR のマージ後は作業ブランチを消す。

```bash
git switch -c prepare/1.5.0 origin/release/1.5.0
# /seabat-skills:create-pr-to-release（マージ先に release/1.5.0 を選ぶ）
```

#### ③ 修正を入れる（必要なときだけ）

内部テストで不具合が見つかったら、`release/1.5.0` から作業ブランチを作って直し、PR でマージする。

⚠️ **修正を入れるたびに、ビルド番号（Android の `versionCode` / iOS の `CURRENT_PROJECT_VERSION`）を上げる。**
`release/x.y.z` へのマージのたびに配信が走るため、番号を上げないとストア側で「番号が使用済み」になって失敗する。
versionName（`MARKETING_VERSION`）は変えない。

```bash
git switch -c fix-xxx origin/release/1.5.0
# 修正を commit した後、Claude Code で同じ versionName を渡してビルド番号だけを上げる
#   /seabat-skills:increment-app-version 1.5.0
# （versionCode は常に +1 される。「現在値以下」の警告が出るが、そのまま続ける）
gh pr create --base release/1.5.0
```

上げ忘れたままマージしたときの症状: Android はビルドの後に `APK specifies a version code that has already been used` 等で、
iOS はビルドの前に `TestFlight に同じ番号が既にある、またはより大きい番号があります` で失敗する（ストアの状態は変わらない）。
対処は、ビルド番号を上げる PR を `release/x.y.z` へもう一度マージする。

#### ④ 終了（main・develop へのマージ、タグ、ブランチの削除）

Claude Code で `/seabat-skills:finish-release-branch` を2回実行する。どこまで進んだかはスキルが判定するため、同じコマンドでよい。

1. 1回目: `release/1.5.0` から `main`・`develop` への PR を作って止まる。**PR のマージは人が行う**（`main` を先に）
   - `main` へマージしても、リリースのワークフローは動かない
2. 2回目（マージ後）: `main` へのマージ commit に Release `1.5.0`（名前はタグと同じ、本文は自動生成。前回の Release と同じ形）を作り、
   `release/1.5.0` を消す（削除の push でもワークフローは動かない）。それぞれ実行前に確認する

⚠️ Release（タグ）を付け忘れないこと。次回の `create-pr-to-release` は `gh release list` の最新を前回の版として差分を取るため、
付け忘れるとリリースノートの差分の起点がずれる。

スキルを使わない場合は、次のコマンドで行う。

```bash
gh pr create --base main --head release/1.5.0 --title "1.5.0 をリリース"
gh pr create --base develop --head release/1.5.0 --title "1.5.0 の変更を develop に戻す"
# 両方のマージ後
git fetch origin
gh release create 1.5.0 --target <main へのマージ commit> --title 1.5.0 --generate-notes
git push origin --delete release/1.5.0
```

#### ⑤ 公開

内部テストで確かめた後、Play Console で製品版へ昇格し、App Store Connect で審査へ提出する（手動。App Store の
「新機能」はここで貼る）。

### きっかけと Ruleset

どちらも `release/**` への `push` だけで動く（手動実行 `workflow_dispatch` は置かない。誤ったブランチからのアップロードで
番号を消費し、取り消せないため）。ただしブランチを作った push（`github.event.created` が真）ではジョブ `upload` を
スキップする（「リリースの流れ」の①）。`release/x.y.z` への直接 push は Ruleset で禁止し、PR のマージだけが配信の
きっかけになるようにする。

Ruleset（Settings → Rules → Rulesets）は2つ。

| Ruleset | 対象 | 規則 |
|---|---|---|
| `main-develop-release`（id 28930312） | `refs/heads/develop`・`refs/heads/main` | 削除禁止・force push 禁止・PR 必須（承認 1 件・コードオーナーのレビュー） |
| `release-branches` | `refs/heads/release/**/*` | force push 禁止・PR 必須（承認 1 件・コードオーナーのレビュー）。**削除は禁止しない**（終了後に消すため） |

- どちらも Bypass list の **Admin ロールの迂回モードを「For pull requests only」にする**（「Always」のままだと、管理者の
  直接 push でアップロードが走る）
- Bypass list から Admin を外してはいけない。CODEOWNERS が `* @seabat` のため自分の PR を自分で承認できず、
  PR をマージできなくなる
- 「For pull requests only」なら、PR のマージは今まで通り承認を迂回してでき、直接 push は管理者でも拒否される
- ブランチの作成（既存の commit を指す push）は PR を経ないが、Ruleset のもとで作れることを確かめてから運用している。
  作れなくなった場合は、作成のたびに Admin の迂回を一時的に「Always」にするか、PR 必須を外すかを決め直す

Secrets を置く2つの Environment（`google-play`・`app-store-connect`）の Deployment branches は、どちらも
`release/*`（type: branch）だけを許可する。許可にないブランチのジョブは「Branch is not allowed to deploy」で止まり、
Secrets を読めない（番号は消費しない）。

- Environment のパターンでは `*` が `/` に一致しないため、`release/1.5.0/x` のような名前は許可されない（Git Flow はこの形を使わない）
- 確認のコマンド（読み取りだけ）:

```bash
gh api repos/{owner}/{repo}/environments/google-play/deployment-branch-policies
gh api repos/{owner}/{repo}/environments/app-store-connect/deployment-branch-policies
gh api repos/{owner}/{repo}/rulesets
```

### 片方だけ失敗したとき（既知の制約）

Android と iOS は同じ `release/x.y.z` への `push` で動く。片方が成功し、もう片方だけが失敗したとき、
**直すために `release/x.y.z` へマージし直すと、成功済みの側も同じ番号でもう一度動き、その番号は使用済みのため失敗する**
（仕組みは変えず、運用で回復する）。

1. 失敗の原因がリポジトリの変更なしで直るもの（一時的なエラー、Secrets・App Store Connect / Play Console の設定）なら、
   失敗した側だけを GitHub の Actions 画面の「Re-run jobs」で再実行する。マージし直さないので、成功済みの側は動かない
2. 直すのにリポジトリの変更（リリースノート・コード等）が要るなら、次のどちらかにする
   - **番号を変えずにマージし直す**: 成功済みの側の失敗は「番号が使用済み」によるもので、ストアには何も起きないため無視してよい。
     iOS が成功済みの側なら、ビルドの前のチェック（`TestFlight に同じ番号が既にある…`）で止まるので費用もかからない。
     Android が成功済みの側なら、ビルドの後に Play の API で拒否される（`version code … already been used`）
   - **番号を上げてマージし直す**（バージョン更新スキル）: 両方とも新しい番号で上がる。成功済みの側も
     もう一度配信されるが、失敗のログを残したくない・直した内容を両方に入れたいときはこちら

どちらの場合も、もう一方の失敗が「番号が使用済み」以外の理由でないことをログで確かめる。

### バージョン

Android の `versionName` / `versionCode`（`androidApp/build.gradle.kts`）と iOS の `MARKETING_VERSION` /
`CURRENT_PROJECT_VERSION`（`project.pbxproj`）は、バージョン更新スキルで同じ値に上げる。
`release/x.y.z` へ修正を入れるたびに、ビルド番号（`versionCode` / `CURRENT_PROJECT_VERSION`）も上げる（「リリースの流れ」の③）。
iOS の lane は両者が一致しないとビルドの前に止まる（リリースノートのファイル名を共有するため）。

### リリースノート

`metadata/release-notes/<versionName>.md` の「`## App Store / Google Play 掲載文`」節の本文を、両方の lane が使う。
ファイルがない・節がない・本文が空のときは lane が止まる。

| 使い道 | 上限 | 超えたとき |
|---|---|---|
| Play の「リリースノート」（ja-JP） | 500 文字 | lane が止まる |
| TestFlight の「テスト内容」 | 4000 バイト（UTF-8。日本語は1文字が約3バイトで、約1300文字） | lane が止まる（fastlane は超えた分を黙って切り詰めるため、lane でバイト数を数える） |

App Store の「新機能」（審査提出時の掲載情報）は自動では入れない。審査へ提出するときに同じ本文を手で貼る。

### Ruby / fastlane

- Ruby は `.ruby-version`、gem は `Gemfile.lock` で固定している（CI は `ruby/setup-ruby` の `bundler-cache` で同じ版を使う）
- lane から使う関数（リリースノート・バージョンの読み取り、事前チェック）は `fastlane/release_helpers.rb` にある。
  Fastfile の DSL を含まないため、`bundle exec ruby` から直接読み込んで確かめられる

```bash
cd fastlane && bundle exec ruby -e 'require_relative "release_helpers"; p ios_version, android_version'
```

### API キー（Unsplash / Maps）の Secrets

アプリが使う `UNSPLASH_ACCESS_KEY` / `GOOGLE_MAPS_API_KEY` は、各ワークフローの「local.properties を作成」ステップで
Secrets から `local.properties` を作り、空なら失敗させる（`.claude/rules/secrets.md` の `local.properties` →
`generateBuildSecrets` の流れを変えないため）。このステップは両方のワークフローで共通の composite action
`.github/actions/write-local-properties/action.yml` を使い、キーの一覧と空のチェックはそこにだけ書く。
composite action は Secrets を直接読めないため、各ワークフローが `with:` で Secrets を渡す。

⚠️ **同じ値が `google-play` と `app-store-connect` の2つの Environment にある。キーをローテーションするときは
両方を更新すること。** 片方だけ更新すると、もう一方のリリースが古い（無効な）キーのまま、または空のキーで止まる。
新しいキーを足すときは、両方の Environment の Secrets、composite action の `inputs` と書き出すキーの一覧、
両方のワークフローの「local.properties を作成」の `with:` に加える。

### 初回の動かし方の共通事項

`push` のきっかけでは、push されたコミットにあるワークフローのファイルが使われる。`release/x.y.z` を作っただけでは
走らず（「リリースの流れ」の①）、**最初の準備の PR（版の更新とノート）を `release/x.y.z` へマージした瞬間に走る**。
そのマージ前に各プラットフォームの「初回だけ必要な設定」と、GitHub の設定（「きっかけと Ruleset」）を済ませておくこと。

### 1本の release ブランチからの移行（一度だけ）

以前は1本の `release` ブランチへのマージで配信していた。`release/x.y.z` 運用へ移るときに、一度だけ次を行う
（この節の `release` は古いブランチを指す）。順序を守れば、途中で配信は起きない（`develop` へのマージは `release/**` に
当たらず、古い `release` の先頭にはワークフローがない）。

1. **Environment を変える**: `google-play`・`app-store-connect` の Deployment branches に `release/*` を足し、`release` を消す
2. **Ruleset を変える**: `main-develop-release` の対象から `refs/heads/release` を外し、`release-branches`（「きっかけと Ruleset」の表）を作る
3. **ブランチの作成を確かめる**: `release-branches` と同じ規則の一時的な Ruleset（対象 `refs/heads/ruleset-check/**/*`）を作り、
   `git push origin origin/develop:refs/heads/ruleset-check/x` で作れること、PR を経ない新しい commit の push が拒否されることを
   確かめる。確かめたら一時的なブランチと Ruleset を消す
4. **古い `release` を消す**: `main` と同じ commit を指しているため、内容は失われない（2 で Ruleset の削除禁止から外した後に行う）。
   残すと `create-pr-to-release` のマージ先の候補に出続け、誤って選ぶと配信されない
5. ワークフローとこの手順書の変更を `develop` へマージする（4 の前でも後でもよい）

コマンドの例（`{owner}/{repo}` は `gh` がカレントのリポジトリに置き換える。**実行前に変更前の値を取得して残しておく**）:

```bash
# 変更前の値を残す
gh api repos/{owner}/{repo}/environments/google-play/deployment-branch-policies
gh api repos/{owner}/{repo}/environments/app-store-connect/deployment-branch-policies
gh api repos/{owner}/{repo}/rulesets/28930312

# 1. Environment: release/* を足し、release を消す（<id> は上の取得結果の release の id）
for env in google-play app-store-connect; do
  gh api -X POST repos/{owner}/{repo}/environments/$env/deployment-branch-policies -f name='release/*' -f type=branch
done
gh api -X DELETE repos/{owner}/{repo}/environments/google-play/deployment-branch-policies/<id>
gh api -X DELETE repos/{owner}/{repo}/environments/app-store-connect/deployment-branch-policies/<id>

# 2. Ruleset: main-develop-release の対象から release を外し、release-branches を作る
#    既存の Ruleset は、取得した全体から refs/heads/release だけを除いて送る（一部だけを送ると、省いた項目の扱いが
#    仕様で確かめきれず、守る対象の決め打ちは今の設定と食い違うおそれがあるため）。id・source・_links などの
#    読み取り専用の項目は、送る本文に含めない
dir="$(mktemp -d)"   # 取得値はリポジトリの外に置く（誤って commit しないため）
gh api repos/{owner}/{repo}/rulesets/28930312 > "$dir/ruleset-before.json"
jq -e '.conditions.ref_name.include | index("refs/heads/release")' "$dir/ruleset-before.json"   # 含まれていなければ止まる
jq '{name, target, enforcement, bypass_actors, rules, conditions}
    | .conditions.ref_name.include -= ["refs/heads/release"]' "$dir/ruleset-before.json" > "$dir/ruleset-after.json"
diff <(jq -S '{name, target, enforcement, bypass_actors, rules, conditions}' "$dir/ruleset-before.json") <(jq -S . "$dir/ruleset-after.json")
# ↑ 差分が include から refs/heads/release が消えたことだけ（直前の行のカンマを含む）であることを確かめてから送る
gh api -X PUT repos/{owner}/{repo}/rulesets/28930312 --input "$dir/ruleset-after.json"
gh api -X POST repos/{owner}/{repo}/rulesets --input - <<'EOF'
{
  "name": "release-branches",
  "target": "branch",
  "enforcement": "active",
  "conditions": {"ref_name": {"include": ["refs/heads/release/**/*"], "exclude": []}},
  "rules": [
    {"type": "non_fast_forward"},
    {"type": "pull_request", "parameters": {
      "required_approving_review_count": 1,
      "dismiss_stale_reviews_on_push": false,
      "require_code_owner_review": true,
      "require_last_push_approval": false,
      "required_review_thread_resolution": false
    }}
  ],
  "bypass_actors": [{"actor_id": 5, "actor_type": "RepositoryRole", "bypass_mode": "pull_request"}]
}
EOF

# 3. 一時的な Ruleset で確かめる（上の JSON の name を ruleset-check、include を refs/heads/ruleset-check/**/* にして作る）
git push origin origin/develop:refs/heads/ruleset-check/x       # 作れること
# PR を経ない新しい commit の push が拒否されることを確かめた後、片付ける
git push origin --delete ruleset-check/x
gh api -X DELETE repos/{owner}/{repo}/rulesets/<一時的な Ruleset の id>

# 4. 古い release を消す
git push origin --delete release
```

---

## Android

### 全体の流れ

```
release/x.y.z へ PR をマージ（直接 push は Ruleset で禁止。ブランチの作成の push ではスキップ）
  └─ GitHub Actions（Environment: google-play）
       1. Secrets から local.properties を作る（API キーが空なら失敗）
       2. Secrets からアップロード鍵を復元する
       3. bundle exec fastlane android internal
            ├─ androidApp/build.gradle.kts から versionName / versionCode を読む
            ├─ metadata/release-notes/<versionName>.md の「App Store / Google Play 掲載文」節を
            │  fastlane/metadata/android/ja-JP/changelogs/<versionCode>.txt に書き出す
            │  （ファイルや節がない・500 文字超なら失敗）
            ├─ ./gradlew :androidApp:bundleRelease（アップロード鍵で署名）
            └─ upload_to_play_store（track: internal / release_status: completed）
  └─ 内部テスターに配信される → 実機で確認 → Play Console で製品版へ昇格（手動）
```

- 署名設定: `androidApp/build.gradle.kts` の `signingConfigs`（環境変数があるときだけ有効）

### 設計の判断と理由

| 論点 | 決定 | 理由 |
|---|---|---|
| アップロード先 | 内部テストトラックに「完了」で上げる | Play 経由のビルド（Play App Signing で再署名されたもの）を製品版の前に実機で確認できる。App Check のリプレイ保護の障害（`.claude/rules/ai-implementation.md`）のように、ストア配布のビルドでしか出ない問題がある。公開の最終判断は人が行う |
| きっかけ | `release/**` への `push` のみ（ブランチの作成の push ではスキップ）。Ruleset で直接 push を禁止 | ワークフローが単純になり、ビルド対象が `release/x.y.z` の先頭コミットと一致する。作成時はまだ版を上げていないため動かさない。手動実行は誤ったブランチからのアップロード（versionCode を消費し取り消せない）を防ぐため置かない |
| versionCode | バージョン更新スキルで上げた値をそのまま使う。`release/x.y.z` へ修正を入れるたびに上げる | Android と iOS の番号を揃えたまま、リポジトリと Play の値を一致させる。上げ忘れは Play API のエラーで止まる |
| リリースノート | `metadata/release-notes/` を唯一の置き場所とし、lane で変換する | iOS と同じファイルを使い続けられる。fastlane の `supply` はノートがなくても上げてしまうため、lane で「なければ失敗」にする |
| 掲載情報・画像 | 上げない（`skip_upload_metadata` / `skip_upload_images` / `skip_upload_screenshots`） | Play Console で手入力している掲載情報を上書きしないため。`supply` の既定は「上げる」なので注意 |
| マッピング | 何もしない | AAB にマッピングが含まれるため Play 側は自動で読める。Crashlytics へはビルド時に Crashlytics の Gradle プラグインが送る |
| 確認 | ビルドのみ（テスト・lint は行わない） | テストと lint はマージ前（pre-commit と開発フローのテスト）で担保している |
| API キー | Secrets から `local.properties` を作る | `.claude/rules/secrets.md` の `local.properties` → `generateBuildSecrets` の流れを変えないため。`generateBuildSecrets` はキーがなくても空文字で成功してしまうので、ワークフロー側で空を検出する（どの Secret が足りないかを Gradle より先に示すため） |
| API キーの空チェック（Gradle） | リリースビルドの前に `:sharedLogic:verifyApiKeys` でキーの有無を確かめ、空なら失敗させる。Android は `preReleaseBuild`、iOS は Xcode の `Release` 構成の `embedAndSignAppleFrameworkForXcode` から呼ぶ | 手元のリリースビルド（Android Studio の署名付きビルド・Xcode の Archive）でも、キーが空のアプリを作れないようにするため。clone し直して `local.properties` からキーが消えたまま気づかなかった事例がある。デバッグビルドとテストはキーなしで動くよう、リリースだけを止める |
| Action の固定 | 第三者（`ruby/setup-ruby`）はコミット SHA、GitHub 公式はタグ | 同じジョブで Secrets を使うため、タグの付け替えによる改ざんを防ぐ |
| ツール | fastlane | iOS（App Store Connect）も同じ Fastfile で自動化するため |
| Play の JSON とビルドの分離 | lane の最初で `PLAY_SERVICE_ACCOUNT_JSON` を環境変数から消してから Gradle を実行する | Gradle の子プロセスは環境変数を受け継ぐため、残すとビルド中に動く第三者のプラグイン・KSP プロセッサが署名鍵と JSON の両方を読める。両方そろうと悪意のあるビルドを Play へ上げられる |

### 鍵が漏れたとき

1. Google Cloud でサービスアカウントの鍵を無効にする（すぐに効く）。新しい鍵を発行して Secret を差し替える
2. Play Console でアップロード鍵の再設定を申請する（承認まで数日かかる）
3. GitHub の Secrets を差し替える

### 初回だけ必要な設定

#### 1. Google Cloud：サービスアカウント

1. Google Cloud コンソールでプロジェクトを選ぶ（Play 用に新しく作ると Firebase と権限を分けられる）
2. 「API とサービス」で **Google Play Android Developer API** を有効にする
3. 「IAM と管理」→「サービス アカウント」でサービスアカウントを作る（ロールの付与は不要）
4. そのサービスアカウントの「鍵」→「鍵を追加」→「JSON」で鍵を発行し、ダウンロードする
   - 組織ポリシーで鍵の発行が禁止されている場合はここで失敗する

#### 2. Play Console：権限とテスター

1. 「ユーザーと権限」→「新しいユーザーを招待」で、サービスアカウントのメールアドレスを追加する
2. アプリの権限で `dev.seabat.ramennote` を選び、**リリースの管理（内部テストを含むテストトラックへのリリース）** に必要な権限だけを付ける
3. 「テスト」→「内部テスト」→「テスター」でテスターのメーリングリストを設定する

#### 3. アップロード鍵を Base64 にする

Play App Signing を使っているので、GitHub に置くのは**アップロード鍵**だけ（漏れた場合は Play Console からリセットできる）。

⚠️ **先に、アップロード鍵とアプリ署名鍵が別の鍵であることを確かめる。** Play Console →「アプリの完全性」→
「アプリの署名」で、「アプリ署名鍵の証明書」と「アップロード鍵の証明書」の SHA-1 を比べる。Play App Signing への
移行時に新しいアップロード鍵を作らなかった場合は同じ鍵のままで、その鍵が漏れると正規版の更新として通用する APK を
作られてしまう。同じだったら、GitHub に置く前にアップロード鍵の再設定を申請し、新しい鍵を作る。

```bash
base64 -i upload-keystore.jks | pbcopy   # macOS。クリップボードに Base64 が入る
```

#### 4. GitHub：Environment・Secrets

**Environment**（Settings → Environments → New environment）

- 名前: `google-play`
- Deployment branches and tags: 「Selected branches and tags」で `release/*`（Ref type: Branch）だけを許可する

**Secrets**（Environment `google-play` の Environment secrets に登録する）

| 名前 | 内容 |
|---|---|
| `KEYSTORE_BASE64` | 手順 3 の Base64 |
| `KEYSTORE_PASSWORD` | キーストアのパスワード |
| `KEY_ALIAS` | 鍵のエイリアス |
| `KEY_PASSWORD` | 鍵のパスワード |
| `PLAY_SERVICE_ACCOUNT_JSON` | 手順 1 の JSON ファイルの中身（そのまま貼る） |
| `UNSPLASH_ACCESS_KEY` | `local.properties` と同じ値（`app-store-connect` にも同じ値を置く。共通の「API キーの Secrets」） |
| `GOOGLE_MAPS_API_KEY` | 同上 |

Ruleset は共通の「きっかけと Ruleset」を参照。

### 初回の動かし方

共通の「初回の動かし方の共通事項」のとおり、最初の準備の PR を `release/x.y.z` へマージした瞬間に走る。マージ前に次を済ませておくこと。

1. 上の「初回だけ必要な設定」をすべて行う
2. versionCode を Play で未使用の値に上げる（バージョン更新スキル）
3. その versionName のノート `metadata/release-notes/<versionName>.md` を置く

初回の実行後に確認すること。

- Play Console の内部テストにリリースができ、ノートが入っている
- 内部テスターの端末で Play からインストールでき、AI・地図・エリア画像が動く（API キーと App Check の確認）
- Firebase コンソールの Crashlytics にこのバージョンのマッピングが届いている（ビルドログの `uploadCrashlyticsMappingFileRelease`）

### 失敗したとき

| 症状 | 原因と対処 |
|---|---|
| `Secret … が設定されていません` / `環境変数 … が設定されていません` | Environment `google-play` の Secrets を確認する。`release/*` 以外のブランチでは Secrets は読めない |
| `Branch "…" is not allowed to deploy to google-play` | Environment `google-play` の Deployment branches に `release/*` があるか確認する（共通の「きっかけと Ruleset」） |
| `リリースノートがありません` / `節がありません` / `上限 500 文字を超えています` | `metadata/release-notes/<versionName>.md` を追加・修正して、もう一度 `release/x.y.z` へマージする |
| `APK specifies a version code that has already been used` 等 | versionCode の上げ忘れ（`release/x.y.z` への修正のたびに上げる）。`increment-app-version` で上げて `release/x.y.z` へマージし直す（共通の「リリースの流れ」の③） |
| 認証・権限のエラー（`403` 等） | Play Console でサービスアカウントの権限、Google Cloud で API の有効化を確認する |
| 一時的なエラー | GitHub の Actions 画面の「Re-run jobs」で同じコミットを再実行する |

### 手元から実行する場合

```bash
bundle install
export PLAY_SERVICE_ACCOUNT_JSON="$(cat path/to/service-account.json)"
export ANDROID_UPLOAD_KEYSTORE_PATH=path/to/upload-keystore.jks
export ANDROID_UPLOAD_KEYSTORE_PASSWORD=...
export ANDROID_UPLOAD_KEY_ALIAS=...
export ANDROID_UPLOAD_KEY_PASSWORD=...
bundle exec fastlane android internal
```

`local.properties` の API キーがそのまま使われる。CI と同じく内部テストへ実際にアップロードされ、
versionCode を消費するので注意する。

---

## iOS

### 全体の流れ

```
release/x.y.z へ PR をマージ（直接 push は Ruleset で禁止。ブランチの作成の push ではスキップ）
  └─ GitHub Actions: ios-release.yml（xcode-27 ランナー、Environment: app-store-connect）
       1. checkout
       2. .xcode-version の Xcode を xcode-select（なければ失敗）
       3. setup-java（cache: gradle）/ setup-ruby（bundler-cache）
       4. Secrets から local.properties を作る（空なら失敗。Android と共通の composite action）
       5. 署名の材料を復元: 一時キーチェーンを作り .p12 を入れる、プロファイルをインストールし
          名前・UUID を GITHUB_ENV に出す（IOS_PROFILE_NAME / IOS_PROFILE_UUID）
       6. bundle exec fastlane ios internal
            ├─ 必須の環境変数を確認 → ASC_* を Ruby 変数へ移して ENV.delete
            ├─ pbxproj から MARKETING_VERSION / CURRENT_PROJECT_VERSION を読む
            ├─ Android の versionName / versionCode と一致するか確認
            ├─ リリースノートを読む（4000 バイト超なら失敗）
            ├─ app_store_connect_api_key（メモリ上のみ）
            ├─ latest_testflight_build_number と比べ、大きくなければ失敗（ビルドの前）
            ├─ update_code_signing_settings（作業コピーの Release だけ Manual に）
            │    └─ build_app（Release / app-store / export_options でプロファイル指定）
            │       （終了後に pbxproj を元の内容へ戻す）
            ├─ upload_to_testflight（テスト内容 / groups: [Seabat] / distribute_external: false、
            │  処理完了を最大 45 分待つ）
            └─ upload_symbols_to_crashlytics（配信の後。失敗しても警告のみ）
       7. 後片付け（if: always()）: キーチェーン・プロファイル・.p12 を削除
  └─ 内部テスターに配信 → 実機で確認 → App Store Connect で審査へ提出（手動。「新機能」はここで貼る）
```

- 署名: リポジトリの `project.pbxproj` は Automatic / Apple Development のまま。lane がランナー上の作業コピーの
  Release 構成だけを Manual / Apple Distribution に切り替え、ビルド後に元の内容へ戻す
- ビルドの出力（ipa・dSYM・DerivedData）は `fastlane/build/`（`.gitignore` 対象）

### 設計の判断と理由

| # | 論点 | 決定 | 理由 |
|---|---|---|---|
| 1 | 自動化の範囲 | アップロード → 処理の完了待ち → TestFlight の内部テストグループへの配信まで。審査提出は手動 | Android の「内部テストまで自動、公開判断は人」と同じ。処理を待たないと処理の失敗に気づけない |
| 2 | きっかけ・ワークフロー | 別ファイル `ios-release.yml`、`push: branches: ['release/**']`（ブランチの作成の push ではスキップ）。Environment `app-store-connect`（`release/*` のみ）。concurrency は iOS 専用。`workflow_dispatch` なし | Ruleset で `release/x.y.z` への直接 push は禁止済み。作成時はまだ版を上げていないため動かさない。手動実行は誤ったブランチからのアップロード（番号の消費）を防ぐため置かない。Android と別ファイル・別グループにして互いの失敗・待ちを独立させる |
| 3 | 署名の材料 | 配布用証明書（.p12）と App Store 用プロファイルを Base64 で Secrets に置く。API キーは App Manager ロール | Android のアップロード鍵と同じ形。クラウド署名は Admin ロールが要り、match は証明書用の別リポジトリ等が要るため採らない（最小権限） |
| 4 | 手動署名への切替 | lane 内で `update_code_signing_settings`（target `iosApp`、Release のみ）で作業コピーだけ Manual に。`build_app` の `export_options` でプロファイルを指定 | リポジトリの pbxproj（Automatic）は手元の開発で使うため変えない。xcodebuild の引数での上書きは SPM パッケージのターゲットにも効いて壊れるため採らない |
| 5 | バージョン番号 | pbxproj の値をそのまま使う。ビルド前に `latest_testflight_build_number` と比べ、大きくなければ止める。Android の値と一致しなければ止める | macOS ランナーは課金が Linux の 10 倍のため、ビルド前に止める。リリースノートのファイル名を Android と共有するため一致が必要 |
| 6 | リリースノート | `store_release_notes` の本文を TestFlight の「テスト内容」にだけ入れる。UTF-8 で 4000 バイト超で止める | App Store の「新機能」は審査提出時に手で貼る（`deliver` は掲載情報を上書きする恐れ） |
| 7 | 輸出コンプライアンス | `ITSAppUsesNonExemptEncryption = NO` をアプリに設定（`iosApp/iosApp/Info.plist`） | 未設定だとビルドごとに App Store Connect で質問に答えるまで配信できない。通信は OS 標準の HTTPS のみで免除対象 |
| 8 | API キーの隔離 | lane の最初に `ASC_*` を Ruby 変数へ移して `ENV.delete`。`app_store_connect_api_key(key_content:)` でメモリ上に保持。一時キーチェーンはランダムパスワード、`if: always()` で削除 | xcodebuild の Run Script が Gradle を呼び、環境変数が KSP・SPM プラグイン等に継承されるため。Android の `PLAY_SERVICE_ACCOUNT_JSON` と同じ扱い |
| 9 | ランナー・Xcode | `runs-on: xcode-27` を固定し、`.xcode-version`（27.2）の Xcode を `xcode-select`。なければ失敗 | ランナーの既定 Xcode が変わってもビルドが黙って変わらないようにする |
| 10 | キャッシュ・時間の上限 | `setup-java` の `cache: gradle` のみ。ジョブは `timeout-minutes: 150`、TestFlight の処理待ちは lane で 45 分（`wait_processing_timeout_duration`） | キャッシュはまず単純にし、初回のビルド時間を測って再検討する。時間の上限は下の「時間の上限」 |
| 11 | API キー（Unsplash / Maps） | Secrets から `local.properties` を作り空なら失敗。`app-store-connect` にも同じ値を登録 | iOS も commonMain の BuildSecrets を使い、Release 構成で `verifyApiKeys` が走る。2か所管理になるため、ローテーション時は両方を更新する（共通の「API キーの Secrets」） |
| 12 | Crashlytics dSYM | `upload_to_testflight`（配信）の後に `upload_symbols_to_crashlytics`。失敗しても警告で続行 | iOS に dSYM 送信の Run Script がなく、クラッシュを読めない。配信の後に置き、送信の時間で配信が遅れたり時間の上限に掛かったりしないようにする。dSYM の失敗でリリースを止めない |
| 13 | 初回実行 | develop に入れておき、次の実際のリリースの `release/x.y.z` への準備の PR で動かす | 自動化のためだけに番号を消費しない |
| 14 | 配信 | `upload_to_testflight(groups: [TESTFLIGHT_INTERNAL_GROUP], distribute_external: false, submit_beta_review: false)`。グループ名は Fastfile の定数で `Seabat`（既存グループ） | 外部テスターは Beta App Review が要るため対象外。`submit_beta_review` の既定（true）のままだと groups を渡したときに Beta App Review へ提出されるため止める |
| 15 | 運用ドキュメント | 本書に統合（共通 → Android → iOS） | 共通の手順（Ruleset・ノート・Ruby）を一度だけ書く |
| 16 | アップロード後の失敗 | 再実行では回復させない。「同じ番号が既にある」のエラーに手動での配信の案内を出す | アップロード後の失敗を再実行で回復させる仕組みは複雑になる。番号の事前チェックで二重アップロードは防げる |

補足:

- **ランナー**: Xcode 27.2 は actions/runner-images の `xcode-27` イメージ（macOS 27・arm64）にだけ入っている
  （`macos-26` は Xcode 26.x まで）。このため `runs-on` は `macos-<番号>` ではなく `xcode-27` に固定している。
  手元の Xcode を上げたら `.xcode-version` とランナーのラベルを見直す（イメージの Xcode の一覧は
  actions/runner-images の `images/macos/xcode-27-arm64-Readme.md`）
- **API キーのファイル**: キーは環境変数・ファイルに残さないが、`upload_to_testflight` がアップロードに使うツール（altool）は
  `.p8` ファイルを要求するため、fastlane がアップロードの間だけ一時ディレクトリ（所有者のみ読める）に書き出し、終了後に消す。
  ビルド（xcodebuild・Gradle）の実行中には書き出されない
- **テスト内容の言語**: `localized_build_info` で、ビルドの既存の言語すべてと日本語（`ja`）に同じ本文を入れる

### 時間の上限

ジョブ（`ios-release.yml` の `timeout-minutes: 150`）と、TestFlight の処理待ち（`fastlane/Fastfile` の
`TESTFLIGHT_PROCESSING_TIMEOUT_SECONDS` = 45 分）の2段にしている。

- **処理待ちに lane で上限を付ける理由**: fastlane（2.242.0）の `upload_to_testflight` の `wait_processing_timeout_duration` は
  既定が「なし」（`pilot/lib/pilot/options.rb` で `optional: true`・既定値なし。`fastlane_core/build_watcher.rb` は
  値が `nil` なら打ち切らずに待ち続ける）。上限がないと、App Store Connect の処理が長引いたときにジョブの
  `timeout-minutes` で強制終了され、ログから原因が分かりにくい。lane で先に打ち切れば
  `FastlaneCore::BuildWatcher exceeded the '2700' seconds` と理由が出る
- **ジョブの上限を 90 分から 150 分にした理由**: ジョブには、キャッシュなし（Gradle 以外）・`clean: true` のフルビルド
  （Kotlin/Native のコンパイル、SPM のパッケージ取得を含む）、ipa のアップロード、処理待ち（最大 45 分）、配信、
  dSYM の送信がすべて入る。90 分ではビルドが長引いたときに処理待ちの途中で打ち切られ、アップロード済み・未配信のまま
  残る（再実行してもビルド前の番号チェックで止まり、手で配信するしかない）。150 分は、ビルド・準備に約 90 分、
  アップロード・配信・dSYM に約 15 分、処理待ち 45 分を見込んだ値
- 上限は、ジョブが止まらなくなったときの課金の上限でもある（macOS ランナーは Linux の 10 倍）。初回の実行で
  ビルドと処理待ちの時間を測り、キャッシュ（`.konan`・SPM）と合わせて見直す

### 初回だけ必要な設定

#### 1. Apple Developer：配布用証明書（Apple Distribution）

1. Keychain Access の「証明書アシスタント」→「認証局に証明書を要求」で CSR を作る
2. [Certificates](https://developer.apple.com/account/resources/certificates/list) で **Apple Distribution** を作り、CSR を上げてダウンロードする
3. ダウンロードした `.cer` を開いてキーチェーンに入れ、秘密鍵と一緒に `.p12` に書き出す（パスワードを付ける）

```bash
base64 -i dist_cert.p12 | pbcopy   # IOS_DIST_CERT_P12_BASE64 に貼る
```

#### 2. Apple Developer：App Store 用プロファイル

1. [Profiles](https://developer.apple.com/account/resources/profiles/list) で **App Store Connect**（Distribution）のプロファイルを作る
2. App ID は `dev.seabat.ramennote`、証明書は手順 1 のものを選ぶ。追加の Capability は不要（App Check は DeviceCheck で entitlements なし）
3. ダウンロードした `.mobileprovision` を Base64 にする（プロファイルの名前と UUID はワークフローが中身から読むため、Secret にしない）

```bash
base64 -i ramennote_appstore.mobileprovision | pbcopy   # IOS_PROVISIONING_PROFILE_BASE64 に貼る
```

#### 3. App Store Connect：API キー

1. 「ユーザーとアクセス」→「統合」→「App Store Connect API」→「チームキー」で、**App Manager** ロールのキーを作る
   （Admin は不要。最小権限）
2. Issuer ID・Key ID を控え、`.p8` をダウンロードする（ダウンロードは1回だけ）

#### 4. App Store Connect：内部テストグループ

TestFlight の内部テストグループ **`Seabat`**（既存）にテスターがいることを確認する。グループ名を変えたら
`fastlane/Fastfile` の `TESTFLIGHT_INTERNAL_GROUP` も同じ名前にする（名前が一致しないと、ビルドはどのグループにも追加されない）。

グループの **「自動配信」（Automatic Distribution）はオフにする**。配信は lane の `upload_to_testflight(groups:)` が行う。
fastlane 2.242.0 はグループの自動配信の設定を見ずに API でビルドを追加するため、オンのままだと Apple 側の自動追加と
重なり、アップロード後にエラーになるおそれがある（アップロード後の失敗は再実行で回復できない）。
オフにすると、手元から上げたビルドは自動ではテスターに届かないので、App Store Connect で手でグループに追加する。

#### 5. GitHub：Environment・Secrets

**Environment**（Settings → Environments → New environment）

- 名前: `app-store-connect`
- Deployment branches and tags: 「Selected branches and tags」で `release/*`（Ref type: Branch）だけを許可する

**Secrets**（Environment `app-store-connect` の Environment secrets に登録する）

| 名前 | 内容 |
|---|---|
| `IOS_DIST_CERT_P12_BASE64` | 手順 1 の `.p12` の Base64 |
| `IOS_DIST_CERT_PASSWORD` | `.p12` のパスワード |
| `IOS_PROVISIONING_PROFILE_BASE64` | 手順 2 のプロファイルの Base64 |
| `ASC_KEY_ID` | 手順 3 の Key ID |
| `ASC_ISSUER_ID` | 手順 3 の Issuer ID |
| `ASC_KEY_P8` | 手順 3 の `.p8` の中身（`-----BEGIN PRIVATE KEY-----` から、そのまま貼る） |
| `UNSPLASH_ACCESS_KEY` | `local.properties` と同じ値（`google-play` と同じ。共通の「API キーの Secrets」） |
| `GOOGLE_MAPS_API_KEY` | 同上 |

Ruleset は共通の「きっかけと Ruleset」を参照。

#### 6. Xcode のバージョンとランナー

`.xcode-version` は `27.2`（手元で Archive しているのと同じ版）。ワークフローの `runs-on: xcode-27` のイメージに
`/Applications/Xcode_27.2.app` があることを確かめる。手元と CI の Xcode は同じ 27.2。

### 初回の動かし方

自動化のためだけに番号を消費しないよう、この仕組みは develop に入れておき、**次の実際のリリース**の `release/x.y.z` への
準備の PR（バージョン更新・リリースノート）のマージで動かす。マージ前に次を済ませておくこと。

1. 上の「初回だけ必要な設定」をすべて行う
2. iOS と Android のバージョンを、App Store Connect・Play で未使用の同じ値に上げる（バージョン更新スキル）
3. その versionName のノート `metadata/release-notes/<versionName>.md` を置く

初回の実行後に確認すること。

- ワークフロー「iOS リリース（TestFlight 内部テスト）」が成功し、App Store Connect にそのバージョン・ビルド番号のビルドが上がり、
  内部テストグループ `Seabat` に配信されている
- TestFlight のそのビルドの「テスト内容」にリリースノートの掲載文が入っている
- そのビルドが「輸出コンプライアンス情報がありません」で止まっていない
- 内部テスターの iPhone で TestFlight からインストールでき、店舗情報の自動入力（AI）・地図・エリア画像が動く
  （API キーと App Check の DeviceCheck の確認。App Check のリプレイ保護は有効にしない。`.claude/rules/ai-implementation.md`）
- Firebase の Crashlytics にそのバージョンの dSYM が届いている（Kotlin のコードを含む）。届いていなければログの dSYM の警告を見る
- ジョブのログで「署名の材料を削除」が実行されている
- ビルドにかかった時間を記録し、キャッシュ（`.konan`・SPM）と `timeout-minutes` を見直す

### 証明書・プロファイルの期限が切れたとき

配布用証明書とプロファイルの期限は1年。切れるとビルドの署名で失敗する。

1. 手順 1 で配布用証明書を作り直し、`.p12` を書き出す
2. **証明書を作り直したら、プロファイルも作り直す**（プロファイルは証明書に結びついているため）。手順 2 で同じ App ID の
   App Store 用プロファイルを作る
3. Secrets `IOS_DIST_CERT_P12_BASE64` / `IOS_DIST_CERT_PASSWORD` / `IOS_PROVISIONING_PROFILE_BASE64` を差し替える

公開中のアプリには影響しない（期限切れは新しいビルドの署名だけに効く）。

### 鍵が漏れたとき

1. App Store Connect で API キーを取り消し（「チームキー」→ 取り消し）、作り直して `ASC_*` の Secrets を差し替える
2. Apple Developer で配布用証明書を取り消して作り直し、プロファイルも作り直して Secrets を差し替える
   （証明書を取り消しても、公開中のアプリには影響しない）
3. GitHub の Secrets を差し替える

### 失敗したとき

| 症状 | 原因と対処 |
|---|---|
| `Secret … が設定されていません` / `環境変数 … が設定されていません` | Environment `app-store-connect` の Secrets を確認する。`release/*` 以外のブランチでは Secrets は読めない |
| `Branch "…" is not allowed to deploy to app-store-connect` | Environment `app-store-connect` の Deployment branches に `release/*` があるか確認する（共通の「きっかけと Ruleset」） |
| `/Applications/Xcode_<版>.app がランナーにありません` | ランナーのイメージから Xcode が消えた（新しいパッチ版に置き換わった等）。actions/runner-images の一覧を見て `.xcode-version` かランナーのラベルを直す |
| `iOS と Android のバージョンが一致していません` | `increment-app-version` で両方を同じ値にしてマージし直す |
| `リリースノートがありません` / `節がありません` / `節が空です` / `TestFlight の上限 4000 バイトを超えています` | `metadata/release-notes/<versionName>.md` を追加・修正して、もう一度 `release/x.y.z` へマージする |
| `TestFlight に同じ番号が既にある、またはより大きい番号があります` | 前の実行でアップロードまで済んでいるなら、**再実行では回復しない**。App Store Connect の TestFlight で、そのビルドの「テスト内容」にノートの本文を入れ、内部テストグループ `Seabat` に手で追加する。`release/x.y.z` への修正で番号を上げ忘れた場合も、この症状になる（ビルドの前に止まり、ストアは変わらない）。新しく上げるなら `increment-app-version` で番号を上げて `release/x.y.z` へマージし直す（共通の「リリースの流れ」の③）。Android だけを直すためにマージし直した場合は、共通の「片方だけ失敗したとき」 |
| アップロードで拒否される（`ITMS-90186` の `The train version … is closed for new build submissions`、`ITMS-90062` の `must contain a higher version than that of the previously approved version` 等。そのバージョンが公開済みで新しいビルドを受け付けない） | ビルド前のチェックは同じバージョン内の番号の重複しか見ないため、Archive の後で初めて止まる。公開済みのバージョンには番号だけ上げても上がらない。`increment-app-version` で**バージョン（MARKETING_VERSION）も**上げ、そのバージョンのノートを置いてマージし直す |
| 署名のエラー（`No profile for team …` / `doesn't include signing certificate …` 等） | 証明書とプロファイルの組が合っていない、または期限切れ。「証明書・プロファイルの期限が切れたとき」の手順で作り直す |
| `Missing package product …` が5つ同時に出る | SPM のパッケージの解決の失敗（個々のプロダクト名の誤りではない）。`.claude/rules/dependencies.md` の「iOS の Swift Package（SPM）が壊れたときの対処」を参照。一時的なものなら再実行する |
| API キーの空で Gradle が止まる（`verifyApiKeys`） | `UNSPLASH_ACCESS_KEY` / `GOOGLE_MAPS_API_KEY` の Secrets を確認する（`google-play` だけ更新していないか） |
| 処理の失敗・待ちのタイムアウト（`BuildWatcher exceeded the '2700' seconds`、またはジョブの 150 分での打ち切り） | App Store Connect の TestFlight でビルドの状態を見る。アップロード済みなら上の「同じ番号が既にある」と同じく手で配信する（「時間の上限」） |
| ジョブは成功したのに、内部テスターに配信されない | `fastlane/Fastfile` の `TESTFLIGHT_INTERNAL_GROUP` と App Store Connect の内部テストグループの名前が一致しているか確認する（一致しないと、どのグループにも追加されない）。直したら、そのビルドは手でグループに追加する |
| `dSYM を Crashlytics へ送れませんでした` の警告 | 配信は済んでいる。Crashlytics にシンボルがなければ、`fastlane/build/` の dSYM の zip を手で送る（Firebase の `upload-symbols`） |
| 認証・権限のエラー（`401` / `403`） | API キーのロール（App Manager）と、`ASC_*` の Secrets を確認する |

### 手元から実行する場合

⚠️ App Store Connect へ実際にアップロードされ、ビルド番号を消費する。

1. キーチェーンに配布用証明書（Apple Distribution）と秘密鍵を入れる
2. App Store 用プロファイルをインストールする（ダブルクリック、または `~/Library/Developer/Xcode/UserData/Provisioning Profiles/` に置く）
3. 環境変数を設定して実行する

```bash
bundle install
export ASC_KEY_ID=...
export ASC_ISSUER_ID=...
export ASC_KEY_P8="$(cat path/to/AuthKey_XXXX.p8)"
export IOS_PROFILE_NAME="<プロファイルの名前>"
bundle exec fastlane ios internal
```

`local.properties` の API キーがそのまま使われる。lane は終了時に `project.pbxproj` を元の内容へ戻すため、
手元の署名設定（Automatic）は変わらない。
