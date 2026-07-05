package com.sysnote8.simpleauction.domain.service

/**
 * 手数料計算ドメインサービス
 *
 * 純粋な計算ロジック。外部依存なし。
 */
class FeeCalculator(
    private val listingFee: Double,
    private val listingFeePercent: Double,
    private val commission: Double,
    private val minimumCommission: Double,
    private val maximumCommission: Double,
) {
    /**
     * 出品手数料を計算する (固定額 + 割合)。
     */
    fun calculateListingFee(startPrice: Double): Double = listingFee + (startPrice * listingFeePercent)

    /**
     * 落札手数料 (運営手数料) を計算する。
     * 最低手数料・最高手数料の設定を反映する。
     */
    fun calculateCommission(finalPrice: Double): Double {
        val raw = finalPrice * commission
        var result = maxOf(raw, minimumCommission)
        if (maximumCommission > 0) {
            result = minOf(result, maximumCommission)
        }
        return result
    }
}
