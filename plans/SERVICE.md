# SimpleAuction — サービス層 (ビジネスロジック)

> AuctionManager, BidManager, AuctionScheduler, AuctionFeeCalculator, MailManager, EconomyManager

---

## サービス構成

```
auction/
├── AuctionLockManager.java     → plans/ARCHITECTURE.md
├── AuctionManager.java          ← 本ファイル
├── BidManager.java              ← 本ファイル
├── AuctionScheduler.java        ← 本ファイル
└── AuctionFeeCalculator.java    ← 本ファイル

economy/
├── EconomyManager.java          ← 本ファイル
└── VaultEconomyProvider.java    ← 本ファイル

storage/
├── MailManager.java             ← 本ファイル
└── RecoveryManager.java         → plans/ARCHITECTURE.md
```

---

## AuctionManager

### 責務

- 出品作成 (createAuction)
- 即決購入 (buyNow)
- 強制完了処理 (completeAuction)
- 出品キャンセル (cancelAuction)

### 依存関係

```java
@Inject
public AuctionManager(
    AuctionDao auctionDao,
    PendingActionDao pendingActionDao,
    MailManager mailManager,
    AuctionLockManager lockManager,
    EconomyManager economy,
    PluginConfig config,
    AuctionFeeCalculator feeCalc,
    Jdbi jdbi,
    Logger logger
) { /* ... */ }
```

### createAuction — 出品作成

```java
public Auction createAuction(Player seller, CreateAuctionRequest req) {
    // ロック不要: 新規リソース (既存Auctionと競合しない)
    String serialized = ItemSerializer.serialize(req.getItem());

    // 1. DBトランザクション: 上限チェック → INSERT → pending_fee
    Auction auction = jdbi.inTransaction(handle -> {
        int count = auctionDao.countActiveBySeller(handle, seller.getUniqueId());
        if (count >= config.getMaxListingsPerPlayer()
                && !seller.hasPermission("simpleauction.bypass.limit")) {
            throw new IllegalStateException("出品上限");
        }
        double fee = feeCalc.calculateListingFee(req.getStartPrice());
        Auction a = Auction.builder()...build();
        auctionDao.insert(handle, a);
        if (fee > 0) {
            pendingActionDao.insert(handle,
                PendingAction.withdraw(a.getId(), seller.getUniqueId(), fee));
        }
        return a;
    });

    // 2. Best-effort: 手数料引落 + アイテム削除
    processPendingActionsForAuction(auction.getId());
    
    ItemStack toRemove = req.getItem().clone();
    toRemove.setAmount(req.getAmount());
    seller.getInventory().removeItem(toRemove);

    return auction;
}
```

### buyNow — 即決購入

```java
public void buyNow(Player buyer, UUID auctionId) {
    lockManager.executeWithLock(auctionId.toString(), () -> {
        // Verify-Before-Act (ロック内で再検証)
        Auction auction = auctionDao.findById(auctionId).orElseThrow();
        if (auction.getStatus() != AuctionStatus.ACTIVE) throw...
        if (!auction.hasBuyNow()) throw...

        double price = auction.getBuyNowPrice().get();
        double commission = feeCalc.calculateCommission(price);
        double sellerPayout = price - commission;

        // DBトランザクション: ステータス + pending + mail
        jdbi.useTransaction(handle -> {
            auctionDao.updateBid(handle, auctionId, price, buyer.getUniqueId(), now);
            auctionDao.updateStatus(handle, auctionId, AuctionStatus.COMPLETED.name(), now);
            pendingActionDao.insert(handle, PendingAction.withdraw(auctionId, buyer.getUniqueId(), price));
            pendingActionDao.insert(handle, PendingAction.deposit(auctionId, auction.getSellerUuid(), sellerPayout));
            mailManager.enqueue(handle, buyer.getUniqueId(), auction.getItemData(), "WINNING_BID");
        });

        // Best-effort: 経済処理
        processPendingActionsForAuction(auctionId);
    });
}
```

### completeAuction — 完了処理 (スケジューラから呼ばれる)

```java
public void completeAuction(UUID auctionId) {
    lockManager.executeWithLock(auctionId.toString(), () -> {
        // べき等性: 既にCOMPLETEDなら何もしない
        Auction auction = auctionDao.findById(auctionId).orElse(null);
        if (auction == null || auction.getStatus() != AuctionStatus.ACTIVE) return;

        jdbi.useTransaction(handle -> {
            auctionDao.updateStatus(handle, auctionId, AuctionStatus.COMPLETED.name(), now);

            if (auction.getBidderUuid().isPresent()) {
                // 落札者あり → 引落 + 出品者送金 + アイテム配送
                double finalPrice = auction.getCurrentBid().orElse(auction.getStartPrice());
                double commission = feeCalc.calculateCommission(finalPrice);
                pendingActionDao.insert(handle, PendingAction.withdraw(auctionId, auction.getBidderUuid().get(), finalPrice));
                pendingActionDao.insert(handle, PendingAction.deposit(auctionId, auction.getSellerUuid(), finalPrice - commission));
                mailManager.enqueue(handle, auction.getBidderUuid().get(), auction.getItemData(), "WINNING_BID");
            } else {
                // 入札なし → 出品者に返却
                mailManager.enqueue(handle, auction.getSellerUuid(), auction.getItemData(), "NO_BIDDER");
            }
        });

        processPendingActionsForAuction(auctionId);
    });
}
```

