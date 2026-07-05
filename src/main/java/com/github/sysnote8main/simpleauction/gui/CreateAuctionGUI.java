package com.github.sysnote8main.simpleauction.gui;

import com.github.sysnote8main.simpleauction.auction.AuctionManager;
import com.github.sysnote8main.simpleauction.config.PluginConfig;
import com.github.sysnote8main.simpleauction.gui.util.ItemBuilder;
import com.google.inject.assistedinject.Assisted;
import com.google.inject.assistedinject.AssistedInject;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

/**
 * 出品作成GUI。
 * 手持ちインベントリからアイテム選択 + 価格/期間設定。
 */
public class CreateAuctionGUI implements InventoryHolder {

    public interface Factory {
        CreateAuctionGUI create(Player player);
    }

    private final Inventory inventory;
    private final Map<Integer, ClickHandler> clickActions = new HashMap<>();
    private final AuctionManager auctionManager;
    private final PluginConfig config;
    private final Player player;

    private ItemStack selectedItem;
    private double startPrice;
    private double buyNowPrice;
    private long duration;
    private SelectionPhase phase;

    private enum SelectionPhase {
        SELECT_ITEM,
        SET_PRICE,
        SET_DURATION,
        CONFIRM
    }

    @AssistedInject
    public CreateAuctionGUI(AuctionManager auctionManager,
                            PluginConfig config,
                            @Assisted Player player) {
        this.auctionManager = auctionManager;
        this.config = config;
        this.player = player;
        this.duration = config.getDefaultDuration();
        this.phase = SelectionPhase.SELECT_ITEM;
        this.inventory = Bukkit.createInventory(this, 54,
            Component.text("§8Create Auction"));
        refresh();
    }

    private void refresh() {
        inventory.clear();
        clickActions.clear();
        buildSlots();
    }

    private void buildSlots() {
        // 行0: 装飾
        for (int i = 0; i < 9; i++) {
            setSlot(i, ItemBuilder.menuBorder(), e -> e.setCancelled(true));
        }

        // 行2-4: プレイヤーインベントリ表示 (SELECT_ITEM時のみ)
        if (phase == SelectionPhase.SELECT_ITEM) {
            var playerInv = player.getInventory().getContents();
            int slot = 18;
            for (int i = 0; i < playerInv.length && slot < 45; i++) {
                ItemStack item = playerInv[i];
                if (item != null && item.getType() != Material.AIR) {
                    final int index = i;
                    setSlot(slot, item.clone(), e -> {
                        e.setCancelled(true);
                        this.selectedItem = player.getInventory().getItem(index);
                        if (this.selectedItem != null) {
                            this.phase = SelectionPhase.SET_PRICE;
                            refresh();
                            player.sendMessage("§e開始価格をチャットで入力してください");
                        }
                    });
                    slot++;
                }
            }
        } else {
            // 選択済みアイテム表示
            if (selectedItem != null) {
                setSlot(22, selectedItem.clone(), e -> e.setCancelled(true));
            }
        }

        // 行5: アクションボタン
        if (phase == SelectionPhase.CONFIRM) {
            setSlot(29, ItemBuilder.confirmButton(), e -> {
                e.setCancelled(true);
                confirmCreate();
            });
            setSlot(33, ItemBuilder.cancelButton(), e -> {
                e.setCancelled(true);
                player.closeInventory();
            });
        }

        // 情報表示
        if (phase.ordinal() >= SelectionPhase.SET_PRICE.ordinal()) {
            setSlot(49, ItemBuilder.pageIndicator(0, 1), e -> e.setCancelled(true));
        }

        // 閉じる
        setSlot(53, ItemBuilder.closeItem(), e -> {
            e.setCancelled(true);
            player.closeInventory();
        });
    }

    private void confirmCreate() {
        if (selectedItem == null) return;

        Bukkit.getAsyncScheduler().runNow(
            org.bukkit.plugin.java.JavaPlugin.getPlugin(
                com.github.sysnote8main.simpleauction.SimpleAuctionPlugin.class),
            task -> {
                try {
                    var request = com.github.sysnote8main.simpleauction.model.CreateAuctionRequest.builder()
                        .item(selectedItem)
                        .amount(selectedItem.getAmount())
                        .startPrice(startPrice)
                        .buyNowPrice(buyNowPrice > 0 ? buyNowPrice : null)
                        .duration(duration)
                        .build();
                    auctionManager.createAuction(player, request);
                    Bukkit.getGlobalRegionScheduler().run(
                        org.bukkit.plugin.java.JavaPlugin.getPlugin(
                            com.github.sysnote8main.simpleauction.SimpleAuctionPlugin.class),
                        t -> {
                            player.sendMessage("§aオークションを出品しました！");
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

    private void setSlot(int slot, ItemStack item, ClickHandler handler) {
        inventory.setItem(slot, item);
        if (handler != null) clickActions.put(slot, handler);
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
}
