package com.sysnote8.simpleauction.domain.repository

import com.sysnote8.simpleauction.domain.model.Bid
import java.util.UUID

/**
 * 入札リポジトリインターフェース
 *
 * 永続化層の抽象化。インフラストラクチャ層で実装される。
 */
interface BidRepository {
    fun findByAuction(
        auctionId: UUID,
        limit: Int,
        offset: Int,
    ): List<Bid>

    fun findActiveAutoBidsByAuction(auctionId: UUID): List<Bid>

    fun countByAuction(auctionId: UUID): Int

    fun insert(bid: Bid)
}
