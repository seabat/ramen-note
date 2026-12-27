# 食レポの画像をカメラで撮影して追加する 設計ドキュメント

## 1. 目的・背景

- 今、食レポ（登録・編集画面）に画像を付ける方法は、写真欄の「画像選択」から画像ピッカー（写真ライブラリ）で選ぶことだけ
  （`ui/components/PhotoSelectionHandler.kt` → `ui/gallery/GalleryLauncher.*.kt`）
- 店でラーメンを撮ってそのまま食レポを書きたいとき、いったん標準のカメラアプリで撮ってから画像選択で探す必要があり手間が多い
- 写真欄から直接カメラを起動して撮影し、その写真をそのまま食レポの画像にできるようにする（Android / iOS の両方）

## 2. スコープ / スコープ外

### スコープ

- 食レポの登録画面（`AddReportScreen`）・編集画面（`EditReportScreen`）の写真欄に「カメラで撮影」の入口を足す
  （出し方は未決事項 1、対象画面は未決事項 2）
- 撮影は OS 標準のカメラ（Android: `ACTION_IMAGE_CAPTURE` のカメラアプリ、iOS: `UIImagePickerController` のカメラ）を使う
- 撮影した画像を、既存の `SharedImage` として画面の画像の状態に入れ、既存の保存の流れ（`AddReportViewModel.report()` /
  `EditReportViewModel.editReport()` → `SharedImage.toByteArray()` → UseCase で画像ファイル保存）にそのまま合流させる
- カメラ権限の確認・拒否時の案内、カメラがない端末（iOS シミュレータ等）での案内
- Android の撮影画像の向き（EXIF の回転情報）を反映する（範囲は未決事項 5）

### スコープ外

- アプリ内の独自カメラ画面（CameraX・AVFoundation で撮影 UI を作ること）
- 撮影画像を端末の写真ライブラリへ保存すること（未決事項 3 で「保存する」を選んだ場合はスコープに入る）
- 店舗の登録・編集画面（`AddShopScreen` / `EditShopScreen`）へのカメラの入口（未決事項 2 で「含める」を選んだ場合はスコープに入る）
- 画像の縮小・圧縮形式の見直し（Android の `SharedImage.toByteArray()` は PNG・品質 100 で書き出すため、カメラの高解像度画像では
  保存が遅く容量が大きくなりうる。画像選択でも同じ状況で既存の課題のため今回は触らない。7 節に懸念として記す）
- 既存の画像選択まわりのリファクタリング（`AddShopScreen` 内の重複した `Permission` 関数、`PhotoSelectionHandler` の
  コンポーザブル本体での状態変更、`Permission.kt` の `PermissionType.CAMERA` の空の分岐、`PermissionsLauncher.android.kt` の
  CAMERA 分岐（許可結果を受け取れない構造）など）
- 既存の「画像選択」の文言・挙動の変更（未決事項 1 の見た目の揃え方を除く）

## 3. 受け入れ条件

前提: 未決事項はすべて推奨案で決まったものとして書く。推奨案以外を選んだ場合に変わる条件は、各行の「（未決 n）」に注記する。

