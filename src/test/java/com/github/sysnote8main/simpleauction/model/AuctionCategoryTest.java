package com.github.sysnote8main.simpleauction.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuctionCategoryTest {

    @Test
    void displayOrder_containsAllCategories() {
        var order = AuctionCategory.displayOrder();
        assertEquals(11, order.size());
        assertTrue(order.contains(AuctionCategory.ALL));
        assertTrue(order.contains(AuctionCategory.WEAPON));
        assertTrue(order.contains(AuctionCategory.ARMOR));
        assertTrue(order.contains(AuctionCategory.OTHER));
    }

    @Test
    void displayName_isJapanese() {
        assertEquals("すべて", AuctionCategory.ALL.displayName());
        assertEquals("武器", AuctionCategory.WEAPON.displayName());
        assertEquals("防具", AuctionCategory.ARMOR.displayName());
        assertEquals("道具", AuctionCategory.TOOL.displayName());
        assertEquals("素材", AuctionCategory.MATERIAL.displayName());
        assertEquals("食料", AuctionCategory.FOOD.displayName());
        assertEquals("その他", AuctionCategory.OTHER.displayName());
    }
}
