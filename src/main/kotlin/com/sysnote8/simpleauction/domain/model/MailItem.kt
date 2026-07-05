package com.sysnote8.simpleauction.domain.model

import java.util.UUID

/**
 * オフラインプレイヤーへのアイテム配送キューエントリ
 */
data class MailItem(
    val id: Long? = null,
    val playerUuid: UUID,
    val itemData: String,
    val reason: String,
    val createdAt: Long,
    val claimed: Boolean = false,
)
