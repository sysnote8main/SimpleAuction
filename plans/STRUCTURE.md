# SimpleAuction — プロジェクト構造

> パッケージ構成・モジュール責務・DI設計・レイヤー図

---

## プロジェクトツリー

```
simpleauction/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradle/
│   └── libs.versions.toml
├── plans/
│   ├── STRUCTURE.md
│   ├── DATABASE.md
│   ├── ARCHITECTURE.md
│   ├── SERVICE.md
│   ├── GUI.md
│   ├── COMMANDS.md
│   └── CONFIG.md
└── src/
    └── main/
        ├── java/com/github/sysnote8main/simpleauction/
        │   ├── SimpleAuctionPlugin.java
        │   ├── di/
        │   │   ├── PluginModule.java
        │   │   └── PluginInjector.java
        │   ├── command/
        │   │   ├── AuctionCommand.java
        │   │   └── AuctionTabCompleter.java
        │   ├── gui/
        │   │   ├── AuctionBrowserGUI.java
        │   │   ├── AuctionDetailGUI.java
        │   │   ├── CreateAuctionGUI.java
        │   │   ├── MyAuctionsGUI.java
        │   │   ├── MyBidsGUI.java
        │   │   ├── GUIListener.java
        │   │   └── util/
        │   │       ├── ItemBuilder.java
        │   │       └── PaginationHelper.java
        │   ├── auction/
        │   │   ├── AuctionLockManager.java
        │   │   ├── AuctionManager.java
        │   │   ├── BidManager.java
        │   │   ├── AuctionScheduler.java
        │   │   └── AuctionFeeCalculator.java
        │   ├── model/
        │   │   ├── Auction.java (Builder)
        │   │   ├── Bid.java (Builder)
        │   │   ├── PendingAction.java
        │   │   ├── MailItem.java
        │   │   ├── ReturnItem.java
        │   │   ├── AuctionStatus.java
        │   │   ├── AuctionCategory.java
        │   │   ├── SortType.java
        │   │   └── CreateAuctionRequest.java
        │   ├── storage/
        │   │   ├── DatabaseManager.java
        │   │   ├── RecoveryManager.java
        │   │   ├── MailManager.java
        │   │   └── dao/
        │   │       ├── AuctionDao.java
        │   │       ├── BidDao.java
        │   │       ├── PendingActionDao.java
        │   │       ├── MailItemDao.java
        │   │       └── ReturnItemDao.java
        │   ├── economy/
        │   │   ├── EconomyManager.java (interface)
        │   │   └── VaultEconomyProvider.java
        │   ├── config/
        │   │   ├── PluginConfig.java
        │   │   └── MessageConfig.java
        │   └── util/
        │       ├── ItemSerializer.java
        │       ├── TimeUtil.java
        │       └── PlayerUtil.java
        └── resources/
            ├── plugin.yml
            ├── config.yml
            ├── messages.yml
            └── db/migration/
                ├── sqlite/
                │   ├── V1__create_auctions_table.sql
                │   ├── V2__create_bids_table.sql
                │   ├── V3__create_pending_actions.sql
                │   └── V4__create_mail_and_returns.sql
                └── mysql/
                    ├── V1__create_auctions_table.sql
                    ├── V2__create_bids_table.sql
                    ├── V3__create_pending_actions.sql
                    └── V4__create_mail_and_returns.sql
```

---

## レイヤー図

```
┌───────────────────────────────────────────────────────────┐
│  SimpleAuctionPlugin (onEnable → onDisable)                │
├───────────────────────────────────────────────────────────┤
│                                                           │
│  ┌─────────────────────────────────────────────────┐     │
│  │            Presentation Layer                     │     │
│  │  [Command] → [GUI Holder] → [GUI Listener]      │     │
│  └──────────────────┬──────────────────────────────┘     │
│                     │                                    │
│  ┌──────────────────▼──────────────────────────────┐     │
│  │            Service / Business Layer               │     │
│  │  [AuctionManager] [BidManager] [FeeCalculator]   │     │
│  │  [AuctionScheduler]                              │     │
│  └──────────────────┬──────────────────────────────┘     │
│                     │                                    │
│  ┌──────────────────▼──────────────────────────────┐     │
│  │            Infrastructure Layer                   │     │
│  │  [AuctionLockManager] [RecoveryManager]          │     │
│  │  [MailManager] [ItemSerializer]                  │     │
│  └──────────────────┬──────────────────────────────┘     │
│                     │                                    │
│  ┌──────────────────▼──────────────────────────────┐     │
│  │            Repository Layer                       │     │
│  │  [DatabaseManager] [DAO x5] [Flyway] [HikariCP] │     │
│  └──────────────────┬──────────────────────────────┘     │
│                     │                                    │
│  ┌──────────────────▼──────────────────────────────┐     │
│  │            External Dependency Layer              │     │
│  │  [SQLite/MySQL] [Vault] [Paper API]              │     │
│  └─────────────────────────────────────────────────┘     │
│                                                           │
└───────────────────────────────────────────────────────────┘
```

