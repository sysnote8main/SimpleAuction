package com.github.sysnote8main.simpleauction.auction;

import com.github.sysnote8main.simpleauction.config.PluginConfig;
import com.github.sysnote8main.simpleauction.economy.EconomyManager;
import com.github.sysnote8main.simpleauction.model.Auction;
import com.github.sysnote8main.simpleauction.model.AuctionCategory;
import com.github.sysnote8main.simpleauction.model.AuctionStatus;
import com.github.sysnote8main.simpleauction.model.CreateAuctionRequest;
import com.github.sysnote8main.simpleauction.model.PendingAction;
import com.github.sysnote8main.simpleauction.storage.MailManager;
import com.github.sysnote8main.simpleauction.storage.dao.AuctionDao;
import com.github.sysnote8main.simpleauction.storage.dao.PendingActionDao;
import com.github.sysnote8main.simpleauction.util.ItemSerializer;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jdbi.v3.core.Jdbi;

import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * 出品作成、即決、完了処理、キャンセルを担当。
 * DB→Economyの順序でatomic実行する。
 */
@Singleton
public class AuctionManager {

    private final AuctionDao auctionDao;
    private final PendingActionDao pendingActionDao;
    private final MailManager mailManager;
    private final AuctionLockManager lockManager;
    private final EconomyManager economy;
    private final PluginConfig config;
    private final AuctionFeeCalculator feeCalc;
    private final Jdbi jdbi;
    private final Logger logger;

    @Inject
    public AuctionManager(AuctionDao auctionDao,
                          PendingActionDao pendingActionDao,
                          MailManager mailManager,
                          AuctionLockManager lockManager,
                          EconomyManager economy,
                          PluginConfig config,
                          AuctionFeeCalculator feeCalc,
                          Jdbi jdbi,
                          Logger logger) {
        this.auctionDao = auctionDao;
        this.pendingActionDao = pendingActionDao;
        this.mailManager = mailManager;
        this.lockManager = lockManager;
        this.economy = economy;
        this.config = config;
        this.feeCalc = feeCalc;
        this.jdbi = jdbi;
        this.logger = logger;
    }

