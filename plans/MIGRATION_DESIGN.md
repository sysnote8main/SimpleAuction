# SimpleAuction — Kotlin + Dagger + オニオンアーキテクチャ移行設計

> Java + Guice から Kotlin + Dagger 2.56 + オニオンアーキテクチャ への移行

---

## アーキテクチャ構造

```
com.sysnote8.simpleauction
├── domain/           (最内層: 純粋なビジネスロジック、外部依存なし)
│   ├── model/          - Auction, Bid, PendingAction, MailItem, ReturnItem
│   ├── valueobject/    - AuctionStatus, AuctionCategory, SortType
│   ├── repository/     - Repository interfaces (AuctionRepository, BidRepository, etc.)
│   └── service/        - AuctionLockManager, FeeCalculator
├── application/      (ユースケース層、ドメインにのみ依存)
│   ├── usecase/        - AuctionUseCase, BidUseCase
│   ├── service/        - AuctionScheduler
│   ├── port/           - EconomyPort, MailPort, ItemSerializerPort, ClockPort, TransactionPort
│   └── dto/            - CreateAuctionRequest
├── infrastructure/   (インフラ層、外部アダプター)
│   ├── persistence/    - JDBI実装、DatabaseManager、RecoveryManager
│   │   ├── dao/        - JDBI SqlObject DAOs
│   │   └── mapper/     - RowMappers
│   └── adapter/        - Vault, Bukkit, Config adapters
│       ├── economy/    - VaultEconomyAdapter
│       ├── mail/       - BukkitMailAdapter
│       ├── itemserializer/ - BukkitItemSerializer
│       └── config/     - PluginConfigAdapter, MessageConfigAdapter
├── presentation/     (最外層: Bukkit依存)
│   ├── command/        - AuctionCommand, AuctionTabCompleter
│   └── gui/            - All GUI classes, GUIListener
└── di/               (Dagger設定)
    ├── PluginComponent.kt
    └── module/
        ├── PluginModule.kt
        ├── RepositoryModule.kt
        └── PortModule.kt
```

---

## 依存関係ルール

```
domain (外部依存なし) ← application (port定義) ← infrastructure (port実装)
                                                    ↑
                                          presentation (Bukkit依存)
                                                    ↑
                                            di (全体を配線)
```

- **domain**: 外部ライブラリ依存なし (Kotlin stdlibのみ)
- **application**: domainに依存 + port定義 (Bukkit/JDBI未使用)
- **infrastructure**: applicationに依存 + port実装 (JDBI, Bukkit, Vault使用)
- **presentation**: applicationに依存 + Bukkit依存
- **di**: 全てに依存、Daggerで配線

---

## Phase進捗

### Phase 1a: ビルドシステム ✅

- build.gradle.kts: Kotlin + kapt + Dagger
- libs.versions.toml: Kotlin 2.1.0, Dagger 2.56.1
- gradle.properties: Kotlin設定

### Phase 1b: Domain層 ✅

- entities: Auction, Bid, PendingAction, MailItem, ReturnItem (data class)
- value objects: AuctionStatus, AuctionCategory, SortType (enum)
- repository interfaces: AuctionRepository, BidRepository, PendingActionRepository, MailItemRepository, ReturnItemRepository
- domain services: AuctionLockManager, FeeCalculator

### Phase 1c: Application層 ✅

- use cases: AuctionUseCase, BidUseCase
- services: AuctionScheduler
- ports: EconomyPort, MailPort, ItemSerializerPort, ClockPort, TransactionPort
- dto: CreateAuctionRequest

### Phase 2: Infrastructure層 (進行中)

