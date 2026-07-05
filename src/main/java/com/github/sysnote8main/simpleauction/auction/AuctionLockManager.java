package com.github.sysnote8main.simpleauction.auction;

import com.google.inject.Singleton;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * オークション単位の排他Mutex (ConcurrentHashMap<UUID, ReentrantLock>)。
 *
 * 全クリティカルパスはこのクラスを通る。
 * ロック解放後に待機スレッドがいなければマップから削除する (メモリリーク防止)。
 */
@Singleton
public class AuctionLockManager {

    private final ConcurrentHashMap<String, ReentrantLock> locks = new ConcurrentHashMap<>();

    /**
     * ロック獲得 → 実行 → 解放 (void)。
     */
    public void executeWithLock(String auctionId, Runnable action) {
        ReentrantLock lock = locks.computeIfAbsent(auctionId, k -> new ReentrantLock());
        lock.lock();
        try {
            action.run();
        } finally {
            lock.unlock();
            cleanupIfUncontended(auctionId, lock);
        }
    }

    /**
     * ロック獲得 → 実行 → 解放 (戻り値あり)。
     */
    public <T> T executeWithLock(String auctionId, Supplier<T> action) {
        ReentrantLock lock = locks.computeIfAbsent(auctionId, k -> new ReentrantLock());
        lock.lock();
        try {
            return action.get();
        } finally {
            lock.unlock();
            cleanupIfUncontended(auctionId, lock);
        }
    }

    /**
     * ロック解放後、待機スレッドがいなければマップから削除する。
     */
    private void cleanupIfUncontended(String auctionId, ReentrantLock lock) {
        if (!lock.hasQueuedThreads()) {
            locks.remove(auctionId, lock);
        }
    }

    /**
     * 現在のロック数を取得する (監視用)。
     */
    public int getActiveLockCount() {
        return locks.size();
    }
}
