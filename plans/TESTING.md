# SimpleAuction — テスト設計

> テスト戦略、ディレクトリ構成、Mockの指針、テストケース一覧

---

## テスト戦略

| レイヤ | テスト手法 | モック | カバレッジ目標 |
|--------|-----------|--------|--------------|
| **モデル / ユーティリティ** | JUnit 5 単体テスト | 不要 | 100% |
| **DAO** | JDBI + H2 インメモリ結合テスト | DBのみH2で代用 | 全クエリ |
| **ビジネスロジック (Manager)** | Mockito + JUnit 5 | DAO, EconomyManager をMock | 全分岐 |
| **ロック / 並行処理** | JUnit 5 + マルチスレッドテスト | 不要 | 競合パターン網羅 |
| **GUI** | (手動テスト優先) | — | クリティカルパスのみ |
| **コンフィグ** | JUnit 5 + 一時ファイル | 不要 | load/save/reload |

**方針:**

- Bukkit APIに依存しないコードは**純粋JUnit 5**でテスト (モデル, 計算, ユーティリティ)
- Bukkit依存は**Mockitoで最小限mock** (Player, ItemStack, OfflinePlayer)
- DAOは**H2インメモリDB**でSQLite/MySQL互換テスト (Flywayマイグレーションも実行)
- サービス層はDAOをMockしてロジックのみテスト
- GUIは手動テスト (Paperサーバーで確認)

---

## テストディレクトリ構成

```
src/test/java/com/github/sysnote8main/simpleauction/
├── auction/
│   ├── AuctionManagerTest.java
│   ├── BidManagerTest.java
│   ├── AuctionFeeCalculatorTest.java
│   └── AuctionLockManagerTest.java
├── storage/
│   ├── dao/
│   │   ├── AuctionDaoTest.java
│   │   ├── BidDaoTest.java
│   │   └── PendingActionDaoTest.java
│   └── RecoveryManagerTest.java
├── model/
│   ├── AuctionTest.java
│   ├── AuctionCategoryTest.java
│   └── CreateAuctionRequestTest.java
├── config/
│   └── PluginConfigTest.java
├── economy/
│   └── VaultEconomyProviderTest.java
└── util/
    ├── ItemSerializerTest.java
    ├── TimeUtilTest.java
    └── ItemBuilderTest.java

src/test/resources/
└── db/
    └── migration/           # テスト用Flywayマイグレーション (本番と同じ)
```

---

## 依存関係 (test用)

```toml
# gradle/libs.versions.toml に追加
[versions]
junit-jupiter = "5.11.4"
mockito = "5.14.2"
h2 = "2.3.232"

[libraries]
# Test
junit-jupiter-api = { group = "org.junit.jupiter", name = "junit-jupiter-api", version.ref = "junit-jupiter" }
junit-jupiter-engine = { group = "org.junit.jupiter", name = "junit-jupiter-engine", version.ref = "junit-jupiter" }
junit-jupiter-params = { group = "org.junit.jupiter", name = "junit-jupiter-params", version.ref = "junit-jupiter" }
mockito-core = { group = "org.mockito", name = "mockito-core", version.ref = "mockito" }
mockito-junit-jupiter = { group = "org.mockito", name = "mockito-junit-jupiter", version.ref = "mockito" }
h2 = { group = "com.h2database", name = "h2", version.ref = "h2" }

# Test用のFlyway (本番と同じものを使う)
flyway-h2 = { group = "org.flywaydb", name = "flyway-h2", version.ref = "flyway" }
```

```kotlin
// build.gradle.kts に追加
dependencies {
    // ... (本番依存関係)

    // Test
    testImplementation(libs.junit.jupiter.api)
    testImplementation(libs.junit.jupiter.params)
    testRuntimeOnly(libs.junit.jupiter.engine)
    testImplementation(libs.mockito.core)
    testImplementation(libs.mockito.junit.jupiter)
    testImplementation(libs.h2)
    testRuntimeOnly(libs.flyway.h2)
}

tasks {
    test {
        useJUnitPlatform()
        testLogging {
            events("passed", "skipped", "failed")
            showExceptions = true
            showStandardStreams = true
        }
    }
}
```