- [ ] persistence/database: DatabaseManager
- [ ] persistence/dao: AuctionDao, BidDao, PendingActionDao, MailItemDao, ReturnItemDao
- [ ] persistence/repository: JdbiAuctionRepository, JdbiBidRepository, JdbiPendingActionRepository, JdbiMailItemRepository, JdbiReturnItemRepository
- [ ] persistence/recovery: RecoveryManager
- [ ] adapter/economy: VaultEconomyAdapter
- [ ] adapter/mail: BukkitMailAdapter
- [ ] adapter/itemserializer: BukkitItemSerializer
- [ ] adapter/config: PluginConfigAdapter, MessageConfigAdapter
- [ ] util: TimeUtil, PlayerUtil
- [ ] port実装: SystemClock, JdbiTransactionManager

### Phase 3: Presentation層 + DI層 + Plugin (未着手)

- [ ] presentation/command: AuctionCommand, AuctionTabCompleter
- [ ] presentation/gui: AuctionBrowserGUI, AuctionDetailGUI, CreateAuctionGUI, MyAuctionsGUI, MyBidsGUI, GUIListener, ClickHandler
- [ ] presentation/gui/util: ItemBuilder, PaginationHelper
- [ ] di: PluginComponent, PluginModule, RepositoryModule, PortModule
- [ ] SimpleAuctionPlugin

### Phase 4: テスト移行 + 旧ファイル削除 + ビルド確認 (未着手)

- [ ] test: ドメイン層テスト
- [ ] test: アプリケーション層テスト
- [ ] test: ユーティリティテスト
- [ ] 旧Javaファイル全削除
- [ ] plans/STRUCTURE.md更新
- [ ] CHANGELOG.md更新
- [ ] ビルド確認

---

## Dagger設計

### Component

```kotlin
@Singleton
@Component(modules = [
    PluginModule::class,
    RepositoryModule::class,
    PortModule::class
])
interface PluginComponent {
    fun inject(plugin: SimpleAuctionPlugin)
    
    // 主要なエントリポイント
    fun auctionCommand(): AuctionCommand
    fun auctionTabCompleter(): AuctionTabCompleter
    fun guiListener(): GUIListener
    fun auctionScheduler(): AuctionScheduler
    fun databaseManager(): DatabaseManager
    fun recoveryManager(): RecoveryManager
    
    // GUI Factory
    fun guiFactory(): GuiFactory
}
```

### GUI Factory (AssistedInject)

```kotlin
@AssistedFactory
interface GuiFactory {
    fun createAuctionBrowserGUI(player: Player): AuctionBrowserGUI
    fun createAuctionDetailGUI(player: Player, auction: Auction): AuctionDetailGUI
    fun createCreateAuctionGUI(player: Player): CreateAuctionGUI
    fun createMyAuctionsGUI(player: Player): MyAuctionsGUI
    fun createMyBidsGUI(player: Player): MyBidsGUI
}
```

---

## TransactionPort実装

```kotlin
@Singleton
class JdbiTransactionManager @Inject constructor(
    private val jdbi: Jdbi
) : TransactionPort {
    
    override fun <T> inTransaction(action: () -> T): T {
        return jdbi.inTransaction<T, Exception> { action() }
    }
    
    override fun inTransaction(action: () -> Unit) {
        jdbi.useTransaction<Exception> { action() }
    }
}
```

---

## Repository実装パターン

```kotlin
@Singleton
class JdbiAuctionRepository @Inject constructor(
    private val jdbi: Jdbi
) : AuctionRepository {
    
    override fun findById(id: UUID): Auction? {
        return jdbi.withHandle<Optional<Auction>, Exception> { handle ->
            handle.createQuery("SELECT * FROM auctions WHERE id = :id")
                .bind("id", id)
                .map(AuctionMapper())
                .findFirst()
        }.orElse(null)
    }
    
    // ... 他メソッド実装
}
```

---

## 移行方針

1. Infrastructure層をKotlinで実装 (旧DAOを活用)
2. Presentation層をKotlinで実装 (旧GUI/Commandを活用)
3. DI層をDaggerで実装
4. 旧Javaファイルを全削除
5. テストをKotlinで移行
6. ビルド確認
