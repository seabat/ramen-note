# ktlint 設定

無効化ルール（`.editorconfig`）: `trailing-comma`、`function-signature`、`parameter-list-wrapping`、`expression-body-syntax`、`backing-property` / `property-naming`（`_xxx` StateFlow 許可）、`filename`（`logd.android.kt` 形式許可）、Composable 関数名の除外

ktlint 対象外: テストコード、ビルド出力、Gradle ファイル、secrets ディレクトリ

## 関連コマンド

```bash
./gradlew ktlintCheck                            # lint チェック
./gradlew ktlintFormat                           # lint 自動修正
```

---

## 判定基準（check-project-rule-compliance）

**チェック対象ファイル**: なし（check-project-rule-compliance の判定対象外）。整形・lint は pre-commit の `ktlintFormat` と
`ktlintCheck` が機械的に担うため、レビューでは扱わない。