| ID | 受け入れ条件 | 検証 |
|---|---|---|
| AC-1 | 食レポ登録画面の写真欄に、「画像選択」と並んで「カメラで撮影」ボタンが表示される（未決 1） | [端末] |
| AC-2 | 食レポ編集画面の写真欄にも「カメラで撮影」ボタンが表示される | [端末] |
| AC-3 | 店舗の登録画面・編集画面の写真欄には「カメラで撮影」ボタンが表示されず、「画像選択」だけが表示される（未決 2 で「含める」なら、この条件は「表示される」に置き換える） | [端末] |
| AC-4 | Android: カメラ権限の確認ダイアログを出さずに、「カメラで撮影」をタップするとカメラアプリが起動する（未決 4 で「権限を残す」なら、初回タップで OS の権限ダイアログが出て、「許可」でカメラアプリが起動する、に置き換える） | [端末] |
| AC-5 | カメラで撮影して確定（Android: シャッター → 確定 / iOS: シャッター → 「写真を使用」）すると、元の画面に戻り、写真欄のプレビューに撮影した画像が表示される。メニュー名・日付・評価・感想の入力内容は撮影前のまま残る | [端末] |
| AC-6 | 撮影した画像で食レポを登録（編集画面では更新）すると、履歴画面のその食レポと、もう一度開いた編集画面に撮影した画像が表示される | [端末] |
| AC-7 | 縦に持って撮影した画像が、写真欄のプレビュー・保存後の表示のどちらでも横倒しにならず縦向きで表示される | [端末] |
| AC-8 | カメラを撮影せずに閉じる（Android: 戻る操作 / iOS: 「キャンセル」）と元の画面に戻り、写真欄は撮影前の画像（未設定なら「No Image」）のまま変わらない。エラー表示は出ない | [端末] |
| AC-9 | iOS: カメラへのアクセスを許可していない状態（初回の許可ダイアログで「許可しない」、または設定アプリでカメラをオフ）で「カメラで撮影」をタップすると、カメラへのアクセス許可が必要で設定から許可するよう案内するダイアログが表示される。「設定」で設定アプリのラーメンnote の画面が開き、「キャンセル」でダイアログが閉じて写真欄は変わらない（未決 4 で「権限を残す」なら Android でも同じ条件を満たす） | [端末] |
| AC-10 | カメラを使えない端末（iOS シミュレータ、カメラアプリのない Android 端末）で「カメラで撮影」をタップすると、「このデバイスではカメラを使用できません」と分かるメッセージが表示され、アプリは終了しない。閉じると写真欄は変わらない（未決 6 で「ボタンを出さない」なら、この端末ではボタンが表示されない、に置き換える） | [端末] |
| AC-11 | カメラで撮影した画像は、端末の写真ライブラリ（Android のフォト / ギャラリー、iOS の写真アプリ）に追加されない（未決 3 で「保存する」なら「追加される」に置き換える） | [端末] |
| AC-12 | 食レポ登録・編集画面と店舗編集・登録画面の「画像選択」で画像を選ぶと、これまでどおり写真欄に選んだ画像が表示され、保存できる | [端末] |

- 単体テストで確かめる条件はない。変更は画面（Composable）とプラットフォーム固有のランチャーで、ViewModel・UseCase・Repository の
  振る舞いは変わらないため（プロファイル「単体テスト」節: プラットフォーム固有の DataSource・Composable・Swift は受け入れテストで確認する）
- 端末での確かめ方の制約
  - Android（`Pixel_9` AVD）: 背面カメラが `virtualscene`（仮想の部屋の映像）、前面が `emulated` に設定済みのため、
    エミュレータの標準カメラアプリで撮影できる。AC-4〜AC-8・AC-11・AC-12 はエミュレータで確かめる。AC-10 の Android 側
    （カメラアプリなし）はエミュレータで作れないため対象外とする
  - iOS（`iPhone 17` シミュレータ）: カメラがない（`UIImagePickerController.isSourceTypeAvailable(.camera)` が false）ため、
    シミュレータで確かめられるのは AC-1〜AC-3・AC-10・AC-12 だけ。AC-5〜AC-9・AC-11 の iOS 側は、プロファイルで物理端末が非対応のため、
    利用者が実機で手動で確かめる（受け入れテストの結果欄に「iOS 実機: 利用者確認」と記す）

## 4. 変更方針

### 4.1 全体の流れ

```
写真欄「カメラで撮影」（RamenField）
   │ onCameraClick（イベントハンドラ）
   ▼
CameraLauncher.launch()            ← 新規 expect/actual（GalleryLauncher と同じパターン1）
   ├─ カメラなし        → onUnavailable()       → 案内ダイアログ（AC-10）
   ├─ 権限なし/拒否     → onPermissionDenied()  → 設定へ誘導ダイアログ（AC-9）
   ├─ キャンセル        → 何もしない            （AC-8）
   └─ 撮影成功          → onResult(SharedImage) → 画面の image 状態に代入（AC-5）
                                                   │
                                                   ▼
                          既存の保存の流れ（ViewModel → UseCase → 画像ファイル保存）にそのまま合流（AC-6）
```

### 4.2 UI（sharedUI / commonMain）

- `ui/screens/componens/RamenField.kt`
  - 引数に `onCameraClick: (() -> Unit)? = null` を足す。`null` のときは「カメラで撮影」を出さない（店舗画面は渡さないので変わらない。AC-3）
  - `PhotoSelectionField` の「画像選択」の横（未決事項 1）に「カメラで撮影」ボタンを置く。`TextButton` 等で 48dp 以上のタッチ領域、
    文言は `stringResource`（`ui-ux.md` UX-1・UX-3）
