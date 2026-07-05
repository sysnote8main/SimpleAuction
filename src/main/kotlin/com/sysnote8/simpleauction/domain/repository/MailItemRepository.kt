package com.sysnote8.simpleauction.domain.repository

import com.sysnote8.simpleauction.domain.model.MailItem
import java.util.UUID

/**
 * メールアイテムリポジトリインターフェース
 *
 * 永続化層の抽象化。インフラストラクチャ層で実装される。
 */
interface MailItemRepository {
    fun findUnclaimedByPlayer(playerUuid: UUID): List<MailItem>

    fun insert(mail: MailItem)

    fun markClaimed(id: Long)
}
