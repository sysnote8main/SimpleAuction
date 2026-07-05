package com.github.sysnote8main.simpleauction.gui.util;

import com.github.sysnote8main.simpleauction.model.Auction;
import com.github.sysnote8main.simpleauction.model.AuctionCategory;
import com.github.sysnote8main.simpleauction.model.SortType;
import com.github.sysnote8main.simpleauction.util.ItemSerializer;
import com.github.sysnote8main.simpleauction.util.TimeUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * GUIアイテム生成ユーティリティ。
 */
public final class ItemBuilder {

    private ItemBuilder() {
        throw new UnsupportedOperationException("Utility class");
    }

    /** 装飾用 (黒色ステンドグラス) */
    public static ItemStack menuBorder() {
        return item(Material.BLACK_STAINED_GLASS_PANE, " ");
    }

    /** 背景用 (灰色ステンドグラス) */
    public static ItemStack menuBackground() {
        return item(Material.GRAY_STAINED_GLASS_PANE, " ");
    }

    /** カテゴリ選択ボタン */
    public static ItemStack categoryItem(AuctionCategory category, boolean active) {
        Material material = switch (category) {
            case ALL -> Material.HOPPER;
            case WEAPON -> Material.DIAMOND_SWORD;
            case ARMOR -> Material.DIAMOND_CHESTPLATE;
            case TOOL -> Material.DIAMOND_PICKAXE;
            case MATERIAL -> Material.OAK_LOG;
            case FOOD -> Material.COOKED_BEEF;
            case POTION -> Material.POTION;
            case ENCHANTMENT -> Material.ENCHANTED_BOOK;
            case BLOCK -> Material.GRASS_BLOCK;
            case SPAWN_EGG -> Material.EGG;
            case OTHER -> Material.BARRIER;
        };

        String prefix = active ? "§a§l● " : "§7";
        return item(material, prefix + category.displayName());
    }

    /** 検索ボタン */
    public static ItemStack searchItem() {
        return item(Material.COMPASS, "§7§l🔍 検索");
    }

    /** ソート切替ボタン */
    public static ItemStack sortItem(SortType current) {
        return item(Material.HOPPER, "§6§lソート: §e" + current.displayName());
    }

    /** オークション一覧表示アイテム */
    public static ItemStack auctionListingItem(Auction auction) {
        try {
            ItemStack display = ItemSerializer.deserialize(auction.getItemData());
            ItemMeta meta = display.getItemMeta();
            List<Component> lore = new ArrayList<>();

            lore.add(Component.empty());

            if (auction.getBuyNowPrice().isPresent()) {
                lore.add(Component.text("§a即決: §6" + String.format("%,.0f", auction.getBuyNowPrice().get())));
            }
            lore.add(Component.text("§6★ §f" + String.format("%,.0f", auction.getCurrentPrice())));
            lore.add(Component.text("§7出品者: §f" + truncateUuid(auction.getSellerUuid().toString())));
            lore.add(Component.text("§7残り時間: §e" + TimeUtil.formatRemaining(auction.getRemainingTime(System.currentTimeMillis()))));
            lore.add(Component.text("§8ID: " + truncateUuid(auction.getId().toString())));
            lore.add(Component.empty());
            lore.add(Component.text("§7クリックで詳細"));

            meta.lore(lore);
            display.setItemMeta(meta);
            return display;
        } catch (Exception e) {
            return item(Material.BARRIER, "§cアイテム読み込みエラー");
        }
    }

    /** 前のページボタン */
    public static ItemStack previousPageButton(boolean enabled) {
        if (enabled) {
            return item(Material.ARROW, "§e◀ 前のページ");
        }
        return item(Material.GRAY_DYE, "§8◀ 前のページ");
    }

    /** 次のページボタン */
    public static ItemStack nextPageButton(boolean enabled) {
        if (enabled) {
            return item(Material.ARROW, "§e次のページ ▶");
        }
        return item(Material.GRAY_DYE, "§8次のページ ▶");
    }

    /** ページ表示 */
    public static ItemStack pageIndicator(int current, int total) {
        return item(Material.PAPER, "§e§lページ §6" + (current + 1) + "§e/§6" + total);
    }

    /** 自分の出品ボタン */
    public static ItemStack myAuctionsItem() {
        return item(Material.GOLDEN_BOOTS, "§6自分の出品");
    }

    /** 自分の入札ボタン */
    public static ItemStack myBidsItem() {
        return item(Material.GOLD_NUGGET, "§6自分の入札");
    }

    /** 閉じるボタン */
    public static ItemStack closeItem() {
        return item(Material.BARRIER, "§c閉じる");
    }

    /** 即決ボタン */
    public static ItemStack buyNowButton(double price) {
        return item(Material.GOLD_INGOT,
            "§a§l即決購入 §7(right click)",
            "§7価格: §6" + String.format("%,.0f", price));
    }

    /** 入札ボタン */
    public static ItemStack bidButton() {
        return item(Material.EMERALD, "§6§l入札");
    }

    /** 自動入札ボタン */
    public static ItemStack autoBidButton() {
        return item(Material.REDSTONE, "§e§l自動入札設定");
    }

    /** 確認ボタン */
    public static ItemStack confirmButton() {
        return item(Material.LIME_DYE, "§a§l確認");
    }

    /** キャンセルボタン */
    public static ItemStack cancelButton() {
        return item(Material.RED_DYE, "§c§lキャンセル");
    }

    // ─── 内部ヘルパー ───

    private static ItemStack item(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name));
        if (lore.length > 0) {
            List<Component> loreComponents = new ArrayList<>();
            for (String line : lore) {
                loreComponents.add(Component.text(line));
            }
            meta.lore(loreComponents);
        }
        item.setItemMeta(meta);
        return item;
    }

    private static String truncateUuid(String uuid) {
        return uuid.substring(0, 8) + "...";
    }
}