---

## モジュール責務

### di/ — Dependency Injection

| クラス | 責務 |
|--------|------|
| `PluginModule` | Guice Module。全バインディングを定義。FactoryはAssistedInject |
| `PluginInjector` | Injectorへの静的なアクセスポイント。原則使わないが、Listener等DI外からのアクセス用 |

### command/ — コマンド処理

| クラス | 責務 |
|--------|------|
| `AuctionCommand` | `/ah` コマンドのルーター。サブコマンドを各GUI/Mgrに委譲 |
| `AuctionTabCompleter` | Tab補完: サブコマンド名、オークションID、金額等 |

### gui/ — GUI (InventoryHolder)

| クラス | 責務 |
|--------|------|
| `AuctionBrowserGUI` | Skyblock風メイン閲覧画面。カテゴリフィルター×ページネーション |
| `AuctionDetailGUI` | 個別オークション詳細 + 入札/即決/自動入札ボタン |
| `CreateAuctionGUI` | 手持ちインベントリから出品アイテムを選択 + 価格/期間設定 |
| `MyAuctionsGUI` | 自分の出品一覧 + キャンセルボタン |
| `MyBidsGUI` | 自分が入札中の一覧 + 金額更新 |
| `GUIListener` | `InventoryClickEvent` を各Holderに振り分け |
| `ItemBuilder` | 各画面で使うアイテムスタック生成ユーティリティ |
| `PaginationHelper` | ページネーション共通計算 |

### auction/ — ビジネスロジック

| クラス | 責務 |
|--------|------|
| `AuctionLockManager` | オークション単位の排他Mutex (`ConcurrentHashMap<UUID, ReentrantLock>`) |
| `AuctionManager` | 出品作成、即決、完了、キャンセル。DB→Economy順序でatomic実行 |
| `BidManager` | 通常入札、自動入札設定、自動入札エンジン。Lock内でDB→Economy |
| `AuctionScheduler` | 2秒間隔の定期完了チェック。20件バッチ処理 |
| `AuctionFeeCalculator` | 出品手数料、落札手数料の計算 |

### model/ — データモデル

| クラス | 責務 |
|--------|------|
| `Auction` | オークションエンティティ (Builderパターン)。状態+時間の問合せメソッドを持つ |
| `Bid` | 入札エンティティ (Builder) |
| `PendingAction` | Vault操作ジャーナル (WITHDRAW/DEPOSIT/REFUND) |
| `MailItem` | オフラインプレイヤーへのアイテム配送キュー |
| `ReturnItem` | 出品者への返品キュー |
| `AuctionStatus` | enum: ACTIVE, COMPLETED, CANCELLED |
| `AuctionCategory` | enum: ALL, WEAPON, ARMOR, TOOL, MATERIAL, FOOD... |
| `SortType` | enum: PRICE_ASC, PRICE_DESC, TIME_ASC, TIME_DESC |
| `CreateAuctionRequest` | 出品作成リクエストの値オブジェクト |

### storage/ — データ永続化

| クラス | 責務 |
|--------|------|
| `DatabaseManager` | HikariCP + Flyway + JDBI の初期化。DB種別(SQLite/MySQL)切替 |
| `RecoveryManager` | 起動時リカバリ: pending_actions再試行 / mail配送 / return配送 |
| `MailManager` | アイテム配送キュー管理。エンキュー/デリバー/未配送確認 |
| `AuctionDao` | JDBI DAO: auctions テーブル操作 |
| `BidDao` | JDBI DAO: bids テーブル操作 |
| `PendingActionDao` | JDBI DAO: pending_actions |
| `MailItemDao` | JDBI DAO: mail_items |
| `ReturnItemDao` | JDBI DAO: return_items |