- `ui/components/CameraCaptureHandler.kt`（新規）
  - 食レポ登録・編集の2画面で同じ処理を持たないよう、カメラの起動とダイアログをまとめた共通部品にする
    （`PhotoSelectionHandler` と同じ置き場所・役割。`ui-ux.md`「既存の ui/components/ を優先して再利用し、新しい共通部品は ui/components/ に切り出す」）
  - 形の目安: `@Composable fun rememberCameraCapture(onImageCaptured: (SharedImage) -> Unit): () -> Unit`
    - 内部で `createRememberedCameraLauncher(...)` を作り、`onPermissionDenied` / `onUnavailable` でダイアログ表示用の状態を立てる
    - ダイアログは既存の `AppTwoButtonAlert`（権限: 「設定」「キャンセル」）・`AppAlert`（カメラなし）を使う
    - 返す関数（`launch`）は画面のイベントハンドラ（`onCameraClick`）から呼ぶ。起動をコンポーザブル本体で行わない
      （`compose-kmp.md` CK-1。既存の `PhotoSelectionHandler` の「フラグを立てて本体で起動」パターンはまねない）
  - 「設定」タップ時の設定アプリ起動は、既存の `@Composable expect fun launchSettings()` がコンポーザブルとしてしか呼べないため、
    イベントハンドラから呼べる `@Composable expect fun rememberLaunchSettings(): () -> Unit` を `ui/permission/PermissionsLauncher.*.kt`
    に足して使う（既存の `launchSettings()` は変えない。一般知識: 副作用をイベントハンドラに置くための形）
- `ui/screens/history/addreport/AddReportScreen.kt` / `ui/screens/history/editreport/EditReportScreen.kt`
  - `val launchCamera = rememberCameraCapture { image = it }` を作り、`RamenField(onCameraClick = launchCamera, ...)` に渡す
  - 撮影結果は既存の `image` 状態に代入するだけ。保存処理（`viewModel.report(...)` / `viewModel.editReport(...)`）は変えない
  - `EditReportScreen` の「`fullReport.id` が変わったときだけ image を初期化する」`LaunchedEffect` は変えない
    （撮影画像が読み込み済みの画像で上書きされないため）
- 文字列（`composeResources/values/strings.xml`）に追加: 「カメラで撮影」、カメラ権限の案内文、カメラが使えない旨の案内文、
  「設定」「キャンセル」（既存ダイアログは英語の "Settings" / "Cancel" を直書きしているが、新規分は `stringResource` で日本語にする。UX-3）

### 4.3 カメラランチャー（expect/actual。`platform-specific.md` パターン1）

`ui/gallery/CameraLauncher.common.kt`（新規）

```kotlin
@Composable
expect fun createRememberedCameraLauncher(
    onResult: (SharedImage) -> Unit,      // 撮影成功
    onPermissionDenied: () -> Unit,       // 権限なし・拒否
    onUnavailable: () -> Unit             // カメラがない・カメラアプリがない
): CameraLauncher

expect class CameraLauncher(onLaunch: () -> Unit) {
    fun launch()
}
```

（キャンセル時はどれも呼ばない。`GalleryLauncher` と同じ `ui/gallery/` に置く）

#### Android（`CameraLauncher.android.kt`）

- `rememberLauncherForActivityResult(ActivityResultContracts.TakePicture())` を使う。入力は保存先の content Uri、結果は成功したかの Boolean
  （AndroidX Activity のドキュメントで確認）
- 保存先: `context.cacheDir/camera/` 配下の一時ファイル（例: `capture_<時刻>.jpg`）。Uri は既存の FileProvider
  （`androidApp/src/main/AndroidManifest.xml` の `${applicationId}.fileprovider`、`res/xml/file_paths.xml` の `cache-path path="."`）で
  `FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)` として作る。マニフェスト・`file_paths.xml` の変更は不要
  （`XShareLauncher.android.kt` と同じ authority）
- 一時ファイルのパスは `rememberSaveable` で保持する（カメラアプリ表示中にアプリのプロセスが破棄されても、戻ったときに結果のファイルを読めるように。一般知識）
- 結果が `true` → 一時ファイルを読み込み `SharedImage(bitmap)` を作って `onResult`。読み込み後に一時ファイルを消す。`false` → 何もしない（AC-8）
- 読み込みは `Dispatchers.IO` で行う（`compose-kmp.md` CK-6）。画像の向きは `android.media.ExifInterface(InputStream)`（API 24 から使える。
  minSdk 24 なので追加依存なし）で `TAG_ORIENTATION` を読み、`Matrix` で回転してから `SharedImage` にする（AC-7。`BitmapFactory` は
  EXIF の回転を反映しないため。一般知識）。回転処理を `BitmapUtils` に足すか、カメラ専用にするかは未決事項 5
