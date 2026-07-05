package com.sysnote8.simpleauction.domain.repository

import com.sysnote8.simpleauction.domain.model.PendingAction
import java.util.UUID

/**
 * ペンディングアクションリポジトリインターフェース
 *
 * 永続化層の抽象化。インフラストラクチャ層で実装される。
 */
interface PendingActionRepository {
    fun findPendingByAuction(auctionId: UUID): List<PendingAction>

    fun findByStatus(status: String): List<PendingAction>

    fun insert(action: PendingAction)

    fun updateStatus(
        id: Long,
        status: String,
        completedAt: Long?,
        errorMessage: String?,
    )
}