### cancelAuction — キャンセル

```java
public void cancelAuction(Player seller, UUID auctionId) {
    lockManager.executeWithLock(auctionId.toString(), () -> {
        Auction auction = auctionDao.findById(auctionId).orElseThrow();
        if (!auction.getSellerUuid().equals(seller.getUniqueId())) throw...
        if (auction.getBidderUuid().isPresent()) throw... // 入札あり → 不可
        if (auction.getStatus() != AuctionStatus.ACTIVE) throw...

        jdbi.useTransaction(handle -> {
            auctionDao.updateStatus(handle, auctionId, AuctionStatus.CANCELLED.name(), now);
            mailManager.enqueue(handle, seller.getUniqueId(), auction.getItemData(), "CANCELLED");
        });
    });
}
```

---

## BidManager

### 責務

- 通常入札 (placeBid)
- 自動入札設定 (setAutoBid)
- 自動入札エンジン (processAutoBids)

### placeBid — 通常入札

```java
public void placeBid(Player bidder, UUID auctionId, double amount) {
    lockManager.executeWithLock(auctionId.toString(), () -> {
        Auction auction = auctionDao.findById(auctionId).orElseThrow();
        // 検証: status, self-bid, min-bid, balance
        if (auction.getStatus() != AuctionStatus.ACTIVE) throw...
        if (auction.getSellerUuid().equals(bidder.getUniqueId())) throw...
        double minBid = auction.getCurrentPrice() + config.getBidStep();
        if (amount < minBid) throw...
        if (!economy.hasBalance(bidder, amount)) throw...

        long now = System.currentTimeMillis();
        UUID prevBidder = auction.getBidderUuid().orElse(null);
        double prevAmount = auction.getCurrentBid().orElse(0);

        jdbi.useTransaction(handle -> {
            auctionDao.updateBid(handle, auctionId, amount, bidder.getUniqueId(), now);
            bidDao.insert(handle, Bid.builder()...build());
            if (prevBidder != null) {
                pendingActionDao.insert(handle, PendingAction.refund(auctionId, prevBidder, prevAmount));
            }
            pendingActionDao.insert(handle, PendingAction.withdraw(auctionId, bidder.getUniqueId(), amount));
            // 自動延長
            if (auction.needsExtension(config.getExtensionThreshold())) {
                auctionDao.extendAuction(handle, auctionId, now + config.getExtensionTime(), now);
            }
        });

        processPendingActionsForAuction(auctionId);
        processAutoBids(auctionId);
    });
}
```

### setAutoBid — 自動入札設定

```java
public void setAutoBid(Player bidder, UUID auctionId, double maxBid) {
    lockManager.executeWithLock(auctionId.toString(), () -> {
        Auction auction = auctionDao.findById(auctionId).orElseThrow();
        if (maxBid <= auction.getCurrentPrice()) throw...

        jdbi.useTransaction(handle -> {
            bidDao.insert(handle, Bid.builder()
                .auctionId(auctionId)
                .bidderUuid(bidder.getUniqueId())
                .amount(auction.getCurrentPrice())
                .isAutoBid(true)
                .maxBid(maxBid)
                .createdAt(System.currentTimeMillis())
                .build());
        });

        processAutoBids(auctionId);
    });
}
```

### processAutoBids — 自動入札エンジン

```
アルゴリズム:
1. オークションの全自動入札をMaxBid降順で取得
2. 2人以上いなければ終了
3. 最高MaxBidと2番目のMaxBidを比較
4. 次入札額 = min(2番目のMaxBid + bidStep, 最高MaxBid)
5. 次入札額 > 現在価格なら入札実行
```