- カメラアプリがない（`ActivityNotFoundException`）→ `onUnavailable`（AC-10）
- 権限（未決事項 4）
  - 推奨案（権限の宣言を消す）: `androidApp/src/main/AndroidManifest.xml` から `<uses-permission android:name="android.permission.CAMERA" />` を消す。
    `ACTION_IMAGE_CAPTURE` はカメラアプリに撮影を任せるため、アプリ自身にカメラ権限は要らない。逆に、CAMERA を宣言していて
    許可されていない状態で `ACTION_IMAGE_CAPTURE` を起動すると `SecurityException` になる（Android SDK `MediaStore.ACTION_IMAGE_CAPTURE` の注記）ので、
    宣言を残すなら必ず実行時の許可が要る。`<uses-feature android.hardware.camera required="false">` は残す
  - 権限を残す案: `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())` を `CameraLauncher` 内（画面にいる間ずっと
    コンポジションに残る場所）に置き、許可 → 撮影起動、拒否 → `onPermissionDenied`。既存の `PermissionsLauncher.android.kt` の CAMERA 分岐は、
    1フレームだけコンポーズされる `Permission` から呼ばれる構造で、許可の結果を受け取れないため使わない

#### iOS（`CameraLauncher.ios.kt`）

- `UIImagePickerController.isSourceTypeAvailable(UIImagePickerControllerSourceTypeCamera)` が false → `onUnavailable`（シミュレータ。AC-10）
- 権限: `AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)`
  - Authorized → 起動
  - NotDetermined → `requestAccessForMediaType` の結果で起動 / `onPermissionDenied`。コールバックは任意のスレッドで呼ばれるため、
    `dispatch_async(dispatch_get_main_queue())` でメインスレッドに戻してから画面を出す（一般知識: UIKit はメインスレッドのみ）
  - Denied・Restricted → `onPermissionDenied`（既存の `PermissionsLauncher.ios.kt` の CAMERA 分岐は Restricted で `error()` を投げて
    落ちるため、新規コードではそれを使わずに直接判定する）
- 起動: `UIImagePickerController` を `sourceType = Camera`、`allowsEditing = true`（画像選択と同じく正方形に切り抜く設定に揃える。一般知識: 画像選択との一貫性）で、
  `GalleryLauncher.ios.kt` と同じく `keyWindow.rootViewController` から表示する
- デリゲート: `didFinishPickingMediaWithInfo` で EditedImage → OriginalImage の順に取り出し `SharedImage(image)` で `onResult`、
  `imagePickerControllerDidCancel` で閉じるだけ（AC-8）
- 向き: `SharedImage.ios.kt` は `UIImageJPEGRepresentation` → Skia の `Image.makeFromEncoded` で表示用に変換する。撮影画像は
  `imageOrientation` が `.up` 以外になりうるため、実機で横倒しになる場合は、`onResult` の前に向きを `.up` に描き直した `UIImage` を作る
  （`UIGraphicsImageRenderer` で再描画）。実装者は実機確認の結果でこの処理の要否を決め、設計書の 5 節を更新する
- `Info.plist` の `NSCameraUsageDescription` は既にあるため変更不要

### 4.4 Domain / Data

- 変更なし。撮影画像は `SharedImage` として既存の `report()` / `editReport()` に渡り、既存の UseCase が画像ファイルとして保存する

### 4.5 写真ライブラリへの保存（未決事項 3 で「保存する」を選んだ場合のみ）

- Android: `MediaStore.Images` へ挿入（API 29 未満は `WRITE_EXTERNAL_STORAGE` 権限が要る）
- iOS: `UIImageWriteToSavedPhotosAlbum` と `Info.plist` への `NSPhotoLibraryAddUsageDescription` の追加
- 推奨案（保存しない）では行わない

## 5. 変更予定ファイル

### 新規

| ファイル | 内容 |
|---|---|
| `sharedUI/src/commonMain/kotlin/dev/seabat/ramennote/ui/gallery/CameraLauncher.common.kt` | カメラランチャーの expect 宣言 |
| `sharedUI/src/androidMain/kotlin/dev/seabat/ramennote/ui/gallery/CameraLauncher.android.kt` | `TakePicture` + FileProvider + EXIF 回転 |
| `sharedUI/src/iosMain/kotlin/dev/seabat/ramennote/ui/gallery/CameraLauncher.ios.kt` | `UIImagePickerController`（カメラ）+ AVCaptureDevice の権限判定 |
| `sharedUI/src/commonMain/kotlin/dev/seabat/ramennote/ui/components/CameraCaptureHandler.kt` | `rememberCameraCapture`（起動関数とダイアログ） |

### 変更

