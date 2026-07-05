package com.sysnote8.simpleauction.domain.model

import com.sysnote8.simpleauction.domain.valueobject.AuctionCategory
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AuctionCategoryTest {
    @Test
    fun `displayName returns correct Japanese names`() {
        assertEquals("すべて", AuctionCategory.ALL.displayName())
        assertEquals("武器", AuctionCategory.WEAPON.displayName())
        assertEquals("防具", AuctionCategory.ARMOR.displayName())
        assertEquals("道具", AuctionCategory.TOOL.displayName())
        assertEquals("素材", AuctionCategory.MATERIAL.displayName())
        assertEquals("食料", AuctionCategory.FOOD.displayName())
        assertEquals("ポーション", AuctionCategory.POTION.displayName())
        assertEquals("エンチャント", AuctionCategory.ENCHANTMENT.displayName())
        assertEquals("ブロック", AuctionCategory.BLOCK.displayName())
        assertEquals("スポーンエッグ", AuctionCategory.SPAWN_EGG.displayName())
        assertEquals("その他", AuctionCategory.OTHER.displayName())
    }

    @Test
    fun `DISPLAY_ORDER contains all categories`() {
        assertEquals(AuctionCategory.entries.size, AuctionCategory.DISPLAY_ORDER.size)
        assertTrue(AuctionCategory.DISPLAY_ORDER.containsAll(AuctionCategory.entries))
    }
}
