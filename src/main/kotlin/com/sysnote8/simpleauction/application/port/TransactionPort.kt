package com.sysnote8.simpleauction.application.port

/**
 * トランザクション管理ポート
 *
 * DBトランザクションを抽象化するインターフェース。
 * インフラストラクチャ層で実装される。
 */
interface TransactionPort {
    fun <T> inTransaction(action: () -> T): T

    fun inTransaction(action: () -> Unit)
}
