package com.sysnote8.simpleauction.domain.model

import java.util.UUID

/**
 * 出品者への返品キューエントリ
 *
 * 入札なし完了 / キャンセル / クラッシュリカバリ時に使用。
 */
data class ReturnItem(
    val id: Long? = null,
    val playerUuid: UUID,
    val itemData: String,
    val reason: String,
    val createdAt: Long,
    val claimed: Boolean = false,
)
