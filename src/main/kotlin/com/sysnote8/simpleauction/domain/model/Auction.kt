package com.sysnote8.simpleauction.domain.model

import com.sysnote8.simpleauction.domain.valueobject.AuctionCategory
import com.sysnote8.simpleauction.domain.valueobject.AuctionStatus
import java.util.UUID

/**
 * オークションエンティティ
 *
 * 状態と時間の問合せメソッドを持つ。
 */
data class Auction(
    val id: UUID,
    val sellerUuid: UUID,
    val itemData: String,
    val amount: Int,
    val startPrice: Double,
    val buyNowPrice: Double? = null,
    val currentBid: Double? = null,
    val bidderUuid: UUID? = null,
    val category: AuctionCategory = AuctionCategory.OTHER,
    val status: AuctionStatus = AuctionStatus.ACTIVE,
    val startTime: Long,
    val endTime: Long,
    val isExtended: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
) {
    /**
     * 現在の価格を返す。入札があれば currentBid、なければ startPrice。
     */
    fun getCurrentPrice(): Double = currentBid ?: startPrice

    /**
     * 残り時間をミリ秒で返す。既に終了していれば 0。
     */
    fun getRemainingTime(now: Long): Long = maxOf(0L, endTime - now)

    /**
     * 自動延長が必要か判定する。
     */
    fun needsExtension(
        thresholdMillis: Long,
        now: Long,
    ): Boolean {
        if (status != AuctionStatus.ACTIVE) return false
        return (endTime - now) <= thresholdMillis
    }

    /**
     * 即決が利用可能か (即決価格あり & ACTIVE状態)。
     */
    fun isBuyNowAvailable(): Boolean = buyNowPrice != null && status == AuctionStatus.ACTIVE

    /**
     * 入札があるか。
     */
    fun hasBids(): Boolean = bidderUuid != null

    /**
     * 即決価格を持つか。
     */
    fun hasBuyNow(): Boolean = buyNowPrice != null
}
