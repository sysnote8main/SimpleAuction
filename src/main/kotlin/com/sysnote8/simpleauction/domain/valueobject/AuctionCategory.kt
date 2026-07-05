package com.sysnote8.simpleauction.domain.valueobject

/**
 * オークションカテゴリ
 */
enum class AuctionCategory {
    ALL,
    WEAPON,
    ARMOR,
    TOOL,
    MATERIAL,
    FOOD,
    POTION,
    ENCHANTMENT,
    BLOCK,
    SPAWN_EGG,
    OTHER,
    ;

    fun displayName(): String =
        when (this) {
            ALL -> "すべて"
            WEAPON -> "武器"
            ARMOR -> "防具"
            TOOL -> "道具"
            MATERIAL -> "素材"
            FOOD -> "食料"
            POTION -> "ポーション"
            ENCHANTMENT -> "エンチャント"
            BLOCK -> "ブロック"
            SPAWN_EGG -> "スポーンエッグ"
            OTHER -> "その他"
        }

    companion object {
        val DISPLAY_ORDER: List<AuctionCategory> = entries.toList()
    }
}
