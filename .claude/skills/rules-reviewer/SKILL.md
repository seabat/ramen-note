---
name: rules-reviewer
description: .claude/rules/ 配下の全ルール（コーディング規約・UI/UX・Compose/KMP の落とし穴・過去のデグレ再発防止チェック等）に、現在の差分（git diff）が準拠しているかを各ルールの「判定基準」節に従ってレビューする。commit 前のルール準拠確認、pre-commit フック、code-reviewer エージェントから呼ばれる。
allowed-tools: Read, Glob, Bash
---

# ルール準拠レビュー

`.claude/rules/` に定義されたルールに、現在の差分が準拠しているかを静的にレビューする。
すべての出力は日本語で行う。**このスキルは修正を行わない**（指摘と修正案の提示のみ）。

判定基準（どのファイルが対象か・何を確認するか・必須か推奨か）は**各ルールファイル側**に持たせている。
本スキルはそれを読んで機械的に適用するだけなので、ルールを追加・変更しても本ファイルの変更は不要。

---

## 引数

| 引数 | 意味 |
|---|---|
| `--staged` | `git diff --cached` のみを対象にし、最終行に判定マーカーを出力する（`.githooks/pre-commit` 用） |
| `--base <branch>` | 未 commit の変更がない場合の比較基準ブランチ（例 `develop`） |

---

## ステップ1: 差分の取得

**`--staged` 指定時**は `git diff --cached` のみを無条件に対象にする（commit される内容だけを見るため。
未ステージの変更まで見ると誤ってブロックしうる）。

**それ以外**は `git status --porcelain` を確認する。

- 出力があれば（未 commit の変更がある）→ `git diff HEAD`
- 出力がなければ → `git diff <基準>...HEAD`。基準は `--base` 指定があればそれ、なければ
  `.claude/dev-flow.md` の「ブランチ」節の開発ブランチ（未定義なら `develop`。Git Flow の feature ブランチの起点）。
  ローカルになければ `origin/<開発ブランチ>` を使う。使った基準は報告に明記する

> 新規追加ファイル（untracked）は `git diff` に出ないため、`git status --porcelain` の `??` 行から
> 別途対象に含め、内容を Read で確認する。

---

## ステップ2: ルールと判定基準の読み込み

1. `.claude/rules/*.md` を Glob ですべて列挙する
2. 各ファイルの「## 判定基準（rules-reviewer）」節を読む。この節を持たないファイルは対象外とする
3. 節内の「**チェック対象ファイル**」と、差分に含まれるファイルパス・内容を照合する
   - 対象が「なし」と明記されたルールはスキップする
   - `regression-patterns.md` のように、セクションごと（`CHECK-N`）に対象ファイルが書かれている
     ルールは、セクション単位で照合する
4. 該当しないルール（セクション）は「対象外」とし、チェック項目は列挙しない

判定の根拠を理解するため、該当したルールは判定基準節だけでなく**本文も読む**こと。

---

## ステップ3: チェックの実施

該当したルールのチェック項目を、**差分で追加・変更された行**に対して確認する。
変更されていない既存行の違反は対象外とする（既存コードに残る違反で commit が止まらないようにするため）。
ただし「Contract・実装・Mock が揃っているか」「DI に登録されているか」のように、変更が既存ファイルとの
整合を要求する項目は、必要な範囲で既存ファイルも読んで判定する。

各項目を次のように判定する。

| 判定 | 意味 |
|---|---|
| ✅ PASS | 項目を満たしている |
| ❌ FAIL | **必須**項目に違反している |
| ⚠️ WARN | **推奨**項目に違反している、または必須項目だが差分だけでは判断できない |
| - | 差分がその項目に関係しない |

---

## ステップ4: 結果の報告

ルールごと（`regression-patterns.md` は `CHECK-N` ごと）に見出しを立て、対象外・PASS・FAIL・WARN を報告する。
FAIL・WARN には**項目 ID**・問題箇所（ファイルパス・該当箇所）・修正案を示す。

```
## ルール準拠レビュー結果（比較基準: git diff HEAD）

### coding-conventions
| ID | 判定 | 詳細 |
|----|------|------|
| CC-1 | ✅ PASS | ShopViewModel は Contract + 実装 + Mock が揃っている |

### di-koin
| ID | 判定 | 詳細 |
|----|------|------|
| DI-1 | ❌ FAIL | ShopUseCase が DomainModule.kt に未登録 |
修正案: single<ShopUseCaseContract> { ShopUseCase(get()) } を追加

### ui-ux
| ID | 判定 | 詳細 |
|----|------|------|
| UX-5 | ⚠️ WARN | ShopScreen.kt: Color.Blue を直書き。colorScheme.primary を推奨 |

### regression-patterns / CHECK-1
(対象外: 差分に HistoryScreen.kt が含まれないため)

### 集計
FAIL: 1 / WARN: 1
```

**`--staged` 指定時**は、上記に加えて**必ず最後の1行**に次のいずれかを出力する。
`.githooks/pre-commit` がこの行を機械的に判定するため、文言・大文字小文字を変えないこと。
WARN は commit を止めないため PASS 扱いとし、FAIL が1件でもあれば FAIL とする。

```
RULES_REVIEW_RESULT: PASS
RULES_REVIEW_RESULT: FAIL
```
