# ramen-note Android UI 操作レシピ

`seabat-skills:operate-android-app` の操作基準を前提に、ramen-note アプリ固有のビルド手順・画面遷移・機能別の動作確認手順をまとめる。

新しい機能を追加したり既存機能を改修したりした場合は、実際に本レシピの手順で動作確認したうえで、変更点をこのファイルに反映すること。

## 重要な前提：このアプリに resource-id は存在しない

ramen-note は Compose Multiplatform 製であり、`android layout` の出力に **`resource-id` は一切含まれない**（`text` / `content-desc` / `key` / `interactions` / `state` / `bounds` / `center` のみ）。
UI 要素の特定・操作は `text` または `content-desc` を手がかりに行うこと。`key` は再現性のない内部ハッシュ値なので識別には使わない。

## 起動手順（端末の決定 → ビルド・インストール → アプリ起動）

他のスキル（受け入れテスト・リグレッションテストなど）からも呼ばれる共通手順。
標準端末・物理端末の可否はプロファイル `.claude/seabat-skills/profile.md` の「プラットフォーム」節に従う
（ramen-note の標準は `Pixel_9` AVD。物理端末は呼び出し元が `--device` を指定した場合のみ）。

### 1. 端末を決める

```bash
adb devices -l                                   # 接続中の端末（emulator-XXXX がエミュレータ）
adb -s emulator-5554 emu avd name                # エミュレータの AVD 名を確認（serial は実際の値に置き換える）
android emulator start Pixel_9                   # 標準端末が未起動なら起動（起動完了まで待って戻る）
```

| 状況 | 対応 |
|---|---|
| 使うべき端末（標準なら `Pixel_9` のエミュレータ）が1台だけ接続済み | それを使う |
| 標準端末を使う指定で、`Pixel_9` が起動していない | `android emulator start Pixel_9` で起動する。物理端末が接続されていても使わない |
| 使うべき端末の候補が複数あり決められない | **サブエージェントから呼ばれている場合はここで停止し、候補一覧を「要確認」として返す**（対話中ならユーザーに確認する） |

端末が決まったら serial を固定する。

```bash
export ANDROID_SERIAL=<serial>    # adb と Gradle（installDebug）はこの端末だけを対象にする
```

⚠️ `ANDROID_SERIAL` を設定せずに複数台を接続していると、`installDebug` は**接続中のすべての端末**に
インストールし、`adb` コマンドは「more than one device」で失敗する。普段使いの物理端末にテスト用ビルドが
入るのを防ぐため、必ず設定すること。
- `android layout` は `--device=<serial>` で端末を指定する
- `android screen capture` には端末指定オプションがないため、複数台接続時は
  `adb exec-out screencap -p > <ファイルパス>` で代用する

### 2. ビルド・インストール

テスト工程などで APK がビルド済みなら、**Gradle を起動せずに** APK をインストールする
（iOS の `xcodebuild` は内部で Gradle を呼ぶため、iOS と並行して Gradle を動かすとロック競合が起きる）。

```bash
APK=androidApp/build/outputs/apk/debug/androidApp-debug.apk
adb install -r "$APK"                            # APK がある場合（既存のアプリデータは保持される）

# APK がない場合のみ（iOS のビルドと同時に実行しないこと）
LOG="${TMPDIR:-/tmp}/android_install.log"
./gradlew :androidApp:installDebug > "$LOG" 2>&1; grep -E "BUILD (SUCCESSFUL|FAILED)|FAILURE|error:" "$LOG"
# ↑ 生ログはコンテキストに直接読み込まず、失敗時のみ $LOG の該当箇所を確認する
```

### 3. アプリを起動する

```bash
adb shell monkey -p dev.seabat.ramennote -c android.intent.category.LAUNCHER 1
```

- パッケージ名（applicationId）: `dev.seabat.ramennote`
- 既存のアプリデータ（エリア・店舗・食レポ等）は `installDebug` では消えない。まっさらな状態から確認したい場合のみ `adb uninstall dev.seabat.ramennote` してから `installDebug` する
- `設定` タブに表示されるバージョンは `androidApp/build.gradle.kts` の `versionName` 依存。リリース間近のブランチでない場合、最新の機能追加より古いバージョン表記になっていることがある（バグではない）

## 端末操作の注意（2026-11-30 の試運転で判明）

- **日本語は `adb shell input text` で入力できない**（ADB Keyboard 未導入のため）。テストの入力値は ASCII に置き換える
  （例: `[test]福岡` → `[test]Fukuoka`）。前後の空白は `%s` で表す（例: `adb shell input text "%s\[test\]Fukuoka%s"`。
  記号はシェルのエスケープに注意）
- **Maestro MCP の `inputText` を Android エミュレータで使わない**。使ったところ `system_server` が再起動し、エミュレータが
  操作不能になった事例がある
