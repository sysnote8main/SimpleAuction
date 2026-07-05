package com.github.sysnote8main.simpleauction.gui;

import com.github.sysnote8main.simpleauction.auction.BidManager;
import com.github.sysnote8main.simpleauction.economy.EconomyManager;
import com.github.sysnote8main.simpleauction.model.Auction;
import com.github.sysnote8main.simpleauction.model.AuctionStatus;
import com.github.sysnote8main.simpleauction.storage.dao.AuctionDao;
import com.github.sysnote8main.simpleauction.gui.util.ItemBuilder;
import com.github.sysnote8main.simpleauction.util.ItemSerializer;
import com.github.sysnote8main.simpleauction.util.TimeUtil;
import com.google.inject.assistedinject.Assisted;
import com.google.inject.assistedinject.AssistedInject;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 個別オークション詳細 + 入札/即決/自動入札ボタン。
 */
public class AuctionDetailGUI implements InventoryHolder {

    public interface Factory {
        AuctionDetailGUI create(Player player, UUID auctionId);
    }

    private final Inventory inventory;
    private final Map<Integer, ClickHandler> clickActions = new HashMap<>();
    private final AuctionDao auctionDao;
    private final BidManager bidManager;
    private final EconomyManager economy;
    private final AuctionBrowserGUI.Factory browserFactory;

    private final UUID auctionId;
    private final Player player;

    @AssistedInject
    public AuctionDetailGUI(AuctionDao auctionDao,
                            BidManager bidManager,
                            EconomyManager economy,
                            AuctionBrowserGUI.Factory browserFactory,
                            @Assisted Player player,
                            @Assisted UUID auctionId) {
        this.auctionDao = auctionDao;
        this.bidManager = bidManager;
        this.economy = economy;
        this.browserFactory = browserFactory;
        this.player = player;
        this.auctionId = auctionId;
        this.inventory = Bukkit.createInventory(this, 54,
            Component.text("§8Auction Detail"));
        refresh();
    }

    private void refresh() {
        inventory.clear();
        clickActions.clear();
        buildSlots();
    }

    private void buildSlots() {
        Auction auction = auctionDao.findById(auctionId).orElse(null);
        if (auction == null) {
            player.sendMessage("§cオークションが見つかりません");
            player.closeInventory();
            return;
        }

        long now = System.currentTimeMillis();

        // 行0: 装飾
        for (int i = 0; i < 9; i++) {
            setSlot(i, ItemBuilder.menuBorder(), e -> e.setCancelled(true));
        }

        // アイテム表示 (スロット 13)
        try {
            ItemStack displayItem = ItemSerializer.deserialize(auction.getItemData());
            var meta = displayItem.getItemMeta();
            var lore = new java.util.ArrayList<net.kyori.adventure.text.Component>();
            lore.add(Component.empty());
            lore.add(Component.text("§7出品者: §f" + truncateUuid(auction.getSellerUuid().toString())));
            lore.add(Component.text("§7状態: §" + (auction.getStatus() == AuctionStatus.ACTIVE ? "aアクティブ" : "c終了")));
            lore.add(Component.text("§7開始価格: §f" + String.format("%,.0f", auction.getStartPrice())));
            lore.add(Component.text("§7現在価格: §6" + String.format("%,.0f", auction.getCurrentPrice())));
            if (auction.getBuyNowPrice().isPresent()) {
                lore.add(Component.text("§a即決: §6" + String.format("%,.0f", auction.getBuyNowPrice().get())));
            }
            lore.add(Component.text("§7残り時間: §e" + TimeUtil.formatRemaining(auction.getRemainingTime(now))));
            lore.add(Component.text("§8ID: " + truncateUuid(auction.getId().toString())));
            getFillerLore(lore, 12);
            meta.lore(lore);
            displayItem.setItemMeta(meta);
            setSlot(13, displayItem, e -> e.setCancelled(true));
        } catch (Exception e) {
            setSlot(13, ItemBuilder.menuBorder(), ev -> ev.setCancelled(true));
        }

        // 行3-4: 情報表示
        // 行5: アクションボタン
        if (auction.getStatus() == AuctionStatus.ACTIVE) {
            // 即決ボタン (即決価格あり & 自分以外)
            if (auction.hasBuyNow() && !auction.getSellerUuid().equals(player.getUniqueId())) {
                double buyNowPrice = auction.getBuyNowPrice().orElseThrow();
                setSlot(29, ItemBuilder.buyNowButton(buyNowPrice), e -> {
                    e.setCancelled(true);
                    handleBuyNow(buyNowPrice);
                });
            }

            // 入札ボタン (自分以外)
            if (!auction.getSellerUuid().equals(player.getUniqueId())) {
                setSlot(31, ItemBuilder.bidButton(), e -> {
                    e.setCancelled(true);
                    handleBid();
                });
                setSlot(33, ItemBuilder.autoBidButton(), e -> {
                    e.setCancelled(true);
                    player.sendMessage("§e自動入札はチャットで金額を入力してください");
                    player.closeInventory();
                });
            }
        }

        // 戻るボタン
        setSlot(49, ItemBuilder.previousPageButton(true), e -> {
            e.setCancelled(true);
            player.openInventory(browserFactory.create(player).getInventory());
        });

        // 閉じる
        setSlot(53, ItemBuilder.closeItem(), e -> {
            e.setCancelled(true);
            player.closeInventory();
        });
    }

    private void handleBuyNow(double price) {
        Bukkit.getAsyncScheduler().runNow(
            org.bukkit.plugin.java.JavaPlugin.getPlugin(
                com.github.sysnote8main.simpleauction.SimpleAuctionPlugin.class),
            task -> {
                try {
                    com.github.sysnote8main.simpleauction.auction.AuctionManager auctionManager =
                        com.github.sysnote8main.simpleauction.di.PluginInjector.getInjector()
                            .getInstance(com.github.sysnote8main.simpleauction.auction.AuctionManager.class);
                    auctionManager.buyNow(player, auctionId);
                    Bukkit.getGlobalRegionScheduler().run(
                        org.bukkit.plugin.java.JavaPlugin.getPlugin(
                            com.github.sysnote8main.simpleauction.SimpleAuctionPlugin.class),
                        t -> {
                            player.sendMessage("§a即決購入しました！");
                            player.closeInventory();
                        });
                } catch (IllegalStateException e) {
                    Bukkit.getGlobalRegionScheduler().run(
                        org.bukkit.plugin.java.JavaPlugin.getPlugin(
                            com.github.sysnote8main.simpleauction.SimpleAuctionPlugin.class),
                        t -> player.sendMessage("§c" + e.getMessage()));
                }
            });
    }

    private void handleBid() {
        player.sendMessage("§eチャットで入札金額を入力してください");
        player.closeInventory();
    }

    private void setSlot(int slot, ItemStack item, ClickHandler handler) {
        inventory.setItem(slot, item);
        if (handler != null) clickActions.put(slot, handler);
    }

    private void getFillerLore(java.util.List<net.kyori.adventure.text.Component> lore, int targetCount) {
        while (lore.size() < targetCount) {
            lore.add(Component.empty());
        }
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        ClickHandler handler = clickActions.get(slot);
        if (handler != null) handler.handle(event);
    }

    private static String truncateUuid(String uuid) {
        return uuid.substring(0, 8) + "...";
    }
}
