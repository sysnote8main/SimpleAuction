package com.sysnote8.simpleauction.domain.model

import java.util.UUID

/**
 * Vault操作のジャーナルエントリ
 *
 * DBトランザクション内で記録され、起動時リカバリで再実行される。
 * status: PENDING → COMPLETED または FAILED
 */
data class PendingAction(
    val id: Long? = null,
    val auctionId: UUID,
    val actionType: ActionType,
    val playerUuid: UUID,
    val amount: Double,
    val status: String = "PENDING",
    val createdAt: Long,
    val completedAt: Long? = null,
    val errorMessage: String? = null,
) {
    enum class ActionType {
        WITHDRAW,
        DEPOSIT,
        REFUND,
    }

    companion object {
        fun withdraw(
            auctionId: UUID,
            playerUuid: UUID,
            amount: Double,
            createdAt: Long,
        ): PendingAction =
            PendingAction(
                auctionId = auctionId,
                actionType = ActionType.WITHDRAW,
                playerUuid = playerUuid,
                amount = amount,
                createdAt = createdAt,
            )

        fun deposit(
            auctionId: UUID,
            playerUuid: UUID,
            amount: Double,
            createdAt: Long,
        ): PendingAction =
            PendingAction(
                auctionId = auctionId,
                actionType = ActionType.DEPOSIT,
                playerUuid = playerUuid,
                amount = amount,
                createdAt = createdAt,
            )

        fun refund(
            auctionId: UUID,
            playerUuid: UUID,
            amount: Double,
            createdAt: Long,
        ): PendingAction =
            PendingAction(
                auctionId = auctionId,
                actionType = ActionType.REFUND,
                playerUuid = playerUuid,
                amount = amount,
                createdAt = createdAt,
            )
    }
}
