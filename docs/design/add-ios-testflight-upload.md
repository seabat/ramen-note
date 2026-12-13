# iOS の TestFlight 内部テストへの自動アップロード 設計ドキュメント

## 1. 目的・背景

- Android は `release` ブランチへのマージで、CI（`.github/workflows/android-release.yml` + `fastlane/Fastfile` の
  `android internal`）がリリース AAB を Google Play の内部テストへ上げている。iOS は今も手元の Xcode で Archive して
  アップロードしており、手順の抜け（バージョンの不一致・ノートの貼り忘れ・API キーが空のビルド）が起こりうる
- 同じ `release` へのマージで、iOS のリリースビルドを App Store Connect へ上げ、処理の完了を待って
  **TestFlight の内部テストグループに配信する**ところまでを自動にする。審査への提出と公開の判断は人が行う
  （Android の「内部テストまで自動、公開判断は人」と同じ）
- あわせて運用ドキュメントを `docs/release-automation.md` に一本化し、Android と iOS の設定・失敗時の対処を1か所で読めるようにする

## 2. スコープ / スコープ外

### スコープ

- `.github/workflows/ios-release.yml` の新設（`release` への push、Environment `app-store-connect`、macOS ランナー）
- `fastlane/Fastfile` に `platform :ios` の lane `internal` を追加（事前チェック → 署名の切替 → ビルド → アップロードと配信 → dSYM 送信）
- lane の事前チェックに使う関数を `fastlane/release_helpers.rb` に分け、既存の `store_release_notes` / `android_version` も移す
  （`store_release_notes` の見出しの判定を「`#` の並び + 空白」に改める。結果の承認の R-8）
- `local.properties` の作成を、Android と iOS のワークフローで共通の composite action `.github/actions/write-local-properties/action.yml`
  にまとめ、`android-release.yml` もこれを使うように変える（結果の承認の R-5）
- `fastlane/Appfile` に iOS の `app_identifier` / `team_id` を追加
- `.xcode-version` の新設（CI で使う Xcode のバージョン）
- `iosApp/iosApp/Info.plist` に `ITSAppUsesNonExemptEncryption = NO`（`<false/>`）を追加
- `docs/android-release-automation.md` を `docs/release-automation.md` に改名・統合し、「共通」→「Android」→「iOS」の順に書き直す
- 旧ドキュメントへの参照（`.github/workflows/android-release.yml`・`fastlane/Fastfile`・`Gemfile`・`README.md`・
  `androidApp/build.gradle.kts` のコメント）を新しいパスへ直す
- `.gitignore` に lane の出力先（`fastlane/build/`）を追加

### スコープ外

- 審査への提出、App Store の掲載情報（「新機能」を含む）の更新（審査提出時に手で行う。`deliver` は使わない）
- 外部テスター（`distribute_external`）への配信
- 手動実行（`workflow_dispatch`）、`match`、クラウド署名（Admin ロールが必要）
- リポジトリの `project.pbxproj` の署名設定（Automatic / Apple Development / `DEVELOPMENT_TEAM ZH27S3CKAJ`）の変更
- Xcode プロジェクトへの dSYM 送信の Run Script の追加（手元の Archive での dSYM 送信）
- `.konan`・SPM のキャッシュ（初回のビルド時間を測ってから再検討する）
- 事前チェック関数の恒久的な自動テスト（Ruby のテスト基盤・CI ジョブの追加）。今回は受け入れテストで関数を直接呼んで確かめる
- アップロード後に失敗した実行の自動回復（再実行での復旧はしない。決定 #16）
- この feature ブランチでの App Store Connect への実際のアップロード（初回は次のリリースで行う。決定 #13）

## 3. 受け入れ条件

App Store Connect へ実際に上げる確認はこのブランチではできない（Secrets は `release` ブランチの Environment にしかなく、
上げると番号を消費する）。そのため、手元で確かめられる条件（3.1）と、次のリリースで `release` へマージしたときに
確かめる条件（3.2）に分ける。3.2 はこのブランチの受け入れテストでは「初回リリース時に確認」として扱う。

### 3.1 このブランチで確認する条件

| ID | 受け入れ条件 | 検証 |
|---|---|---|
| AC-1 | `bundle exec fastlane lanes` の一覧に `ios internal` と `android internal` の両方が表示され、`ios internal` の説明に「TestFlight の内部テスト」が含まれる | [端末] |
| AC-2 | iOS のバージョン読み取り関数が、現在の `project.pbxproj` から `1.4.1` / `24` を返す。`iosApp` ターゲットの Debug と Release で `MARKETING_VERSION` または `CURRENT_PROJECT_VERSION` が食い違う pbxproj（一時コピー）を渡すと、両方の値を示すエラーで止まる | [端末] |
| AC-3 | iOS のバージョンと Android の `versionName` / `versionCode` が一致しないとき、両方の値を示すエラーで止まる。一致するときは止まらない | [端末] |
| AC-4 | TestFlight のそのバージョンの直近の（最後にアップロードした）ビルド番号が今回の `CURRENT_PROJECT_VERSION` 以上のとき、エラーで止まり、そのメッセージに「アップロード済みなら App Store Connect でテスト内容の入力と内部テストグループへの配信を手で行う」旨が含まれる。直近の番号が今回より小さいとき、またはそのバージョンのビルドがまだない（直近の番号を 0 として渡す）ときは止まらない | [端末] |
| AC-5 | TestFlight のテスト内容を作る関数が、`metadata/release-notes/<version>.md` の「App Store / Google Play 掲載文」節の本文を返す。ファイルがない・節がない・節が空・4000 バイト（UTF-8）を超える場合は、それぞれ理由を示すエラーで止まる（4000 バイトちょうどは止まらない） | [端末] |
| AC-6 | `ASC_KEY_ID` / `ASC_ISSUER_ID` / `ASC_KEY_P8` / `IOS_PROFILE_NAME` のいずれかが空のまま `bundle exec fastlane ios internal` を実行すると、欠けている変数名を示すエラーで、ビルドも App Store Connect への通信も行わずに止まる | [端末] |
| AC-7 | `ios internal` の lane が API キーの環境変数を読み取った後に起動する子プロセス（`xcodebuild` とそこから呼ばれる Gradle）の環境変数に、`ASC_KEY_ID` / `ASC_ISSUER_ID` / `ASC_KEY_P8` が含まれない。ビルド中（`build_app` の実行中）は API キーの内容がファイルに書き出されない（注: `upload_to_testflight` はアップロードの間だけ `.p8` を所有者のみ読める一時ファイルに書き出し、終了時に消す。fastlane の仕組み上避けられないため、この条件の対象外とする） | [端末] |
| AC-8 | 署名を手動に切り替える処理の中では、`xcodebuild -showBuildSettings` の `iosApp` ターゲットの Release 構成が `CODE_SIGN_STYLE = Manual`・`CODE_SIGN_IDENTITY = Apple Distribution`・指定したプロファイル名になり、Debug 構成は `Automatic` / `Apple Development` のまま変わらない | [端末] |
| AC-9 | 署名の切替処理を抜けた後（処理中に例外が起きた場合を含む）、`project.pbxproj` の内容が切替前とバイト単位で一致する（`git diff` が空） | [端末] |
| AC-10 | Release 構成でビルドしたアプリの `Info.plist` に `ITSAppUsesNonExemptEncryption` が `false` で入っている。Debug 構成の iOS シミュレータのビルド・起動も従来どおり成功する | [端末] |
| AC-11 | `.github/workflows/ios-release.yml` が YAML として解析でき（`actionlint` があれば警告なし）、きっかけが `push: branches: [release]` だけ（`workflow_dispatch` なし）、`environment: app-store-connect`、`concurrency.group: ios-release` で `cancel-in-progress: false`、`timeout-minutes: 150`、`runs-on` が Xcode 27.2 を含む固定ラベル（`xcode-27`）になっている。第三者の Action はコミット SHA で固定されている | [端末] |
| AC-12 | ワークフローの後片付けのステップが `if: always()` で、一時キーチェーン・インストールしたプロファイル・復元した `.p12` とプロファイルのファイルを削除する。`.xcode-version` の Xcode がランナーにない場合、ビルドの前のステップで Xcode のパスを示して失敗する | [端末] |
| AC-13 | `docs/android-release-automation.md` がなくなり、`docs/release-automation.md` が「共通」→「Android」→「iOS」の順の構成になっている。`git grep android-release-automation`（`docs/design/` を除く）が何も返さず、`docs/release-automation.md` と `README.md` の相対リンクがすべて実在するファイルを指す | [端末] |
| AC-14 | `docs/release-automation.md` の iOS の章に、初回設定（証明書・プロファイル・API キー（App Manager）・内部テストグループ・Environment `app-store-connect` と Secrets 一覧）、初回の動かし方、失敗したとき（アップロード後に失敗した場合の手動での配信を含む）、API キーの Secrets を2つの Environment で管理しローテーション時は両方を更新すること、証明書・プロファイルの期限切れの更新手順が書かれている | [端末] |
| AC-15 | Android の lane が従来どおり動く: 環境変数なしで `bundle exec fastlane android internal` を実行すると、従来と同じ「環境変数 PLAY_SERVICE_ACCOUNT_JSON が設定されていません」で止まる。`android_version` と `store_release_notes` は移動後も `1.4.1` / `24` と 1.4.1 のノート本文を返す。`android-release.yml` の変更は、手順書へのパスのコメントと、「local.properties を作成」ステップの composite action（`.github/actions/write-local-properties`）への置き換えだけで、ほかの動き（きっかけ・Environment・署名・lane の呼び出し）は変わらない | [端末] |

### 3.2 初回リリース時（次のリリースで `release` へマージしたとき）に確認する条件

| ID | 受け入れ条件 | 検証 |
|---|---|---|
| AC-16 | `release` へのマージで「iOS リリース」のワークフローが動き、App Store Connect にそのバージョン・ビルド番号のビルドが上がり、処理の完了後に内部テストグループへ配信される（ジョブが成功で終わる） | [端末] |
| AC-17 | TestFlight のそのビルドの「テスト内容」に、`metadata/release-notes/<version>.md` の掲載文の本文が入っている | [端末] |
| AC-18 | そのビルドが「輸出コンプライアンス情報がありません」の状態で止まらず、手で質問に答えなくても内部テスターに配信される | [端末] |
| AC-19 | 内部テスターの iPhone で TestFlight からインストールでき、店舗情報の自動入力（AI）・地図・エリア画像が動く（API キーと App Check の DeviceCheck の確認） | [端末] |
| AC-20 | Firebase の Crashlytics にそのバージョンの dSYM が届いている（Kotlin のコードを含む）。dSYM の送信が失敗した場合でもジョブは失敗せず、ログに警告が出る | [端末] |
| AC-21 | ジョブのログで、後片付けのステップが実行され、キーチェーン・プロファイル・`.p12` が削除されている | [端末] |

## 4. 変更方針

### 4.1 全体の流れ

```
release へ PR をマージ（直接 push は Ruleset で禁止）
  └─ GitHub Actions: ios-release.yml（xcode-27、Environment: app-store-connect）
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
            ├─ リリースノートを読む（UTF-8 で 4000 バイト超なら失敗）
            ├─ app_store_connect_api_key（メモリ上のみ）
            ├─ latest_testflight_build_number と比べ、大きくなければ失敗（ビルドの前）
            ├─ update_code_signing_settings（作業コピーの Release だけ Manual に）
            │    └─ build_app（Release / app-store / export_options でプロファイル指定）
            │       （終了後に pbxproj を元の内容へ戻す）
            ├─ upload_to_testflight（localized_build_info / groups: [内部グループ] / distribute_external: false / submit_beta_review: false、処理完了を最大 45 分待つ）
            └─ upload_symbols_to_crashlytics（配信の後。失敗しても警告のみ）
       7. 後片付け（if: always()）: キーチェーン・プロファイル・.p12 を削除
  └─ 内部テスターに配信 → 実機で確認 → App Store Connect で審査へ提出（手動。「新機能」はここで貼る）
```

