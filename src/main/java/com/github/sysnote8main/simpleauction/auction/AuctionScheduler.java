package com.github.sysnote8main.simpleauction.auction;

import com.github.sysnote8main.simpleauction.storage.dao.AuctionDao;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.logging.Logger;

/**
 * 2秒間隔の定期完了チェック。
 * 起動時にcatchUp (未完了の期限切れを一括処理) を実行する。
 */
@Singleton
public class AuctionScheduler {

    private final AuctionDao auctionDao;
    private final AuctionManager auctionManager;
    private final Plugin plugin;
    private final Logger logger;
    private BukkitTask task;

    private static final int BATCH_SIZE = 20;
    private static final long INTERVAL_TICKS = 40L; // 2秒 = 40 ticks

    @Inject
    public AuctionScheduler(AuctionDao auctionDao,
                            AuctionManager auctionManager,
                            Plugin plugin,
                            Logger logger) {
        this.auctionDao = auctionDao;
        this.auctionManager = auctionManager;
        this.plugin = plugin;
        this.logger = logger;
    }

    /**
     * 起動時キャッチアップを行い、定期チェックを開始する。
     */
    public void start() {
        catchUpExpired();
        task = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            var expired = auctionDao.findExpiredActive(System.currentTimeMillis(), BATCH_SIZE);
            for (var auction : expired) {
                Bukkit.getGlobalRegionScheduler().run(plugin, scheduledTask ->
                    auctionManager.completeAuction(auction.getId()));
            }
        }, INTERVAL_TICKS, INTERVAL_TICKS);
        logger.info("Auction scheduler started (interval: 2s, batch: " + BATCH_SIZE + ")");
    }

    /**
     * 定期チェックを停止する。
     */
    public void stop() {
        if (task != null && !task.isCancelled()) {
            task.cancel();
            task = null;
            logger.info("Auction scheduler stopped");
        }
    }

    /**
     * 起動時キャッチアップ: 未完了の期限切れを一括処理する。
     */
    private void catchUpExpired() {
        logger.info("Catching up expired auctions...");
        var expired = auctionDao.findExpiredActive(System.currentTimeMillis(), 100);
        int count = 0;
        for (var auction : expired) {
            auctionManager.completeAuction(auction.getId());
            count++;
        }
        if (count > 0) {
            logger.info("Caught up " + count + " expired auctions");
        }
    }

    /**
     * スケジューラが稼働中かチェックする。
     */
    public boolean isRunning() {
        return task != null && !task.isCancelled();
    }
}
