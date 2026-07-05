package com.github.sysnote8main.simpleauction.gui;

import com.github.sysnote8main.simpleauction.gui.util.ItemBuilder;
import com.github.sysnote8main.simpleauction.storage.dao.BidDao;
import com.google.inject.assistedinject.Assisted;
import com.google.inject.assistedinject.AssistedInject;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

/**
 * 自分が入札中の一覧。
 */
public class MyBidsGUI implements InventoryHolder {

    public interface Factory {
        MyBidsGUI create(Player player);
    }

    private final Inventory inventory;
    private final Map<Integer, ClickHandler> clickActions = new HashMap<>();
    private final BidDao bidDao;
    private final AuctionBrowserGUI.Factory browserFactory;
    private final Player player;

    @AssistedInject
    public MyBidsGUI(BidDao bidDao,
                     AuctionBrowserGUI.Factory browserFactory,
                     @Assisted Player player) {
        this.bidDao = bidDao;
        this.browserFactory = browserFactory;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 54,
            Component.text("§8My Bids"));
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

        // 行2-4: 入札一覧 (プレイスホルダー)
        for (int i = 18; i < 45; i++) {
            setSlot(i, ItemBuilder.menuBackground(), e -> e.setCancelled(true));
        }

        // 戻る/閉じる
        setSlot(48, ItemBuilder.previousPageButton(true), e -> {
            e.setCancelled(true);
            player.openInventory(browserFactory.create(player).getInventory());
        });
        setSlot(53, ItemBuilder.closeItem(), e -> {
            e.setCancelled(true);
            player.closeInventory();
        });
    }

    private void setSlot(int slot, org.bukkit.inventory.ItemStack item, ClickHandler handler) {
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