    /**
     * 出品を作成する (ロック不要: 新規リソース)。
     */
    public Auction createAuction(Player seller, CreateAuctionRequest req) {
        String serialized = ItemSerializer.serialize(req.getItem());
        long now = System.currentTimeMillis();

        // 1. DBトランザクション: 上限チェック → INSERT → pending_fee
        Auction auction = jdbi.inTransaction(handle -> {
            AuctionDao txDao = handle.attach(AuctionDao.class);
            PendingActionDao txPendingDao = handle.attach(PendingActionDao.class);

            int count = txDao.countBySeller(seller.getUniqueId());
            if (count >= config.getMaxListingsPerPlayer()
                && !seller.hasPermission("simpleauction.bypass.limit")) {
                throw new IllegalStateException("出品上限に達しています");
            }

            double fee = feeCalc.calculateListingFee(req.getStartPrice());
            Auction a = Auction.builder()
                .id(UUID.randomUUID())
                .sellerUuid(seller.getUniqueId())
                .itemData(serialized)
                .amount(req.getAmount())
                .startPrice(req.getStartPrice())
                .buyNowPrice(req.getBuyNowPrice())
                .category(detectCategory(req.getItem().getType()))
                .status(AuctionStatus.ACTIVE)
                .startTime(now)
                .endTime(now + req.getDuration())
                .createdAt(now)
                .updatedAt(now)
                .build();

            txDao.insert(a);

            if (fee > 0) {
                PendingAction feeAction = PendingAction.withdraw(
                    a.getId(), seller.getUniqueId(), fee);
                txPendingDao.insert(feeAction);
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

    /**
     * 即決購入 (ロック必要)。
     */
    public void buyNow(Player buyer, UUID auctionId) {
        lockManager.executeWithLock(auctionId.toString(), () -> {
            Auction auction = auctionDao.findById(auctionId)
                .orElseThrow(() -> new IllegalStateException("Auction not found"));

            // Verify-Before-Act
            if (auction.getStatus() != AuctionStatus.ACTIVE) {
                throw new IllegalStateException("このオークションは終了しています");
            }
            if (!auction.hasBuyNow()) {
                throw new IllegalStateException("即決価格が設定されていません");
            }
            if (auction.getSellerUuid().equals(buyer.getUniqueId())) {
                throw new IllegalStateException("自分の出品には購入できません");
            }

            double price = auction.getBuyNowPrice().orElseThrow();
            double commission = feeCalc.calculateCommission(price);
            double sellerPayout = price - commission;
            long now = System.currentTimeMillis();

            // DBトランザクション: ステータス + pending + mail
            jdbi.useTransaction(handle -> {
                AuctionDao txDao = handle.attach(AuctionDao.class);
                PendingActionDao txPendingDao = handle.attach(PendingActionDao.class);

                txDao.updateBid(auctionId, price, buyer.getUniqueId(), now);
                txDao.updateStatus(auctionId, AuctionStatus.COMPLETED.name(), now);
                txPendingDao.insert(PendingAction.withdraw(auctionId, buyer.getUniqueId(), price));
                txPendingDao.insert(PendingAction.deposit(auctionId, auction.getSellerUuid(), sellerPayout));
                mailManager.enqueue(buyer.getUniqueId(), auction.getItemData(), "WINNING_BID");
            });

            // Best-effort: 経済処理
            processPendingActionsForAuction(auctionId);
        });
    }

    /**
     * オークション完了処理 (スケジューラから呼ばれる、べき等)。
     */
    public void completeAuction(UUID auctionId) {
        lockManager.executeWithLock(auctionId.toString(), () -> {
            Auction auction = auctionDao.findById(auctionId).orElse(null);
            // べき等: 既に完了/キャンセル済みなら何もしない
            if (auction == null || auction.getStatus() != AuctionStatus.ACTIVE) return;

            long now = System.currentTimeMillis();

            jdbi.useTransaction(handle -> {
                AuctionDao txDao = handle.attach(AuctionDao.class);
                PendingActionDao txPendingDao = handle.attach(PendingActionDao.class);

                txDao.updateStatus(auctionId, AuctionStatus.COMPLETED.name(), now);

                if (auction.hasBids()) {
                    double finalPrice = auction.getCurrentPrice();
                    double commission = feeCalc.calculateCommission(finalPrice);
                    double sellerPayout = finalPrice - commission;
                    UUID winner = auction.getBidderUuid().orElseThrow();

                    txPendingDao.insert(PendingAction.withdraw(auctionId, winner, finalPrice));
                    txPendingDao.insert(PendingAction.deposit(auctionId, auction.getSellerUuid(), sellerPayout));
                    mailManager.enqueue(winner, auction.getItemData(), "WINNING_BID");
                } else {
                    mailManager.enqueue(auction.getSellerUuid(), auction.getItemData(), "NO_BIDDER");
                }
            });

            processPendingActionsForAuction(auctionId);
        });
    }

    /**
     * 出品キャンセル (ロック必要)。入札がある場合はキャンセル不可。
     */
    public void cancelAuction(Player seller, UUID auctionId) {
        lockManager.executeWithLock(auctionId.toString(), () -> {
            Auction auction = auctionDao.findById(auctionId)
                .orElseThrow(() -> new IllegalStateException("Auction not found"));

            if (!auction.getSellerUuid().equals(seller.getUniqueId())) {
                throw new IllegalStateException("自分の出品のみキャンセルできます");
            }
            if (auction.hasBids()) {
                throw new IllegalStateException("入札があるためキャンセルできません");
            }
            if (auction.getStatus() != AuctionStatus.ACTIVE) {
                throw new IllegalStateException("このオークションは終了しています");
            }

            long now = System.currentTimeMillis();
            jdbi.useTransaction(handle -> {
                AuctionDao txDao = handle.attach(AuctionDao.class);

                txDao.updateStatus(auctionId, AuctionStatus.CANCELLED.name(), now);
                mailManager.enqueue(seller.getUniqueId(), auction.getItemData(), "CANCELLED");
            });
        });
    }

    /**
     * オークション一覧を取得する (ページネーション用)。
     */
    public List<Auction> getActiveAuctions(int page, int pageSize) {
        int offset = page * pageSize;
        return auctionDao.findActive(System.currentTimeMillis(), pageSize, offset);
    }

    /**
     * 自分が出品したオークション一覧を取得する。
     */
    public List<Auction> getSellerAuctions(UUID sellerUuid, int page, int pageSize) {
        int offset = page * pageSize;
        return auctionDao.findBySeller(sellerUuid, pageSize, offset);
    }

    /**
     * オークションをIDで取得する。
     */
    public Auction getAuction(UUID auctionId) {
        return auctionDao.findById(auctionId)
            .orElseThrow(() -> new IllegalStateException("Auction not found"));
    }

    /**
     * オークションに関連するPENDINGアクションを処理する (best-effort)。
     */
    /**
     * アイテムタイプからカテゴリを判定する。
     */
    private AuctionCategory detectCategory(org.bukkit.Material material) {
        String name = material.name();
        if (name.contains("SWORD") || name.contains("AXE") || name.contains("BOW") || name.contains("TRIDENT")) {
            return AuctionCategory.WEAPON;
        }
        if (name.contains("HELMET") || name.contains("CHESTPLATE") || name.contains("LEGGINGS") || name.contains("BOOTS")
            || name.contains("SHIELD")) {
            return AuctionCategory.ARMOR;
        }
        if (name.contains("PICKAXE") || name.contains("SHOVEL") || name.contains("HOE") || name.contains("FISHING_ROD")
            || name.contains("SHEARS") || name.contains("FLINT_AND_STEEL")) {
            return AuctionCategory.TOOL;
        }
        if (name.contains("COOKED") || name.contains("RAW") || name.contains("BREAD") || name.contains("APPLE")
            || name.contains("STEW") || name.contains("SOUP") || name.contains("PORK") || name.contains("BEEF")
            || name.contains("CHICKEN") || name.contains("FISH") || name.contains("MUTTON") || name.contains("RABBIT")) {
            return AuctionCategory.FOOD;
        }
        if (name.contains("POTION") || name.contains("SPLASH") || name.contains("LINGERING")) {
            return AuctionCategory.POTION;
        }
        if (name.contains("ENCHANTED_BOOK")) {
            return AuctionCategory.ENCHANTMENT;
        }
        if (name.contains("SPAWN_EGG")) {
            return AuctionCategory.SPAWN_EGG;
        }
        if (material.isBlock()) {
            return AuctionCategory.BLOCK;
        }
        if (name.contains("IRON") || name.contains("GOLD") || name.contains("DIAMOND") || name.contains("EMERALD")
            || name.contains("REDSTONE") || name.contains("LAPIS") || name.contains("QUARTZ")
            || name.contains("WOOD") || name.contains("STONE") || name.contains("STRING") || name.contains("LEATHER")) {
            return AuctionCategory.MATERIAL;
        }
        return AuctionCategory.OTHER;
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
                    logger.warning("Failed to process pending action " + action.getId()
                        + " (type=" + action.getActionType() + ")");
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