### 4.2 ワークフロー（`.github/workflows/ios-release.yml`）

`android-release.yml` と同じ骨格にする（先頭コメント・`permissions: contents: read`・Action の固定方針）。

| 項目 | 値 |
|---|---|
| `name` | `iOS リリース（TestFlight 内部テスト）` |
| `on` | `push: branches: [release]` のみ（決定 #2） |
| `concurrency` | `group: ios-release`、`cancel-in-progress: false`（Android と別グループ。並行して走ってよい） |
| `runs-on` | `xcode-27`（Xcode 27.2 を含む固定ラベル。macOS 27・arm64。actions/runner-images で Xcode 27.2 を含むのはこのラベルだけで、`macos-27` は存在せず、`macos-26` は Xcode 26.x まで。8. の決定 2） |
| `environment` | `app-store-connect`（`release` ブランチのみ許可） |
| `timeout-minutes` | `150`（決定 #10。内訳の見込みは 4.3 の「時間の上限」） |

ステップ:

1. `actions/checkout@v7`
2. **Xcode を選ぶ**: `.xcode-version` を読み、`/Applications/Xcode_<ver>.app` がなければ `::error::` でパスを示して失敗
   （エラー文中の変数は、直後の全角括弧で名前が切れないよう `${version}` と書く）。
   あれば `sudo xcode-select -s` で選び、`xcodebuild -version` をログに出す
3. `actions/setup-java@v6`（temurin 21、`cache: gradle`）、`ruby/setup-ruby`（Android と同じコミット SHA、`bundler-cache: true`）
4. **local.properties を作成**: Android と共通の composite action `./.github/actions/write-local-properties` を使い、
   `with:` の `unsplash-access-key` / `google-maps-api-key` に Secrets を渡す（composite action は Secrets を直接読めないため）。
   キーの一覧と空のチェック（`UNSPLASH_ACCESS_KEY` / `GOOGLE_MAPS_API_KEY` が空なら `::error::` で失敗）は action 側の1か所にだけ書く。
   値はスクリプトに埋め込まず環境変数で渡す。`android-release.yml` の同じステップもこの action に置き換える（結果の承認の R-5）。
   Xcode の Release 構成では Run Script の `embedAndSignAppleFrameworkForXcode` が `:sharedLogic:verifyApiKeys` に依存しているため
   （`sharedUI/build.gradle.kts` の末尾）、Gradle でも二重に止まる
5. **署名の材料を復元**（env: `IOS_DIST_CERT_P12_BASE64` / `IOS_DIST_CERT_PASSWORD` / `IOS_PROVISIONING_PROFILE_BASE64`）
   - いずれかが空なら `::error::` で失敗
   - キーチェーン: `$RUNNER_TEMP/app-signing.keychain-db` に、`openssl rand` で作ったランダムなパスワードで作成 →
     `security set-keychain-settings -lut 21600`（長いビルド中に自動ロックされないように）→ unlock →
     `security import` で `.p12` を入れる（`-T /usr/bin/codesign -T /usr/bin/security`）→ `security set-key-partition-list` →
     `security list-keychains -d user -s` で検索リストに足す（既存のものは残す）
   - プロファイル: `$RUNNER_TEMP` に復元し、`security cms -D -i` で中身を読んで `UUID` と `Name` を取り出し、
     `~/Library/MobileDevice/Provisioning Profiles/<UUID>.mobileprovision` と
     `~/Library/Developer/Xcode/UserData/Provisioning Profiles/<UUID>.mobileprovision`（Xcode 16 以降が読む場所）にコピーする
   - `IOS_PROFILE_NAME` / `IOS_PROFILE_UUID` を `$GITHUB_ENV` に書く（秘密ではない。後片付けとレーンで使う）
   - 証明書のパスワードはこのステップの env にだけ置き、fastlane のステップには渡さない
6. **ビルドして TestFlight の内部テストへ配信**: env に `ASC_KEY_ID` / `ASC_ISSUER_ID` / `ASC_KEY_P8`（`.p8` の中身そのまま）を置き、
   `bundle exec fastlane ios internal`
7. **署名の材料を削除**（`if: always()`）: `security delete-keychain`、上の2か所の `<UUID>.mobileprovision`、
   `$RUNNER_TEMP` の `.p12` とプロファイルを削除する（各コマンドは失敗しても続ける。`IOS_PROFILE_UUID` が空なら該当の削除だけ飛ばす）

### 4.3 fastlane

#### `fastlane/release_helpers.rb`（新規）

lane から使う、App Store Connect やビルドに触れない関数をまとめる。Fastfile の DSL（`platform` / `lane`）を含まないので、
受け入れテストで `bundle exec ruby` から直接呼べる（`fastlane_core` の `UI` を使う）。Fastfile は `require_relative` で読む。

| 関数 | 内容 |
|---|---|
| `store_release_notes(version_name)` | 既存の関数を移す。本文の終わり（次の見出し）の判定だけを、`#` で始まる行すべてから `/\A#+\s/`（`#` の並び + 空白）に改める。「#ラーメン」のようなハッシュタグの行で本文が黙って切れないようにするため（結果の承認の R-8。既存の `metadata/release-notes/` の8件で抽出結果が変わらないことを確認済み） |
| `android_version` | 既存の関数を移す（中身は変えない） |
| `ios_version(pbxproj_path = 既定のパス)` | `MARKETING_VERSION` / `CURRENT_PROJECT_VERSION` の値をすべて集め、それぞれ1種類でなければ値の一覧を示して `UI.user_error!`。`[marketing, build(Integer)]` を返す。pbxproj を正規表現で読む（`android_version` と同じ方法） |
| `verify_same_version!(ios, android)` | `[name, code]` 同士を比べ、違えば「iOS 1.4.1 (24) / Android 1.4.2 (25)」の形で両方を示して止める |
| `verify_new_build_number!(build, latest)` | `build <= latest` なら止める。`latest` は `latest_testflight_build_number` の値（そのバージョンで直近にアップロードしたビルドの番号。ビルドがなければ 0）で、`nil` の分岐は置かず 0 のまま比べる（ビルド番号は 1 以上。結果の承認の R-6）。メッセージに「同じ番号が既にある、またはより大きい番号がある」「今回の番号と TestFlight の直近の番号」「アップロード済みなら App Store Connect でテスト内容の入力と内部テストグループへの配信を手で行う」「新しく上げるなら `increment-app-version` で番号を上げる」を含める |
| `testflight_changelog(version_name)` | `store_release_notes` の本文を返す。UTF-8 の `bytesize` が `TESTFLIGHT_CHANGELOG_LIMIT_BYTES = 4000` を超えたらバイト数を示して止める（TestFlight（fastlane pilot）は 4000 バイトを超えると何も言わずに切り詰めるため、文字数ではなくバイト数で確かめる。日本語は1文字 3 バイトのため約 1333 文字が上限） |
| `with_restored_file(path) { ... }` | ブロックの前に `File.binread` で内容を保存し、`ensure` で `File.binwrite` して戻す。ブロックの戻り値を返す（lane は `build_app` の ipa のパスを受け取る）（署名の切替で書き換えた pbxproj を元に戻すため。手元で lane を実行しても作業ツリーを汚さない） |

定数 `PLAY_RELEASE_NOTES_LIMIT`・`RELEASE_NOTES_SECTION`・`REPO_ROOT` も移し、`TESTFLIGHT_CHANGELOG_LIMIT_BYTES`・`IOS_PROJECT`（`iosApp/iosApp.xcodeproj`）・
`IOS_PBXPROJ`（`IOS_PROJECT` から作る）をここに置く（Fastfile はこれらを参照する。Xcode プロジェクトのパスの定義を1か所にするため。結果の承認の R-7）。

#### `fastlane/Fastfile`

- 先頭コメントの参照先を `docs/release-automation.md` に、ワークフローに `ios-release.yml` を足す
- 定数: `TESTFLIGHT_INTERNAL_GROUP = "Seabat"`（App Store Connect の既存の内部テストグループ）、`IOS_TARGET = "iosApp"`、`IOS_SCHEME = "iosApp"`、
  `IOS_GSP_PATH`（`iosApp/iosApp/GoogleService-Info.plist`）、`TESTFLIGHT_PROCESSING_TIMEOUT_SECONDS = 45 * 60`（TestFlight の処理待ちの上限。下の「時間の上限」）、
  `IOS_BUILD_DIR = fastlane/build`、`IOS_DERIVED_DATA = fastlane/build/DerivedData`。`IOS_PROJECT` / `IOS_PBXPROJ` は `release_helpers.rb` のものを使う
- `platform :android` は変えない（関数の移動に伴う `require_relative` だけ）
- `platform :ios` に `lane :internal` を追加（`desc "リリースビルドを App Store Connect へアップロードし、TestFlight の内部テストグループへ配信する"`）

`ios internal` の手順（順番はコストの低いチェックを先にする。macOS ランナーは課金が 10 倍のため）:

1. `ASC_KEY_ID` / `ASC_ISSUER_ID` / `ASC_KEY_P8` / `IOS_PROFILE_NAME` が空なら止める
2. `key_id = ENV.delete("ASC_KEY_ID")` 等で3つを Ruby 変数へ移す（以降に起動する子プロセスへ渡さない。決定 #8）
3. Appfile から `app_identifier` / `team_id` を読み、空なら止める。`ios = ios_version`、`verify_same_version!(ios, android_version)`
4. `changelog = testflight_changelog(ios[0])`
5. `api_key = app_store_connect_api_key(key_id:, issuer_id:, key_content:)`（ファイルを使わない）
6. `latest = latest_testflight_build_number(api_key:, app_identifier:, version: ios[0], initial_build_number: 0)` →
   `verify_new_build_number!(ios[1], Integer(latest.to_s))`。そのバージョンのビルドがないとき fastlane は `initial_build_number` を返すため、
   0 を渡して「なし」とみなし、0 のまま比べる（ビルド番号は 1 以上なので 0 と衝突しない）。`latest_testflight_build_number` が返すのは
   そのバージョンで直近にアップロードしたビルドの番号（最大の番号ではない）
7. `ipa_path = with_restored_file(IOS_PBXPROJ) do`（ブロックの戻り値 = `build_app` が返す ipa のパスを受け取る。結果の承認の R-7）
   - `update_code_signing_settings(path: IOS_PROJECT, use_automatic_signing: false, targets: [IOS_TARGET], build_configurations: ["Release"], code_sign_identity: "Apple Distribution", profile_name: ENV["IOS_PROFILE_NAME"], team_id: <Appfile の team_id>)`
   - `build_app(project: IOS_PROJECT, scheme: "iosApp", configuration: "Release", export_method: "app-store", export_options: { signingStyle: "manual", provisioningProfiles: { <app_identifier> => ENV["IOS_PROFILE_NAME"] } }, output_directory: IOS_BUILD_DIR, derived_data_path: <IOS_BUILD_DIR>/DerivedData, clean: true)`
   - `end`（ここで pbxproj を元に戻す）
