# 機密情報（API キー等）の管理

- `local.properties` に機密値を定義（`.gitignore` 済み）
- `sharedLogic/build.gradle.kts` の `generateBuildSecrets` タスクが `BuildSecrets.kt` を自動生成
- commonMain から `BuildSecrets.UNSPLASH_ACCESS_KEY` などで参照
- `generateBuildSecrets` はキーがなくても空文字で成功する（デバッグビルド・テストをキーなしで動かすため）。
  リリースビルド（Android の `preReleaseBuild`、Xcode の Release 構成）の前は `sharedLogic` の `verifyApiKeys` が
  キーの有無を確認して止める。**新しいキーを足すときは `sharedLogic/build.gradle.kts` の `requiredApiKeys` にも加える**
- CI のリリースでは、GitHub の Environment `google-play` と `app-store-connect` の両方の Secrets と、
  両方のリリースワークフローが使う `.github/actions/write-local-properties/action.yml`（キーの一覧）と、
  `.github/workflows/android-release.yml`・`ios-release.yml` の「local.properties を作成」の `with:` にも加える。
  キーを差し替えるときも両方の Environment を更新する（詳細は `docs/release-automation.md`）
- `local.properties`・`google-services.json`・`.env` への Claude Code からの編集は Hooks によりブロックされる

---

## 判定基準（check-project-rule-compliance）

**チェック対象ファイル**: 差分に含まれるすべてのファイル（秘密情報はどこにでも混入しうるため）

| ID | 区分 | チェック項目 |
|---|---|---|
| SEC-1 | 必須 | 追加・変更行に API キーやトークンらしき文字列リテラルが直接書かれていない（`BuildSecrets.*` 経由で参照している） |
| SEC-2 | 必須 | 新しい秘密情報は `local.properties` → `generateBuildSecrets` → `BuildSecrets.XXX` の既存パターンに従っている |
| SEC-3 | 必須 | 差分（untracked を含む。pre-commit（`--staged`）での判定ではステージ済みのファイルのみ）に `local.properties` / `google-services.json` / `.env` 自体が含まれていない（Hook のすり抜け検知） |
