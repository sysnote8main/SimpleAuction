package com.sysnote8.simpleauction.application.usecase

import com.sysnote8.simpleauction.application.dto.CreateAuctionRequest
import com.sysnote8.simpleauction.application.port.ClockPort
import com.sysnote8.simpleauction.application.port.EconomyPort
import com.sysnote8.simpleauction.application.port.ItemSerializerPort
import com.sysnote8.simpleauction.application.port.MailPort
import com.sysnote8.simpleauction.application.port.TransactionPort
import com.sysnote8.simpleauction.domain.model.Auction
import com.sysnote8.simpleauction.domain.model.PendingAction
import com.sysnote8.simpleauction.domain.repository.AuctionRepository
import com.sysnote8.simpleauction.domain.repository.PendingActionRepository
import com.sysnote8.simpleauction.domain.service.AuctionLockManager
import com.sysnote8.simpleauction.domain.service.FeeCalculator
import com.sysnote8.simpleauction.domain.valueobject.AuctionStatus
import dagger.Lazy
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * オークション関連のユースケース
 *
 * 出品作成、即決、完了処理、キャンセルを担当。
 * DB→Economyの順序でatomic実行する。
 */
@Singleton
class AuctionUseCase
    @Inject
    constructor(
        private val auctionRepository: AuctionRepository,
        private val pendingActionRepository: PendingActionRepository,
        private val mailPort: MailPort,
        private val lockManager: AuctionLockManager,
        private val economyPort: EconomyPort,
        private val feeCalculator: FeeCalculator,
        private val itemSerializer: ItemSerializerPort,
        private val clock: ClockPort,
        private val transaction: TransactionPort,
        private val config: Lazy<PluginConfigPort>,
        private val logger: java.util.logging.Logger,
    ) {
        /**
         * 出品作成
         */
        fun createAuction(
            sellerUuid: UUID,
            sellerName: String,
            request: CreateAuctionRequest,
            hasBypassPermission: Boolean,
        ): Auction {
            val serialized = itemSerializer.serialize(request.item)
            val now = clock.currentTimeMillis()
            val cfg = config.get()

            // DBトランザクション: 上限チェック → INSERT → pending_fee
            val auction: Auction =
                transaction.inTransaction<Auction> {
                    val count = auctionRepository.countActiveBySeller(sellerUuid)
                    if (count >= cfg.maxListingsPerPlayer && !hasBypassPermission) {
                        throw IllegalStateException("出品上限に達しています")
                    }

                    val fee = feeCalculator.calculateListingFee(request.startPrice)
                    val newAuction =
                        Auction(
                            id = UUID.randomUUID(),
                            sellerUuid = sellerUuid,
                            itemData = serialized,
                            amount = request.amount,
                            startPrice = request.startPrice,
                            buyNowPrice = request.buyNowPrice,
                            category = detectCategory(request.item),
                            status = AuctionStatus.ACTIVE,
                            startTime = now,
                            endTime = now + request.duration,
                            createdAt = now,
                            updatedAt = now,
                        )
                    auctionRepository.insert(newAuction)
                    if (fee > 0) {
                        pendingActionRepository.insert(
                            PendingAction.withdraw(newAuction.id, sellerUuid, fee, now),
                        )
                    }
                    newAuction
                }

            // Best-effort: 経済処理
            processPendingActionsForAuction(auction.id)

            return auction
        }

        /**
         * 即決購入
         */
        fun buyNow(
            buyerUuid: UUID,
            buyerName: String,
            auctionId: UUID,
        ) {
            lockManager.executeWithLock(auctionId.toString()) {
                val auction =
                    auctionRepository.findById(auctionId)
                        ?: throw IllegalStateException("オークションが見つかりません")
                val cfg = config.get()

                if (auction.status != AuctionStatus.ACTIVE) {
                    throw IllegalStateException("このオークションは終了しています")
                }
                if (!auction.hasBuyNow()) {
                    throw IllegalStateException("即決価格が設定されていません")
                }
                if (auction.sellerUuid == buyerUuid) {
                    throw IllegalStateException("自分のオークションは購入できません")
                }

                val price = auction.buyNowPrice!!
                val commission = feeCalculator.calculateCommission(price)
                val sellerPayout = price - commission
                val now = clock.currentTimeMillis()

                transaction.inTransaction {
                    auctionRepository.updateBid(auctionId, price, buyerUuid, now)
                    auctionRepository.updateStatus(auctionId, AuctionStatus.COMPLETED, now)
                    pendingActionRepository.insert(PendingAction.withdraw(auctionId, buyerUuid, price, now))
                    pendingActionRepository.insert(PendingAction.deposit(auctionId, auction.sellerUuid, sellerPayout, now))
                    mailPort.deliverMail(buyerUuid, auction.itemData, "WINNING_BID")
                }

                processPendingActionsForAuction(auctionId)
            }
        }

        /**
         * オークション完了処理 (スケジューラから呼ばれる)
         */
        fun completeAuction(auctionId: UUID) {
            lockManager.executeWithLock(auctionId.toString()) {
                val auction = auctionRepository.findById(auctionId) ?: return@executeWithLock
                if (auction.status != AuctionStatus.ACTIVE) return@executeWithLock

                val now = clock.currentTimeMillis()
                transaction.inTransaction {
                    auctionRepository.updateStatus(auctionId, AuctionStatus.COMPLETED, now)

                    val bidder = auction.bidderUuid
                    if (bidder != null) {
                        val finalPrice = auction.currentBid ?: auction.startPrice
                        val commission = feeCalculator.calculateCommission(finalPrice)
                        val sellerPayout = finalPrice - commission
                        pendingActionRepository.insert(PendingAction.withdraw(auctionId, bidder, finalPrice, now))
                        pendingActionRepository.insert(PendingAction.deposit(auctionId, auction.sellerUuid, sellerPayout, now))
                        mailPort.deliverMail(bidder, auction.itemData, "WINNING_BID")
                    } else {
                        mailPort.deliverMail(auction.sellerUuid, auction.itemData, "NO_BIDDER")
                    }
                }

                processPendingActionsForAuction(auctionId)
            }
        }

        /**
         * 出品キャンセル
         */
        fun cancelAuction(
            sellerUuid: UUID,
            auctionId: UUID,
        ) {
            lockManager.executeWithLock(auctionId.toString()) {
                val auction =
                    auctionRepository.findById(auctionId)
                        ?: throw IllegalStateException("オークションが見つかりません")

                if (auction.sellerUuid != sellerUuid) {
                    throw IllegalStateException("自分の出品のみキャンセルできます")
                }
                if (auction.hasBids()) {
                    throw IllegalStateException("入札があるためキャンセルできません")
                }
                if (auction.status != AuctionStatus.ACTIVE) {
                    throw IllegalStateException("このオークションは終了しています")
                }

                val now = clock.currentTimeMillis()
                transaction.inTransaction {
                    auctionRepository.updateStatus(auctionId, AuctionStatus.CANCELLED, now)
                    mailPort.deliverMail(sellerUuid, auction.itemData, "CANCELLED")
                }
            }
        }

        fun getActiveAuctions(
            page: Int,
            pageSize: Int,
        ): List<Auction> {
            val now = clock.currentTimeMillis()
            return auctionRepository.findActive(now, pageSize, page * pageSize)
        }

        fun getSellerAuctions(
            sellerUuid: UUID,
            page: Int,
            pageSize: Int,
        ): List<Auction> = auctionRepository.findBySeller(sellerUuid, pageSize, page * pageSize)

        fun getAuction(auctionId: UUID): Auction =
            auctionRepository.findById(auctionId)
                ?: throw IllegalStateException("Auction not found")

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

        private fun detectCategory(item: Any): com.sysnote8.simpleauction.domain.valueobject.AuctionCategory {
            // カテゴリ判定はインフラ層に委譲するため、デフォルトはOTHER
            return com.sysnote8.simpleauction.domain.valueobject.AuctionCategory.OTHER
        }

        /**
         * プラグイン設定ポート (Application層内の設定参照用)
         */
        interface PluginConfigPort {
            val maxListingsPerPlayer: Int
            val bidStep: Double
            val extensionThreshold: Long
            val extensionTime: Long
            val listingFee: Double
            val listingFeePercent: Double
            val commission: Double
            val minimumCommission: Double
            val maximumCommission: Double
        }
    }