| ファイル | 内容 |
|---|---|
| `sharedUI/src/commonMain/kotlin/dev/seabat/ramennote/ui/screens/componens/RamenField.kt` | `onCameraClick` 引数と「カメラで撮影」ボタン（未決 1 の見た目） |
| `sharedUI/src/commonMain/kotlin/dev/seabat/ramennote/ui/screens/history/addreport/AddReportScreen.kt` | カメラの入口をつなぐ |
| `sharedUI/src/commonMain/kotlin/dev/seabat/ramennote/ui/screens/history/editreport/EditReportScreen.kt` | カメラの入口をつなぐ |
| `sharedUI/src/commonMain/kotlin/dev/seabat/ramennote/ui/permission/PermissionsLauncher.common.kt` | `rememberLaunchSettings()` の expect を追加 |
| `sharedUI/src/androidMain/kotlin/dev/seabat/ramennote/ui/permission/PermissionsLauncher.android.kt` | `rememberLaunchSettings()` の actual を追加 |
| `sharedUI/src/iosMain/kotlin/dev/seabat/ramennote/ui/permission/PermissionsLauncher.ios.kt` | `rememberLaunchSettings()` の actual を追加 |
| `sharedUI/src/commonMain/composeResources/values/strings.xml` | 新しい文言 |
| `androidApp/src/main/AndroidManifest.xml` | CAMERA 権限の宣言を消す（未決 4 で推奨案の場合のみ） |
| `sharedUI/src/androidMain/kotlin/dev/seabat/ramennote/ui/gallery/BitmapUtils.kt` | EXIF 回転の反映（未決 5 で「画像選択にも適用」の場合。カメラ専用なら CameraLauncher.android.kt 内に置き、本ファイルは変えない） |

### 削除

なし

## 6. 適用するルール

| 判断 | 根拠 |
|---|---|
| カメラランチャーを `GalleryLauncher` と同じ expect/actual（パターン1）で作り、Android・iOS の両方に実装する | `platform-specific.md`（パターン1、片方だけ変更しない PS-1） |
| ファイル名を `CameraLauncher.common.kt` / `.android.kt` / `.ios.kt` にする | `coding-conventions.md`（CC-6 expect/actual の命名） |
| カメラ起動・設定アプリ起動をイベントハンドラから行い、コンポーザブル本体で行わない | `compose-kmp.md`（CK-1） |
| 撮影画像の読み込み・回転・PNG 変換を `Dispatchers.IO` で行う | `compose-kmp.md`（CK-6） |
| 新ボタンのタッチ領域 48dp 以上、文言は `stringResource`、色は `MaterialTheme.colorScheme` | `ui-ux.md`（UX-1・UX-3・UX-5） |
| 起動とダイアログを `ui/components/` の共通部品にまとめる | `ui-ux.md`（Composable の作り方、UX-9） |
| `RamenField` の `ShopInputField` は触らない | `ui-ux.md`（UX-4） |
| `AddReportScreen` / `EditReportScreen` の `@NavDestination` / `@NavPreview` / `@Preview` の import を崩さない（Preview は `onCameraClick` 未指定でも表示できる） | `navgraph-preview.md`（NAV-1・NAV-2） |
| `RunStatus.Success` で `onCompleted` を呼ぶ既存の `ReportStatus` には触れない（触れる場合は `LaunchedEffect(status)` で囲む） | `regression-patterns.md`（CHECK-2） |
| ViewModel・UseCase・Repository・DI は変えない（新規クラスなし） | `coding-conventions.md`・`di-koin.md`（対象なし） |
| `TakePicture` に content Uri（FileProvider）を渡し、結果は Boolean | 一般知識（AndroidX Activity `ActivityResultContracts.TakePicture` のドキュメントで確認） |
| CAMERA を宣言したまま未許可で `ACTION_IMAGE_CAPTURE` を使うと `SecurityException` | 一般知識（Android SDK `MediaStore.ACTION_IMAGE_CAPTURE` の注記） |
| EXIF の回転を `android.media.ExifInterface` で反映する | 一般知識（`BitmapFactory` は EXIF の向きを反映しない） |
| iOS の権限コールバック後はメインスレッドで画面を出す | 一般知識（UIKit はメインスレッドのみ） |
| 撮影画像の一時ファイルのパスを `rememberSaveable` で保持する | 一般知識（カメラ表示中のプロセス破棄への備え） |

## 7. 影響範囲・デグレ懸念

