# Compose / KMP の落とし穴

Compose Multiplatform・Kotlin Coroutines で起きやすい不具合のパターンと、その回避規約。
`regression-patterns.md` の CHECK-1 / CHECK-2 は個別画面の再発防止チェックで、本ファイルはそれらを
一般化した規約。具体的な画面の確認は引き続き `regression-patterns.md` で行う。

## 副作用は LaunchedEffect / イベントハンドラの中で行う

コンポーザブル本体はリコンポジションのたびに何度でも再実行される。ナビゲーション
（`popBackStack()` 等）・ViewModel の処理呼び出し・スナックバー表示などの副作用を本体に直接書くと、
多重実行される（CHECK-2 で `popBackStack()` が二重実行され、タブごと pop された事例）。

```kotlin
// ✅ 状態を key にした LaunchedEffect 内で呼ぶ
is RunStatus.Success -> LaunchedEffect(status) { onCompleted() }

// ❌ 本体で直接呼ぶ
is RunStatus.Success -> onCompleted()
```

## LaunchedEffect のキーに頻繁に変わる値を入れない

キーが変わるたびに実行中の処理はキャンセルされ再起動される。Flow で1件ずつ追加されるリストの
State などをキーに含めると、処理が途中で打ち切られ続ける（CHECK-1 で自動スクロールが壊れた事例）。
キーは「処理をやり直すべき入力」だけにし、途中の状態は処理の中で待つ・読む。

## コルーチンのスコープ

- `GlobalScope` を使わない。ViewModel では `viewModelScope`、Composable では `LaunchedEffect` /
  `rememberCoroutineScope()` を使う
- `runBlocking` を本番コードで使わない（メインスレッドをブロックする）
- 重い処理・I/O は `Dispatchers.Default` / `Dispatchers.IO` で行う

## 状態の購読と remember

- Composable で `StateFlow` を購読するときは `collectAsStateWithLifecycle()` を使う
  （画面が非表示の間も購読し続けないため。既存コードには `collectAsState()` が残っている）
- 引数から計算する値を `remember` するときは、その引数をキーに含める（`remember(id) { … }`）
- `LazyColumn` / `LazyRow` の `items` には安定した `key` を渡す（並べ替え・削除時の状態の取り違えを防ぐ）

---

## 判定基準（check-project-rule-compliance）

**チェック対象ファイル**: `sharedUI/src/**` および `sharedLogic/src/**` の `*.kt` のうち、Composable・
ViewModel・コルーチンを扱うもの（`@Composable`・`LaunchedEffect`・`viewModelScope`・`launch`・
`Flow` を含むもの）

| ID | 区分 | チェック項目 |
|---|---|---|
| CK-1 | 必須 | 追加・変更した副作用（ナビゲーション・ViewModel の処理呼び出し・スナックバー表示等）がコンポーザブル本体で直接実行されていない（`LaunchedEffect` かイベントハンドラ内にある） |
| CK-2 | 必須 | `LaunchedEffect` のキーに、頻繁に変化する値（逐次追加されるリストの State 等）が含まれておらず、処理が途中で打ち切られる構造になっていない |
| CK-3 | 必須 | `GlobalScope` / `runBlocking` を本番コードで使っていない |
| CK-4 | 推奨 | Composable での `StateFlow` 購読に `collectAsStateWithLifecycle()` を使っている |
| CK-5 | 推奨 | 引数から計算する値の `remember` に、その引数がキーとして含まれている |
| CK-6 | 推奨 | 重い処理・I/O がメインスレッドで実行されていない |
| CK-7 | 推奨 | `LazyColumn` / `LazyRow` の `items` に安定した `key` を渡している |