8. `upload_to_testflight(api_key:, ipa: ipa_path, app_identifier:, localized_build_info: { "default" => { whats_new: changelog }, "ja" => { whats_new: changelog } }, groups: [TESTFLIGHT_INTERNAL_GROUP], distribute_external: false, submit_beta_review: false, skip_waiting_for_build_processing: false, wait_processing_timeout_duration: TESTFLIGHT_PROCESSING_TIMEOUT_SECONDS)`
9. `begin upload_symbols_to_crashlytics(dsym_path: lane_context[SharedValues::DSYM_OUTPUT_PATH], gsp_path: IOS_GSP_PATH, binary_path: <IOS_DERIVED_DATA>/SourcePackages/checkouts/firebase-ios-sdk/Crashlytics/upload-symbols) rescue StandardError => e; UI.important("dSYM を Crashlytics へ送れませんでした（配信は済んでいます）: …") end`
   （決定 #12。配信の後に置き、送信の時間で配信が遅れたり時間の上限に掛かったりしないようにする（結果の承認の R-4）。`binary_path` が見つからない場合も警告で続ける。
   副作用: `upload_to_testflight` が失敗・タイムアウトすると dSYM は送られない。その場合は手順書の「dSYM の警告」の行と同じく、`fastlane/build/` の dSYM を手で送る）

時間の上限（結果の承認の R-1）:

- ジョブ（`timeout-minutes: 150`）と TestFlight の処理待ち（`TESTFLIGHT_PROCESSING_TIMEOUT_SECONDS` = 45 分）の2段にする
- fastlane 2.242.0 の `upload_to_testflight` の `wait_processing_timeout_duration` には既定値がなく、`nil` だと処理の完了を無制限に待つ。
  ジョブの `timeout-minutes` で強制終了されると原因がログから分かりにくいため、lane で先に打ち切り、`BuildWatcher exceeded the '2700' seconds` と理由を出す
- 150 分の内訳の見込み: ビルド・準備 約 90 分 + アップロード・配信・dSYM 約 15 分 + 処理待ち 45 分。初回のリリースで実際の時間を測って見直す（手順書の iOS の章の「時間の上限」節に書く）

実装時に確かめること（fastlane 2.242.0 のソースで確認する。推測で済ませない）:

- `upload_to_testflight` が `distribute_external: false` でも `groups` の内部グループへビルドを追加するか（しなければ追加の方法を設計者に戻す）
- `changelog` が日本語（アプリの主言語）の「テスト内容」に入るか。入らない場合は `localized_build_info: { "ja" => { whats_new: … } }` を使う

実装で判明した事実（上の確認の結果）:

- `submit_beta_review` の既定は `true` で、`groups` を指定すると Beta App Review へ提出される。内部テストだけにするため `submit_beta_review: false` を指定する
- テスト内容は `changelog` ではなく `localized_build_info` の `"default"` と `"ja"` の両方に同じ本文を入れて設定する（日本語の「テスト内容」に確実に入れるため）
- `upload_to_testflight` は、アップロードの間だけ `.p8` を所有者のみ読める一時ファイルに書き出し、終了時に消す。fastlane の仕組み上避けられない。ビルド（`build_app`）の間は書き出されないため、決定 #8 の目的（ビルド中に動く第三者のコードからキーを隠す）は保たれる
- 内部グループ名が App Store Connect のグループと一致しないと、fastlane はエラーも警告も出さずに配信を飛ばす。そのため定数 `TESTFLIGHT_INTERNAL_GROUP` は既存グループの名前 `Seabat` と完全に一致させ、手順書の「失敗したとき」に「ジョブは成功したのにテスターに配信されない → グループ名の不一致を疑う」と書く
- `upload_to_testflight` の `wait_processing_timeout_duration` は既定値がなく（`pilot/lib/pilot/options.rb` で `optional: true`）、`nil` なら
  `fastlane_core/build_watcher.rb` は打ち切らずに待ち続ける。そのため lane で `TESTFLIGHT_PROCESSING_TIMEOUT_SECONDS` を渡す
- `latest_testflight_build_number` は、そのバージョンのビルドをアップロード日時の新しい順に並べた先頭（直近）の番号を返す（最大の番号ではない）
- `export_method: "app-store"` が Xcode 27 で `app-store-connect` へ読み替えられるか
- `app_store_connect_api_key` が環境変数・ファイルにキーを残さないこと、処理待ちの間にトークンが切れても再発行されること
- Kotlin の framework は静的（`isStatic = true`）なので、Kotlin のシンボルはアプリの dSYM に入る想定。入らない場合は
  `sharedUI` の framework の dSYM を `dsym_paths` に足す

#### `fastlane/Appfile`

```ruby
for_platform :ios do
  app_identifier("dev.seabat.ramennote")  # project.pbxproj の PRODUCT_BUNDLE_IDENTIFIER と一致させる
  team_id("ZH27S3CKAJ")                    # project.pbxproj の DEVELOPMENT_TEAM と一致させる
end
```

既存の `package_name` はそのまま。Fastfile からは `CredentialsManager::AppfileConfig.try_fetch_value(:app_identifier)` 等で読み、
`export_options` のキーと `update_code_signing_settings` の `team_id` に使う。

### 4.4 iOS アプリ（`iosApp/iosApp/Info.plist`）

`ITSAppUsesNonExemptEncryption` を `<false/>` で追加する（コメント `<!-- 輸出コンプライアンス: OS 標準の HTTPS のみ使用（免除対象） -->` を付ける）。

- 書く場所は `Info.plist`（`INFOPLIST_KEY_ITSAppUsesNonExemptEncryption` ではない）。理由: ターゲットは `GENERATE_INFOPLIST_FILE = YES` と
  `INFOPLIST_FILE = iosApp/Info.plist` を両方持ち、Xcode は両者を合成する。build setting で書くと Debug / Release の2か所に同じ値を
  書く必要があり、片方の書き忘れが起きうる。`Info.plist` には `CFBundleDisplayName` などアプリ全体の申告がすでにあり、
  構成によらない値はここに置く方が一か所で済む
- 通信は Ktor の Darwin エンジン（`NSURLSession`）と Firebase SDK による HTTPS のみで、アプリ独自の暗号処理はない（調べた範囲で
  `CryptoKit` / `CommonCrypto` の使用なし）。ユーザーが `NO` と申告することを決定した（8. の決定 4）

### 4.5 `.xcode-version`（新規）

CI が選ぶ Xcode のバージョンを1行で `27.2` と書く（8. の決定 3。手元で Archive しているのと同じ版）。ランナー `xcode-27` に Xcode 27.2 が入っている。手元の Xcode を上げたら、このファイルとランナーのラベルを見直す。

### 4.6 ドキュメント

`git mv docs/android-release-automation.md docs/release-automation.md` してから書き直す（履歴を追えるようにする）。構成:

1. 概要（Android: Play 内部テスト / iOS: TestFlight 内部テスト。どちらも `release` へのマージがきっかけで、公開判断は人）
2. 共通: きっかけと Ruleset（既存の Ruleset 節を移す）、片方だけ失敗したとき（既知の制約。Android と iOS は同じ `release` への push で動くため、
   片方だけ直してマージし直すと成功済みの側が「番号が使用済み」で失敗する。失敗した側だけの「Re-run jobs」、番号を変えずにマージし直して
   成功済みの側の失敗を無視する、番号を上げてマージし直す、の回復手順。結果の承認の R-3）、バージョン、リリースノート（`metadata/release-notes/` の形式。Play 500 文字 / TestFlight 4000 バイト（UTF-8。日本語で約 1333 文字）の上限）、
   Ruby / fastlane（`.ruby-version`・`Gemfile.lock`・`release_helpers.rb`）、初回の動かし方の共通事項（ワークフローを含む変更を release に
   マージした瞬間に走る）、API キー（Unsplash / Maps）の Secrets は `google-play` と `app-store-connect` の2つの Environment にあり、
   ローテーション時は両方を更新すること（`local.properties` の作成は共通の composite action で、キーを足すときに加える場所も書く）
3. Android: 既存の内容（全体の流れ・設計の判断と理由・鍵が漏れたとき・初回設定・失敗したとき・手元から実行）。内容は変えず、共通に移した部分を除く
4. iOS
   - 全体の流れ（4.1 の図）
   - 設計の判断と理由（決定 #1〜#16 を表にする。下の 4.7）
   - 時間の上限（ジョブの 150 分と処理待ちの 45 分の2段にした理由と内訳の見込み。初回で測って見直すこと。4.3 の「時間の上限」）
   - 初回だけ必要な設定: ①Apple Developer で配布用証明書（Apple Distribution）を作り `.p12` に書き出す ②App ID `dev.seabat.ramennote` の
     App Store 用プロファイルを作る（追加の Capability は不要。App Check は DeviceCheck で entitlements なし）③App Store Connect の
     API キーを **App Manager** ロールで作る（Issuer ID・Key ID・`.p8`）④TestFlight の内部テストグループ `Seabat`（既存）を確認する（名前は Fastfile の定数と一致させる）
     ⑤GitHub の Environment `app-store-connect`（`release` のみ許可）と Secrets（下表）⑥`.xcode-version`（27.2）とランナーのラベル（`xcode-27`）の確認
   - Secrets 一覧: `IOS_DIST_CERT_P12_BASE64` / `IOS_DIST_CERT_PASSWORD` / `IOS_PROVISIONING_PROFILE_BASE64` / `ASC_KEY_ID` / `ASC_ISSUER_ID` /
     `ASC_KEY_P8` / `UNSPLASH_ACCESS_KEY` / `GOOGLE_MAPS_API_KEY`
   - 初回の動かし方: develop に入れておき、次の実際のリリース（バージョン更新・ノートと一緒）で release へマージする（決定 #13）。
     初回後に確認すること（3.2 の AC-16〜AC-21）と、ビルドにかかった時間を記録してキャッシュ・タイムアウトを見直すこと
   - 証明書・プロファイルの期限（1年）が切れたときの更新手順（作り直して Secrets を差し替える。プロファイルは証明書を作り直したら作り直す）
   - 鍵が漏れたとき: App Store Connect で API キーを取り消す、配布用証明書を取り消して作り直す（公開中のアプリには影響しない）、Secrets を差し替える
   - 失敗したとき（表）: Secrets 不足 / Xcode がない / バージョン不一致 / ノートの不備・4000 バイト超 / 同じ番号が既にある（アップロード済みなら
     App Store Connect でテスト内容の入力とグループへの配信を手で行う。再実行では回復しない。片方だけ直すためにマージし直した場合は共通の節）/
     公開済みのバージョンへのアップロードの拒否（`ITMS-90186` / `ITMS-90062` 等。ビルド前のチェックは同じバージョン内の番号しか見ないため
     Archive の後で止まる。`increment-app-version` でバージョンも上げる。結果の承認の R-2）/ 署名エラー（証明書とプロファイルの組・期限）/
     処理の失敗・待ちのタイムアウト（`BuildWatcher exceeded the '2700' seconds`、またはジョブの 150 分での打ち切り。アップロード済みなら手で配信する）/
     ジョブは成功したのにテスターに配信されない（`TESTFLIGHT_INTERNAL_GROUP` と App Store Connect のグループ名の一致を確認する。fastlane は何も言わずに
     配信を飛ばす。結果の承認の R-9）/ dSYM の警告（配信は済んでいる。手で送る）
   - 手元から実行する場合（キーチェーンに配布用証明書、プロファイルのインストール、環境変数。番号を消費する注意。lane は pbxproj を元に戻す）

参照の修正:

| ファイル | 修正 |
|---|---|
| `.github/workflows/android-release.yml` | 先頭コメントの `docs/android-release-automation.md` → `docs/release-automation.md`。あわせて「local.properties を作成」ステップを composite action に置き換える（4.2 の手順4。参照の修正ではなく R-5 による変更で、独立した refactor の commit にする） |
| `fastlane/Fastfile` | 先頭コメント（4.3） |
| `Gemfile` | コメントを「リリース自動化（Play Console / App Store Connect へのアップロード）。手順は docs/release-automation.md」に |
| `README.md` | 「Google Play へのリリース（Android）」節のリンクを新パスに直し、見出しを「ストアへのリリース」にして iOS（TestFlight 内部テスト）の1文を足す。この節は update-readme の管轄外（手動管理）なので実装者が直す |
| `androidApp/build.gradle.kts` | 40 行目のコメントの参照先 |

