package com.sysnote8.simpleauction.domain.model

import java.util.UUID

/**
 * 入札エンティティ
 */
data class Bid(
    val id: Long? = null, // DB auto-increment、insert前はnull
    val auctionId: UUID,
    val bidderUuid: UUID,
    val amount: Double,
    val isAutoBid: Boolean = false,
    val maxBid: Double? = null, // 自動入札の場合のみ有効
    val createdAt: Long,
)