- **エミュレータの再起動後は、画面の消灯・ロックで操作できないことがある**。最初に次で状態を確認する

  ```bash
  adb shell dumpsys power | grep -E 'mWakefulness'               # Awake 以外なら KEYCODE_WAKEUP を送る
  adb shell dumpsys window | grep -E 'isKeyguardShowing|mCurrentFocus'
  adb shell svc power stayon true                                 # 操作中に消灯しないようにする
  ```

  PIN・パターン等の**画面ロック（secure）はエージェントでは解除できない**。テスト用 AVD は、設定 > セキュリティ >
  画面ロックを「なし」にしておくこと。解除できない場合は無理に続けず、ユーザーに確認する
- `android layout` が「Failed to retrieve UI dump」で失敗したら、`adb exec-out screencap -p > <ファイルパス>` で画面を取得して代用する

## 画面遷移マップ

ボトムナビゲーション（5タブ、ルート画面のみに表示）: `ホーム` / `予定` / `ノート` / `食レポ` / `設定`

```
ホーム (HomeScreen)
├─ 訪店予定・年間食レポ回数グラフ・最近の食レポ・お気に入り店（一覧表示のみ）

ノート (NoteScreen) … エリア一覧
├─ [+] → エリア登録 (AddAreaScreen)
├─ カード長押し → エリア編集 (EditAreaScreen) → 削除する
├─ 並び替え → エリアの並び替え (EditAreaSortScreen)
├─ エリアカード本体タップ（「地図」「一覧」ボタン以外の部分）→ エリア店舗一覧 (AreaShopListScreen)
│   ├─ [+] → 店舗登録 (AddShopScreen, AI自動入力あり)
│   └─ 店舗タップ → 店舗詳細 (ShopScreen)
│       ├─ 📋追加/変更 → 訪問予定日をDatePickerで選択（即時登録、専用フォームなし）
│       ├─ 🍜追加 → 食レポ登録 (AddReportScreen)
│       ├─ 🍜一覧 → 食レポ一覧 (HistoryScreen、店舗フィルタ付き)
│       │           └─ カード長押し → 食レポ編集 (EditReportScreen) → 削除する
│       ├─ 編集 → 店舗編集 (EditShopScreen) → 削除する
│       └─ ♡アイコン → お気に入りトグル（即時反映、確認ダイアログなし）
├─ エリアカード「地図」ボタン → 店舗地図 (ShopsLocationScreen, Google Map)
│                         └─ ピンタップ → 店舗詳細 (ShopScreen)
└─ エリアカード「一覧」ボタン（`ReportListButton`）→ 食レポ一覧 (HistoryScreen、**エリア**フィルタ付き。店舗一覧ではない)

⚠️ **重要（誤りやすい点）**: エリアカードの「一覧」ボタンは見た目のラベルに反して **AreaShopListScreen（店舗一覧）には遷移しない**。実装は `ReportListButton`（`shop_menu_history_button` 文字列リソース）で `onAreaReportClick` → `goToHistoryWithAreaFiltering` に配線されている（`NoteScreen.kt`）。店舗一覧を開くには**カード本体（ボタン以外の領域）をタップ**する必要がある。この2つのタップ領域は隣接しており、動的なY座標のズレで誤タップしやすいので注意（後述の「操作上の注意」も参照）。

予定 (ScheduleScreen) … 全訪問予定一覧
└─ カードの 編集/削除 アイコン、食レポアイコンで AddReportScreen へ

食レポ (HistoryScreen) … 全食レポ一覧（年/月フィルタあり）
├─ [+] → 店舗選択なしでは登録不可（店名入力が必須、店舗未選択時は「ノート」経由を促す）
└─ カード長押し → 食レポ編集 (EditReportScreen)

設定 (SettingsScreen)
└─ バージョン表示、プライバシーポリシーリンクのみ（編集操作なし）
```

## 機能別確認レシピ

### エリア CRUD（ノートタブ）

1. **登録**: ノート画面右下 `[+]` → 「店名」テキストフィールドに入力 → 「登録する」（未入力時は非活性）
   - ⚠️ **既知の注意点**: 登録時、バックグラウンドで Unsplash からエリア画像を自動取得しようとする。この開発環境では `Illegal input: Fields [id, urls, user] are required for type ... UnsplashPhoto` というエラーダイアログが出ることがある。**「はい」で閉じればエリア自体は正常に登録される**（画像なしの状態になるだけ）。Unsplash API キーが正しく機能する環境では発生しない可能性がある
2. **編集**: エリアカードを長押し → エリア名変更 / 画像変更 / 削除
   - 画像がないエリアを編集画面で開くと `画像の読み込みに失敗しました: 画像がありません` というエラーダイアログが出ることがある（同上の理由、「はい」で閉じれば編集画面は問題なく開く）
