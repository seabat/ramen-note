# プラットフォーム固有 API

**いずれかを変更した場合、もう一方のプラットフォームにも同等の変更が必要。**

- **パターン1（expect/actual）**: androidMain / iosMain に Kotlin 実装。例: `logd`、`GalleryLauncher`、`DataModule`、`LifecycleObserver`
- **パターン2（Contract + Swift）**: commonMain で Contract 定義 → androidMain に Kotlin 実装 → `iosApp/` に Swift 実装。Swift 実装は `SwiftLibDependencyFactoryContract` 経由で Koin に登録。例: `ShopAiDataSource`、`UnsplashDataSource`

---

## 判定基準（check-project-rule-compliance）

**チェック対象ファイル**: `androidMain/` / `iosMain/` 配下、`*.android.kt` / `*.ios.kt`、`iosApp/**/*.swift`、
Swift 実装を持つ Contract（`ShopAiDataSource`・`UnsplashDataSource` 等）

| ID | 区分 | チェック項目 |
|---|---|---|
| PS-1 | 推奨 | Android 側（androidMain / Contract の Kotlin 実装）と iOS 側（iosMain / Swift 実装）の片方だけが変更されていない。プラットフォーム固有の変更として正当な場合もあるため WARN とし、理由を確認する |
