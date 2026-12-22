# commit メッセージ規約

ramen-note の commit メッセージの形式。`seabat-skills:commit-changes`・`seabat-skills:increment-app-version` などの
commit を作るスキルはこのファイルを commit ルールとして読み、ここにない事項だけをリポジトリの前例に合わせる。

## 形式

- 言語: **日本語**
- 件名: `<type>: <日本語の要約>`
  - type は `feat` / `fix` / `refactor` / `perf` / `test` / `docs` / `chore` のいずれか
- 必要なら空行の後に本文で「何を・なぜ」を箇条書きする

## 例外: バージョン更新 commit

アプリバージョンの更新（`seabat-skills:increment-app-version`）の commit は、次の形にする。

- 件名1行だけの `バージョンを X.Y.Z (N) に更新`（例: `バージョンを 1.4.1 (24) に更新`）
- **type を付けない。本文・トレーラーも付けない**

## トレーラー

- Claude が作る commit には、セッションが指示する帰属のトレーラー（`Co-Authored-By` 等）を末尾に付ける
- バージョン更新 commit には付けない（上記の例外）

---

## 判定基準（check-project-rule-compliance）

**チェック対象ファイル**: なし（check-project-rule-compliance の判定対象外）。commit メッセージは差分に現れないため、
レビューでは扱わない。メッセージは `seabat-skills:commit-changes` 等がこのルールに従って作る。