```java
private void processAutoBids(UUID auctionId) {
    lockManager.executeWithLock(auctionId.toString(), () -> {
        Auction auction = auctionDao.findById(auctionId).orElse(null);
        if (auction == null || auction.getStatus() != AuctionStatus.ACTIVE) return;

        var autoBids = bidDao.findActiveAutoBidsByAuction(auctionId);
        if (autoBids.size() < 2) return;

        autoBids.sort((a, b) ->
            Double.compare(b.getMaxBid().orElse(0.0), a.getMaxBid().orElse(0.0)));

        double highest = autoBids.get(0).getMaxBid().orElse(0.0);
        double secondHighest = autoBids.get(1).getMaxBid().orElse(0.0);
        double nextBid = Math.min(secondHighest + config.getBidStep(), highest);

        if (nextBid > auction.getCurrentPrice()) {
            long now = System.currentTimeMillis();
            UUID winner = autoBids.get(0).getBidderUuid();
            UUID prevBidder = auction.getBidderUuid().orElse(null);
            double prevAmount = auction.getCurrentBid().orElse(0);

            jdbi.useTransaction(handle -> {
                auctionDao.updateBid(handle, auctionId, nextBid, winner, now);
                bidDao.insert(handle, Bid.builder()...isAutoBid(true)...build());
                if (prevBidder != null) {
                    pendingActionDao.insert(handle, PendingAction.refund(auctionId, prevBidder, prevAmount));
                }
                pendingActionDao.insert(handle, PendingAction.withdraw(auctionId, winner, nextBid));
                if (auction.needsExtension(config.getExtensionThreshold())) {
                    auctionDao.extendAuction(handle, auctionId, now + config.getExtensionTime(), now);
                }
            });
            processPendingActionsForAuction(auctionId);
        }
    });
}
```

---

## AuctionScheduler

### 責務

- 2秒間隔で期限切れACTIVEオークションを完了処理
- 起動時に catchUp (未完了の期限切れを一括処理)

```java
@Singleton
public class AuctionScheduler {
    public void start() {
        catchUpExpired();  // 起動時キャッチアップ
        task = Bukkit.getGlobalRegionScheduler()
            .runAtFixedRate(plugin, scheduledTask -> {
                var expired = auctionDao.findExpiredActive(System.currentTimeMillis(), 20);
                for (var auction : expired) {
                    auctionManager.completeAuction(auction.getId());
                }
            }, 40L, 40L);  // 40 ticks = 2秒
    }
}
```

**設計判断:**

- 1秒ではなく2秒間隔 → 負荷軽減
- 20件バッチ → 大量期限切れでも1tickあたりの負荷を制限
- completeAuctionは内部でLock取得 + べき等性チェック

---

## AuctionFeeCalculator

```java
@Singleton
public class AuctionFeeCalculator {

    public double calculateListingFee(double startPrice) {
        double fixed = config.getListingFee();
        double percent = startPrice * config.getListingFeePercent();
        return fixed + percent;
    }

    public double calculateCommission(double finalPrice) {
        double raw = finalPrice * config.getCommission();
        double min = config.getMinimumCommission();
        double max = config.getMaximumCommission();
        double result = Math.max(raw, min);
        if (max > 0) result = Math.min(result, max);
        return result;
    }
}
```

---

## EconomyManager

```java
public interface EconomyManager {
    boolean hasBalance(OfflinePlayer player, double amount);
    boolean withdraw(OfflinePlayer player, double amount);
    boolean deposit(OfflinePlayer player, double amount);
    double getBalance(OfflinePlayer player);
    String format(double amount);
}
```

### VaultEconomyProvider

```java
@Singleton
public class VaultEconomyProvider implements EconomyManager {

    private final EconomyAPI economy;

    @Inject
    public VaultEconomyProvider(SimpleAuctionPlugin plugin) {
        RegisteredServiceProvider<EconomyAPI> rsp =
            plugin.getServer().getServicesManager().getRegistration(EconomyAPI.class);
        if (rsp == null) {
            plugin.getLogger().severe("Vault economy not found! Disabling plugin.");
            plugin.getServer().getPluginManager().disablePlugin(plugin);
            this.economy = null;
        } else {
            this.economy = rsp.getProvider();
        }
    }

    @Override
    public boolean withdraw(OfflinePlayer player, double amount) {
        EconomyResponse resp = economy.withdrawPlayer(player, amount);
        return resp.transactionSuccess();
    }
    // ... deposit, hasBalance, getBalance, format
}
```

---

## MailManager

```java
@Singleton
public class MailManager {

    private final MailItemDao mailItemDao;
    private final ReturnItemDao returnItemDao;
    private final Logger logger;

    /** DBトランザクション内で呼ばれる: アイテム配送キューに追加 */
    public void enqueue(Handle handle, UUID playerUuid, String itemData, String reason) {
        mailItemDao.insert(handle, new MailItem(playerUuid, itemData, reason, now));
    }

    /** プレイヤーにオンライン配送 (RecoveryManager / PlayerJoinListener から) */
    public void deliver(Player player, MailItem mail) {
        ItemStack item = ItemSerializer.deserialize(mail.getItemData());
        var leftover = player.getInventory().addItem(item);
        if (!leftover.isEmpty()) {
            player.getWorld().dropItemNaturally(player.getLocation(), leftover.get(0));
        }
        mailItemDao.markClaimed(mail.getId());
    }
}
```
