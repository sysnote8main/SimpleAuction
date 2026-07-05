package com.github.sysnote8main.simpleauction.auction;

import com.github.sysnote8main.simpleauction.config.PluginConfig;
import com.github.sysnote8main.simpleauction.economy.EconomyManager;
import com.github.sysnote8main.simpleauction.model.Auction;
import com.github.sysnote8main.simpleauction.model.AuctionStatus;
import com.github.sysnote8main.simpleauction.model.Bid;
import com.github.sysnote8main.simpleauction.model.PendingAction;
import com.github.sysnote8main.simpleauction.storage.dao.AuctionDao;
import com.github.sysnote8main.simpleauction.storage.dao.BidDao;
import com.github.sysnote8main.simpleauction.storage.dao.PendingActionDao;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import org.bukkit.entity.Player;
import org.jdbi.v3.core.Jdbi;

import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * 通常入札、自動入札設定、自動入札エンジンを担当。
 * 全てのクリティカルパスは LockManager を通る。
 */
@Singleton
public class BidManager {

    private final AuctionDao auctionDao;
    private final BidDao bidDao;
    private final PendingActionDao pendingActionDao;
    private final AuctionLockManager lockManager;
    private final EconomyManager economy;
    private final PluginConfig config;
    private final Jdbi jdbi;
    private final Logger logger;

    @Inject
    public BidManager(AuctionDao auctionDao,
                      BidDao bidDao,
                      PendingActionDao pendingActionDao,
                      AuctionLockManager lockManager,
                      EconomyManager economy,
                      PluginConfig config,
                      Jdbi jdbi,
                      Logger logger) {
        this.auctionDao = auctionDao;
        this.bidDao = bidDao;
        this.pendingActionDao = pendingActionDao;
        this.lockManager = lockManager;
        this.economy = economy;
        this.config = config;
        this.jdbi = jdbi;
        this.logger = logger;
    }

    /**
     * 通常入札 (ロック必要)。
     */
    public void placeBid(Player bidder, UUID auctionId, double amount) {
        lockManager.executeWithLock(auctionId.toString(), () -> {
            Auction auction = auctionDao.findById(auctionId)
                .orElseThrow(() -> new IllegalStateException("Auction not found"));

            // 検証
            if (auction.getStatus() != AuctionStatus.ACTIVE) {
                throw new IllegalStateException("このオークションは終了しています");
            }
            if (auction.getSellerUuid().equals(bidder.getUniqueId())) {
                throw new IllegalStateException("自分の出品には入札できません");
            }

            double minBid = auction.getCurrentPrice() + config.getBidStep();
            if (amount < minBid) {
                throw new IllegalStateException("最低入札額は " + config.getBidStep() + " です");
            }
            if (!economy.hasBalance(bidder, amount)) {
                throw new IllegalStateException("残高が不足しています");
            }

            long now = System.currentTimeMillis();
            UUID prevBidder = auction.getBidderUuid().orElse(null);
            double prevAmount = auction.getCurrentBid().orElse(0.0);

            // DBトランザクション
            jdbi.useTransaction(handle -> {
                var txAuctionDao = handle.attach(AuctionDao.class);
                var txBidDao = handle.attach(BidDao.class);
                var txPendingDao = handle.attach(PendingActionDao.class);

                txAuctionDao.updateBid(auctionId, amount, bidder.getUniqueId(), now);
                txBidDao.insert(Bid.builder()
                    .auctionId(auctionId)
                    .bidderUuid(bidder.getUniqueId())
                    .amount(amount)
                    .createdAt(now)
                    .build());

                if (prevBidder != null) {
                    txPendingDao.insert(PendingAction.refund(auctionId, prevBidder, prevAmount));
                }
                txPendingDao.insert(PendingAction.withdraw(auctionId, bidder.getUniqueId(), amount));

                // 自動延長
                if (auction.needsExtension(config.getExtensionThreshold(), now)) {
                    txAuctionDao.extendAuction(auctionId, now + config.getExtensionTime(), now);
                }
            });

            // Best-effort: 経済処理
            processPendingActionsForAuction(auctionId);
            processAutoBids(auctionId);
        });
    }

