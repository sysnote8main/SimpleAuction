package com.sysnote8.simpleauction.application.port

import java.util.UUID

/**
 * 経済操作ポート
 *
 * ドメイン層が外部経済システムに依存するためのインターフェース。
 * インフラストラクチャ層で実装される。
 */
interface EconomyPort {
    fun hasBalance(
        playerUuid: UUID,
        amount: Double,
    ): Boolean

    fun withdraw(
        playerUuid: UUID,
        amount: Double,
    ): Boolean

    fun deposit(
        playerUuid: UUID,
        amount: Double,
    ): Boolean

    fun getBalance(playerUuid: UUID): Double

    fun format(amount: Double): String
}
