# SimpleAuction

Minecraft Paper サーバー向けオークションプラグイン。
Yahoo!オークション風のコアメカニクスと Hypixel Skyblock の Auction House 風 GUI を備え、
クラッシュセーフな設計でサーバークラッシュ時のデータ不整合を防止します。

---

## 特徴

- **Yahoo!オークション風コア機能**: 期間固定オークション、入札単位制、自動延長、即決価格 (Buy It Now)
- **Hypixel Skyblock 風 GUI**: カテゴリフィルター、検索、ソート、ページネーション、入札/自動入札UI
- **自動入札 (Max Bid)**: 最高入札額を設定するだけで自動競り上げ
- **クラッシュセーフ設計**: トランザクション + ジャーナル + 起動時リカバリでデータ不整合を防止
- **経済連携**: Vault 対応経済プラグインと連携
- **マルチDB対応**: SQLite (単一サーバー) / MySQL (複数サーバープロキシ環境) 切替可能
- **手数料システム**: 出品手数料、落札手数料を設定可能
- **コンフィグ完備**: 全部の設定値を config.yml / messages.yml でカスタマイズ

---

## 必要環境

- Paper 1.26+ (推奨)
- Java 21+
- Vault + Vault対応経済プラグイン (EssentialsX Economy など)

---

## インストール

1. [Releases](https://github.com/sysnote8main/simpleauction/releases) から `SimpleAuction-<version>.jar` をダウンロード
2. `plugins/` フォルダに配置
3. サーバーを再起動
4. `plugins/SimpleAuction/config.yml` をお好みで編集
5. `/ah reload` で設定を反映

---

## 使い方

### コマンド

| コマンド | 説明 |
|----------|------|
| `/ah` | メインGUIを開く |
| `/ah sell <price> [buyNow] [duration]` | 手持ちアイテムを出品 (GUI省略版) |
| `/ah view <id>` | オークション詳細を表示 |
| `/ah mine` | 自分の出品一覧 |
| `/ah bids` | 自分の入札一覧 |
| `/ah cancel <id>` | 出品をキャンセル (入札なし時のみ) |
| `/ah reload` | 設定をリロード (OP用) |

### 権限

| ノード | デフォルト | 説明 |
|--------|-----------|------|
| `simpleauction.use` | true | 基本コマンド使用権限 |
| `simpleauction.create` | true | 出品権限 |
| `simpleauction.reload` | op | 設定リロード |
| `simpleauction.bypass.limit` | op | 出品上限無視 |

---

## 設定

`plugins/SimpleAuction/config.yml`:

```yaml
# データベース (sqlite または mysql)
database:
  type: sqlite

# オークション基本設定
auction:
  max-listings-per-player: 10
  default-duration: 24h
  bid-step: 100
  extension-time: 5m

# 手数料
fees:
  listing-fee: 0
  commission: 0.05
```

詳細は [plans/CONFIG.md](plans/CONFIG.md) を参照。

---

## 設計ドキュメント

`plans/` ディレクトリに関心ごとに分割した設計書があります:

| ファイル | 内容 |
|----------|------|
| [STRUCTURE.md](plans/STRUCTURE.md) | プロジェクト構成、モジュール責務、DI設計 |
| [DATABASE.md](plans/DATABASE.md) | テーブル定義、Flyway、JDBI DAO |
| [ARCHITECTURE.md](plans/ARCHITECTURE.md) | ロック戦略、クラッシュセーフ、起動時リカバリ |
| [SERVICE.md](plans/SERVICE.md) | ビジネスロジック詳細と実装コード |
| [GUI.md](plans/GUI.md) | Skyblock風UIの画面設計 |
| [COMMANDS.md](plans/COMMANDS.md) | コマンド一覧と権限設計 |
| [CONFIG.md](plans/CONFIG.md) | 設定ファイル全容 |
| [TESTING.md](plans/TESTING.md) | テスト戦略、JUnit、Mockito、H2結合テスト |
| [CI.md](plans/CI.md) | GitHub Actions ワークフロー |

---

## ビルド

```bash
# ビルド + テスト
./gradlew build test

# JAR生成 (依存関係同梱)
./gradlew shadowJar

# 生成されたJAR
ls build/libs/SimpleAuction-*.jar
```

---

## 開発

### プロジェクト構造

- **Java 21+** / **Paperweight Userdev** / **Gradle Kotlin DSL**
- **DI**: Google Guice (Singleton + AssistedInject)
- **DB**: JDBI 3.x + Flyway + HikariCP (SQLite / MySQL)
- **経済**: Vault API
- **テスト**: JUnit 5 + Mockito + H2

### テスト

```bash
./gradlew test
open build/reports/tests/test/index.html
```

---

## ライセンス

MIT License — 詳細は [LICENSE](LICENSE) を参照。

Copyright (c) 2026 sysnote8main