### 4.7 設計の判断と理由（ユーザーとの対話で確定済み。覆さない）

| # | 論点 | 決定 | 理由 |
|---|---|---|---|
| 1 | 自動化の範囲 | アップロード → 処理の完了待ち → TestFlight の内部テストグループへの配信まで。審査提出は手動 | Android の「内部テストまで自動、公開判断は人」と同じ。処理を待たないと処理の失敗に気づけない |
| 2 | きっかけ・ワークフロー | 別ファイル `ios-release.yml`、`push: branches: [release]`。Environment `app-store-connect`（release のみ）。concurrency は iOS 専用。`workflow_dispatch` なし | Ruleset で release への直接 push は禁止済み。手動実行は誤ったブランチからのアップロード（番号の消費）を防ぐため置かない。Android と別ファイル・別グループにして互いの失敗・待ちを独立させる |
| 3 | 署名の材料 | 配布用証明書（.p12）と App Store 用プロファイルを Base64 で Secrets に置く。API キーは App Manager ロール | Android のアップロード鍵と同じ形。クラウド署名は Admin ロールが要り、match は証明書用の別リポジトリ等が要るため採らない（最小権限） |
| 4 | 手動署名への切替 | lane 内で `update_code_signing_settings`（target `iosApp`、Release のみ）で作業コピーだけ Manual に。`build_app` の `export_options` でプロファイルを指定 | リポジトリの pbxproj（Automatic）は手元の開発で使うため変えない。xcodebuild の引数での上書きは SPM パッケージのターゲットにも効いて壊れるため採らない |
| 5 | バージョン番号 | pbxproj の値をそのまま使う。ビルド前に `latest_testflight_build_number` と比べ、大きくなければ止める。Android の値と一致しなければ止める | macOS ランナーは課金 10 倍のため、ビルド前に止める。リリースノートのファイル名を Android と共有するため一致が必要 |
| 6 | リリースノート | `store_release_notes` の本文を TestFlight の「テスト内容」にだけ入れる。4000 バイト（UTF-8）超で止める（TestFlight は 4000 バイトを超えると何も言わずに切り詰めるため） | App Store の「新機能」は審査提出時に手で貼る（deliver は掲載情報を上書きする恐れ） |
| 7 | 輸出コンプライアンス | `ITSAppUsesNonExemptEncryption = NO` をアプリに設定（`Info.plist` に書く。4.4） | 未設定だとビルドごとに App Store Connect で質問に答えるまで配信できない。通信は OS 標準の HTTPS のみで免除対象。設計の承認時にユーザーが `NO` での申告を決定 |
| 8 | API キーの隔離 | lane の最初に ASC_* を Ruby 変数へ移して `ENV.delete`。`app_store_connect_api_key(key_content:)` でメモリ上だけに保持。一時キーチェーンはランダムパスワード、`if: always()` で削除 | xcodebuild の Run Script が Gradle を呼び、環境変数が KSP・SPM プラグイン等に継承されるため。Android の `PLAY_SERVICE_ACCOUNT_JSON` と同じ扱い |
| 9 | ランナー・Xcode | `runs-on: xcode-27`（Xcode 27.2 を含む固定ラベル）を使い、`.xcode-version`（27.2）の Xcode を `xcode-select`。なければ失敗 | ランナーの既定 Xcode が変わってもビルドが黙って変わらないようにする |
| 10 | キャッシュ・時間の上限 | `setup-java` の `cache: gradle` のみ。`timeout-minutes: 150`、TestFlight の処理待ちは lane で 45 分（`wait_processing_timeout_duration`）（当初の 90 分から、結果の承認の R-1 でユーザーが選んだ対応により変更） | キャッシュはまず単純にし、初回のビルド時間を測って再検討する。時間の上限は 4.3 の「時間の上限」 |
| 11 | API キー（Unsplash / Maps） | Secrets から `local.properties` を作り空なら失敗。`app-store-connect` にも同じ値を登録 | iOS も commonMain の BuildSecrets を使い、Release 構成で `verifyApiKeys` が走る。2か所管理になるため、ローテーション時は両方を更新すると文書化する |
| 12 | Crashlytics dSYM | `upload_to_testflight`（配信）の後に `upload_symbols_to_crashlytics`。失敗しても警告（「配信は済んでいます」）で続行（当初の「`build_app` の後・アップロードの前」から、結果の承認の R-4 でユーザーが選んだ対応により変更） | 今は iOS に dSYM 送信の Run Script がなく、クラッシュを読めない。配信の後に置き、送信の時間で配信が遅れたり時間の上限に掛かったりしないようにする。dSYM の失敗でリリースを止めない。`upload_to_testflight` が失敗・タイムアウトすると dSYM は送られない |
| 13 | 初回実行 | develop に入れておき、次の実際のリリースで release へマージする | 自動化のためだけに番号を消費しない |
| 14 | 配信 | `upload_to_testflight(groups: [TESTFLIGHT_INTERNAL_GROUP], distribute_external: false, submit_beta_review: false)`。グループ名は Fastfile の定数で `Seabat`（既存グループ） | 外部テスターは Beta App Review が要るため対象外 |
| 15 | 運用ドキュメント | `docs/release-automation.md` に改名・統合（共通 → Android → iOS） | 共通の手順（Ruleset・ノート・Ruby）を一度だけ書く |
| 16 | アップロード後の失敗 | 再実行では回復させない。「同じ番号が既にある」のエラーに手動での配信の案内を出し、文書にも書く | アップロード後の失敗を再実行で回復させる仕組みは複雑になる。番号の事前チェックで二重アップロードは防げる |

設計で決めたこと（対話の決定にないもの）:

| 論点 | 決定 | 理由 |
|---|---|---|
| lane 名 | `ios internal` | `android internal` と対にし、呼び出しを揃える（一般知識） |
| 署名の材料の復元場所 | ワークフローのシェルのステップ（lane ではない） | 証明書のパスワードを fastlane・xcodebuild のプロセスに渡さないため（決定 #8 と同じ考え方）。後片付けもワークフローの `if: always()` で行える（一般知識。GitHub Docs の macOS ランナーでの証明書のインストール手順と同じ形） |
| 事前チェックの関数を別ファイルに | `fastlane/release_helpers.rb` | Fastfile の DSL を読み込まずに関数を直接呼べ、受け入れテストで振る舞いを確かめられる（一般知識） |
| pbxproj の復元 | `with_restored_file` で lane の終了時に元の内容へ戻す | 決定 #4 は「ランナー上の作業コピーだけ」を書き換える前提。手元で lane を実行した場合も作業ツリーを汚さないため（一般知識） |
| Appfile | `for_platform :ios` で `app_identifier` / `team_id` | fastlane の標準の置き場所で、既存の `package_name` と並ぶ（一般知識） |
| 出力先 | `fastlane/build/`（`.gitignore` に追加） | ipa・dSYM・DerivedData を1か所にし、`upload-symbols` のパスを固定できる（一般知識） |
| local.properties の作成 | Android と共通の composite action `.github/actions/write-local-properties`（入力 `unsplash-access-key` / `google-maps-api-key`） | API キーの一覧を2つのワークフローに重複させず1か所にする（結果の承認の R-5 でユーザーが選んだ対応。composite action は Secrets を読めないため `with:` で渡す。一般知識） |

確認済みの事実: `Gemfile.lock` の xcodeproj 1.28.1 で、このリポジトリの `project.pbxproj`（objectVersion 77、
`PBXFileSystemSynchronizedRootGroup`・`baseConfigurationReferenceAnchor` を含む）を開いて保存できる。保存すると
`exceptions = ( );` が1か所増えるだけで、それ以外は同一（ランナー上の作業コピーでのみ起き、`with_restored_file` で戻す）。

## 5. 変更予定ファイル

### 新規

- `.github/workflows/ios-release.yml`
- `fastlane/release_helpers.rb`
- `.xcode-version`
- `.github/actions/write-local-properties/action.yml`（local.properties の作成。Android と共通）

### 変更

- `fastlane/Fastfile`（`platform :ios` の追加、関数の移動、先頭コメント）
- `fastlane/Appfile`（iOS の `app_identifier` / `team_id`）
- `iosApp/iosApp/Info.plist`（`ITSAppUsesNonExemptEncryption`）
- `.gitignore`（`fastlane/build/`）
- `.github/workflows/android-release.yml`（先頭コメントと、「local.properties を作成」の composite action への置き換え）
- `Gemfile`（コメントのみ）
- `README.md`（リリースの節）
- `androidApp/build.gradle.kts`（コメントのみ）

### 改名

- `docs/android-release-automation.md` → `docs/release-automation.md`（内容も書き直す）

## 6. 適用するルール

| 判断 | 根拠 |
|---|---|
| API キーは Secrets → `local.properties` → `generateBuildSecrets` の流れを変えず、空ならワークフロー（共通の composite action）で止める。`local.properties` 自体はコミットしない | `.claude/rules/secrets.md`（SEC-1〜SEC-3） |
| リリースビルドの前の `verifyApiKeys` に頼りつつ、どの Secret が足りないかを先に示す | `.claude/rules/secrets.md` |
| SPM の解決失敗は Gradle の検証では出ず Xcode のビルドでしか出ない。初回の CI で `Missing package product` が5つ同時に出たらパッケージの解決の失敗として扱う（文書の「失敗したとき」に書く） | `.claude/rules/dependencies.md`（iOS の Swift Package が壊れたときの対処） |
| `.xcode-version` はバージョンを書くが、ライブラリのバージョンではないため `libs.versions.toml` の対象外 | `.claude/rules/dependencies.md`（バージョンの唯一の正はカタログ。ここで扱うのはツールの版） |
| Info.plist の変更は iOS のみ。Android に同等の申告はない（Play の輸出規制の申告は Play Console 側） | `.claude/rules/platform-specific.md`（PS-1。片方だけの変更が正当な例として理由を残す） |
| App Check は本番で DeviceCheck（entitlements なし）なので、プロファイルに追加の Capability は不要。初回確認で AI が動くことを見る（リプレイ保護は有効にしない） | `.claude/rules/ai-implementation.md`（App Check） |
| commit は日本語・`<type>: <要約>` の形式で、まとまりごとに分ける（ワークフロー / lane / Info.plist / ドキュメント） | `.claude/rules/commit.md` |
| 第三者の Action はコミット SHA、GitHub 公式はタグで固定 | 一般知識（既存の `android-release.yml` の方針に合わせる） |
| ビルドより前に安いチェックを置く順序 | 一般知識（決定 #5 の課金の理由） |

## 7. 影響範囲・デグレ懸念

- **Android のリリース自動化**: `store_release_notes` / `android_version` を `release_helpers.rb` へ移すため、`android internal` が
  読み込みに失敗すると次の Android のリリースが止まる。AC-15 で確認する。`android-release.yml` はコメントと、「local.properties を作成」の
  composite action への置き換え（書き出す内容・空のチェックは同じ）。`store_release_notes` の見出しの判定の変更は Android のノートの取り出しにも効くが、
  既存のノート8件で結果が同じことを確認済み
- **iOS アプリ**: `Info.plist` に申告のキーが1つ増えるだけで、実行時の振る舞いは変わらない。手元の Debug ビルド・Xcode の Archive には
  影響しない（AC-10）
- **手元の Xcode プロジェクト**: lane は pbxproj を元に戻すので、手元の署名設定（Automatic）は変わらない（AC-9）
- **release ブランチ**: このワークフローを含む変更を release にマージすると iOS のアップロードも走る。次のリリース時は iOS のビルド番号も
  App Store Connect で未使用であることを前提にする（`increment-app-version` で Android と同じ値に上げる運用は既存どおり）
