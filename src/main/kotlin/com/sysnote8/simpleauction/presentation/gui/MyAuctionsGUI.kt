package com.sysnote8.simpleauction.presentation.gui

import com.sysnote8.simpleauction.application.usecase.AuctionUseCase
import com.sysnote8.simpleauction.infrastructure.adapter.config.MessageConfigAdapter
import com.sysnote8.simpleauction.infrastructure.util.TimeUtil
import com.sysnote8.simpleauction.presentation.gui.util.ItemBuilder
import com.sysnote8.simpleauction.presentation.gui.util.PaginationHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder

class MyAuctionsGUI
    @AssistedInject
    constructor(
        @Assisted private val player: Player,
        private val auctionUseCase: AuctionUseCase,
        private val messageConfig: MessageConfigAdapter,
    ) : InventoryHolder,
        ClickHandler {
        private val itemsPerPage = 45
        private var currentPage = 0

        val inventory: Inventory = Bukkit.createInventory(this, 54, "§6自分のオークション")

        init {
            refresh()
        }

        fun refresh() {
            inventory.clear()

            val auctions = auctionUseCase.getSellerAuctions(player.uniqueId, currentPage, itemsPerPage)
            auctions.forEachIndexed { index, auction ->
                val displayItem =
                    ItemBuilder.createDisplayItem(
                        Material.PAPER,
                        "§6${auction.id}",
                        "§7開始価格: §f${auction.startPrice}",
                        "§7現在価格: §f${auction.getCurrentPrice()}",
                        "§7残り時間: §f${TimeUtil.formatRemainingTime(auction.getRemainingTime(System.currentTimeMillis()))}",
                        "§7ステータス: §f${auction.status}",
                        "",
                        if (auction.hasBids()) "§cクリックでキャンセル" else "§7入札なし",
                    )
                inventory.setItem(index, displayItem)
            }

            // ナビゲーション
            val totalPages = PaginationHelper.calculateTotalPages(auctions.size, itemsPerPage)
            if (currentPage > 0) {
                inventory.setItem(48, ItemBuilder.createNavigationItem("prev", currentPage, totalPages))
            }
            if (currentPage < totalPages - 1) {
                inventory.setItem(50, ItemBuilder.createNavigationItem("next", currentPage, totalPages))
            }

            inventory.setItem(
                49,
                ItemBuilder.createDisplayItem(
                    Material.BARRIER,
                    "§c閉じる",
                    "§7クリックで閉じる",
                ),
            )
        }

        override fun getInventory(): Inventory = inventory

        override fun handleClick(event: InventoryClickEvent) {
            event.isCancelled = true

            when (event.slot) {
                in 0..44 -> {
                    // オークションクリック
                    val auction = auctionUseCase.getSellerAuctions(player.uniqueId, currentPage, itemsPerPage).getOrNull(event.slot)
                    if (auction != null && !auction.hasBids() && auction.status.name == "ACTIVE") {
                        try {
                            auctionUseCase.cancelAuction(player.uniqueId, auction.id)
                            player.sendMessage(messageConfig.getMessage("auction.cancelled"))
                            refresh()
                        } catch (e: Exception) {
                            player.sendMessage(messageConfig.getMessage("error.cancel-failed", e.message ?: "Unknown error"))
                        }
                    }
                }

                48 -> {
                    if (currentPage > 0) {
                        currentPage--
                        refresh()
                    }
                }

                50 -> {
                    currentPage++
                    refresh()
                }

                49 -> {
                    player.closeInventory()
                }
            }
        }

        @AssistedFactory
        interface Factory {
            fun create(player: Player): MyAuctionsGUI
        }
    }
