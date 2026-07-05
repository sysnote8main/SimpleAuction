# SimpleAuction — データベース設計

> テーブル定義、Flywayマイグレーション、JDBI DAO、起動時リカバリ用テーブル

---

## テーブル一覧

| # | テーブル | 責務 | v1からの追加 |
|---|----------|------|-------------|
| 1 | `auctions` | オークション本体 | (既存) |
| 2 | `bids` | 入札履歴 | (既存) |
| 3 | `pending_actions` | Vault経済操作のジャーナル | ★ NEW |
| 4 | `mail_items` | オフラインプレイヤーへのアイテム配送キュー | ★ NEW |
| 5 | `return_items` | 出品者への返品キュー | ★ NEW |

---

## ER図

```
┌──────────────────┐       ┌─────────────────────┐
│    auctions      │       │       bids           │
├──────────────────┤       ├─────────────────────┤
│ id (PK, UUID)    │◄──────│ id (PK, BIGINT)     │
│ seller_uuid      │  1:N  │ auction_id (FK)     │
│ item_data (TEXT) │       │ bidder_uuid         │
│ amount           │       │ amount (DECIMAL)    │
│ start_price      │       │ is_auto_bid (BOOL)  │
│ buy_now_price    │       │ max_bid (DECIMAL)   │
│ current_bid      │       │ created_at (BIGINT) │
│ bidder_uuid      │       └─────────────────────┘
│ category         │
│ status           │       ┌─────────────────────┐
│ start_time       │       │  pending_actions    │
│ end_time         │       ├─────────────────────┤
│ is_extended      │       │ id (PK, BIGINT)     │
│ created_at       │◄──────│ auction_id          │
│ updated_at       │  1:N  │ action_type         │
└──────────────────┘       │ player_uuid         │
       │                    │ amount (DECIMAL)    │
       │ 1:N               │ status              │
       ▼                    │ created_at          │
┌──────────────────┐       │ completed_at        │
│   mail_items     │       │ error_message (TEXT)│
├──────────────────┤       └─────────────────────┘
│ id (PK, BIGINT)  │
│ player_uuid      │       ┌─────────────────────┐
│ item_data (TEXT) │       │   return_items      │
│ reason           │       ├─────────────────────┤
│ created_at       │       │ id (PK, BIGINT)     │
│ claimed (BOOL)   │       │ player_uuid         │
└──────────────────┘       │ item_data (TEXT)    │
                            │ reason              │
                            │ created_at          │
                            │ claimed (BOOL)      │
                            └─────────────────────┘
```

---

## DDL

### V1: auctions

```sql
-- SQLite (src/main/resources/db/migration/sqlite/V1__create_auctions_table.sql)
CREATE TABLE IF NOT EXISTS auctions (
    id VARCHAR(36) PRIMARY KEY,
    seller_uuid VARCHAR(36) NOT NULL,
    item_data TEXT NOT NULL,                    -- Base64 serialized ItemStack
    amount INT NOT NULL DEFAULT 1,
    start_price DECIMAL(15,2) NOT NULL,
    buy_now_price DECIMAL(15,2),                -- NULL = no BIN
    current_bid DECIMAL(15,2),                  -- NULL = no bids yet
    bidder_uuid VARCHAR(36),                    -- NULL = no bids yet
    category VARCHAR(32) NOT NULL DEFAULT 'OTHER',
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',  -- ACTIVE, COMPLETED, CANCELLED
    start_time BIGINT NOT NULL,                 -- Unix millis
    end_time BIGINT NOT NULL,
    is_extended BOOLEAN NOT NULL DEFAULT 0,
    created_at BIGINT NOT NULL,
    updated_at BIGINT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_auctions_status ON auctions(status);
CREATE INDEX IF NOT EXISTS idx_auctions_end_time ON auctions(end_time);
CREATE INDEX IF NOT EXISTS idx_auctions_seller ON auctions(seller_uuid);
```