- **Secrets の二重管理**: Unsplash / Maps のキーをローテーションするとき、`google-play` だけ更新すると iOS のリリースが空キーで止まる（壊れたビルドは出ない）
- **リグレッションテスト**: ユーザーの指示により実行しない。アプリのコードの変更は `Info.plist` と `androidApp/build.gradle.kts` のコメントのみ
- **CI のコスト**: macOS ランナーの課金は Linux の 10 倍。キャッシュなしの初回は Kotlin/Native のツールチェーンの取得と Release のリンクで長くなりうる
  （ジョブは 150 分、TestFlight の処理待ちは 45 分で打ち切り。上限は止まらなくなったときの課金の上限でもある）
- **dSYM**: 配信の後に送るため、`upload_to_testflight` が失敗・タイムアウトした実行では dSYM が送られない（手で送る）
- **片方だけ失敗したとき**: Android と iOS は同じ `release` への push で動くため、片方を直してマージし直すと成功済みの側が「番号が使用済み」で失敗する
  （仕組みは変えず、手順書の共通の「片方だけ失敗したとき（既知の制約）」で回復手順を示す）

## 8. 未決事項

なし（設計の承認時にユーザーがすべて決定した。決定内容は次のとおり）

1. **TestFlight の内部テストグループ名**: `Seabat`（App Store Connect の既存グループ）。Fastfile の定数 `TESTFLIGHT_INTERNAL_GROUP` はこの値にする
2. **macOS ランナーのラベル**: `xcode-27`（実装時にユーザーが決定）。actions/runner-images で Xcode 27.2 を含むのはこのラベル（macOS 27・arm64）だけで、`macos-27` は存在せず、`macos-26` は Xcode 26.x まで
3. **`.xcode-version` の値**: `27.2`（この Mac で `xcodebuild -version` が返す版。手元で Archive しているのと同じ版）
4. **輸出コンプライアンスの申告**: `ITSAppUsesNonExemptEncryption = NO` と申告する（`Info.plist` に `<false/>` で書く）

## 9. ルール・スキル更新の提案

| # | 対象ファイル | 区分 | 変更案 | 根拠 |
|---|---|---|---|---|
| 1 | `.claude/rules/secrets.md` | 承認要（承認済み） | 「新しいキーを足すときは `sharedLogic/build.gradle.kts` の `requiredApiKeys` にも加える」の次に、「CI のリリースでは、GitHub の Environment `google-play` と `app-store-connect` の両方の Secrets と、両方のリリースワークフローが使う `.github/actions/write-local-properties/action.yml`（キーの一覧）と、`.github/workflows/android-release.yml`・`ios-release.yml` の「local.properties を作成」の `with:` にも加える。キーを差し替えるときも両方の Environment を更新する（詳細は `docs/release-automation.md`）」を追記する（R-5 の対応に合わせて文言を更新し、反映済み） | iOS の自動化で API キーの Secrets が2つの Environment に分かれた。コードだけ読んでも Secrets の置き場所は分からず、片方を忘れると次のリリースが空キーで止まる |

提案 1 は設計の承認時に承認済み。反映済みで、R-5（composite action）の対応に合わせて加える場所の文言を更新した。

## 10. 受け入れテスト

実施済み（2026-12-13）: AT-1〜AT-16 は 16 件すべて PASS（ローカル 15 件、ios は iPhone 17 / iOS 27.2 シミュレータで 1 件）。推奨指摘 R-1〜R-9 への対応後、手順・期待を作り直した AT-4・AT-5・AT-7・AT-9・AT-12・AT-15・AT-16 は再実行して PASS。AT-1〜3・6・8・10・11・13・14 は内容が変わらないため結果を引き継ぐ。AT-17〜AT-22 は次のリリースで `release` へマージしたときに確認するため、今回は実行対象外

共通の制約: App Store Connect と実際に通信しない（ビルド番号を消費するため）。GitHub の Secrets は設定しない。
`latest_testflight_build_number` / `upload_to_testflight` / `build_app` は実行せず、関数の単体呼び出し・環境変数の欠け・スタブで確かめる。
作業ツリーの `project.pbxproj` は変更しない（書き換えを伴う確認は一時コピーで行い、実行後に `git status` が clean であることを確かめる）。
コマンドはリポジトリ直下で実行する。`ruby` の呼び出しは `bundle exec ruby -r ./fastlane/release_helpers.rb -e '...'` の形。