---

## テストケース一覧

### 1. モデルテスト — Mock不要

```java
class AuctionTest {
    @Test void builderSetsAllFields() { /* ... */ }
    @Test void getCurrentPrice_returnsStartPrice_whenNoBid() { /* ... */ }
    @Test void getCurrentPrice_returnsCurrentBid_whenBidExists() { /* ... */ }
    @Test void getRemainingTime_returnsPositive() { /* ... */ }
    @Test void needsExtension_returnsTrue_whenWithinThreshold() { /* ... */ }
    @Test void needsExtension_returnsFalse_whenOutsideThreshold() { /* ... */ }
    @Test void isBuyNowAvailable_returnsTrue_whenHasBINandActive() { /* ... */ }
    @Test void isBuyNowAvailable_returnsFalse_whenCompleted() { /* ... */ }
}

class AuctionCategoryTest {
    @Test void displayOrder_containsAllCategories() { /* ... */ }
    @ParameterizedTest @CsvSource({
        "WEAPON, 武器",
        "ARMOR, 防具"
    }) void displayName_isJapanese(AuctionCategory cat, String expected) { /* ... */ }
}
```

### 2. ユーティリティテスト — Mock不要

```java
class TimeUtilTest {
    @ParameterizedTest @CsvSource({
        "3600000, 1h 0m",
        "900000, 15m 0s",
        "86400000, 1d 0h"
    }) void formatDuration(long millis, String expected) { /* ... */ }
    @Test void formatDuration_zero() { /* ... */ }
    @Test void formatDuration_negative() { /* ... */ }
}

class ItemSerializerTest {
    @Test void serializeDeserialize_roundtrip() {
        ItemStack original = new ItemStack(Material.DIAMOND_SWORD);
        var meta = (ItemMeta) original.getItemMeta();
        meta.displayName(Component.text("Test Sword"));
        original.setItemMeta(meta);

        String data = ItemSerializer.serialize(original);
        ItemStack restored = ItemSerializer.deserialize(data);

        assertEquals(original.getType(), restored.getType());
        assertEquals(original.getItemMeta(), restored.getItemMeta());
    }

    @Test void serializeDeserialize_withEnchantments() { /* ... */ }
    @Test void serializeDeserialize_emptyAir() { /* ... */ }
    @Test void deserialize_invalidData_throwsException() { /* ... */ }
}
```

### 3. 手数料計算テスト — Mock不要

```java
class AuctionFeeCalculatorTest {
    private PluginConfig config;
    private AuctionFeeCalculator calculator;

    @BeforeEach
    void setUp() {
        config = mock(PluginConfig.class);
        when(config.getListingFee()).thenReturn(0.0);
        when(config.getListingFeePercent()).thenReturn(0.0);
        when(config.getCommission()).thenReturn(0.05);
        when(config.getMinimumCommission()).thenReturn(0.0);
        when(config.getMaximumCommission()).thenReturn(0.0);
        calculator = new AuctionFeeCalculator(config);
    }

    @Test void calculateListingFee_zero() {
        assertEquals(0.0, calculator.calculateListingFee(1000), 0.001);
    }

    @Test void calculateListingFee_withFixedFee() {
        when(config.getListingFee()).thenReturn(100.0);
        assertEquals(100.0, calculator.calculateListingFee(1000), 0.001);
    }

    @Test void calculateListingFee_withPercentFee() {
        when(config.getListingFeePercent()).thenReturn(0.01);
        assertEquals(10.0, calculator.calculateListingFee(1000), 0.001);
    }

    @Test void calculateCommission_standard() {
        assertEquals(50.0, calculator.calculateCommission(1000), 0.001); // 5%
    }

    @Test void calculateCommission_withMinCap() {
        when(config.getMinimumCommission()).thenReturn(100.0);
        assertEquals(100.0, calculator.calculateCommission(500), 0.001); // min cap
    }

    @Test void calculateCommission_withMaxCap() {
        when(config.getMaximumCommission()).thenReturn(200.0);
        assertEquals(200.0, calculator.calculateCommission(10000), 0.001); // max cap
    }
}
```