| 影響しうる既存機能 | 理由 | 確認 |
|---|---|---|
| 食レポ登録・編集の画像選択・保存 | `AddReportScreen` / `EditReportScreen` / `RamenField` を変更する | AC-12、リグレッション（食レポ登録・編集） |
| 店舗の登録・編集の写真欄 | `RamenField` を共有している（`onCameraClick` 既定 `null` で見た目は変わらない想定。未決 1 で既存ボタンの見た目を揃える場合は変わる） | AC-3・AC-12、リグレッション（店舗登録・編集） |
| エリアの画像変更・X への共有 | `ui/gallery/`・`ui/permission/` に追加する（既存関数は変えない） | リグレッション（エリア編集・X 投稿）|
| Android の権限表示 | 未決 4 で CAMERA 宣言を消すと、ストアの権限一覧からカメラが消える。既存コードの `PermissionsLauncher.android.kt` の CAMERA 分岐は宣言なしでは常に未許可になるが、呼び出し元がない（`Permission.kt` は GALLERY のみ）ため影響しない | grep で CAMERA の利用箇所がないことを確認 |
| 画像の保存時間・容量 | Android はカメラの高解像度画像を PNG・品質 100 で保存する（既存の `SharedImage.toByteArray()`）。画像選択で大きな写真を選んだ場合と同じだが、カメラでは毎回大きくなる | AC-6 で保存にかかる時間を観察し、目立って遅ければ報告（対応はスコープ外） |
| iOS の撮影画像の向き | `SharedImage.ios.kt` の JPEG → Skia 変換で向きが失われる可能性 | AC-7（iOS 実機） |

- `regression-patterns.md` の CHECK-1（`HistoryScreen.kt`）は対象ファイルを変えないため当たらない。CHECK-2 は `AddReportScreen.kt` / `EditReportScreen.kt` が
  対象ファイルに当たるため、リグレッションでは食レポ登録後に履歴タブ内に留まる（二重 pop しない）ことも確かめる

## 8. 未決事項

1. **「カメラで撮影」の入口の出し方**
   - 選択肢 A: 写真欄の「画像選択」の横に「カメラで撮影」ボタンを並べる → 撮影まで1タップ。既存の「画像選択」は `Color.Blue` の文字で
     タッチ領域が 48dp 未満のため、並べると見た目がそろわない。そろえる場合は2つとも `TextButton`（`colorScheme.primary`・48dp 以上）にし、
     `RamenField` を使う店舗画面の「画像選択」の見た目も少し変わる
   - 選択肢 B: 「画像選択」をタップするとシート（またはダイアログ）で「ライブラリから選ぶ / カメラで撮影」を選ぶ → ボタンは1つのままで画面は変わらないが、
     画像選択・撮影ともにタップが1回増える。店舗画面の画像選択にも影響する（対象画面を分けると挙動が画面で違う）
   - 推奨: A（2つとも `TextButton` にそろえる）。理由: 撮影までのタップが最少で（`ui-ux.md`「操作フローを必要以上に増やさない」）、既存の画像選択の手順を変えない
2. **カメラの入口を付ける画面**
   - 選択肢 A: 食レポの登録・編集画面だけ → 要件どおり。店舗画面は変わらない
   - 選択肢 B: 店舗の登録・編集画面（同じ `RamenField` の写真欄）にも付ける → 店で店舗とメニュー写真を同時に登録する場合にも便利。`AddShopScreen` は
     独自の画像選択処理を持つため変更箇所とリグレッション範囲が増える
   - 推奨: A。理由: 要件は食レポで、範囲を広げない。`RamenField` の `onCameraClick` を渡すだけで後から店舗画面にも付けられる
3. **撮影した画像を端末の写真ライブラリにも保存するか**
   - 選択肢 A: 保存しない（アプリ内にだけ保存）→ 追加の権限なし。撮影画像は食レポを消すと残らない
   - 選択肢 B: 写真ライブラリにも保存する → 写真アプリからも見られるが、iOS は写真追加の許可（`NSPhotoLibraryAddUsageDescription`）のダイアログが増え、
     Android 9 以前は保存の権限が要る。食レポを登録しなかった撮影も写真ライブラリに残る
   - 推奨: A。理由: 要件は「食レポに画像を追加する」ことで、権限と確認の手間を増やさない
4. **Android の CAMERA 権限の宣言を残すか**
   - 選択肢 A: マニフェストから CAMERA の宣言を消す → 撮影時に権限ダイアログが出ない（カメラアプリに撮影を任せるので不要）。Play ストアの権限表示からカメラが消える。
     将来アプリ内カメラ（CameraX）を作るときは宣言を戻す
   - 選択肢 B: 宣言を残し、初回に権限ダイアログを出す → 宣言がある以上、許可なしでは撮影を起動できない（`SecurityException`）ため、許可の流れと拒否時の案内を
     Android にも実装する。タップと確認が1回増える
   - 推奨: A。理由: 今の宣言を使うコードがなく（`PermissionsLauncher` の CAMERA は未使用）、不要な権限を求めない方が利用者の手間と不安が少ない（一般知識: Android の権限の最小化）