| No. | AC | 確かめ方 | 対象 | 目的 | 手順 | 期待 | android | ios | ローカル |
|---|---|---|---|---|---|---|---|---|---|
| AT-1 | AC-1 | コマンド | ローカル | lane の一覧に iOS と Android が出る | `bundle exec fastlane lanes` を実行 | 出力に `ios internal` と `android internal` があり、`ios internal` の説明に「TestFlight の内部テスト」を含む | 対象外 | 対象外 | PASS (2026-12-13) |
| AT-2 | AC-2 | コマンド | ローカル | iOS のバージョン読み取りと Debug/Release 食い違い検知 | 1) `ios_version` を引数なしで呼び `[ "1.4.1", 24 ]` を確認 2) `project.pbxproj` を一時ディレクトリへコピーし、iosApp ターゲットの Release の `MARKETING_VERSION` だけを別値に変えたものを `ios_version(コピー)` に渡す 3) 同様に `CURRENT_PROJECT_VERSION` だけを変えたコピーでも行う | 1) `1.4.1` / `24` を返す 2)3) 食い違った両方の値を含む `user_error` で止まる | 対象外 | 対象外 | PASS (2026-12-13) |
| AT-3 | AC-3 | コマンド | ローカル | iOS と Android のバージョン不一致検知 | `verify_same_version!(["1.4.1", 24], ["1.4.1", 24])` と、`["1.4.2", 24]`・`["1.4.1", 25]` を Android 側に渡した呼び出しを実行 | 一致時は例外なし。不一致時は iOS と Android の両方の値を含むエラーで止まる | 対象外 | 対象外 | PASS (2026-12-13) |
| AT-4 | AC-4 | コマンド | ローカル | TestFlight の番号の事前チェック | 1) `verify_new_build_number!(24, 24)`・`(24, 30)`・`(24, 23)`・`(24, 0)` を実行（通信しない） 2) `fastlane/Fastfile` の `ios internal` を静的に読み、`latest_testflight_build_number` に `initial_build_number: 0` を渡し、その戻り値を `Integer(latest.to_s)` にして `verify_new_build_number!` に渡していること（nil を 0 に読み替える分岐がないこと）を確認 | 1) 24/24 と 24/30 はエラーで止まり、メッセージに「今回の番号と TestFlight の直近の番号」と「アップロード済みなら App Store Connect でテスト内容の入力と内部テストグループへの配信を手で行ってください」を含む。24/23 と 24/0（ビルドがない場合）は止まらない 2) 静的確認を満たす | 対象外 | 対象外 | PASS (2026-12-13) |
| AT-5 | AC-5 | コマンド | ローカル | TestFlight のテスト内容の生成と不備の検知 | 1) `testflight_changelog("1.4.1")` が `store_release_notes("1.4.1")` と同じ本文を返す 2) 存在しないバージョン 3) 節のないファイル 4) 節が空のファイル 5) 本文が UTF-8 で 4001 バイトのファイル 6) ちょうど 4000 バイトのファイル 7) 本文の途中に「#ラーメンnote」の行（`#` の直後が空白でない）があるファイル 8) 本文の後に `## 次の見出し` の行があるファイル。2)〜6) は一時ディレクトリに `metadata/release-notes/` を作り、`REPO_ROOT` を差し替えて確認（作業ツリーにファイルを作らない） | 1) 本文が返る 2)〜5) はそれぞれ理由（ファイルなし・節なし・節が空・バイト数超過）を示すエラーで止まる 6) 止まらない 7) 「#ラーメンnote」の行以降も本文に残る 8) `## 次の見出し` の手前で本文が終わる | 対象外 | 対象外 | PASS (2026-12-13) |
| AT-6 | AC-6 | コマンド | ローカル | 必須の環境変数が欠けたときの停止 | `ASC_KEY_ID` / `ASC_ISSUER_ID` / `ASC_KEY_P8` / `IOS_PROFILE_NAME` を未設定にして `bundle exec fastlane ios internal` を実行。さらに 1 つずつだけ空にし（他はダミー値）、4 パターン実行する | いずれも「環境変数 <欠けた名前> が設定されていません」で止まる。ビルド（xcodebuild）も App Store Connect への通信も起きない（`fastlane/build/` が作られない） | 対象外 | 対象外 | PASS (2026-12-13) |
| AT-7 | AC-7 | コマンド | ローカル | API キーがビルドの子プロセスとファイルに残らない | 1) `fastlane/Fastfile` の `ios internal` を静的に読み、`ENV.delete("ASC_*")` が `build_app` より前にあり、以降で `ENV["ASC_*"]` を参照していないことを確認 2) Fastfile を `Fastlane::FastFile` で読み込み、`app_store_connect_api_key` 以外の通信するアクション（`latest_testflight_build_number`・`upload_to_testflight`・`upload_symbols_to_crashlytics`）と `update_code_signing_settings` をスタブにし（`latest_testflight_build_number` は 0 を返す）、`build_app` のスタブ（ダミーの ipa のパスを返す）内で ENV の `ASC_*` の有無と `Dir.glob` で `.p8` / キー内容を含むファイルの有無を記録して `ios internal` を実行（ダミーの `ASC_*` / `IOS_PROFILE_NAME` を設定。ダミー値のバージョンチェックは実物の関数を使い通す）。あわせて、各スタブの呼ばれた順と、`upload_to_testflight` に渡る `ipa` が `build_app` の返した値であることを記録する | 1) 静的確認を満たす 2) `build_app` 実行時の環境に `ASC_KEY_ID` / `ASC_ISSUER_ID` / `ASC_KEY_P8` がなく、ダミーのキー内容を含むファイルが書かれていない（`upload_to_testflight` の一時ファイルは対象外） 3) 呼ばれた順が `build_app` → `upload_to_testflight` → `upload_symbols_to_crashlytics`（dSYM 送信が配信の後）で、`upload_to_testflight` の `ipa` が `build_app` の返したパスである | 対象外 | 対象外 | PASS (2026-12-13) |
| AT-8 | AC-8 | コマンド | ローカル | 署名の切替の内容 | `project.pbxproj` を含む `iosApp.xcodeproj` を一時ディレクトリへコピーし、そのコピーに対して lane と同じ引数（target `iosApp`・Release のみ・`Apple Distribution`・ダミーのプロファイル名・team_id `ZH27S3CKAJ`・`use_automatic_signing: false`）で `bundle exec fastlane run update_code_signing_settings` を実行。`xcodebuild -project <コピー> -target iosApp -configuration Release -showBuildSettings` と Debug で `CODE_SIGN_STYLE` / `CODE_SIGN_IDENTITY` / `PROVISIONING_PROFILE_SPECIFIER` を取る | Release は `Manual` / `Apple Distribution` / 指定したプロファイル名。Debug は `Automatic` / `Apple Development` のまま | 対象外 | 対象外 | PASS (2026-12-13) |
| AT-9 | AC-9 | コマンド | ローカル | 切替後に pbxproj が元に戻る | 1) 一時コピーで `with_restored_file(コピーの pbxproj) { AT-8 の切替を実行 }` を実行し、前後の `shasum` を比べる 2) ブロック内で例外を起こす場合も同様に比べる 3) 作業ツリーでは `git status --short iosApp` が空のまま 4) ブロックの戻り値（例: 文字列）が `with_restored_file` の戻り値として返る | 1)2) 切替前後でバイト単位に一致する（例外も呼び出し元へ伝わる） 3) 差分が空 4) ブロックの戻り値がそのまま返る | 対象外 | 対象外 | PASS (2026-12-13) |
| AT-10 | AC-10 | コマンド | ローカル | Release ビルドの Info.plist に輸出コンプライアンスの申告が入る | 1) `plutil -extract ITSAppUsesNonExemptEncryption raw iosApp/iosApp/Info.plist` を実行 2) `xcodebuild -project iosApp/iosApp.xcodeproj -target iosApp -configuration Release -showBuildSettings` で `INFOPLIST_FILE` を確認 3) 可能なら署名なしで Release をビルドした成果物の Info.plist（`CODE_SIGNING_ALLOWED=NO`）を `plutil -p` で確認する。ビルドが API キー未設定の `verifyApiKeys` で止まる場合は 1)2) までで判定し、その旨を記録する | `ITSAppUsesNonExemptEncryption` が `false` で、`INFOPLIST_FILE` が `iosApp/Info.plist` を指す（ビルド成果物でも `false`） | 対象外 | 対象外 | PASS (2026-12-13) |
| AT-11 | AC-10 | 端末 | ios | Debug のシミュレータのビルド・起動が従来どおり成功する | `ios-ui-operator` の起動手順で iPhone 17 シミュレータに Debug ビルド → インストール → 起動する | ビルドが成功し、アプリが起動してホーム画面が表示される（クラッシュ・空白画面なし） | 対象外 | PASS (2026-12-13) | 対象外 |
| AT-12 | AC-11 | コマンド | ローカル | ios-release.yml の設定値 | 1) `ruby -ryaml -e 'YAML.load_file(".github/workflows/ios-release.yml")'` で解析 2) `actionlint` があれば実行 3) 解析結果から `on`・`environment`・`concurrency`・`timeout-minutes`・`runs-on` を確認 4) `uses:` の行をすべて列挙し、第三者の Action（`actions/` 以外。`./` で始まるリポジトリ内の composite action は対象外）が 40 桁のコミット SHA で固定されていることを確認 | 1) エラーなし 2) 警告なし（なければ省略） 3) `on` は `push.branches == ["release"]` のみで `workflow_dispatch` なし、`environment: app-store-connect`、`concurrency.group: ios-release` かつ `cancel-in-progress: false`、`timeout-minutes: 150`、`runs-on: xcode-27` 4) 第三者の Action はすべて SHA 固定 | 対象外 | 対象外 | PASS (2026-12-13) |
| AT-13 | AC-12 | コマンド | ローカル | 後片付けと Xcode 確認のステップ | ios-release.yml のステップを解析し、1) Xcode を選ぶステップがビルドのステップより前にあり、`.xcode-version` から作ったパス `/Applications/Xcode_<ver>.app` がなければ `::error::` でパスを示して `exit 1` する 2) 後片付けのステップに `if: always()` があり、`security delete-keychain`・2か所の `<UUID>.mobileprovision` の削除・`$RUNNER_TEMP` の `.p12` とプロファイルの削除を含む 3) `.xcode-version` が `27.2` | 1)2)3) すべて満たす。1) の失敗分岐は、存在しないバージョンを入れた `.xcode-version` で該当ステップのシェルだけを一時ディレクトリで実行し、パスを示して失敗することも確かめる | 対象外 | 対象外 | PASS (2026-12-13) |
| AT-14 | AC-13 | コマンド | ローカル | 手順書の改名・構成・リンク | 1) `ls docs/android-release-automation.md` が存在しない・`docs/release-automation.md` がある 2) 見出しが「共通」→「Android」→「iOS」の順 3) `git grep -n android-release-automation -- . ':!docs/design'` が 0 件 4) `docs/release-automation.md` と `README.md` の相対リンクを抽出し、すべて実在するか確かめる | 1)〜4) すべて満たす（grep は終了コード 1・出力なし。リンク切れ 0 件） | 対象外 | 対象外 | PASS (2026-12-13) |
| AT-15 | AC-14 | コマンド | ローカル | iOS の章の記載内容 | `docs/release-automation.md` の iOS の章を読み、次の記載を grep と目視で確認: 初回設定（配布用証明書・プロファイル・API キー App Manager・内部テストグループ `Seabat`・Environment `app-store-connect` と Secrets 8件）、初回の動かし方、失敗したとき（アップロード後の失敗の手動配信・グループ名不一致を含む）、API キー Secrets を2つの Environment で管理しローテーション時は両方を更新、証明書・プロファイルの期限切れの更新手順。失敗したときの表に次の行があることも確認する: 同じ番号が既にある、公開済みのバージョンへのアップロードの拒否（`ITMS-90186` 等）、処理の失敗・待ちのタイムアウト（`BuildWatcher exceeded`・150 分）、ジョブは成功したのに配信されない（グループ名の不一致）、dSYM の警告。共通の節に「片方だけ失敗したとき」の回復手順と、時間の上限（150 分と 45 分）の節がある | すべての項目が書かれている。Secrets 一覧に `IOS_DIST_CERT_P12_BASE64` / `IOS_DIST_CERT_PASSWORD` / `IOS_PROVISIONING_PROFILE_BASE64` / `ASC_KEY_ID` / `ASC_ISSUER_ID` / `ASC_KEY_P8` / `UNSPLASH_ACCESS_KEY` / `GOOGLE_MAPS_API_KEY` がある 加えて、上記の行・節がすべてある | 対象外 | 対象外 | PASS (2026-12-13) |
| AT-16 | AC-15 | コマンド | ローカル | Android の自動化が壊れていない | 1) 環境変数 `PLAY_SERVICE_ACCOUNT_JSON` ほかを未設定で `bundle exec fastlane android internal` を実行 2) `android_version` と `store_release_notes("1.4.1")` を呼ぶ（本文は `metadata/release-notes/1.4.1.md` の掲載文節と一致） 3) `git diff develop...HEAD -- .github/workflows/android-release.yml` の変更が (a) 先頭コメントのパス変更 (b) 「local.properties を作成」ステップの `uses: ./.github/actions/write-local-properties` と `with:`（`unsplash-access-key` / `google-maps-api-key` に Secrets を渡す）への置き換え、のどちらかだけで、きっかけ・Environment・署名・lane の呼び出しの行に差分がない 4) composite action（`.github/actions/write-local-properties/action.yml`）を YAML として解析し、一時ディレクトリで `run` のシェルを実行する（`UNSPLASH_ACCESS_KEY` / `GOOGLE_MAPS_API_KEY` を環境変数で渡す）: 両方ある場合と、片方を空にした場合を試す | 1)「環境変数 PLAY_SERVICE_ACCOUNT_JSON が設定されていません」で止まる 2) `["1.4.1", 24]` とノート本文を返す 3) (a)(b) 以外の差分がない 4) 両方ある場合は `UNSPLASH_ACCESS_KEY=…` と `GOOGLE_MAPS_API_KEY=…` の2行の `local.properties` ができる。片方が空なら `::error::Secret <名前> が設定されていません` で終了コード 1 になる | 対象外 | 対象外 | PASS (2026-12-13) |
| AT-17 | AC-16 | 端末 | 次のリリースで確認 | release へのマージで iOS のワークフローが成功し、内部テストグループへ配信される | 次のリリースで release へマージし、Actions の「iOS リリース」のジョブと App Store Connect の TestFlight を確認する | ジョブが成功し、そのバージョン・ビルド番号のビルドが処理完了後に内部テストグループ `Seabat` へ配信される | 対象外 | 対象外 | 次のリリースで確認 |
| AT-18 | AC-17 | 端末 | 次のリリースで確認 | テスト内容にリリースノートが入る | TestFlight のそのビルドの「テスト内容」を見る | `metadata/release-notes/<version>.md` の掲載文の本文が入っている | 対象外 | 対象外 | 次のリリースで確認 |
| AT-19 | AC-18 | 端末 | 次のリリースで確認 | 輸出コンプライアンスで止まらない | App Store Connect でそのビルドの状態を見る | 「輸出コンプライアンス情報がありません」にならず、手で答えなくても内部テスターに配信される | 対象外 | 対象外 | 次のリリースで確認 |
| AT-20 | AC-19 | 端末 | 次のリリースで確認 | TestFlight 版が動く | 内部テスターの iPhone に TestFlight からインストールし、店舗情報の自動入力（AI）・地図・エリア画像を操作する | インストールでき、AI の自動入力・地図・エリア画像が動く | 対象外 | 対象外 | 次のリリースで確認 |
| AT-21 | AC-20 | 端末 | 次のリリースで確認 | dSYM が Crashlytics に届く | Firebase の Crashlytics でそのバージョンの dSYM を確認し、ジョブのログで dSYM 送信の結果を見る | dSYM（Kotlin のコードを含む）が届いている。送信が失敗した場合でもジョブは成功し、ログに警告が出る | 対象外 | 対象外 | 次のリリースで確認 |
| AT-22 | AC-21 | 端末 | 次のリリースで確認 | 後片付けが実行される | ジョブのログで後片付けのステップを見る | キーチェーン・プロファイル・`.p12` の削除が実行されている | 対象外 | 対象外 | 次のリリースで確認 |

## 11. 承認の材料

### 設計の承認（第1版）

<!-- user-report:design -->
### 要点 release へのマージで iOS も TestFlight の内部テストへ配信する
- 内容: `.github/workflows/ios-release.yml` を新しく作り、`fastlane/Fastfile` に `ios internal` の lane を足す。lane の流れは次のとおり
  1. ビルド前の確認: iOS と Android のバージョンが一致するか、リリースノートが 4000 文字以内か、TestFlight に同じ番号がないか
  2. Release 構成だけ手動署名に切り替えてビルドする
  3. Crashlytics へ dSYM を送る（失敗しても警告だけで続ける）
  4. App Store Connect へアップロードし、処理の完了を待って内部テストグループへ配信する
  審査提出は手で行う。リポジトリの Xcode の署名設定は変えない（ランナー上でだけ書き換え、終わったら元に戻す）
- 理由: iOS は今、手元で Archive して上げており、バージョンの不一致・ノートの貼り忘れ・API キーが空のビルドが起こりうる。Android と同じく、内部テストまでを自動にし、公開の判断は人が行う形にそろえる
### 要点 輸出コンプライアンスの申告をアプリに入れる
- 内容: `iosApp/iosApp/Info.plist` に `ITSAppUsesNonExemptEncryption = NO` を加える
- 理由: 未設定だと、ビルドのたびに App Store Connect で質問に答えるまで配信されず、自動配信が止まる
### 要点 リリース手順書を1つにまとめる
- 内容: `docs/android-release-automation.md` の名前を `docs/release-automation.md` に変え、「共通」→「Android」→「iOS」の順に書き直す。iOS の章には次を書く
  - 初回設定: 証明書、プロファイル、App Manager ロールの API キー、内部テストグループ、Environment `app-store-connect` と Secrets
  - 初回の動かし方
  - 失敗したとき
  - 期限切れ・鍵が漏れたときの対処
  旧ファイルを指している参照もすべて新しいパスに直す