### 4. Lockテスト — マルチスレッド競合テスト

```java
class AuctionLockManagerTest {
    private AuctionLockManager lockManager;

    @BeforeEach void setUp() { lockManager = new AuctionLockManager(); }

    @Test void executeWithLock_sequentialAccess() {
        // 同一auctionIdで2回呼んでも競合しない
        lockManager.executeWithLock("test1", () -> { /* ... */ });
        lockManager.executeWithLock("test1", () -> { /* ... */ });
        // 例外が起きなければOK
    }

    @Test void executeWithLock_concurrentAccess() throws Exception {
        // 2スレッドが同時に同一auctionIdにアクセス → 直列化されることを確認
        var results = new ConcurrentHashMap<String, Long>();
        var latch = new CountDownLatch(2);

        Runnable task = () -> lockManager.executeWithLock("test1", () -> {
            results.put(Thread.currentThread().getName(), System.nanoTime());
            try { Thread.sleep(100); } catch (InterruptedException e) {}
            latch.countDown();
        });

        Thread t1 = new Thread(task, "t1");
        Thread t2 = new Thread(task, "t2");
        t1.start(); t2.start();
        latch.await(5, TimeUnit.SECONDS);

        // 2つの結果が時間的に重ならないことを確認
        // (簡易チェック: 異なるnanoTime)
        assertNotEquals(results.get("t1"), results.get("t2"));
    }

    @Test void executeWithLock_returnsValue() {
        String result = lockManager.executeWithLock("test", () -> "hello");
        assertEquals("hello", result);
    }
}
```

### 5. DAO結合テスト — H2 + Flyway

```java
@ExtendWith(MockitoExtension.class)  // または独自Extension
class AuctionDaoTest {
    private Jdbi jdbi;
    private AuctionDao dao;

    @BeforeEach
    void setUp() throws Exception {
        // H2 in-memory (MySQL互換モード)
        var ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:test;MODE=MYSQL;DB_CLOSE_DELAY=-1");
        ds.setUser("sa");
        ds.setPassword("");

        // Flywayでスキーマ構築 (テスト用マイグレーション)
        Flyway.configure()
            .dataSource(ds)
            .locations("classpath:db/migration/mysql")  // MySQL版DDL
            .load()
            .migrate();

        jdbi = Jdbi.create(ds);
        jdbi.installPlugin(new SqlitePlugin());
        dao = jdbi.onDemand(AuctionDao.class);
    }

    @AfterEach
    void tearDown() {
        jdbi.inTransaction(handle -> {
            handle.execute("DROP ALL OBJECTS");
            return null;
        });
    }

    @Test
    void insertAndFindById() {
        Auction auction = Auction.builder()
            .id(UUID.randomUUID())
            .sellerUuid(UUID.randomUUID())
            .itemData("dGVzdA==")
            .amount(1)
            .startPrice(1000)
            .category(AuctionCategory.WEAPON)
            .status(AuctionStatus.ACTIVE)
            .startTime(System.currentTimeMillis())
            .endTime(System.currentTimeMillis() + 86400000)
            .createdAt(System.currentTimeMillis())
            .updatedAt(System.currentTimeMillis())
            .build();

        jdbi.useTransaction(h -> dao.insert(h, auction));

        var found = dao.findById(auction.getId());
        assertTrue(found.isPresent());
        assertEquals(auction.getId(), found.get().getId());
        assertEquals(1000, found.get().getStartPrice(), 0.001);
    }

    @Test
    void findActive_returnsOnlyActive() {
        // ACTIVEのAuctionをinsert
        // COMPLETEDのAuctionをinsert
        // findActiveがACTIVEのみ返すことを確認
    }

    @Test
    void countActiveBySeller() { /* ... */ }

    @Test
    void updateBid_changesBidder() { /* ... */ }

    @Test
    void updateStatus_changesStatus() { /* ... */ }

    @Test
    void findExpiredActive_returnsExpired() { /* ... */ }
}
```

