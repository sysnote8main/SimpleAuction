package com.sysnote8.simpleauction.presentation.gui.util

import com.sysnote8.simpleauction.domain.model.Auction
import com.sysnote8.simpleauction.domain.valueobject.AuctionCategory
import com.sysnote8.simpleauction.domain.valueobject.SortType
import com.sysnote8.simpleauction.infrastructure.util.TimeUtil
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.ItemMeta

/**
 * GUIアイテムビルダー
 */
object ItemBuilder {
    fun createDisplayItem(
        material: Material,
        displayName: String,
        vararg lore: String,
    ): ItemStack {
        val item = ItemStack(material)
        val meta = item.itemMeta ?: return item
        meta.setDisplayName(displayName)
        meta.lore = lore.toList()
        item.itemMeta = meta
        return item
    }

    fun createAuctionDisplayItem(auction: Auction): ItemStack {
        val material =
            try {
                Material.getMaterial(auction.itemData.split(":")[0]) ?: Material.CHEST
            } catch (e: Exception) {
                Material.CHEST
            }

        val item = ItemStack(material)
        val meta = item.itemMeta ?: return item

        meta.setDisplayName("§6${auction.id}")
        meta.lore =
            buildList {
                add("§7出品者: §f${auction.sellerUuid}")
                add("§7開始価格: §f${auction.startPrice}")
                auction.buyNowPrice?.let { add("§7即決価格: §f$it") }
                add("§7残り時間: §f${TimeUtil.formatRemainingTime(auction.getRemainingTime(System.currentTimeMillis()))}")
                add("")
                add("§eクリックで詳細を見る")
            }

        item.itemMeta = meta
        return item
    }

    fun createCategoryFilterItem(
        category: AuctionCategory,
        isSelected: Boolean,
    ): ItemStack {
        val material =
            when (category) {
                AuctionCategory.WEAPON -> Material.DIAMOND_SWORD
                AuctionCategory.ARMOR -> Material.DIAMOND_CHESTPLATE
                AuctionCategory.TOOL -> Material.DIAMOND_PICKAXE
                AuctionCategory.MATERIAL -> Material.IRON_INGOT
                AuctionCategory.FOOD -> Material.BREAD
                AuctionCategory.POTION -> Material.POTION
                AuctionCategory.ENCHANTMENT -> Material.ENCHANTED_BOOK
                AuctionCategory.BLOCK -> Material.STONE
                AuctionCategory.SPAWN_EGG -> Material.COW_SPAWN_EGG
                else -> Material.CHEST
            }

        val color = if (isSelected) "§a" else "§7"
        return createDisplayItem(material, "$color${category.displayName()}")
    }

    fun createSortItem(sortType: SortType): ItemStack {
        val material =
            when (sortType) {
                SortType.PRICE_ASC, SortType.PRICE_DESC -> Material.GOLD_INGOT
                SortType.TIME_ASC, SortType.TIME_DESC -> Material.CLOCK
            }

        return createDisplayItem(material, "§eソート: ${sortType.displayName()}")
    }

    fun createNavigationItem(
        type: String,
        currentPage: Int,
        totalPages: Int,
    ): ItemStack =
        when (type) {
            "prev" -> {
                createDisplayItem(
                    Material.ARROW,
                    "§a前のページ",
                    "§7${currentPage + 1} / $totalPages",
                )
            }

            "next" -> {
                createDisplayItem(
                    Material.ARROW,
                    "§a次のページ",
                    "§7${currentPage + 1} / $totalPages",
                )
            }

            else -> {
                ItemStack(Material.AIR)
            }
        }
}
