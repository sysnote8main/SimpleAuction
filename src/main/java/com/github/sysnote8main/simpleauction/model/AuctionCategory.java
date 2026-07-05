package com.github.sysnote8main.simpleauction.model;

import java.util.List;

public enum AuctionCategory {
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
    OTHER;

    private static final List<AuctionCategory> DISPLAY_ORDER = List.of(
        ALL, WEAPON, ARMOR, TOOL, MATERIAL, FOOD,
        POTION, ENCHANTMENT, BLOCK, SPAWN_EGG, OTHER
    );

    public static List<AuctionCategory> displayOrder() {
        return DISPLAY_ORDER;
    }

    public String displayName() {
        return switch (this) {
            case ALL -> "すべて";
            case WEAPON -> "武器";
            case ARMOR -> "防具";
            case TOOL -> "道具";
            case MATERIAL -> "素材";
            case FOOD -> "食料";
            case POTION -> "ポーション";
            case ENCHANTMENT -> "エンチャント";
            case BLOCK -> "ブロック";
            case SPAWN_EGG -> "スポーンエッグ";
            case OTHER -> "その他";
        };
    }
}
