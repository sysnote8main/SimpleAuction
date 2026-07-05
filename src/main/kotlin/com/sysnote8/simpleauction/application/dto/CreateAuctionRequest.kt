package com.sysnote8.simpleauction.application.dto

/**
 * 出品作成リクエストDTO
 *
 * プレゼンテーション層からアプリケーション層への入力。
 */
data class CreateAuctionRequest(
    val item: Any, // ItemStack
    val amount: Int,
    val startPrice: Double,
    val buyNowPrice: Double?,
    val duration: Long,
)
