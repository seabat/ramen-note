---
name: readme-updater
description: ramen-note の README.md（技術スタック・開発環境・AI 支援開発の概要）と .claude/README.md（Claude Code の設定: スキル・サブエージェント・Hooks）をプロジェクトの実態と同期させる。.claude/skills/ 配下のスキル、.claude/feature-workflow.md（プロファイル。seabat-skills プラグインのエージェント・スキルの使い方）、.claude/settings.json の Hooks、build.gradle.kts の技術スタックのいずれかが変更されたときに使う。ユーザーが明示的に README 更新を依頼したときにも使う。
allowed-tools: Read, Glob, Edit
---

# README 更新スキル

プロジェクトの実態と README の記述が常に一致するよう、必要な箇所だけを正確に更新する。

README は2つに分かれている。

| ファイル | 管轄するセクション |
|---|---|
| `README.md`（リポジトリ直下） | 「技術スタック」「開発環境」、「AI 支援開発」章（`/feature-workflow` の概要と `.claude/README.md` への案内） |
| `.claude/README.md` | Claude Code の設定: 「プロジェクト設定（CLAUDE.md）」「スキル（Skills）」「サブエージェント（Agents）」「Hooks」 |
すべての出力・コメントは日本語で記述する。

## 作業の進め方

### ステップ1: 現状把握

以下のファイルを読み込み、README に記載すべき情報を収集する。

| 収集対象 | ファイル・ディレクトリ |
|---------|----------------------|
| README 現在の内容 | `README.md`、`.claude/README.md` |
| スキル一覧 | `.claude/skills/` 配下の `SKILL.md` |
| エージェント一覧・プラグイン由来のスキル | `.claude/feature-workflow.md` と `.claude/README.md` の seabat-skills プラグイン節（エージェントはプラグインにあり、ramen-note に `.claude/agents/` はない） |
| Hooks 設定 | `.claude/settings.json` |
| 技術スタック・SDK バージョン | `androidApp/build.gradle.kts` |

### ステップ2: 差分の特定

現在の README と収集した情報を照合し、**更新が必要な箇所のみ**を列挙する。
変更不要な箇所は一切触らない。

更新対象となりうるセクション:

- **スキル（Skills）**: `.claude/skills/` の追加・削除・説明変更 → `.claude/README.md`
  （プラグインに移したものは `.claude/README.md` のプラグイン節に記載し、ローカルの表に戻さない）
- **サブエージェント（Agents）**: プラグインのエージェントの追加・削除・役割の変更（`.claude/feature-workflow.md` の変更から分かるもの）→
  `.claude/README.md` のプラグイン節（ローカルの表は作らない）
- **Hooks**: `.claude/settings.json` の Hook 追加・削除・説明変更 → `.claude/README.md`
- **AI 支援開発の概要**: プラグインのエージェントの追加・削除・役割の変更（エージェント一覧は `.claude/feature-workflow.md`・`.claude/README.md` のプラグイン節から取る）、`/feature-workflow` の使い方（引数）の変更 → `README.md` の
  「AI 支援開発」章。README の読者向けに「何ができるか（1文。エージェントが設計・実装・レビュー・テストの各工程を担当すること）・エージェントの一覧（名前と役割）・コマンドの例・
  詳細へのリンク」だけを書き、工程の細部・差戻し・commit の方針などの運用の詳細は `.claude/README.md` に書く
- **技術スタック**: `build.gradle.kts` のライブラリバージョン変更 → `README.md`
- **開発環境**: Kotlin / Compose Multiplatform / AGP のバージョン変更 → `README.md`

### ステップ3: 更新内容の確認

更新箇所と変更内容をユーザーに提示し、承認を得てから編集する。
ただし「すぐに更新して」「確認不要」などの指示がある場合は省略してよい。

### ステップ4: README の編集

承認を得た箇所のみ Edit ツールで更新する。

---

## README 各セクションの記述ルール

### スキルテーブル

```markdown
| スキル          | 説明                        |
|----------------|----------------------------|
| `/skill-name`  | スキルの目的と動作の概要（1〜2文） |
```

- スキル名は `/skill-name` 形式で記載
- 説明はスキルの `SKILL.md` 冒頭の目的・動作から要約する

### サブエージェントテーブル

```markdown
| エージェント     | 説明                        |
|----------------|----------------------------|
| `agent-name`   | エージェントの目的と動作の概要（1〜2文） |
```

- テーブルの直後に、チェック項目を持つエージェント・スキル（review-rules など）は
  チェック項目テーブルと追記方法の説明を続ける

### Hooks テーブル

```markdown
| タイミング       | 処理                        |
|----------------|----------------------------|
| `EventName` 前 | 処理の概要                   |
```

- `settings.json` の `hooks` 配列から `event`（タイミング）と `command`（処理）を読み取る
- コマンドの内容を人が読みやすい日本語の説明に変換する

### バージョン情報

`build.gradle.kts` の `val` 定義や `implementation` から実際のバージョンを読み取り、
README の「技術スタック」「開発環境」セクションと照合する。

---

## 注意事項

- README の「概要」「スクリーンショット」「ダウンロード」「主な機能」「セットアップ」「ライセンス」「参考リンク」セクションはこのスキルの管轄外。これらは手動管理とし、一切変更しない。
- 既存の文体・フォーマット・表現スタイルを踏襲する。大幅な書き直しは行わない。
- 変更後は差分（変更前 → 変更後）を出力してユーザーに報告する。
