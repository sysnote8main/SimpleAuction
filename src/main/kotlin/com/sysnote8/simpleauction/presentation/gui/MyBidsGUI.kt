package com.sysnote8.simpleauction.presentation.gui

import com.sysnote8.simpleauction.application.usecase.AuctionUseCase
import com.sysnote8.simpleauction.application.usecase.BidUseCase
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

class MyBidsGUI
    @AssistedInject
    constructor(
        @Assisted private val player: Player,
        private val auctionUseCase: AuctionUseCase,
        private val bidUseCase: BidUseCase,
        private val messageConfig: MessageConfigAdapter,
    ) : InventoryHolder,
        ClickHandler {
        private val itemsPerPage = 45
        private var currentPage = 0

        val inventory: Inventory = Bukkit.createInventory(this, 54, "§6自分の入札")

        init {
            refresh()
        }

        fun refresh() {
            inventory.clear()

            // TODO: プレイヤーが参加しているオークションを取得するメソッドが必要
            // 現在はダミー実装
            val auctions = auctionUseCase.getActiveAuctions(currentPage, itemsPerPage)

            auctions.forEachIndexed { index, auction ->
                val bids = bidUseCase.getBidsByAuction(auction.id, 0, 1)
                val myBid = bids.find { it.bidderUuid == player.uniqueId }

                if (myBid != null) {
                    val displayItem =
                        ItemBuilder.createDisplayItem(
                            Material.GOLD_INGOT,
                            "§6オークション ${auction.id}",
                            "§7自分の入札額: §f${myBid.amount}",
                            "§7現在価格: §f${auction.getCurrentPrice()}",
                            "§7残り時間: §f${TimeUtil.formatRemainingTime(auction.getRemainingTime(System.currentTimeMillis()))}",
                            "",
                            "§eクリックで入札額を更新",
                        )
                    inventory.setItem(index, displayItem)
                }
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
                    // 入札額更新
                    // TODO: チャット入力をリッスン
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
            fun create(player: Player): MyBidsGUI
        }
    }
