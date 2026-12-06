---
name: release-prep
description: リリース前の準備作業（バージョン確認・ストア向けリリースノート作成・保存）を行う
disable-model-invocation: true
allowed-tools: Bash, Read, Write, Grep, Skill
---

# リリース準備タスク

以下の手順を順番に実施してください。

---

## ステップ 0: 前提の確認

バージョンの更新は seabat-skills プラグインの `seabat-skills:increment-app-version` スキルに任せるため、
このスキルが使えるかを最初に確かめる。

- 利用できるスキルの一覧に `seabat-skills:increment-app-version` があるかを見る
- なければ、次でプラグインを更新するよう案内して**ここで止まる**（README の「Git Hooks の設定」と同じコマンド）

  ```bash
  claude plugin marketplace update seabat
  claude plugin update seabat-skills@seabat
  ```

---

## ステップ 1: バージョンの確認と更新

### 1-1. 現在のブランチのバージョン取得

`androidApp/build.gradle.kts` を読み込み、現在の `versionName` と `versionCode` を取得する。

### 1-2. main ブランチのバージョン取得

以下を実行して、リモートの main ブランチの `versionName` と `versionCode` を取得する
（ローカルの main が古いと、更新済みかの判定を誤るため、取得してから `origin/main` と比べる）：

```bash
git fetch origin main
git show origin/main:androidApp/build.gradle.kts | grep -E 'versionName|versionCode'
```

### 1-3. 更新済みかの判定

両バージョンを次の形式で示し、現在のブランチの `versionCode` と 1-2 で取得した `origin/main` の `versionCode` を比べる。

```
現在のブランチ : versionName = X.X.X, versionCode = N
origin/main    : versionName = X.X.X, versionCode = N
```

- **同じ（未更新）なら**、「まだバージョンを上げていません」と伝え、`seabat-skills:increment-app-version` スキルを呼び出して更新する
  （書き換え前の確認はそのスキルの中で行われる）。更新が終わったら 1-1 の手順で値を読み直し、更新後の値でステップ 2 以降に進む
  （ステップ 3 のリリースノートのファイル名に新しい versionName を使うため、リリースノートより前に更新する）。
  increment-app-version が中断・中止した場合は、ここで止めてユーザーに状況を伝える
- **すでに大きい（更新済み）なら**、両方の番号を示してステップ 2 に進む

> **バージョンの書き換えは `seabat-skills:increment-app-version` スキル（seabat-skills プラグイン）に任せる。**
> このスキルは自分でファイルを書き換えない（Android / iOS 両方の更新と commit は increment-app-version が行う）。

---

## ステップ 2: 前回リリースとの差分確認

以下を実行して前回リリース以降の変更内容を把握する：

```bash
# 最新のリリースタグを取得
gh release list --limit 1

# 前回タグ以降のマージコミットを取得
git log <前回タグ>..HEAD --oneline --merges
```

各マージコミットから `gh pr view <PR番号>` でタイトルと URL を取得する。

---

## ステップ 3: ストア向けリリースノートの作成

### 3-1. 下書きの提示

変更内容を元に、**エンドユーザー向け**のリリースノート下書きを提示する。

- 技術的な内容は平易な言葉に言い換える
- PR タイトルや URL は含めない
- 箇条書きで簡潔に（例: 「・○○機能を追加」「・○○の不具合を修正」）

### 3-2. ユーザーに内容を確認・修正してもらう

下書きをユーザーに提示し、「このリリースノートで OK ですか？修正があれば教えてください」と確認する。

### 3-3. ファイルへの保存

ユーザーが確定した内容を以下のパスに保存する：

```
metadata/release-notes/<versionName>.md
```

ファイルの内容フォーマット：

```markdown
# <versionName> リリースノート

## App Store / Google Play 掲載文

・<変更内容1>
・<変更内容2>
・<変更内容3>
```

---

## ステップ 4: 確認チェックリスト

以下の項目を確認してユーザーに提示する：

- [ ] `versionName` が正しいか（ステップ 1 で確認・更新した値になっているか）
- [ ] `versionCode` が前回から +1 されているか
- [ ] iOS 側（`iosApp/iosApp.xcodeproj/project.pbxproj` の `MARKETING_VERSION` /
      `CURRENT_PROJECT_VERSION`）が Android と同じ値になっているか
- [ ] ストア向けリリースノートに漏れがないか
- [ ] Room DB バージョンが上がっていれば、対応する `Migration` が `DataModule.common.kt` に追加されているか
