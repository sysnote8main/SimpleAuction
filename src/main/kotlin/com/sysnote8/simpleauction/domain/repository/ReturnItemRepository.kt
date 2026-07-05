package com.sysnote8.simpleauction.domain.repository

import com.sysnote8.simpleauction.domain.model.ReturnItem
import java.util.UUID

/**
 * 返品アイテムリポジトリインターフェース
 *
 * 永続化層の抽象化。インフラストラクチャ層で実装される。
 */
interface ReturnItemRepository {
    fun findUnclaimedByPlayer(playerUuid: UUID): List<ReturnItem>

    fun insert(returnItem: ReturnItem)

    fun markClaimed(id: Long)
}
