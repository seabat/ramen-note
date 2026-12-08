# Android リリースの自動化（Google Play 内部テスト）

`release` ブランチへの PR のマージをきっかけに、リリース AAB をビルドして Google Play の
**内部テストトラック**へアップロードする仕組みの説明と、初回だけ必要な設定の手順。

- ワークフロー: `.github/workflows/android-release.yml`
- lane: `fastlane/Fastfile` の `android internal`
- 署名設定: `androidApp/build.gradle.kts` の `signingConfigs`（環境変数があるときだけ有効）

## 全体の流れ

```
release へ PR をマージ（直接 push は Ruleset で禁止）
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

## 設計の判断と理由

| 論点 | 決定 | 理由 |
|---|---|---|
| アップロード先 | 内部テストトラックに「完了」で上げる | Play 経由のビルド（Play App Signing で再署名されたもの）を製品版の前に実機で確認できる。App Check のリプレイ保護の障害（`.claude/rules/ai-implementation.md`）のように、ストア配布のビルドでしか出ない問題がある。公開の最終判断は人が行う |
| きっかけ | `release` への `push` のみ。Ruleset で直接 push を禁止 | ワークフローが単純になり、ビルド対象が `release` の先頭コミットと一致する。手動実行は誤ったブランチからのアップロード（versionCode を消費し取り消せない）を防ぐため置かない |
| versionCode | `seabat-skills:increment-app-version` で上げた値をそのまま使う | Android と iOS の番号を揃えたまま、リポジトリと Play の値を一致させる。上げ忘れは Play API のエラーで止まる |
| リリースノート | `metadata/release-notes/` を唯一の置き場所とし、lane で変換する | iOS と同じファイルを使い続けられる。fastlane の `supply` はノートがなくても上げてしまうため、lane で「なければ失敗」にする |
| 掲載情報・画像 | 上げない（`skip_upload_metadata` / `skip_upload_images` / `skip_upload_screenshots`） | Play Console で手入力している掲載情報を上書きしないため。`supply` の既定は「上げる」なので注意 |
| マッピング | 何もしない | AAB にマッピングが含まれるため Play 側は自動で読める。Crashlytics へはビルド時に Crashlytics の Gradle プラグインが送る |
| 確認 | ビルドのみ（テスト・lint は行わない） | テストと lint はマージ前（pre-commit・`/feature-workflow`）で担保している |
| API キー | Secrets から `local.properties` を作る | `.claude/rules/secrets.md` の `local.properties` → `generateBuildSecrets` の流れを変えないため。`generateBuildSecrets` はキーがなくても空文字で成功してしまうので、ワークフロー側で空を検出する（どの Secret が足りないかを Gradle より先に示すため） |
| API キーの空チェック（Gradle） | リリースビルドの前に `:sharedLogic:verifyApiKeys` でキーの有無を確かめ、空なら失敗させる。Android は `preReleaseBuild`、iOS は Xcode の `Release` 構成の `embedAndSignAppleFrameworkForXcode` から呼ぶ | 手元のリリースビルド（Android Studio の署名付きビルド・Xcode の Archive）でも、キーが空のアプリを作れないようにするため。clone し直して `local.properties` からキーが消えたまま気づかなかった事例がある。デバッグビルドとテストはキーなしで動くよう、リリースだけを止める |
| Action の固定 | 第三者（`ruby/setup-ruby`）はコミット SHA、GitHub 公式はタグ | 同じジョブで Secrets を使うため、タグの付け替えによる改ざんを防ぐ |
| ツール | fastlane | 将来 iOS（App Store Connect）も同じ Fastfile で自動化するため |
| Play の JSON とビルドの分離 | lane の最初で `PLAY_SERVICE_ACCOUNT_JSON` を環境変数から消してから Gradle を実行する | Gradle の子プロセスは環境変数を受け継ぐため、残すとビルド中に動く第三者のプラグイン・KSP プロセッサが署名鍵と JSON の両方を読める。両方そろうと悪意のあるビルドを Play へ上げられる |

### 鍵が漏れたとき

1. Google Cloud でサービスアカウントの鍵を無効にする（すぐに効く）。新しい鍵を発行して Secret を差し替える
2. Play Console でアップロード鍵の再設定を申請する（承認まで数日かかる）
3. GitHub の Secrets を差し替える

## 初回だけ必要な設定

### 1. Google Cloud：サービスアカウント

1. Google Cloud コンソールでプロジェクトを選ぶ（Play 用に新しく作ると Firebase と権限を分けられる）
2. 「API とサービス」で **Google Play Android Developer API** を有効にする
3. 「IAM と管理」→「サービス アカウント」でサービスアカウントを作る（ロールの付与は不要）
4. そのサービスアカウントの「鍵」→「鍵を追加」→「JSON」で鍵を発行し、ダウンロードする
   - 組織ポリシーで鍵の発行が禁止されている場合はここで失敗する

### 2. Play Console：権限とテスター

1. 「ユーザーと権限」→「新しいユーザーを招待」で、サービスアカウントのメールアドレスを追加する
2. アプリの権限で `dev.seabat.ramennote` を選び、**リリースの管理（内部テストを含むテストトラックへのリリース）** に必要な権限だけを付ける
3. 「テスト」→「内部テスト」→「テスター」でテスターのメーリングリストを設定する

### 3. アップロード鍵を Base64 にする

Play App Signing を使っているので、GitHub に置くのは**アップロード鍵**だけ（漏れた場合は Play Console からリセットできる）。

⚠️ **先に、アップロード鍵とアプリ署名鍵が別の鍵であることを確かめる。** Play Console →「アプリの完全性」→
「アプリの署名」で、「アプリ署名鍵の証明書」と「アップロード鍵の証明書」の SHA-1 を比べる。Play App Signing への
移行時に新しいアップロード鍵を作らなかった場合は同じ鍵のままで、その鍵が漏れると正規版の更新として通用する APK を
作られてしまう。同じだったら、GitHub に置く前にアップロード鍵の再設定を申請し、新しい鍵を作る。

```bash
base64 -i upload-keystore.jks | pbcopy   # macOS。クリップボードに Base64 が入る
```

### 4. GitHub：Environment・Secrets・Ruleset

**Environment**（Settings → Environments → New environment）

- 名前: `google-play`
- Deployment branches and tags: 「Selected branches and tags」で `release` だけを許可する

**Secrets**（Environment `google-play` の Environment secrets に登録する）

| 名前 | 内容 |
|---|---|
| `KEYSTORE_BASE64` | 手順 3 の Base64 |
| `KEYSTORE_PASSWORD` | キーストアのパスワード |
| `KEY_ALIAS` | 鍵のエイリアス |
| `KEY_PASSWORD` | 鍵のパスワード |
| `PLAY_SERVICE_ACCOUNT_JSON` | 手順 1 の JSON ファイルの中身（そのまま貼る） |
| `UNSPLASH_ACCESS_KEY` | `local.properties` と同じ値 |
| `GOOGLE_MAPS_API_KEY` | `local.properties` と同じ値 |

**Ruleset**（Settings → Rules → Rulesets）

既存の Ruleset `main-develop-release`（対象 `develop` / `main` / `release`、PR 必須・承認 1 件・コードオーナーのレビュー）を使う。

- Bypass list の **Admin ロールの迂回モードを「For pull requests only」にする**（「Always」のままだと、管理者の直接 push で
  アップロードが走る）
- Bypass list から Admin を外してはいけない。CODEOWNERS が `* @seabat` のため自分の PR を自分で承認できず、
  PR をマージできなくなる
- 「For pull requests only」なら、PR のマージは今まで通り承認を迂回してでき、直接 push は管理者でも拒否される

## 初回の動かし方（重要）

`push` のきっかけでは、push されたコミットにあるワークフローのファイルが使われる。つまり、
**このワークフローを含む変更を `release` にマージした瞬間に、初回のアップロードが走る**。
マージ前に次を済ませておくこと。

1. 上の「初回だけ必要な設定」をすべて行う
2. versionCode を Play で未使用の値に上げる（`seabat-skills:increment-app-version`）
3. その versionName のノート `metadata/release-notes/<versionName>.md` を置く

初回の実行後に確認すること。

- Play Console の内部テストにリリースができ、ノートが入っている
- 内部テスターの端末で Play からインストールでき、AI・地図・エリア画像が動く（API キーと App Check の確認）
- Firebase コンソールの Crashlytics にこのバージョンのマッピングが届いている（ビルドログの `uploadCrashlyticsMappingFileRelease`）

## 失敗したとき

| 症状 | 原因と対処 |
|---|---|
| `Secret … が設定されていません` / `環境変数 … が設定されていません` | Environment `google-play` の Secrets を確認する。`release` 以外のブランチでは Secrets は読めない |
| `リリースノートがありません` / `節がありません` / `上限 500 文字を超えています` | `metadata/release-notes/<versionName>.md` を追加・修正して、もう一度 `release` へマージする |
| `APK specifies a version code that has already been used` 等 | versionCode の上げ忘れ。`increment-app-version` で上げてマージし直す |
| 認証・権限のエラー（`403` 等） | Play Console でサービスアカウントの権限、Google Cloud で API の有効化を確認する |
| 一時的なエラー | GitHub の Actions 画面の「Re-run jobs」で同じコミットを再実行する |

## 手元から実行する場合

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

## 関連

- iOS（App Store Connect）の自動化は未対応。追加するときは `fastlane/Fastfile` に `platform :ios` の lane を足し、
  リリースノートは `store_release_notes` を共有する
- Ruby は `.ruby-version`、gem は `Gemfile.lock` で固定している