```sql
-- MySQL (src/main/resources/db/migration/mysql/V1__create_auctions_table.sql)
CREATE TABLE IF NOT EXISTS auctions (
    id VARCHAR(36) PRIMARY KEY,
    seller_uuid VARCHAR(36) NOT NULL,
    item_data TEXT NOT NULL,
    amount INT NOT NULL DEFAULT 1,
    start_price DECIMAL(15,2) NOT NULL,
    buy_now_price DECIMAL(15,2) NULL,
    current_bid DECIMAL(15,2) NULL,
    bidder_uuid VARCHAR(36) NULL,
    category VARCHAR(32) NOT NULL DEFAULT 'OTHER',
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    start_time BIGINT NOT NULL,
    end_time BIGINT NOT NULL,
    is_extended BOOLEAN NOT NULL DEFAULT 0,
    created_at BIGINT NOT NULL,
    updated_at BIGINT NOT NULL,
    INDEX idx_status (status),
    INDEX idx_end_time (end_time),
    INDEX idx_seller (seller_uuid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

### V2: bids

```sql
-- SQLite
CREATE TABLE IF NOT EXISTS bids (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    auction_id VARCHAR(36) NOT NULL REFERENCES auctions(id),
    bidder_uuid VARCHAR(36) NOT NULL,
    amount DECIMAL(15,2) NOT NULL,
    is_auto_bid BOOLEAN NOT NULL DEFAULT 0,
    max_bid DECIMAL(15,2),                     -- NULL for manual bids
    created_at BIGINT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_bids_auction_id ON bids(auction_id);
CREATE INDEX IF NOT EXISTS idx_bids_bidder ON bids(bidder_uuid);
```

```sql
-- MySQL
CREATE TABLE IF NOT EXISTS bids (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    auction_id VARCHAR(36) NOT NULL,
    bidder_uuid VARCHAR(36) NOT NULL,
    amount DECIMAL(15,2) NOT NULL,
    is_auto_bid BOOLEAN NOT NULL DEFAULT 0,
    max_bid DECIMAL(15,2) NULL,
    created_at BIGINT NOT NULL,
    INDEX idx_auction_id (auction_id),
    INDEX idx_bidder (bidder_uuid),
    FOREIGN KEY (auction_id) REFERENCES auctions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

### V3: pending_actions (NEW)

```sql
-- SQLite
CREATE TABLE IF NOT EXISTS pending_actions (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    auction_id VARCHAR(36) NOT NULL,
    action_type VARCHAR(16) NOT NULL,           -- WITHDRAW, DEPOSIT, REFUND
    player_uuid VARCHAR(36) NOT NULL,
    amount DECIMAL(15,2) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',  -- PENDING, COMPLETED, FAILED
    created_at BIGINT NOT NULL,
    completed_at BIGINT,
    error_message TEXT
);

CREATE INDEX IF NOT EXISTS idx_pending_status ON pending_actions(status);
CREATE INDEX IF NOT EXISTS idx_pending_auction ON pending_actions(auction_id);
```

```sql
-- MySQL
CREATE TABLE IF NOT EXISTS pending_actions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    auction_id VARCHAR(36) NOT NULL,
    action_type VARCHAR(16) NOT NULL,
    player_uuid VARCHAR(36) NOT NULL,
    amount DECIMAL(15,2) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    created_at BIGINT NOT NULL,
    completed_at BIGINT NULL,
    error_message TEXT NULL,
    INDEX idx_status (status),
    INDEX idx_auction (auction_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

### V4: mail_items + return_items (NEW)

```sql
-- SQLite
CREATE TABLE IF NOT EXISTS mail_items (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    player_uuid VARCHAR(36) NOT NULL,
    item_data TEXT NOT NULL,
    reason VARCHAR(32) NOT NULL,                -- WINNING_BID, RETURN, CANCELLED
    created_at BIGINT NOT NULL,
    claimed BOOLEAN NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS return_items (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    player_uuid VARCHAR(36) NOT NULL,
    item_data TEXT NOT NULL,
    reason VARCHAR(32) NOT NULL,                -- NO_BID, CANCELLED, CRASH_RECOVERY
    created_at BIGINT NOT NULL,
    claimed BOOLEAN NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_mail_player ON mail_items(player_uuid, claimed);
CREATE INDEX IF NOT EXISTS idx_return_player ON return_items(player_uuid, claimed);
```

```sql
-- MySQL
CREATE TABLE IF NOT EXISTS mail_items (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    player_uuid VARCHAR(36) NOT NULL,
    item_data TEXT NOT NULL,
    reason VARCHAR(32) NOT NULL,
    created_at BIGINT NOT NULL,
    claimed BOOLEAN NOT NULL DEFAULT 0,
    INDEX idx_player (player_uuid, claimed)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS return_items (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    player_uuid VARCHAR(36) NOT NULL,
    item_data TEXT NOT NULL,
    reason VARCHAR(32) NOT NULL,
    created_at BIGINT NOT NULL,
    claimed BOOLEAN NOT NULL DEFAULT 0,
    INDEX idx_player (player_uuid, claimed)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

---

## Flyway構成

```
src/main/resources/db/migration/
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

MySQLとSQLiteで別ディレクトリにしている理由:

- 方言の差が大きい (AUTO_INCREMENT / AUTOINCREMENT, FOREIGN KEY制約など)
- Flywayのプレースホルダーで頑張るより分離したほうがメンテしやすい
- 設定値 `database.type: sqlite|mysql` で切り替え

```java
// DatabaseManager.java — Flyway実行箇所
String dbType = config.getDatabaseType(); // "sqlite" or "mysql"
Flyway.configure()
    .dataSource(dataSource)
    .locations("classpath:db/migration/" + dbType)
    .load()
    .migrate();
```

---

## JDBI DAO設計

### 基本パターン

```java
// DAOインターフェース
public interface AuctionDao {
    // handleを受け取るバージョン (トランザクション内で使う)
    @SqlUpdate("INSERT INTO auctions (...) VALUES (:id, ...)")
    void insert(@BindHandle Handle handle, @BindBean Auction auction);

    // handle不要版 (単一クエリ)
    @SqlQuery("SELECT * FROM auctions WHERE id = :id")
    @RegisterRowMapper(AuctionMapper.class)
    Optional<Auction> findById(@Bind("id") UUID id);
}
```

### AuctionDao — 主要クエリ一覧

```java
public interface AuctionDao {

    // === C(U) ===
    void insert(Handle handle, @BindBean Auction auction);
    void updateBid(Handle handle, UUID id, double amount, UUID bidder, long now);
    void updateStatus(Handle handle, UUID id, String status, long now);
    void extendAuction(Handle handle, UUID id, long newEndTime, long now);

    // === R ===
    Optional<Auction> findById(UUID id);
    List<Auction> findActive(long now, int limit, int offset);
    List<Auction> findByCategory(long now, String category, int limit, int offset);
    List<Auction> findBySeller(long now, UUID seller, int limit, int offset);
    List<Auction> findExpiredActive(long now, int limit);     // 期限切れACTIVE
    int countActive(long now);
    int countActiveBySeller(UUID seller);
    int countActiveByCategory(long now, String category);
}
```

### BidDao — 主要クエリ一覧

```java
public interface BidDao {
    void insert(Handle handle, @BindBean Bid bid);
    List<Bid> findByAuction(UUID auctionId, int limit, int offset);
    List<Bid> findActiveAutoBidsByAuction(UUID auctionId);  // 自動入札取得
    int countByAuction(UUID auctionId);
}
```

### PendingActionDao (NEW)

```java
public interface PendingActionDao {
    void insert(Handle handle, @BindBean PendingAction action);
    List<PendingAction> findPendingByAuction(UUID auctionId);
    List<PendingAction> findByStatus(String status);          // リカバリ用
    void updateStatus(long id, String status, String errorMessage);
}
```

### MailItemDao / ReturnItemDao (NEW)

```java
public interface MailItemDao {
    void insert(Handle handle, @BindBean MailItem mail);
    List<MailItem> findUnclaimedByPlayer(UUID playerUuid);
    void markClaimed(long id);
}

public interface ReturnItemDao {
    void insert(Handle handle, @BindBean ReturnItem ret);
    List<ReturnItem> findUnclaimedByPlayer(UUID playerUuid);
    void markClaimed(long id);
}
```

---

## トランザクション境界

すべての**複数テーブル更新**は JDBI の `useTransaction` または `@Transaction` でラップする。

```
  jdbi.useTransaction(handle -> {
      auctionDao.updateBid(handle, ...);
      bidDao.insert(handle, ...);
      pendingActionDao.insert(handle, ...);
  });  // ← ここでCOMMIT or ROLLBACK
```

トランザクション範囲の指針:

| 操作 | トランザクション範囲 |
|------|-------------------|
| createAuction | auction insert + pending_action insert |
| placeBid | auction update + bid insert + pending_action insert (x2) |
| buyNow | auction update (bid+status) + pending_action insert (x2) + mail insert |
| completeAuction | auction status update + pending_action insert (x2) + mail insert |
| cancelAuction | auction status update + mail insert |
