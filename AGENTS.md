# AGENTS.md

このプロジェクトのAIエージェント向けガイドラインです。

## プロジェクト概要

SimpleAuction は Paper 1.26+ 向けのオークションプラグインです。
Yahoo!オークション風のコア機能と Hypixel Skyblock の Auction House 風 GUI を備えます。

## 設計ドキュメント

設計の詳細は `plans/` ディレクトリに関心ごとに分割してあります。
実装を始める前に必ず参照してください。

- `plans/STRUCTURE.md` — プロジェクト構成、モジュール責務、DI設計
- `plans/DATABASE.md` — DB設計、マイグレーション、DAO
- `plans/ARCHITECTURE.md` — ロック戦略、クラッシュセーフ、起動時リカバリ
- `plans/SERVICE.md` — ビジネスロジック詳細
- `plans/GUI.md` — GUI設計
- `plans/COMMANDS.md` — コマンド・権限
- `plans/CONFIG.md` — config.yml 全項目
- `plans/TESTING.md` — テスト戦略
- `plans/CI.md` — CI/CD

## 技術スタック

| 項目 | 採用技術 |
|------|----------|
| プラットフォーム | Paper 1.26+ (Paperweight Userdev) |
| Java | 21+ |
| ビルド | Gradle (Kotlin DSL) + Paperweight |
| DI | Google Guice 7.x + AssistedInject |
| DB | JDBI 3.x + Flyway + HikariCP |
| DB種類 | SQLite / MySQL (設定切替) |
| 経済 | Vault (soft dependency) |
| テスト | JUnit 5 + Mockito + H2 |
| CI | GitHub Actions |

## DI設計

- 全Manager/DAO/Config/Command は `@Singleton`
- GUI Holderは `@AssistedInject` FactoryでPlayer単位に生成
- `PluginModule.java` に全バインディングを集約

## クラッシュセーフ

- 全クリティカルパスは `AuctionLockManager` で排他制御
- DBトランザクション → Vault経済操作 の順序で実行
- `pending_actions` テーブルで経済操作をジャーナル
- 起動時 `RecoveryManager` が未完了処理をリカバリ

## コーディング規約

- Java 21+
- Builderパターンでモデルクラスを構築 (Lombok不使用)
- インターフェース分離 (EconomyManagerはinterface)
- JDBI DAOは `Handle` 受け取り版と `@Bind` 版の両方を提供
- テストは JUnit 5 + Mockito + H2 (DB層)

## 開発フロー

- 各Phase（設計・実装・テスト・リファクタリングなど）の完了ごとに、以下の手順を必ず行うこと：
  1. `CHANGELOG.md` にそのPhaseで行った変更を追記する
  2. 変更をコミットする（コミットメッセージは変更内容がわかるように簡潔に書く）
- Phaseは細かく区切り、1Phase＝1コミットを原則とする