5. **Android の画像の向き（EXIF）の反映範囲**
   - 選択肢 A: カメラで撮った画像だけ反映する → 変更はカメラの処理に閉じる。画像選択で選んだ写真が横倒しになる既存の現象（起きる場合）はそのまま
   - 選択肢 B: 画像選択でも反映する（共通の `BitmapUtils.getBitmapFromUri` に入れる）→ 画像選択の写真の向きも直るが、画像選択の挙動が変わるため
     エリア・店舗・食レポの画像選択すべてがリグレッションの対象になる
   - 推奨: A。理由: 要件の範囲に絞る。画像選択の向きは、実際に起きているかを確かめてから別の変更で扱う
6. **カメラのない端末（iOS シミュレータ等）での「カメラで撮影」**
   - 選択肢 A: ボタンを出し、タップで「このデバイスではカメラを使用できません」と案内する → どの端末でも画面の見た目が同じ。シミュレータで入口の表示と案内を確かめられる
   - 選択肢 B: カメラがない端末ではボタンを出さない → 押しても使えないボタンがない。ただし Android ではカメラアプリの有無を事前に正しく調べにくく（パッケージの可視性の宣言が要る）、
     iOS シミュレータでは入口そのものを確かめられない
   - 推奨: A。理由: 両プラットフォームで同じ作りにでき、シミュレータでも確かめられる

## 9. ルール・スキル更新の提案

なし

## 10. 受け入れテスト

| ID | 結果 | 備考 |
|---|---|---|
| （未実施） | | |

## 11. 承認の材料

### 設計の承認（1版）

<!-- user-report:design -->
### 要点 食レポの写真欄から直接カメラで撮影できるようにする
- 内容: 食レポの登録・編集画面の写真欄に「カメラで撮影」ボタンを足します。押すと OS 標準のカメラ（Android はカメラアプリ、iOS はシステムのカメラ画面）が起動します。撮った写真は、画像選択で選んだ画像と同じ流れで写真欄に表示され、保存されます。Android・iOS の両方に作ります。アプリ内に独自のカメラ画面は作りません
- 理由: 今は一度カメラアプリで撮ってから「画像選択」で探す必要があり、店でそのまま食レポを書くときの手間が多いため
### AC-1 登録画面に撮影ボタンが出る
- 条件: 食レポ登録画面の写真欄に、「画像選択」と並んで「カメラで撮影」ボタンが表示される
### AC-2 編集画面に撮影ボタンが出る
- 条件: 食レポ編集画面の写真欄にも「カメラで撮影」ボタンが表示される
### AC-3 店舗画面には出ない
- 条件: 店舗の登録・編集画面の写真欄には「カメラで撮影」が表示されず、「画像選択」だけが表示される（未決-2 で「店舗画面にも付ける」を選んだ場合は「表示される」に変わる）
### AC-4 Android は権限の確認なしでカメラが起動する
- 条件: Android で「カメラで撮影」を押すと、権限の確認ダイアログを出さずにカメラアプリが起動する（未決-4 で「権限を残す」を選んだ場合は、初回に権限ダイアログが出て、許可するとカメラが起動する、に変わる）
### AC-5 撮影した写真が写真欄に出る
- 条件: 撮影して確定すると元の画面に戻り、写真欄に撮った写真が表示される。メニュー名・日付・評価・感想の入力内容は撮影前のまま残る
### AC-6 撮影した写真が保存される
- 条件: 撮影した写真で食レポを登録（または更新）すると、履歴画面と、もう一度開いた編集画面にその写真が表示される
### AC-7 写真の向きが正しい
- 条件: 縦に持って撮った写真が、写真欄でも保存後の表示でも横倒しにならず縦向きで表示される
### AC-8 撮影をやめたら何も変わらない
- 条件: 撮影せずにカメラを閉じる（戻る・キャンセル）と元の画面に戻り、写真欄は撮影前のまま変わらない。エラー表示も出ない
### AC-9 iOS でカメラを許可していないときは設定へ案内する
- 条件: iOS でカメラへのアクセスを許可していない状態で「カメラで撮影」を押すと、設定から許可するよう案内するダイアログが出る。「設定」を押すと設定アプリのラーメンnote の画面が開き、「キャンセル」を押すとダイアログが閉じて写真欄は変わらない（未決-4 で「権限を残す」を選んだ場合は Android も同じ動きになる）
### AC-10 カメラのない端末では案内を出す
- 条件: カメラを使えない端末（iOS シミュレータなど）で押すと「このデバイスではカメラを使用できません」と分かるメッセージが出て、アプリは落ちない（未決-6 で「ボタンを出さない」を選んだ場合は、その端末ではボタン自体が表示されない、に変わる）
### AC-11 撮影した写真は写真ライブラリに入らない
- 条件: 撮影した写真は端末の写真アプリ・ギャラリーに追加されない（未決-3 で「保存する」を選んだ場合は「追加される」に変わる）
### AC-12 既存の「画像選択」はこれまでどおり
- 条件: 食レポと店舗の登録・編集画面で「画像選択」から画像を選ぶと、これまでどおり写真欄に表示され、保存できる
### 未決-1 「カメラで撮影」の入口の出し方
- 決めること: 撮影ボタンを写真欄のどこにどう出すか
- 選択肢:
  - 「画像選択」の横に並べる: 撮影まで1タップで済む。今の「画像選択」は青い文字でタップできる範囲が小さいため、見た目をそろえて2つとも押しやすいボタンにする。このとき店舗画面の「画像選択」の見た目も少し変わる
  - 「画像選択」を押すと「ライブラリから選ぶ / カメラで撮影」を選ぶ画面を出す: ボタンは1つのままだが、画像選択も撮影もタップが1回増える
