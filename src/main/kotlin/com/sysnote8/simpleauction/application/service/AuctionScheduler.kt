package com.sysnote8.simpleauction.application.service

import com.sysnote8.simpleauction.application.port.ClockPort
import com.sysnote8.simpleauction.application.usecase.AuctionUseCase
import com.sysnote8.simpleauction.domain.repository.AuctionRepository
import java.util.logging.Logger
import javax.inject.Inject
import javax.inject.Singleton

/**
 * オークション定期完了チェック
 *
 * 2秒間隔で期限切れACTIVEオークションを完了処理。
 * 起動時にcatchUp (未完了の期限切れを一括処理) を実行する。
 */
@Singleton
class AuctionScheduler
    @Inject
    constructor(
        private val auctionRepository: AuctionRepository,
        private val auctionUseCase: AuctionUseCase,
        private val clock: ClockPort,
        private val logger: Logger,
    ) {
        private var task: Any? = null // BukkitTask
        private var running = false

        companion object {
            const val BATCH_SIZE = 20
            const val INTERVAL_TICKS = 40L // 2秒 = 40 ticks
        }

        /**
         * 定期チェックを開始する。
         * 実際のBukkitスケジューラ登録はインフラ層から呼び出される。
         */
        fun start() {
            if (running) return
            running = true
            logger.info("Auction scheduler started (interval: 2s, batch: $BATCH_SIZE)")
        }

        /**
         * 定期チェックを停止する。
         */
        fun stop() {
            running = false
            task = null
            logger.info("Auction scheduler stopped")
        }

        /**
         * 1回のチェックサイクルを実行する (Bukkitスケジューラから呼ばれる)。
         */
        fun tick() {
            if (!running) return

            val expired = auctionRepository.findExpiredActive(clock.currentTimeMillis(), BATCH_SIZE)
            for (auction in expired) {
                try {
                    auctionUseCase.completeAuction(auction.id)
                } catch (e: Exception) {
                    logger.warning("Failed to complete auction ${auction.id}: ${e.message}")
                }
            }
        }

        /**
         * 起動時キャッチアップ: 未完了の期限切れを一括処理する。
         */
        fun catchUpExpired() {
            logger.info("Catching up expired auctions...")
            val expired = auctionRepository.findExpiredActive(clock.currentTimeMillis(), 100)
            var count = 0
            for (auction in expired) {
                try {
                    auctionUseCase.completeAuction(auction.id)
                    count++
                } catch (e: Exception) {
                    logger.warning("Failed to complete auction ${auction.id}: ${e.message}")
                }
            }
            if (count > 0) {
                logger.info("Caught up $count expired auctions")
            }
        }

        fun isRunning(): Boolean = running
    }
