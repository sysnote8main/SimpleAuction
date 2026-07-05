package com.sysnote8.simpleauction.application.port

import java.util.UUID

/**
 * メール配信ポート
 *
 * プレイヤーへのアイテム配送を抽象化するインターフェース。
 * インフラストラクチャ層で実装される。
 */
interface MailPort {
    fun deliverMail(
        playerUuid: UUID,
        itemData: String,
        reason: String,
    )

    fun deliverReturn(
        playerUuid: UUID,
        itemData: String,
        reason: String,
    )
}