    /**
     * 自動入札設定 (ロック必要)。
     */
    public void setAutoBid(Player bidder, UUID auctionId, double maxBid) {
        lockManager.executeWithLock(auctionId.toString(), () -> {
            Auction auction = auctionDao.findById(auctionId)
                .orElseThrow(() -> new IllegalStateException("Auction not found"));

            if (auction.getStatus() != AuctionStatus.ACTIVE) {
                throw new IllegalStateException("このオークションは終了しています");
            }
            if (maxBid <= auction.getCurrentPrice()) {
                throw new IllegalStateException("最大入札額は現在価格より高い必要があります");
            }

            jdbi.useTransaction(handle -> {
                var txBidDao = handle.attach(BidDao.class);
                txBidDao.insert(Bid.builder()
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

    /**
     * 自動入札エンジン。
     *
     * アルゴリズム:
     * 1. オークションの全自動入札をMaxBid降順で取得
     * 2. 2人以上いなければ終了
     * 3. 最高MaxBidと2番目のMaxBidを比較
     * 4. 次入札額 = min(2番目のMaxBid + bidStep, 最高MaxBid)
     * 5. 次入札額 > 現在価格なら入札実行
     */
    public void processAutoBids(UUID auctionId) {
        lockManager.executeWithLock(auctionId.toString(), () -> {
            Auction auction = auctionDao.findById(auctionId).orElse(null);
            if (auction == null || auction.getStatus() != AuctionStatus.ACTIVE) return;

            var autoBids = bidDao.findActiveAutoBidsByAuction(auctionId);
            if (autoBids.size() < 2) return;

            // MaxBid降順でソート
            autoBids.sort((a, b) ->
                Double.compare(b.getMaxBid().orElse(0.0), a.getMaxBid().orElse(0.0)));

            double highest = autoBids.get(0).getMaxBid().orElse(0.0);
            double secondHighest = autoBids.get(1).getMaxBid().orElse(0.0);
            double nextBid = Math.min(secondHighest + config.getBidStep(), highest);

            if (nextBid > auction.getCurrentPrice()) {
                long now = System.currentTimeMillis();
                UUID winner = autoBids.get(0).getBidderUuid();
                UUID prevBidder = auction.getBidderUuid().orElse(null);
                double prevAmount = auction.getCurrentBid().orElse(0.0);

                jdbi.useTransaction(handle -> {
                    var txAuctionDao = handle.attach(AuctionDao.class);
                    var txBidDao = handle.attach(BidDao.class);
                    var txPendingDao = handle.attach(PendingActionDao.class);

                    txAuctionDao.updateBid(auctionId, nextBid, winner, now);
                    txBidDao.insert(Bid.builder()
                        .auctionId(auctionId)
                        .bidderUuid(winner)
                        .amount(nextBid)
                        .isAutoBid(true)
                        .createdAt(now)
                        .build());

                    if (prevBidder != null) {
                        txPendingDao.insert(PendingAction.refund(auctionId, prevBidder, prevAmount));
                    }
                    txPendingDao.insert(PendingAction.withdraw(auctionId, winner, nextBid));

                    if (auction.needsExtension(config.getExtensionThreshold(), now)) {
                        txAuctionDao.extendAuction(auctionId, now + config.getExtensionTime(), now);
                    }
                });

                processPendingActionsForAuction(auctionId);
            }
        });
    }

    private void processPendingActionsForAuction(UUID auctionId) {
        List<PendingAction> pendings = pendingActionDao.findPendingByAuction(auctionId);
        for (var action : pendings) {
            try {
                var offline = org.bukkit.Bukkit.getOfflinePlayer(action.getPlayerUuid());
                boolean success = switch (action.getActionType()) {
                    case WITHDRAW -> economy.withdraw(offline, action.getAmount());
                    case DEPOSIT, REFUND -> economy.deposit(offline, action.getAmount());
                };

                if (success) {
                    pendingActionDao.updateStatus(action.getId().orElseThrow(),
                        "COMPLETED", System.currentTimeMillis(), null);
                } else {
                    pendingActionDao.updateStatus(action.getId().orElseThrow(),
                        "FAILED", System.currentTimeMillis(), "Economy operation returned false");
                }
            } catch (Exception e) {
                pendingActionDao.updateStatus(action.getId().orElseThrow(),
                    "FAILED", System.currentTimeMillis(), e.getMessage());
                logger.warning("Error processing pending action " + action.getId()
                    + ": " + e.getMessage());
            }
        }
    }
}