- 理由: きっかけ、Ruleset、リリースノート、Ruby の設定は両方に共通なので、一度だけ書く
### AC-1 lane の一覧に iOS が出る
- 条件: `bundle exec fastlane lanes` に `ios internal` と `android internal` の両方が表示される
### AC-2 iOS のバージョンを読める
- 条件: Xcode プロジェクトから 1.4.1 / 24 を読める。Debug と Release で値が食い違うときは、両方の値を示して止まる
### AC-3 Android とのバージョン不一致で止まる
- 条件: iOS と Android のバージョンまたはビルド番号が違うとき、両方の値を示してビルドの前に止まる
### AC-4 TestFlight に同じ番号があれば止まる
- 条件: TestFlight に同じか大きいビルド番号があるとき、ビルドの前に止まる。そのとき「アップロード済みなら App Store Connect でテスト内容の入力とグループへの配信を手で行う」と案内が出る。番号が新しいときは止まらない
### AC-5 リリースノートの不備で止まる
- 条件: ノートのファイルがない・節がない・本文が空・4000 文字を超える場合は、理由を示して止まる。正しいノートなら本文がテスト内容として使われる
### AC-6 設定の不足で止まる
- 条件: App Store Connect の API キーやプロファイル名の環境変数が欠けていると、欠けている名前を示し、ビルドも通信もせずに止まる
### AC-7 API キーがビルドのプロセスに渡らない
- 条件: ビルド中に動くプログラム（Xcode と Gradle）からは、App Store Connect の API キーの環境変数が見えない。キーはファイルにも書き出されない
### AC-8 Release だけが手動署名になる
- 条件: 切替中は Release 構成だけが手動署名・Apple Distribution・指定したプロファイルになり、Debug 構成は自動署名のまま変わらない
### AC-9 Xcode プロジェクトが元に戻る
- 条件: 署名の切替が終わると（途中で失敗した場合を含む）、Xcode プロジェクトのファイルが切替前とまったく同じ内容に戻る
### AC-10 輸出コンプライアンスがアプリに入る
- 条件: Release でビルドしたアプリの Info.plist に `ITSAppUsesNonExemptEncryption = false` が入っている。シミュレータでのデバッグビルドと起動は従来どおり成功する
### AC-11 ワークフローの設定が決めたとおり
- 条件: 次をすべて満たし、YAML の検証も通る
  - きっかけは release への push だけで、手動実行はない
  - Environment は `app-store-connect`
  - 同時実行のグループは iOS 専用で、後から来た実行は待つ（取り消さない）
  - タイムアウトは 90 分
  - macOS ランナーのラベルが固定されている
  - 第三者の Action はコミット SHA で固定されている
### AC-12 後片付けと Xcode の確認
- 条件: ジョブが失敗しても後片付けが動き、キーチェーン・プロファイル・証明書のファイルを消す。指定の Xcode がランナーになければ、ビルドの前にパスを示して失敗する
### AC-13 手順書の改名とリンク
- 条件: 旧ファイル名への参照が設計書以外に残らない。新しい手順書と README のリンクは、すべて実在するファイルを指す
### AC-14 iOS の手順書の中身
- 条件: iOS の章に次がそろっている
  - 初回設定
  - 初回の動かし方
  - 失敗したとき（アップロード後に失敗したときの手動での配信を含む）
  - API キーの Secrets が2か所にあり、両方を更新すること
  - 証明書・プロファイルの期限切れの更新手順
### AC-15 Android の自動化が壊れない
- 条件: 設定なしで Android の lane を実行すると、従来と同じエラーで止まる。Android のバージョンとノートの読み取りは従来と同じ結果を返す。Android のワークフローの変更はコメントだけ
### AC-16 初回リリースで TestFlight に配信される（次のリリースで確認）
- 条件: release へのマージで iOS のワークフローが成功し、そのバージョンのビルドが内部テストグループに配信される
### AC-17 テスト内容にノートが入る（次のリリースで確認）
- 条件: TestFlight のそのビルドの「テスト内容」に、リリースノートの掲載文が入っている
### AC-18 輸出コンプライアンスで止まらない（次のリリースで確認）
- 条件: そのビルドが「輸出コンプライアンス情報がありません」の状態にならず、手で答えなくても配信される
### AC-19 TestFlight 版が動く（次のリリースで確認）
- 条件: 内部テスターの iPhone に TestFlight からインストールでき、店舗情報の自動入力（AI）・地図・エリア画像が動く
### AC-20 dSYM が届く（次のリリースで確認）
- 条件: Crashlytics にそのバージョンの dSYM（Kotlin のコードを含む）が届いている。送信に失敗してもジョブは失敗せず、警告が出る
### AC-21 後片付けが実行される（次のリリースで確認）
- 条件: ジョブのログで、キーチェーン・プロファイル・証明書の削除が実行されている
### 未決-1 TestFlight の内部テストグループ名
- 決めること: 自動で配信する内部テストグループの名前（Fastfile に書く値）
- 選択肢:
  - App Store Connect にある既存グループの名前を確認して使う: 今のテスターの登録をそのまま使える
  - 仮の名前（例: 内部テスト）で実装し、初回設定でそのグループを作る: 今すぐ実装できるが、テスターを登録し直す必要がある
- 推奨: 既存グループの名前を確認して使う（グループがまだなければ仮の名前）
- 理由: テスターの登録をやり直さずに済むため
### 未決-2 CI の macOS ランナーの選び方
- 決めること: CI で使う macOS ランナーのラベル
- 選択肢:
  - 実装時に GitHub のランナーの一覧で、指定の Xcode を含むラベルを選ぶ: 手元と同じ Xcode でビルドできる
  - 該当するラベルがない場合は、CI の Xcode をランナーにある最も近い 27.x に合わせる: 手元と CI の Xcode がずれる（手順書に書く）
- 推奨: 前者を試し、ない場合だけ後者
- 理由: 手元で確かめた Xcode と CI の Xcode を同じにするのが最も安全なため
### 未決-3 CI で使う Xcode のバージョン
- 決めること: 新しく作る `.xcode-version` に書く値
- 選択肢:
  - 27.0（依頼で手元の版として示された値）: 依頼どおりだが、この Mac に入っている版とは違う
  - 27.2（この Mac の Xcode が実際に返した値）: 手元で Archive しているのと同じ版でビルドできる
- 推奨: 27.2
- 理由: CI のビルドを手元で確かめたビルドと同じ条件にするため（ランナーにない場合は未決-2 の後者に従う）
### 未決-4 輸出コンプライアンスの申告内容
- 決めること: アプリが「免除対象の暗号しか使っていない（NO）」と申告してよいか
- 選択肢:
  - NO と申告する: ビルドごとの質問がなくなり、自動で配信される。通信は OS 標準の HTTPS と Firebase SDK だけで、独自の暗号処理は見つからなかった
  - 申告しない: ビルドのたびに App Store Connect で質問に答えるまで配信が止まり、自動配信が成り立たない
- 推奨: NO と申告する
- 理由: 調べた範囲では免除の条件に当たり、自動配信の前提になるため（法的な申告なので最終判断はユーザー）
<!-- /user-report -->

<!-- user-report:proposal -->
### 提案-1 API キーを足すとき・替えるときの CI の手順を secrets ルールに書く
- 対象: `.claude/rules/secrets.md`（承認が必要）
- 変更内容: 新しい API キーを足すときは、Android 用と iOS 用の2つの GitHub Environment の Secrets と、2つのワークフローの「local.properties を作成」ステップにも加えることを追記する。キーを差し替えるときも、両方の Environment を更新することを追記する
- 理由: iOS の自動化で、Unsplash / Maps のキーが2か所で管理されるようになった。この置き場所はコードを読んでも分からず、片方だけ更新すると次のリリースが空のキーで止まるため
<!-- /user-report -->

### 結果の承認（レビュー 1 周目・テスト）

<!-- user-report:review -->
### R-1 ジョブの時間上限（90分）が足りない場合、配信前に打ち切られる
- 区分: 推奨
- 起きること: iOS の配信ワークフローは、毎回ゼロからのビルドと、アップロード後の Apple 側の処理完了待ちを、90 分の上限の中で行います。合計が 90 分を超えると、ビルドは App Store Connect に上がっているのに、テスト内容の入力と内部テストグループへの配信が行われないまま終わります。再実行しても「同じ番号が既にある」で止まるため、手で配信する必要があります。実際の所要時間はまだ測っていません。
- 原因: `.github/workflows/ios-release.yml` の `timeout-minutes: 90` の中で、`fastlane/Fastfile` の `ios internal` の lane が、`clean: true` のビルドと処理完了待ち（`skip_waiting_for_build_processing: false`）を続けて行うためです。
- 直すと: 初回のリリースで所要時間を測り、上限を見直せば、打ち切りの心配がなくなります。上限を上げると、失敗時の macOS ランナーの課金も増えます。

### R-2 公開済みのバージョンに番号だけ上げると、ビルドの後で初めて拒否される
- 区分: 推奨
- 起きること: たとえば 1.4.1 が App Store で公開済みのまま、ビルド番号だけ上げて release にマージした場合です。ビルド前のチェックは通り、20〜40 分の Archive の後、アップロードの段階で App Store Connect に拒否されます。誤ったものが配信されるわけではなく、止まるだけです。App Store Connect の挙動は実際には確かめていません。
- 原因: `fastlane/Fastfile` のビルド前のチェックが、同じバージョン内のビルド番号の重複しか見ていないためです。
- 直すと: 手順書の「失敗したとき」にこの症状と対処（`increment-app-version` でバージョンも上げる）を書けば、止まったときに迷いません。チェックの仕組みは変わりません。

### R-3 iOS と Android の片方だけ失敗したとき、直すと成功済みの側が失敗する
- 区分: 推奨
- 起きること: iOS と Android の配信は、同じ release へのマージで両方が動きます。たとえば iOS だけ失敗して Android は成功した場合、iOS の修正を release にマージし直すと Android も再び動きます。Android は同じ番号が使用済みのため失敗します（逆の順番でも同じです）。
- 原因: `.github/workflows/ios-release.yml` と `android-release.yml` のきっかけが、どちらも `push: branches: [release]` だけで、手動実行もないためです（設計の決定 #2）。
- 直すと: 手順書にこの回復手順を書けば、赤くなった側の失敗が想定どおりだと分かります。ワークフローの仕組みを変える場合は、設計の決定に戻って選び直す必要があります。

### R-4 dSYM の送信を TestFlight へのアップロードの後に回せる
- 区分: 推奨
- 起きること: Crashlytics へのシンボル送信が遅いと、その分だけ TestFlight へのアップロードと配信が遅れ、R-1 の時間上限に近づきます。
- 原因: `fastlane/Fastfile` で、失敗してもリリースを止めない dSYM の送信（`upload_symbols_to_crashlytics`）が `upload_to_testflight` より前にあるためです。
- 直すと: 送信を配信の後へ移すと、配信が先に終わります。設計書の手順の順番も合わせて直す必要があります。

### R-5 API キーの一覧が複数のファイルに重複している
- 区分: 推奨
- 起きること: API キーを1つ足すとき、Gradle の `requiredApiKeys` と、2つのワークフローの「local.properties を作成」ステップの、合わせて3か所を手で揃える必要があります。1か所でも漏れると、リリースのビルドで初めて止まります。
- 原因: `.github/workflows/ios-release.yml` の該当ステップが `android-release.yml` と同じ内容の複製だからです。
- 直すと: 共通の部品（composite action）にまとめれば1か所の変更で済みます。その分、構成が少し増えます。今回は直さず、`.claude/rules/secrets.md` に追記した手順で運用する選び方もあります。

### R-6 ビルド番号のチェックに要らない分岐がある。エラーメッセージの「最大」が正確でない
- 区分: 推奨
- 起きること: 動作は正しいですが、「0 を『なし』に読み替える」処理と分岐が余分にあります。また、エラーメッセージは「TestFlight の最大の番号」と書いていますが、実際に比べているのは直近にアップロードした番号です。
- 原因: `fastlane/Fastfile` の `latest.zero? ? nil : latest` と、`fastlane/release_helpers.rb` の `verify_new_build_number!` の nil の分岐です。fastlane の `latest_testflight_build_number` は、アップロード日時の新しい順で先頭のビルドを返します。
- 直すと: 0 のまま比べれば分岐が1つ減ります。メッセージを「直近の番号」にすれば、表示が実際の比べ方と合います。

