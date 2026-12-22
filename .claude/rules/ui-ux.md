# UI/UX ルール（Material Design 3・ユーザビリティ・アクセシビリティ）

Compose Multiplatform の画面・コンポーネントを実装・レビューする際の UI/UX 規約。
旧 `ui-ux-designer` エージェントの規約部分を移行したもの。アーキテクチャ・ktlint・`@Preview` の
規約はそれぞれ `coding-conventions.md`・`ktlint.md`・`navgraph-preview.md` を参照。

## プロジェクト固有の事実

- テーマ定義: `ui/theme/Color.kt`、`ui/theme/Theme.kt`、`ui/theme/Type.kt`
  （Material Design 3 ベース、ウォームトーン（テラコッタ系）のカラースキーム）
- 共通コンポーネント: `ui/components/`（`AppBar`、`AppProgressBar`、`button/`、`alert/`、`banner/`、`chart/`）
- 画面固有の共通部品: `ui/screens/componens/`（**綴りは `componens` のまま**。`components` ではない）
- **`ShopInputField` / `DropdownAnchorField` は `BasicTextField` + 手動ボーダーの構造を意図的に維持する。**
  `SearchInputField` との高さ一致が要件のため、`OutlinedTextField` へ置き換えないこと

## デザイン品質（Material Design 3）

- 色は `MaterialTheme.colorScheme`、文字スタイルは `MaterialTheme.typography` から取る
- 色・サイズをハードコードしない（`theme/` 配下の定義を除く）
- primary / secondary / surface / error などの役割に沿ってカラーを割り当てる
- 余白（padding / spacing）とアイコン・画像の視覚的一貫性を保つ

## ユーザビリティ

- 空状態（Empty State）では次の行動を案内する（テキスト1行だけにしない）
- ローディング中はフィードバックを出す（`AppProgressBar` 等）
- エラー時はメッセージと回復アクション（再試行など）を示す
- 操作フロー（タップ回数・スクロール量）を必要以上に増やさない

## アクセシビリティ

- タップできる要素のタッチターゲットは 48dp × 48dp 以上
- 意味を持つ `Icon` / `Image` には `contentDescription` を設定する。装飾目的なら `null` を明示する
- テキストのコントラスト比は WCAG 2.1 AA 基準を目安にする
- 必要に応じて `semantics` ブロックで意味を補う

## Composable の作り方

- 既存の `ui/components/` を優先して再利用し、新しい共通部品は `ui/components/` に切り出す
- 1つの Composable は表示ロジックのみの単一責任にする（ビジネスロジックを書かない）
- `modifier: Modifier = Modifier` を引数に持ち、外部から渡せるようにする
- ユーザー向けの文字列は `stringResource(Res.string.xxx)` を使う（`composeResources/values` に定義）

---

## 判定基準（check-project-rule-compliance）

**チェック対象ファイル**: `sharedUI/src/commonMain/kotlin/**/ui/**` 配下の Composable を含む `*.kt`
（`ui/theme/` を除く）

| ID | 区分 | チェック項目 |
|---|---|---|
| UX-1 | 必須 | 追加・変更したタップ可能要素（`clickable`・`IconButton` 等）のタッチターゲットが 48dp 以上 |
| UX-2 | 必須 | 追加・変更した `Icon` / `Image` に `contentDescription` が指定されている（装飾目的なら `null` を明示） |
| UX-3 | 必須 | 追加・変更したユーザー向け文字列が `stringResource` を使っている（`Text("…")` の直書きでない） |
| UX-4 | 必須 | `ShopInputField` / `DropdownAnchorField` を `OutlinedTextField` に置き換えていない |
| UX-5 | 推奨 | 色を `MaterialTheme.colorScheme` から取っている（`Color(0x…)` / `Color.Blue` 等の直書きをしていない。`Color.Transparent` / `Color.Unspecified` は可。画像上の文字色など意図がある場合は理由を確認する） |
| UX-6 | 推奨 | 文字スタイルを `MaterialTheme.typography` から取っている |
| UX-7 | 推奨 | 空状態・ローディング・エラーの表示と回復アクションがある |
| UX-8 | 推奨 | 新しい Composable が `modifier: Modifier = Modifier` を引数に持つ |
| UX-9 | 推奨 | 既存の `ui/components/` で代替できる部品を新規に作っていない |
