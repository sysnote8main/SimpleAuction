package com.github.sysnote8main.simpleauction.gui;

import com.github.sysnote8main.simpleauction.economy.EconomyManager;
import com.github.sysnote8main.simpleauction.model.AuctionCategory;
import com.github.sysnote8main.simpleauction.model.SortType;
import com.github.sysnote8main.simpleauction.storage.dao.AuctionDao;
import com.github.sysnote8main.simpleauction.gui.util.ItemBuilder;
import com.github.sysnote8main.simpleauction.gui.util.PaginationHelper;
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
 * Skyblock風メイン閲覧画面。
 * カテゴリフィルター × ページネーション。
 */
public class AuctionBrowserGUI implements InventoryHolder {

    public interface Factory {
        AuctionBrowserGUI create(Player player);
    }

    private final Inventory inventory;
    private final Map<Integer, ClickHandler> clickActions = new HashMap<>();
    private final AuctionDao auctionDao;
    private final EconomyManager economy;
    private final AuctionDetailGUI.Factory detailFactory;
    private final MyAuctionsGUI.Factory myAuctionsFactory;
    private final MyBidsGUI.Factory myBidsFactory;

    private int page;
    private AuctionCategory currentCategory;
    private SortType currentSort;
    private Player player;

    @AssistedInject
    public AuctionBrowserGUI(AuctionDao auctionDao,
                             EconomyManager economy,
                             AuctionDetailGUI.Factory detailFactory,
                             MyAuctionsGUI.Factory myAuctionsFactory,
                             MyBidsGUI.Factory myBidsFactory,
                             @Assisted Player player) {
        this.auctionDao = auctionDao;
        this.economy = economy;
        this.detailFactory = detailFactory;
        this.myAuctionsFactory = myAuctionsFactory;
        this.myBidsFactory = myBidsFactory;
        this.player = player;
        this.page = 0;
        this.currentCategory = AuctionCategory.ALL;
        this.currentSort = SortType.TIME_ASC;
        this.inventory = Bukkit.createInventory(this, 54,
            Component.text("§8✦ Auction House"));
        refresh();
    }

    private void refresh() {
        inventory.clear();
        clickActions.clear();
        buildSlots();
    }

    private void buildSlots() {
        long now = System.currentTimeMillis();

        // 行0: 装飾
        for (int i = 0; i < 9; i++) {
            setSlot(i, ItemBuilder.menuBorder(), e -> e.setCancelled(true));
        }

        // 行1: カテゴリ + ソート (スロット 9-17)
        setSlot(9, ItemBuilder.searchItem(), e -> {
            e.setCancelled(true);
            player.sendMessage("§e検索機能は後日実装予定です");
        });

        int slot = 10;
        for (var cat : AuctionCategory.displayOrder()) {
            if (slot >= 17) break;
            boolean active = cat == currentCategory;
            final AuctionCategory selectedCat = cat;
            setSlot(slot, ItemBuilder.categoryItem(cat, active), e -> {
                e.setCancelled(true);
                this.currentCategory = selectedCat;
                this.page = 0;
                refresh();
            });
            slot++;
        }
        setSlot(16, ItemBuilder.sortItem(currentSort), e -> {
            e.setCancelled(true);
            this.currentSort = currentSort.next();
            refresh();
        });
        setSlot(17, ItemBuilder.menuBorder(), e -> e.setCancelled(true));

        // 行2-4: アイテム一覧 (スロット 18-44)
        var auctions = currentCategory == AuctionCategory.ALL
            ? auctionDao.findActive(now, 27, page * 27)
            : auctionDao.findByCategory(now, currentCategory.name(), 27, page * 27);

        int itemSlot = 18;
        for (var auction : auctions) {
            if (itemSlot >= 45) break;
            setSlot(itemSlot, ItemBuilder.auctionListingItem(auction), e -> {
                e.setCancelled(true);
                openDetail(auction.getId());
            });
            itemSlot++;
        }

        // 行5: ページネーション (スロット 45-53)
        int totalCount = currentCategory == AuctionCategory.ALL
            ? auctionDao.countActive(now)
            : auctionDao.countActiveByCategory(now, currentCategory.name());
        int totalPages = PaginationHelper.getTotalPages(totalCount, 27);

        // 45-47: 前に戻る
        for (int i = 45; i < 48; i++) {
            setSlot(i, ItemBuilder.menuBorder(), e -> e.setCancelled(true));
        }
        setSlot(45, ItemBuilder.previousPageButton(PaginationHelper.hasPrevious(page)), e -> {
            e.setCancelled(true);
            if (PaginationHelper.hasPrevious(page)) {
                page--;
                refresh();
            }
        });

        // 48-50: ナビゲーションセンター
        setSlot(48, ItemBuilder.menuBorder(), e -> e.setCancelled(true));
        setSlot(49, ItemBuilder.pageIndicator(page, totalPages), e -> e.setCancelled(true));
        setSlot(50, ItemBuilder.menuBorder(), e -> e.setCancelled(true));

        // 51-53: 次へ
        setSlot(51, ItemBuilder.myAuctionsItem(), e -> {
            e.setCancelled(true);
            openMyAuctions();
        });
        setSlot(52, ItemBuilder.myBidsItem(), e -> {
            e.setCancelled(true);
            openMyBids();
        });
        setSlot(53, ItemBuilder.closeItem(), e -> {
            e.setCancelled(true);
            player.closeInventory();
        });
    }

    private void openDetail(java.util.UUID auctionId) {
        player.openInventory(detailFactory.create(player, auctionId).getInventory());
    }

    private void openMyAuctions() {
        player.openInventory(myAuctionsFactory.create(player).getInventory());
    }

    private void openMyBids() {
        player.openInventory(myBidsFactory.create(player).getInventory());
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