### economy/ — 経済連携

| クラス | 責務 |
|--------|------|
| `EconomyManager` | 経済操作のインターフェース (hasBalance/withdraw/deposit/format) |
| `VaultEconomyProvider` | Vault API 実装 |

### config/ — 設定

| クラス | 責務 |
|--------|------|
| `PluginConfig` | config.yml マッピング。reload対応。時間文字列パーサ内蔵 |
| `MessageConfig` | messages.yml マッピング |

### util/ — ユーティリティ

| クラス | 責務 |
|--------|------|
| `ItemSerializer` | ItemStack ↔ Base64文字列。Paper 1.26+新API対応 |
| `TimeUtil` | 残り時間のフォーマット ("2h 30m" / "残り3分") |
| `PlayerUtil` | Player名↔UUID変換、Online/Offline判定 |

---

## DI設計 (Guice)

### スコープ設計

| スコープ | 生存期間 | 該当クラス |
|----------|----------|-----------|
| `@Singleton` | プラグイン稼働中 | 全Manager, DAO, Config, LockManager, Scheduler, DatabaseManager, Command |
| `@Assisted` (Factory) | プレイヤー操作ごと | GUI Holder (Playerパラメータを注入) |
| 無指定 | 呼出ごと | DTO, Requestクラス |

### PluginModule バインディング一覧

```java
// === プラグイン ===
bind(SimpleAuctionPlugin.class).toInstance(plugin)
bind(Logger.class).toInstance(plugin.getLogger())
bind(Plugin.class).toInstance(plugin)  // abstract化

// === Config === (Singleton)
bind(PluginConfig.class).in(Singleton.class)
bind(MessageConfig.class).in(Singleton.class)

// === Infrastructure === (Singleton)
bind(DatabaseManager.class).in(Singleton.class)
bind(AuctionLockManager.class).in(Singleton.class)
bind(RecoveryManager.class).in(Singleton.class)
bind(MailManager.class).in(Singleton.class)

// === Economy === (Singleton)
bind(EconomyManager.class).to(VaultEconomyProvider.class).in(Singleton.class)

// === Business === (Singleton)
bind(AuctionManager.class).in(Singleton.class)
bind(BidManager.class).in(Singleton.class)
bind(AuctionScheduler.class).in(Singleton.class)
bind(AuctionFeeCalculator.class).in(Singleton.class)

// === Command === (Singleton)
bind(AuctionCommand.class).in(Singleton.class)

// === DAO === (Singleton, providerメソッド経由)
@Provides @Singleton AuctionDao → jdbi.onDemand(AuctionDao.class)
@Provides @Singleton BidDao → jdbi.onDemand(BidDao.class)
@Provides @Singleton PendingActionDao → jdbi.onDemand(PendingActionDao.class)
@Provides @Singleton MailItemDao → jdbi.onDemand(MailItemDao.class)
@Provides @Singleton ReturnItemDao → jdbi.onDemand(ReturnItemDao.class)

// === GUI Holder Factory (AssistedInject) ===
install(new FactoryModuleBuilder()
    .implement(AuctionBrowserGUI.class, AuctionBrowserGUI.class)
    .build(AuctionBrowserGUI.Factory.class))
// ... 各Holderに同様のFactory登録
```

### SimpleAuctionPlugin.onEnable フロー

```
Plugin.onEnable()
  ├─ saveDefaultConfig(), saveResource("messages.yml")
  ├─ Guice.createInjector(new PluginModule(this))
  ├─ DatabaseManager.initialize()
  │   ├─ HikariCP DataSource (SQLite or MySQL)
  │   ├─ Flyway.migrate()
  │   └─ Jdbi.create()
  ├─ RecoveryManager.recoverAll()
  │   ├─ recoverPendingActions()
  │   ├─ deliverPendingMails()
  │   └─ deliverReturnItems()
  ├─ AuctionScheduler.start()
  ├─ コマンド登録 (setExecutor, setTabCompleter)
  ├─ イベントリスナー登録 (GUIListener, PlayerJoinListener)
  └─ logger.info("SimpleAuction enabled")
```

### SimpleAuctionPlugin.onDisable フロー

```
Plugin.onDisable()
  ├─ AuctionScheduler.stop()
  ├─ DatabaseManager.shutdown()  (HikariCP close)
  └─ logger.info("SimpleAuction disabled")
```
