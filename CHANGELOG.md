# Changelog

## [0.1.0-SNAPSHOT] — 2026-07-05

### Added

- プロジェクト初期スキャフォールディング
- ビルドシステム (Gradle Kotlin DSL + Shadow)
  - Java 21, Paper API 1.21.4
  - Guice 7 + AssistedInject による DI
  - JDBI 3 + HikariCP + Flyway による DBアクセス
- リソースファイル
  - plugin.yml (コマンド・権限定義)
  - config.yml (全設定項目)
  - messages.yml (日本語メッセージ)
  - Flywayマイグレーション (SQLite / MySQL 両対応)
- モデルクラス (Builderパターン)
  - Auction, Bid, PendingAction, MailItem, ReturnItem
  - AuctionStatus, AuctionCategory, SortType 列挙型
  - CreateAuctionRequest 値オブジェクト
- 設定クラス
  - PluginConfig (config.yml + 時間文字列パーサ)
  - MessageConfig (messages.yml + カラーコード変換)
- ユーティリティクラス
  - ItemSerializer (ItemStack ↔ Base64, Paper 1.26+新API対応)
  - TimeUtil (残り時間フォーマット)
  - PlayerUtil (プレイヤー名↔UUID変換)
- DI基盤
  - PluginModule (Guice Module、全バインディング集約)
  - PluginInjector (静的Injectorアクセスポイント)
- ストレージ層
  - DatabaseManager (HikariCP + Flyway + JDBI初期化)
  - DAO x5 (AuctionDao, BidDao, PendingActionDao, MailItemDao, ReturnItemDao)
  - MailManager (アイテム配送キュー管理)
  - RecoveryManager (起動時リカバリ: pending_actions/mail/return)
- 経済連携
  - EconomyManager インターフェース
  - VaultEconomyProvider (Vault API実装)
- ビジネスロジック
  - AuctionLockManager (ConcurrentHashMap + ReentrantLock 排他制御)
  - AuctionManager (出品作成/即決/完了/キャンセル)
  - BidManager (通常入札/自動入札設定/自動入札エンジン)
  - AuctionScheduler (2秒間隔期限切れチェック + 起動時catchUp)
  - AuctionFeeCalculator (出品手数料/落札手数料計算)
- GUI層
  - AuctionBrowserGUI (メイン閲覧画面, カテゴリフィルター, ページネーション)
  - AuctionDetailGUI (個別詳細, 入札/即決/自動入札ボタン)
  - CreateAuctionGUI (出品作成, インベントリ選択→価格設定)
  - MyAuctionsGUI (自分の出品一覧)
  - MyBidsGUI (自分の入札一覧)
  - GUIListener (InventoryClickEvent振り分け)
  - ItemBuilder (GUIアイテム生成ユーティリティ)
  - PaginationHelper (ページネーション計算)
- コマンド層
  - AuctionCommand (/ah ルーター, sell/view/mine/bids/cancel/reload)
  - AuctionTabCompleter (Tab補完)
- メインプラグイン (SimpleAuctionPlugin.onEnable/onDisable)
- CI/CD
  - .github/workflows/build.yml (Push/PR時ビルド+テスト)
  - .gitignore
- テスト
- AuctionTest (Builder, query methods)
- AuctionCategoryTest (display order/name)
- TimeUtilTest (formatDuration/formatRemaining)
- AuctionFeeCalculatorTest (手数料計算全分岐)
- AuctionLockManagerTest (排他制御, 並行アクセス)

### Changed

- パッケージ名を `com.github.sysnote8main` → `com.sysnote8` に変更