- 推奨: 「画像選択」の横に並べる
- 理由: 撮影までのタップが最も少なく、今の画像選択の手順も変わらないため
### 未決-2 撮影ボタンを付ける画面
- 決めること: 食レポの画面だけにするか、同じ写真欄がある店舗の登録・編集画面にも付けるか
- 選択肢:
  - 食レポの登録・編集だけ: 要件どおり。店舗画面は変わらない
  - 店舗の登録・編集にも付ける: 店舗の登録時にもメニューの写真を撮れるが、変更とテストの範囲が広がる
- 推奨: 食レポの登録・編集だけ
- 理由: 要件は食レポで、範囲を広げないため。部品は共通なので、後から店舗画面に付けるのは簡単
### 未決-3 撮影した写真を端末の写真ライブラリにも保存するか
- 決めること: 撮った写真をアプリの中だけに保存するか、端末の写真アプリにも残すか
- 選択肢:
  - 保存しない: 権限の追加はない。食レポを消すと写真も残らない
  - 保存する: 写真アプリからも見られるが、iOS で写真の追加を許可するダイアログが増える（古い Android では保存の権限も要る）。食レポを登録しなかった写真も写真アプリに残る
- 推奨: 保存しない
- 理由: 目的は食レポに写真を付けることで、権限の確認を増やさないため
### 未決-4 Android のカメラ権限
- 決めること: Android アプリがいま宣言しているカメラ権限を消すか残すか
- 選択肢:
  - 消す: 撮影時に権限ダイアログが出ない（撮影はカメラアプリに任せるので権限は不要）。ストアの権限表示からカメラが消える
  - 残す: 宣言を残す限り、許可がないとカメラを起動できない（アプリが落ちる）ため、初回に権限ダイアログを出し、拒否されたときに設定へ案内する処理も Android に作る。タップが1回増える
- 推奨: 消す
- 理由: 今この権限を使っているコードがなく、不要な権限を求めないほうが利用者の手間と不安が少ないため
### 未決-5 Android で写真の向きを直す範囲
- 決めること: 横倒しになるのを防ぐ処理を、カメラの写真だけにかけるか、画像選択の写真にもかけるか
- 選択肢:
  - カメラの写真だけ: 変更がカメラの処理の中だけで済む。画像選択の写真で横倒しが起きている場合は、そのまま残る
  - 画像選択の写真にも: 画像選択の向きも直るが、エリア・店舗・食レポの画像選択すべての動作が変わり、確認の範囲が広がる
- 推奨: カメラの写真だけ
- 理由: 要件の範囲に絞るため。画像選択で実際に横倒しが起きているかは、確かめてから別の変更で扱う
### 未決-6 カメラのない端末での撮影ボタン
- 決めること: iOS シミュレータなどカメラが使えない端末で、撮影ボタンをどう扱うか
- 選択肢:
  - ボタンを出し、押したら「カメラを使用できません」と案内する: どの端末でも見た目が同じ。シミュレータでも入口の表示と案内を確かめられる
  - ボタンを出さない: 押しても使えないボタンはなくなるが、Android ではカメラアプリがあるかを事前に正しく調べにくく、iOS シミュレータでは入口そのものを確かめられない
- 推奨: ボタンを出し、押したら案内する
- 理由: 両方の OS で同じ作りにでき、シミュレータでも確かめられるため
<!-- /user-report -->

<!-- user-report:proposal -->
なし
<!-- /user-report -->

### 設計の承認の結果

- 2026-12-27 承認。未決-1〜未決-6 はすべて推奨の選択肢に決定