### R-7 ipa のパスの受け取り方と、Xcode プロジェクトのパスの二重定義
- 区分: 推奨
- 起きること: 動作に問題はありません。ただ、Xcode プロジェクトのパスが2か所に書かれているため、片方だけ変えるとずれます。
- 原因: `fastlane/Fastfile` の `IOS_PROJECT` と `fastlane/release_helpers.rb` の `IOS_PBXPROJ` が同じ場所を別々に書いているためです。`ipa_path = nil` も、先に宣言しなくて済みます。
- 直すと: 片方からもう片方を作るようにすれば、パスの定義が1か所になります。ipa のパスは `with_restored_file` の戻り値で受け取れます。

### R-8 リリースノートの本文に「#」で始まる行があると、黙って途中で切れる
- 区分: 推奨
- 起きること: `metadata/release-notes/<版>.md` の掲載文に「#ラーメンnote」のような行があると、その手前で本文が切れます。エラーは出ないまま、Google Play と TestFlight の両方に途中までの文が入ります。
- 原因: `fastlane/release_helpers.rb` の `store_release_notes` が、`#` で始まる行をすべて見出しとみなすためです（既存の関数を移したもので、今回から TestFlight にも使われます）。
- 直すと: 「# の後に空白」の行だけを見出しとみなすようにすれば、ハッシュタグの行が本文に残ります。Android のリリースノートの取り出し方も同時に変わります。

### R-9 手順書の「失敗したとき」に、グループ名の不一致の行がない
- 区分: 推奨
- 起きること: ジョブは成功したのにテスターに配信されないとき、手順書の失敗時の表を見ても原因が分かりません。原因の説明は初回設定の節にしかありません。
- 原因: 設計書では失敗時の表にこの行を書くことになっていますが、`docs/release-automation.md` の iOS の「失敗したとき」の表にその行がないためです。
- 直すと: 表に「ジョブは成功したのに配信されない → `TESTFLIGHT_INTERNAL_GROUP` と App Store Connect のグループ名の一致を確認する」を足せば、症状から原因にたどり着けます。
<!-- /user-report -->

<!-- user-report:test -->
### UT-1 既存の lint・単体テスト・ビルドが壊れていない
- 確かめたこと: 今回の変更（Android のコメント1行、iOS の Info.plist への輸出コンプライアンス申告の追加）で、既存の lint、単体テスト、Android ビルド、iOS フレームワークのリンクが壊れていないか。
- 期待: すべて成功する。
- 起きたこと: すべて成功しました。新しい単体テストは、Kotlin のロジックを変えていないため追加していません。
- 判定: 問題なし

### AT-1〜AT-10、AT-12〜AT-16（コマンドで確かめる受け入れテスト 15 件）
- 確かめたこと: iOS の TestFlight 配信の仕組みについて、fastlane の lane とヘルパー関数、署名の切替と復元、輸出コンプライアンスの Info.plist、ワークフローの設定値、手順書の構成と記載、Android の自動化が壊れていないことを、端末を使わずコマンドで確かめました。App Store Connect との通信は一切行っていません。
- 期待: 各ケースの期待どおりに動くこと。
- 起きたこと: 15 件すべて期待どおりでした。署名なしの Release ビルドも成功し、成果物の Info.plist に `ITSAppUsesNonExemptEncryption=false` が入っていました。作業ツリーは clean のままです。
- 判定: すべて実装に問題なし。
- 補足（任意の改善）: ワークフローの Xcode 確認ステップのエラー文で、`$version` の直後の全角括弧のせいで、ロケールによってはバージョン表示が文字化けします。`${version}` と書けば避けられます。止まる動作自体は正常です。
<!-- /user-report -->

<!-- user-report:proposal -->
なし（実装・レビュー・テストの各担当とも提案なし）
<!-- /user-report -->

### レビュー 2 周目（推奨指摘への対応後）

<!-- user-report:review -->
### R-10 受け入れテストの手順と期待が、変えた受け入れ条件に追いついていない
- 区分: 必須
- 起きること: 推奨の指摘への対応で受け入れ条件（番号の事前チェック、ジョブの時間の上限、Android のワークフローの変更範囲）を書き換えた。しかし設計書の受け入れテストケースのうち3件は、手順と期待が古いまま「PASS」と記録されている。そのまま再実行すると3件とも失敗する。今の「PASS」は今の実装を確かめた結果ではない。
  - 番号の事前チェックのテストは「番号がない（nil）とき止まらない」ことを期待している。今の実装は「ない」を 0 で受け取るので、nil を渡すと Ruby の比較エラーになる
  - ワークフローの設定のテストは、時間の上限 90 分を期待している（実装は 150 分）
  - Android が壊れていないことのテストは、android-release.yml の変更がコメント行だけであることを期待している（実装は local.properties の作成を共通の部品に置き換えている）
- 原因: `docs/design/add-ios-testflight-upload.md` の受け入れテストケースの表（AT-4・AT-12・AT-16 の行）は、受け入れ条件の AC-4・AC-11・AC-15 を書き換えたコミット（e43f7a2）で更新されなかった
- 直すと: 3件の手順と期待を新しい受け入れ条件に合わせる（nil を 0 に、90 分を 150 分に、「コメント行だけ」を「コメントと共通部品への置き換えだけ」に）。そのうえで再実行すれば、記録が今の実装の確認結果になる。コードの変更はいらない。3件ともローカルで実行するコマンドのテストなので、再実行は数分で済む
<!-- /user-report -->

<!-- user-report:proposal -->
### 提案-1 受け入れ条件を書き換えたら、受け入れテストもそろえて再実行する
- 対象: seabat-skills リポジトリの feature-workflow スキルの SKILL.md（`plugins/seabat-skills/skills/feature-workflow/SKILL.md`）のうち、結果の承認の後に推奨の指摘へ対応する手順
- 変更内容: 推奨の指摘への対応で受け入れ条件を書き換えたら、対応する受け入れテストケースの手順と期待も同じ commit で直し、そのケースを再実行して結果の欄を更新する、という一文をその手順に足す
- 理由: 今回、受け入れ条件（AC-4・AC-11・AC-15）だけを書き換え、テストケース（AT-4・AT-12・AT-16）は古い期待のまま「PASS」と残った（R-10）。このまま見過ごすと、テスト結果が今の実装を確かめていないのに確認済みに見える。結果の承認の後の対応では、同じことが毎回起こりうる
<!-- /user-report -->

### 結果の承認（推奨指摘への対応後・2 回目）

<!-- user-report:test -->
### 全検証 整形・lint・単体テスト・Android ビルド・iOS リンク
- 確かめたこと: 推奨指摘への対応後も、整形・lint・既存の単体テスト・Android のデバッグビルド・iOS シミュレータ向けフレームワークのリンクが通るか
- 期待: すべて成功し、整形で差分が出ない
- 起きたこと: すべて成功。整形による差分はなし。今回の差分にアプリのコードの変更はほとんどなく、単体テストの追加も不要だった
- 判定: 問題なし（差戻しなし）

### AT-4 TestFlight の番号の事前チェック
- 確かめたこと: 今回のビルド番号が TestFlight の直近の番号以下なら止まり、ビルドがない場合は止まらないこと。Fastfile が TestFlight への問い合わせ結果を正しく渡していること。
- 期待: 24/24 と 24/30 はエラーで止まり、手動配信の案内を含む。24/23 と 24/0 は止まらない。Fastfile は `initial_build_number: 0` を渡し、`Integer(latest.to_s)` で比べている。
- 起きたこと: 期待どおり。エラーの文言は「今回 24 / TestFlight の直近の番号 24」の形で、期待の「今回の番号と TestFlight の直近の番号」とは一字一句は一致しない。意味と数値は含む。
- 判定: 問題なし（PASS）

### AT-5 TestFlight のテスト内容の生成と不備の検知
- 確かめたこと: リリースノートからテスト内容を作る処理が、ファイルなし・節なし・節が空・4000 バイト超を止めること。4000 バイトちょうどは通し、「#ラーメンnote」の行は本文に残し、次の見出しの手前で終えること。
- 期待: 各不備は理由つきのエラーになり、境界値は期待どおりの扱いになる。
- 起きたこと: 8パターンすべて期待どおりだった。
- 判定: 問題なし（PASS）

### AT-7 API キーがビルドの子プロセスとファイルに残らない
- 確かめたこと: `ios internal` を実際の Fastfile のままスタブで通し、ビルド実行時に API キーが環境変数にもファイルにも残っていないか。アクションの呼ばれる順番。
- 期待: ビルド時に `ASC_*` の環境変数がなくキー内容のファイルもない。順序は build_app、upload_to_testflight、dSYM 送信の順で、`ipa` はビルドの戻り値になる。
- 起きたこと: 期待どおり。
- 判定: 問題なし（PASS）

### AT-9 切替後に pbxproj が元に戻る
- 確かめたこと: 署名切替を `with_restored_file` で包んだとき、正常終了でも例外でも `project.pbxproj` が元のバイト列に戻ること。戻り値の受け渡し。
- 期待: 前後のハッシュが一致し、例外は伝わり、戻り値が返る。作業ツリーに差分が出ない。
- 起きたこと: 期待どおり。
- 判定: 問題なし（PASS）

### AT-12 ios-release.yml の設定値
- 確かめたこと: きっかけ・Environment・排他・時間の上限・ランナー・第三者 Action の SHA 固定。
- 期待: `release` への push のみで起動し、設定値が設計どおりで、第三者の Action はすべて SHA 固定。
- 起きたこと: 期待どおり。`actionlint` は未導入のため省略した。
- 判定: 問題なし（PASS）

### AT-15 iOS の章の記載内容
- 確かめたこと: 手順書に初回設定・Secrets 8件・失敗時の対処・ローテーションと期限切れの手順・時間の上限が書かれているか。
- 期待: 列挙した項目と失敗の表の各行がすべてある。
- 起きたこと: すべてあった。
- 判定: 問題なし（PASS）

### AT-16 Android の自動化が壊れていない
- 確かめたこと: Android の lane の事前チェックとリリースノート読み取りが従来どおりか。ワークフローの差分が想定した2点だけか。共通 composite action が期待どおり `local.properties` を作り、空のキーで止まるか。
- 期待: 4つの確認事項どおりに動く。
- 起きたこと: 期待どおり。
- 判定: 問題なし（PASS）
<!-- /user-report -->

進行役の注記: 提案-2 は、レビュー担当ではなく、ユーザーとの対話（推奨の指摘の対応時期についての指摘、選択肢 A）から進行役がまとめたもの。

<!-- user-report:proposal -->
### 提案-2 推奨の指摘への対応を、テストの前に決める
- 対象: seabat-skills リポジトリの feature-workflow スキルの SKILL.md（`plugins/seabat-skills/skills/feature-workflow/SKILL.md`）の「4. レビュー」「差戻しの判断」「★ 結果の承認」「8. commit 列の確定」
- 変更内容: レビューの後に「推奨の指摘の確認」を置く。必須の指摘がなく推奨の指摘があれば、review ブロックを表示・記録してから対応するものを選んでもらい、選ばれたものを実装へ戻して再レビュー（新しい推奨の指摘は出さない）の後でテストへ進む（周回数には数えない）。必須と推奨が両方ある場合は、差し戻すときに選ばれた推奨の指摘も渡す。結果の承認では「レビュー後の確認で見送った推奨の指摘」だけを、対応するとテストのやり直しになることを添えて提示する。8. の「推奨の指摘に対応する」の段落も合わせる
- 理由: いまは推奨の指摘を結果の承認（テストの後）で聞くため、対応を選ぶとレビューと受け入れテストをやり直すことになる。2026-12-13 の iOS の TestFlight 自動化では、推奨の指摘 9 件すべてに対応したため、受け入れテストを作り直して再実行した。テストは工程の中でいちばん時間がかかるので、確認を 1 回増やしてでもテストの前に決めるほうが得になる（ユーザーが選択肢 A として選んだ）
<!-- /user-report -->
