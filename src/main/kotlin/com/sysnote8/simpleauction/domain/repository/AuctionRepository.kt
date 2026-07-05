package com.sysnote8.simpleauction.domain.repository

import com.sysnote8.simpleauction.domain.model.Auction
import com.sysnote8.simpleauction.domain.valueobject.AuctionCategory
import com.sysnote8.simpleauction.domain.valueobject.AuctionStatus
import java.util.UUID

/**
 * オークションリポジトリインターフェース
 *
 * 永続化層の抽象化。インフラストラクチャ層で実装される。
 */
interface AuctionRepository {
    fun findById(id: UUID): Auction?

    fun findActive(
        currentTime: Long,
        limit: Int,
        offset: Int,
    ): List<Auction>

    fun findExpiredActive(
        currentTime: Long,
        limit: Int,
    ): List<Auction>

    fun findBySeller(
        sellerUuid: UUID,
        limit: Int,
        offset: Int,
    ): List<Auction>

    fun findByCategory(
        category: AuctionCategory,
        currentTime: Long,
        limit: Int,
        offset: Int,
    ): List<Auction>

    fun countActiveBySeller(sellerUuid: UUID): Int

    fun insert(auction: Auction)

    fun updateStatus(
        id: UUID,
        status: AuctionStatus,
        updatedAt: Long,
    )

    fun updateBid(
        id: UUID,
        currentBid: Double,
        bidderUuid: UUID,
        updatedAt: Long,
    )

    fun extendAuction(
        id: UUID,
        newEndTime: Long,
        updatedAt: Long,
    )
}