3. **並び替え**: 「並び替え」ボタン → 各エリアの表示順を数値で指定 → 「変更する」
4. **削除**: 編集画面の「削除する」→ 確認ダイアログ「はい」

### 店舗 CRUD（ノート → エリアカード本体タップ → エリア店舗一覧）

1. **登録**: エリア店舗一覧の `[+]` → 「店名」入力 → 「店舗情報を取得」ボタンで **Gemini AI（ShopAiDataSource）** が系統・地図URL・最寄り駅・ノート等を自動生成
   - AI 生成値かどうかの判定: `ShopAiInfo` のデフォルト値は空文字なので、系統・最寄り駅等が空でなければ AI 呼び出しが成功している
   - `地図(GoogleマップのURL)` は AI ではなくローカルで `https://www.google.com/maps/search/?api=1&query=<店名>+<エリア名>` 形式を毎回生成する仕様（`.claude/rules/ai-implementation.md` 参照）。実際の店舗位置を示す URL に手動で置き換えることが推奨されている
   - **App Check について**: AI 呼び出しは App Check が ENFORCED のため、未登録の実機/エミュレータではブロックされる（`.claude/rules/ai-implementation.md`）。`Pixel_9` AVD は 2026-09-19 時点でデバッグトークン登録済みで AI 呼び出しが成功することを確認済み。別の実機/AVD で試す場合は `adb logcat` で App Check のデバッグトークンを取得し、Firebase コンソール（App Check → デバッグトークン）への登録が必要
   - フォーム下部の「登録」で保存
2. **詳細確認**: 店舗タップ → エリア・Webサイト・地図・評価・最寄り駅・系統・ノートを表示。上部 `♡` でお気に入り即時トグル（確認ダイアログなし）
3. **編集**: 店舗詳細の「編集」→ 各項目を変更 → 「編集する」
4. **削除**: 編集画面の「削除する」→ 確認ダイアログ「はい」

### 食レポ CRUD（店舗詳細 → 🍜追加、または 食レポタブ）

1. **登録**: 店舗詳細の 🍜追加 → 店名は固定表示、日付選択（デフォルト当日）、評価（星5段階）、メニュー情報、感想、他アプリ共有チェックボックス → 「レポートする」
2. **一覧確認**: 店舗詳細の 🍜一覧、または食レポタブ（全件、年/月フィルタ付き）
3. **編集/削除**: 食レポカードを長押し → EditReportScreen → 「編集する」/「削除する」
   - 長押しは `adb shell input swipe <x> <y> <x> <y> 900`（同じ座標を 900ms）で行える
4. **写真（登録・編集画面の写真欄）**:
   - 「カメラで撮影」: 押すと camera2 が開く。シャッター（画面下中央）→ Done（resource-id `done_button`）の順に押す。カメラ画面の layout には resource-id が出る（アプリ本体には出ない）。撮影画像は `adb shell run-as dev.seabat.ramennote ls files` の `R_<日時>.png` で保存を確認できる
   - 「画像選択」: フォトピッカーでサムネイルを選び、右下の Done を押す

### 訪問予定 CRUD（店舗詳細の📋、または 予定タブ）

1. **登録**: 店舗詳細の 📋追加（既に予定がある場合はラベルが「変更」になる）→ DatePicker で日付選択 → OK で**即時登録**（専用の確認画面や送信ボタンはない。「スケジュールを作成しました」ダイアログが出る）
2. **一覧確認**: 予定タブで全件確認（日付・店舗名・食レポ/編集/削除アイコン）
3. **削除**: 予定タブのカードの削除アイコン → 確認ダイアログ「はい」

### 地図表示（ノート → エリアカード「地図」）

- `ShopsMap` コンポーネント（ネイティブ Google Map）でエリア内の店舗をピン表示。ピンタップで店舗詳細へ遷移
- ⚠️ **操作上の注意**: エリアカードの「並び替え」ヒント文（`カードを長押しすると編集できます`）の表示有無でカード群の Y 座標が数十px 変動する。**「地図」「一覧」ボタンをタップする直前に必ず `android layout` を再取得**し、古い座標でタップしないこと（古い座標のままタップすると「地図」「一覧」ボタンの当たり判定を外れてカード本体＝エリア店舗一覧（AreaShopListScreen）に飛んでしまう。実際にこの誤タップで「一覧ボタン→店舗一覧」という誤った検証結果を記録しかけた経緯がある。ボタンの動作を確認する際は座標の新鮮さを特に疑うこと）

### 設定タブ

- 表示のみ（バージョン番号、プライバシーポリシーへのリンク）。操作確認は起動して表示を見るだけでよい
