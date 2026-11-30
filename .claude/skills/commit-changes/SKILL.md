---
name: commit-changes
description: 指定された変更を、プロジェクトの commit メッセージ形式に従って、変更のまとまりごとの小さな commit にする。修正を原因の commit に統合する fixup / autosquash と、pre-commit フックによる中止（自動整形・レビュー FAIL）にも対応する。/dev-flow の実装・テスト工程で使う。「commit して」「変更をコミットして」のような依頼でも起動する。
allowed-tools: Bash, Read
---

# commit の作成

commit メッセージの形式と言語は、プロジェクトの `.claude/dev-flow.md`（プロファイル）の「基本」節から読む。
プロファイルがなければ、直近の `git log --oneline -20` の書き方に合わせる。

## 引数

| 引数 | 意味 |
|---|---|
| なし（既定） | 新しい commit を作る |
| `fixup <原因の commit>` | 修正を、原因になった commit への fixup commit として記録する |
| `autosquash --base <起点ブランチ>` | 記録した fixup commit を、それぞれの原因の commit に統合する |

## commit の粒度

- **1つの commit に1つの目的**（例: 「UseCase が保存名を返す」「ViewModel に多重実行ガードを追加」）。
  大きすぎる commit は避ける。目的の違う変更は、パスを分けてステージし、別々の commit にする
- テストは、対応する実装と同じ commit か、その直後の commit に入れる

## 入力

- commit の目的（例: 「実装」「ルール・スキル更新の反映」）と内容の要約
- 含めるファイル（指定がなければ現在の変更すべて。ただし下記の除外に従う）

---

## ステップ1: 変更の確認とステージ

```bash
git status --porcelain
git diff --stat HEAD
```

- 含めるファイルを**パスを指定して**ステージする（`git add -A` で無差別に入れない）
- 次は含めない: 機密ファイル（`.env`、`local.properties`、`google-services.json`、鍵・証明書など）、
  ビルド成果物、一時ファイル。該当があれば報告する
- 目的が異なる変更（例: 実装とルール更新）が混在する場合は、呼び出し元の指示に従って分ける

## ステップ2: メッセージを作る

- プロファイルの形式に従う（例: `<type>: <日本語の要約>`）。type は変更の性質で選ぶ
- 1行目は変更の要点を簡潔に。必要なら空行の後に本文で「何を・なぜ」を箇条書きする
- セッションの指示（system 等）で commit の帰属表示（Co-Authored-By 等）が指定されている場合は、その指示どおり末尾に付ける

## ステップ3: commit する

```bash
git commit -F - <<'EOF'
<メッセージ>
EOF
```

/dev-flow（開発エージェント）の中から呼ばれた場合は、プロファイルの「commit」節に定義された環境変数を付けて
commit する（例: `DEV_FLOW_SKIP_RULES_REVIEW=1 git commit -F - …`。fixup commit も同様）。pre-commit の重い処理を
省くための指定で、省いた検査は /dev-flow のレビュー工程で行われる。人の依頼で直接呼ばれた場合は付けない。

### pre-commit フックで中止された場合

| 状況 | 対応 |
|---|---|
| フックが自動整形してファイルを変更・再ステージした旨を出して中止 | 整形差分を `git diff --cached --stat` で確認し、**1回だけ**同じメッセージで commit を再実行する |
| フックのレビューで FAIL（規約違反等）が出て中止 | 再試行しない。フックの出力（FAIL の項目・修正案）をそのまま返す |
| フックの実行環境エラー（コマンド不在・ネットワーク等） | 再試行しない。エラー内容を返す |

- **`--no-verify` は使わない**（ユーザーが明示的に指示した場合を除く）
- 既存の commit の書き換えは、下記「修正を原因の commit に統合する」の手順でのみ行う
  （それ以外の `--amend` や rebase は、ユーザーが明示的に指示した場合を除いて行わない）

---

## 修正を原因の commit に統合する（fixup / autosquash）

レビューやテストの指摘で修正が必要になった場合は、修正用の commit を履歴に残さず、**原因になった commit を
上書きする**。

### 1. 原因の commit を特定する

```bash
git log --oneline <起点>..HEAD
git log -L <開始行>,<終了行>:<ファイル> --oneline <起点>..HEAD   # 該当箇所を最後に変更した commit
```

### 2. push 済みでないことを確認する

```bash
git branch -r --contains <原因の commit>    # 出力があれば push 済み
```

**push 済みの commit は書き換えない。** その場合は通常の新しい commit（例: `fix: …`）として記録する。

### 3. fixup commit を作る（`fixup <原因の commit>`）

修正をステージし、`git commit --fixup=<原因の commit>` で commit する（pre-commit は通常どおり動く）。

### 4. 統合する（`autosquash --base <起点>`）

```bash
git status --porcelain                                  # 未 commit の変更が残っていないこと
git rebase --autosquash <起点>                         # Git 2.44 以降は -i なしで動く
git log --oneline <起点>..HEAD                          # fixup! の commit が残っていないこと
```

- 衝突した場合は `git rebase --abort` で元に戻し、状況を返す（自分で衝突を解消して進めない）
- 統合した結果（書き換わった commit の一覧）を報告する

---

## 出力形式

```markdown
## commit 結果
- 結果: 成功 / 中止（理由）
- commit: <短縮ハッシュ> <1行目>（fixup / autosquash の場合は、統合先の commit と統合後の commit 一覧）
- 含めたファイル: <件数>（主なもの）
- 除外したファイル: なし / <ファイルと理由>
- フックの出力: <中止時のみ、FAIL 項目の要約>
```
