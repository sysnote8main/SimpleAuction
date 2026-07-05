package com.sysnote8.simpleauction.application.usecase

import com.sysnote8.simpleauction.application.port.ClockPort
import com.sysnote8.simpleauction.application.port.EconomyPort
import com.sysnote8.simpleauction.application.port.TransactionPort
import com.sysnote8.simpleauction.domain.model.Bid
import com.sysnote8.simpleauction.domain.model.PendingAction
import com.sysnote8.simpleauction.domain.repository.AuctionRepository
import com.sysnote8.simpleauction.domain.repository.BidRepository
import com.sysnote8.simpleauction.domain.repository.PendingActionRepository
import com.sysnote8.simpleauction.domain.service.AuctionLockManager
import com.sysnote8.simpleauction.domain.valueobject.AuctionStatus
import dagger.Lazy
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 入札関連のユースケース
 *
 * 通常入札、自動入札設定、自動入札エンジンを担当。
 * 全てのクリティカルパスは LockManager を通る。
 */
@Singleton
class BidUseCase
    @Inject
    constructor(
        private val auctionRepository: AuctionRepository,
        private val bidRepository: BidRepository,
        private val pendingActionRepository: PendingActionRepository,
        private val lockManager: AuctionLockManager,
        private val economyPort: EconomyPort,
        private val clock: ClockPort,
        private val transaction: TransactionPort,
        private val config: Lazy<AuctionUseCase.PluginConfigPort>,
        private val logger: java.util.logging.Logger,
    ) {
        /**
         * 通常入札
         */
        fun placeBid(
            bidderUuid: UUID,
            bidderName: String,
            auctionId: UUID,
            amount: Double,
        ) {
            lockManager.executeWithLock(auctionId.toString()) {
                val auction =
                    auctionRepository.findById(auctionId)
                        ?: throw IllegalStateException("オークションが見つかりません")
                val cfg = config.get()

                if (auction.status != AuctionStatus.ACTIVE) {
                    throw IllegalStateException("このオークションは終了しています")
                }
                if (auction.sellerUuid == bidderUuid) {
                    throw IllegalStateException("自分のオークションには入札できません")
                }
                val minBid = auction.getCurrentPrice() + cfg.bidStep
                if (amount < minBid) {
                    throw IllegalStateException("入札額は現在価格 + ${cfg.bidStep}以上である必要があります")
                }
                if (!economyPort.hasBalance(bidderUuid, amount)) {
                    throw IllegalStateException("残高が不足しています")
                }

                val now = clock.currentTimeMillis()
                val prevBidder = auction.bidderUuid
                val prevAmount = auction.currentBid ?: 0.0

                transaction.inTransaction {
                    auctionRepository.updateBid(auctionId, amount, bidderUuid, now)
                    bidRepository.insert(
                        Bid(
                            auctionId = auctionId,
                            bidderUuid = bidderUuid,
                            amount = amount,
                            isAutoBid = false,
                            createdAt = now,
                        ),
                    )
                    if (prevBidder != null) {
                        pendingActionRepository.insert(PendingAction.refund(auctionId, prevBidder, prevAmount, now))
                    }
                    pendingActionRepository.insert(PendingAction.withdraw(auctionId, bidderUuid, amount, now))

                    if (auction.needsExtension(cfg.extensionThreshold, now)) {
                        auctionRepository.extendAuction(auctionId, now + cfg.extensionTime, now)
                    }
                }

                processPendingActionsForAuction(auctionId)
                processAutoBids(auctionId)
            }
        }

        /**
         * 自動入札設定
         */
        fun setAutoBid(
            bidderUuid: UUID,
            bidderName: String,
            auctionId: UUID,
            maxBid: Double,
        ) {
            lockManager.executeWithLock(auctionId.toString()) {
                val auction =
                    auctionRepository.findById(auctionId)
                        ?: throw IllegalStateException("オークションが見つかりません")

                if (auction.status != AuctionStatus.ACTIVE) {
                    throw IllegalStateException("このオークションは終了しています")
                }
                if (maxBid <= auction.getCurrentPrice()) {
                    throw IllegalStateException("最大入札額は現在価格より高い必要があります")
                }

                val now = clock.currentTimeMillis()
                transaction.inTransaction {
                    bidRepository.insert(
                        Bid(
                            auctionId = auctionId,
                            bidderUuid = bidderUuid,
                            amount = auction.getCurrentPrice(),
                            isAutoBid = true,
                            maxBid = maxBid,
                            createdAt = now,
                        ),
                    )
                }

                processAutoBids(auctionId)
            }
        }

        /**
         * 自動入札エンジン
         */
        fun processAutoBids(auctionId: UUID) {
            lockManager.executeWithLock(auctionId.toString()) {
                val auction = auctionRepository.findById(auctionId) ?: return@executeWithLock
                if (auction.status != AuctionStatus.ACTIVE) return@executeWithLock

                val autoBids = bidRepository.findActiveAutoBidsByAuction(auctionId)
                if (autoBids.size < 2) return@executeWithLock

                val cfg = config.get()

                // MaxBid降順でソート
                autoBids.sortedByDescending { it.maxBid ?: 0.0 }

                val highest = autoBids[0].maxBid ?: 0.0
                val secondHighest = autoBids[1].maxBid ?: 0.0
                val nextBid = minOf(secondHighest + cfg.bidStep, highest)

                if (nextBid > auction.getCurrentPrice()) {
                    val now = clock.currentTimeMillis()
                    val winner = autoBids[0].bidderUuid
                    val prevBidder = auction.bidderUuid
                    val prevAmount = auction.currentBid ?: 0.0

                    transaction.inTransaction {
                        auctionRepository.updateBid(auctionId, nextBid, winner, now)
                        bidRepository.insert(
                            Bid(
                                auctionId = auctionId,
                                bidderUuid = winner,
                                amount = nextBid,
                                isAutoBid = true,
                                createdAt = now,
                            ),
                        )
                        if (prevBidder != null) {
                            pendingActionRepository.insert(PendingAction.refund(auctionId, prevBidder, prevAmount, now))
                        }
                        pendingActionRepository.insert(PendingAction.withdraw(auctionId, winner, nextBid, now))

                        if (auction.needsExtension(cfg.extensionThreshold, now)) {
                            auctionRepository.extendAuction(auctionId, now + cfg.extensionTime, now)
                        }
                    }

                    processPendingActionsForAuction(auctionId)
                }
            }
        }

        fun getBidsByAuction(
            auctionId: UUID,
            page: Int,
            pageSize: Int,
        ): List<Bid> = bidRepository.findByAuction(auctionId, pageSize, page * pageSize)

        private fun processPendingActionsForAuction(auctionId: UUID) {
            val pendings = pendingActionRepository.findPendingByAuction(auctionId)
            for (action in pendings) {
                try {
                    val success =
                        when (action.actionType) {
                            PendingAction.ActionType.WITHDRAW -> {
                                economyPort.withdraw(action.playerUuid, action.amount)
                            }

                            PendingAction.ActionType.DEPOSIT, PendingAction.ActionType.REFUND -> {
                                economyPort.deposit(
                                    action.playerUuid,
                                    action.amount,
                                )
                            }
                        }

                    if (success) {
                        pendingActionRepository.updateStatus(action.id!!, "COMPLETED", clock.currentTimeMillis(), null)
                    } else {
                        pendingActionRepository.updateStatus(
                            action.id!!,
                            "FAILED",
                            clock.currentTimeMillis(),
                            "Economy operation returned false",
                        )
                    }
                } catch (e: Exception) {
                    pendingActionRepository.updateStatus(action.id!!, "FAILED", clock.currentTimeMillis(), e.message)
                    logger.warning("Error processing pending action ${action.id}: ${e.message}")
                }
            }
        }
    }
