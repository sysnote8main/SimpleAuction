package com.sysnote8.simpleauction.domain.service

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.locks.ReentrantLock

/**
 * オークション単位の排他Mutex
 *
 * 全クリティカルパスはこのクラスを通る。
 * ロック解放後に待機スレッドがいなければマップから削除する (メモリリーク防止)。
 */
class AuctionLockManager {
    private val locks = ConcurrentHashMap<String, ReentrantLock>()

    /**
     * ロック獲得 → 実行 → 解放 (Unit)。
     */
    fun <T> executeWithLock(
        auctionId: String,
        action: () -> T,
    ): T {
        val lock = locks.computeIfAbsent(auctionId) { ReentrantLock() }
        lock.lock()
        try {
            return action()
        } finally {
            lock.unlock()
            cleanupIfUncontended(auctionId, lock)
        }
    }

    /**
     * ロック解放後、待機スレッドがいなければマップから削除する。
     */
    private fun cleanupIfUncontended(
        auctionId: String,
        lock: ReentrantLock,
    ) {
        if (!lock.hasQueuedThreads()) {
            locks.remove(auctionId, lock)
        }
    }

    /**
     * 現在のロック数を取得する (監視用)。
     */
    fun getActiveLockCount(): Int = locks.size
}