### 6. AuctionManagerテスト — Mockito + DAO Mock

```java
@ExtendWith(MockitoExtension.class)
class AuctionManagerTest {

    @Mock AuctionDao auctionDao;
    @Mock PendingActionDao pendingActionDao;
    @Mock MailManager mailManager;
    @Mock EconomyManager economy;
    @Mock PluginConfig config;
    @Mock Player player;

    private AuctionManager manager;

    @BeforeEach
    void setUp() {
        AuctionLockManager lockManager = new AuctionLockManager();
        AuctionFeeCalculator feeCalc = new AuctionFeeCalculator(config);
        Jdbi jdbi = Jdbi.create(() -> {
            // Mock Jdbi connection (JDBI 3.x requires a DataSource or ConnectionFactory)
            var conn = mock(java.sql.Connection.class);
            return conn;
        });
        // 実際にはJdbiをmockするのは難しいので、
        // inTransaction のテストはDAO結合テストに任せる。
        // ここではAuctionManagerのロジックのみテスト
    }

    @Test
    void createAuction_exceedsLimit_throwsException() {
        when(config.getMaxListingsPerPlayer()).thenReturn(5);
        when(auctionDao.countActiveBySeller(any(), any())).thenReturn(5);

        var req = new CreateAuctionRequest(...);
        assertThrows(IllegalStateException.class,
            () -> manager.createAuction(player, req));
    }

    @Test
    void cancelAuction_withBids_throwsException() {
        // Auctionにbidder_uuidが設定されている場合
        // cancelAuctionでIllegalStateException
    }
}
```

### 7. BidManagerテスト — 自動入札アルゴリズム

```java
@ExtendWith(MockitoExtension.class)
class BidManagerTest {

    @Test
    void processAutoBids_twoBidders_placesBid() {
        // 自動入札A (max=10000), 自動入札B (max=5000)
        // 現在価格=100, step=100
        // → 次入札額 = min(5000+100, 10000) = 5100
        // → 5100で落札
    }

    @Test
    void processAutoBids_oneBidder_only_doesNothing() {
        // 自動入札が1人だけ → 何もしない
    }

    @Test
    void processAutoBids_higherMaxBid_wins() {
        // 最高MaxBidのプレイヤーが落札
    }

    @Test
    void processAutoBids_auctionEnded_doesNothing() {
        // オークションがCOMPLETED → 何もしない
    }
}
```

---

## テスト実行コマンド

```bash
# 全テスト実行
./gradlew test

# 特定のテストクラスのみ
./gradlew test --tests "*AuctionFeeCalculatorTest"

# テストレポート閲覧
open build/reports/tests/test/index.html
```

---

## テスティング方針まとめ

```
【原則】
  - すべてのpublicメソッドはテストを書く
  - Bukkit依存コードはMockitoでmock
  - DBアクセスコードはH2で結合テスト
  - 並行処理コードはマルチスレッドテスト

【テストしないもの】
  - GUI (InventoryClickEvent 周り) → 手動テスト
  - SimpleAuctionPlugin.onEnable/onDisable → 手動テスト
  - Vaultとの実際の連携 → 手動テスト

【カバレッジ目標】
  - model/ 以下:     100%
  - util/ 以下:      100%
  - auction/ 以下:   90%+
  - config/ 以下:    90%+
  - storage/dao/ 以下: 90%+ (結合テスト)
  - economy/ 以下:   80%+
  - 全体:            85%+
```
