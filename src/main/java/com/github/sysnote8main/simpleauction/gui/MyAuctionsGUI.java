package com.github.sysnote8main.simpleauction.gui;

import com.github.sysnote8main.simpleauction.auction.AuctionManager;
import com.github.sysnote8main.simpleauction.gui.util.ItemBuilder;
import com.github.sysnote8main.simpleauction.gui.util.PaginationHelper;
import com.github.sysnote8main.simpleauction.storage.dao.AuctionDao;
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
 * 自分の出品一覧 + キャンセルボタン。
 */
public class MyAuctionsGUI implements InventoryHolder {

    public interface Factory {
        MyAuctionsGUI create(Player player);
    }

    private final Inventory inventory;
    private final Map<Integer, ClickHandler> clickActions = new HashMap<>();
    private final AuctionDao auctionDao;
    private final AuctionManager auctionManager;
    private final AuctionBrowserGUI.Factory browserFactory;

    private int page;
    private final Player player;

    @AssistedInject
    public MyAuctionsGUI(AuctionDao auctionDao,
                         AuctionManager auctionManager,
                         AuctionBrowserGUI.Factory browserFactory,
                         @Assisted Player player) {
        this.auctionDao = auctionDao;
        this.auctionManager = auctionManager;
        this.browserFactory = browserFactory;
        this.player = player;
        this.page = 0;
        this.inventory = Bukkit.createInventory(this, 54,
            Component.text("§8My Auctions"));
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

        // 行2-4: 出品一覧
        var auctions = auctionDao.findBySeller(player.getUniqueId(), 27, page * 27);

        int slot = 18;
        for (var auction : auctions) {
            if (slot >= 45) break;
            setSlot(slot, ItemBuilder.auctionListingItem(auction), e -> {
                e.setCancelled(true);
            });
            slot++;
        }

        // 行5: ページネーション + 戻る
        int totalCount = auctionDao.countBySeller(player.getUniqueId());
        int totalPages = PaginationHelper.getTotalPages(totalCount, 27);

        setSlot(45, ItemBuilder.previousPageButton(PaginationHelper.hasPrevious(page)), e -> {
            e.setCancelled(true);
            if (PaginationHelper.hasPrevious(page)) {
                page--;
                refresh();
            }
        });

        setSlot(49, ItemBuilder.pageIndicator(page, totalPages), e -> e.setCancelled(true));

        setSlot(52, ItemBuilder.previousPageButton(true), e -> {
            e.setCancelled(true);
            player.openInventory(browserFactory.create(player).getInventory());
        });

        setSlot(53, ItemBuilder.closeItem(), e -> {
            e.setCancelled(true);
            player.closeInventory();
        });

        setSlot(51, ItemBuilder.nextPageButton(PaginationHelper.hasNext(page, totalPages)), e -> {
            e.setCancelled(true);
            if (PaginationHelper.hasNext(page, totalPages)) {
                page++;
                refresh();
            }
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
