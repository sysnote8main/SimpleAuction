# Infrastructure Layer Implementation Guide

## 目的

ドメイン層とアプリケーション層で定義されたインターフェースの実装を作成する。

## 作成するファイル

### 1. JDBI DAOs (infrastructure/persistence/dao/)

既存のJava DAOをKotlinに変換:

- `AuctionDao.kt`
- `BidDao.kt`
- `PendingActionDao.kt`
- `MailItemDao.kt`
- `ReturnItemDao.kt`

### 2. RowMappers (infrastructure/persistence/mapper/)

JDBIのRowMapper実装:

- `AuctionRowMapper.kt`
- `BidRowMapper.kt`
- `PendingActionRowMapper.kt`
- `MailItemRowMapper.kt`
- `ReturnItemRowMapper.kt`

### 3. Repository実装 (infrastructure/persistence/)

ドメインのリポジトリインターフェースを実装:

- `JdbiAuctionRepository.kt`
- `JdbiBidRepository.kt`
- `JdbiPendingActionRepository.kt`
- `JdbiMailItemRepository.kt`
- `JdbiReturnItemRepository.kt`

### 4. DatabaseManager (infrastructure/persistence/)

HikariCP + Flyway + JDBIの初期化:

- `DatabaseManager.kt`
  - `@Inject` コンストラクタ
  - `initialize()` メソッド
  - `shutdown()` メソッド
  - `getJdbi()` メソッド

### 5. Transaction実装 (infrastructure/persistence/)

- `JdbiTransactionAdapter.kt`
  - `TransactionPort` を実装
  - JDBIのトランザクション管理

### 6. Clock実装 (infrastructure/adapter/)

- `SystemClockAdapter.kt`
  - `ClockPort` を実装
  - `System.currentTimeMillis()` を返す

### 7. Economyアダプター (infrastructure/adapter/economy/)

- `VaultEconomyAdapter.kt`
  - `EconomyPort` を実装
  - Vault APIを使用
  - `@Inject` で `Plugin` を受け取る

### 8. Mailアダプター (infrastructure/adapter/mail/)

- `BukkitMailAdapter.kt`
  - `MailPort` を実装
  - Bukkit APIでプレイヤーにアイテムを配送

### 9. ItemSerializerアダプター (infrastructure/adapter/itemserializer/)

- `BukkitItemSerializer.kt`
  - `ItemSerializerPort` を実装
  - Bukkit ItemStack ↔ Base64文字列

### 10. Configアダプター (infrastructure/adapter/config/)

- `PluginConfigAdapter.kt`
  - `AuctionUseCase.PluginConfigPort` を実装
  - config.ymlから値を読み取る
  - `@Inject` で `Plugin` を受け取る
  - `reload()` メソッド

- `MessageConfigAdapter.kt`
  - messages.ymlからメッセージを読み取る
  - `@Inject` で `Plugin` を受け取る

### 11. RecoveryManager (infrastructure/persistence/)

起動時リカバリ:

- `RecoveryManager.kt`
  - `@Inject` コンストラクタ
  - `recoverAll()` メソッド
  - Phase 1: pending actions再実行
  - Phase 2: 未配送メール配送
  - Phase 3: 未配送返品配送

### 12. MailManager (infrastructure/adapter/mail/)

アイテム配送キュー管理:

- `MailManager.kt`
  - `@Inject` コンストラクタ
  - `enqueue()` メソッド
  - `deliver()` メソッド
  - `deliverReturn()` メソッド

### 13. Utilities (infrastructure/util/)

- `TimeUtil.kt`
  - 時間フォーマット
- `PlayerUtil.kt`
  - Player名↔UUID変換

## 依存関係

### Dagger アノテーション

- `@Singleton`: 全マネージャー、DAO、アダプター
- `@Inject`: コンストラクタインジェクション
- `@Provides`: Dagger Moduleで提供

### 重要なポイント

1. **JDBI DAO**: SqlObjectアノテーションを使用 (`@SqlQuery`, `@SqlUpdate`, `@BindBean` など)
2. **RowMapper**: 各エンティティ用のマッパーを作成
3. **Repository実装**: JDBI DAOを使用してドメインのリポジトリを実装
4. **トランザクション**: `JdbiTransactionAdapter` で `jdbi.inTransaction()` を使用
5. **Dagger**: 全クラスに `@Singleton` と `@Inject` を付与

## 既存Javaファイルの参照場所

- `src/main/java/com/sysnote8/simpleauction/` に既存の実装がある
- これらをKotlinに変換しつつ、オニオンアーキテクチャの構造に合わせる

## コンパイル確認

全ファイル作成後、`./gradlew compileKotlin` でコンパイル確認
