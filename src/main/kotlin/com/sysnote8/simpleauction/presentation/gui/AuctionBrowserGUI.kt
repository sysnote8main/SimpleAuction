package com.sysnote8.simpleauction.presentation.gui

import com.sysnote8.simpleauction.application.usecase.AuctionUseCase
import com.sysnote8.simpleauction.domain.valueobject.AuctionCategory
import com.sysnote8.simpleauction.domain.valueobject.SortType
import com.sysnote8.simpleauction.infrastructure.adapter.config.MessageConfigAdapter
import com.sysnote8.simpleauction.presentation.gui.util.ItemBuilder
import com.sysnote8.simpleauction.presentation.gui.util.PaginationHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder

class AuctionBrowserGUI
    @AssistedInject
    constructor(
        @Assisted private val player: Player,
        private val auctionUseCase: AuctionUseCase,
        private val messageConfig: MessageConfigAdapter,
    ) : InventoryHolder,
        ClickHandler {
        private val itemsPerPage = 45
        private var currentPage = 0
        private var selectedCategory = AuctionCategory.ALL
        private var sortType = SortType.PRICE_ASC

        val inventory: Inventory = Bukkit.createInventory(this, 54, "§6オークションブラウザー")

        init {
            refresh()
        }

        fun refresh() {
            inventory.clear()

            val auctions = auctionUseCase.getActiveAuctions(currentPage, itemsPerPage)
            auctions.forEachIndexed { index, auction ->
                inventory.setItem(index, ItemBuilder.createAuctionDisplayItem(auction))
            }

            // カテゴリフィルター (スロット45-52)
            AuctionCategory.entries.forEachIndexed { index, category ->
                if (index < 8) {
                    inventory.setItem(45 + index, ItemBuilder.createCategoryFilterItem(category, category == selectedCategory))
                }
            }

            // ソート (スロット53)
            inventory.setItem(53, ItemBuilder.createSortItem(sortType))

            // ナビゲーション
            val totalPages = PaginationHelper.calculateTotalPages(auctions.size, itemsPerPage)
            if (currentPage > 0) {
                inventory.setItem(48, ItemBuilder.createNavigationItem("prev", currentPage, totalPages))
            }
            if (currentPage < totalPages - 1) {
                inventory.setItem(50, ItemBuilder.createNavigationItem("next", currentPage, totalPages))
            }
        }

        override fun getInventory(): Inventory = inventory

        override fun handleClick(event: InventoryClickEvent) {
            event.isCancelled = true

            val slot = event.slot
            when {
                slot < 45 -> {
                    // オークションアイテムクリック → 詳細画面
                    val auction = auctionUseCase.getActiveAuctions(currentPage, itemsPerPage).getOrNull(slot)
                    if (auction != null) {
                        val detailGui = AuctionDetailGUI.Factory.create(player, auction)
                        player.openInventory(detailGui.inventory)
                    }
                }

                slot in 45..52 -> {
                    // カテゴリフィルター
                    val categoryIndex = slot - 45
                    if (categoryIndex < AuctionCategory.entries.size) {
                        selectedCategory = AuctionCategory.entries[categoryIndex]
                        currentPage = 0
                        refresh()
                    }
                }

                slot == 53 -> {
                    // ソート切替
                    sortType = sortType.next()
                    refresh()
                }

                slot == 48 -> {
                    // 前のページ
                    if (currentPage > 0) {
                        currentPage--
                        refresh()
                    }
                }

                slot == 50 -> {
                    // 次のページ
                    currentPage++
                    refresh()
                }
            }
        }

        @AssistedFactory
        interface Factory {
            fun create(player: Player): AuctionBrowserGUI
        }
    }
