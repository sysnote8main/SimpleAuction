package com.sysnote8.simpleauction.application.port

/**
 * 時刻取得ポート
 *
 * 現在時刻の取得を抽象化するインターフェース。
 * インフラストラクチャ層で実装される。
 */
interface ClockPort {
    fun currentTimeMillis(): Long
}
