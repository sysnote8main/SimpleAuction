package com.sysnote8.simpleauction.presentation.gui

import com.sysnote8.simpleauction.application.usecase.AuctionUseCase
import com.sysnote8.simpleauction.application.usecase.BidUseCase
import com.sysnote8.simpleauction.domain.model.Auction
import com.sysnote8.simpleauction.infrastructure.adapter.config.MessageConfigAdapter
import com.sysnote8.simpleauction.infrastructure.util.TimeUtil
import com.sysnote8.simpleauction.presentation.gui.util.ItemBuilder
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder

class AuctionDetailGUI
    @AssistedInject
    constructor(
        @Assisted private val player: Player,
        @Assisted private val auction: Auction,
        private val auctionUseCase: AuctionUseCase,
        private val bidUseCase: BidUseCase,
        private val messageConfig: MessageConfigAdapter,
        private val browserGUIFactory: AuctionBrowserGUI.Factory,
    ) : InventoryHolder,
        ClickHandler {
        val inventory: Inventory = Bukkit.createInventory(this, 27, "§6オークション詳細")

        init {
            render()
        }

        private fun render() {
            inventory.clear()

            // オークション情報アイテム
            val infoItem =
                ItemBuilder.createDisplayItem(
                    Material.PAPER,
                    "§6オークション情報",
                    "§7ID: §f${auction.id}",
                    "§7出品者: §f${auction.sellerUuid}",
                    "§7開始価格: §f${auction.startPrice}",
                    "§7現在価格: §f${auction.getCurrentPrice()}",
                    auction.buyNowPrice?.let { "§7即決価格: §f$it" } ?: "",
                    "§7残り時間: §f${TimeUtil.formatRemainingTime(auction.getRemainingTime(System.currentTimeMillis()))}",
                    "§7カテゴリ: §f${auction.category.displayName()}",
                )
            inventory.setItem(4, infoItem)

            // アクションボタン
            if (auction.isBuyNowAvailable() && auction.sellerUuid != player.uniqueId) {
                inventory.setItem(
                    11,
                    ItemBuilder.createDisplayItem(
                        Material.EMERALD,
                        "§a即決購入",
                        "§7価格: §f${auction.buyNowPrice}",
                    ),
                )
            }

            if (auction.status.name == "ACTIVE" && auction.sellerUuid != player.uniqueId) {
                inventory.setItem(
                    13,
                    ItemBuilder.createDisplayItem(
                        Material.GOLD_INGOT,
                        "§e入札する",
                        "§7現在価格: §f${auction.getCurrentPrice()}",
                    ),
                )
            }

            inventory.setItem(
                22,
                ItemBuilder.createDisplayItem(
                    Material.BARRIER,
                    "§c戻る",
                    "§7クリックでブラウザーに戻る",
                ),
            )
        }

        override fun getInventory(): Inventory = inventory

        override fun handleClick(event: InventoryClickEvent) {
            event.isCancelled = true

            when (event.slot) {
                11 -> {
                    // 即決購入
                    try {
                        auctionUseCase.buyNow(player.uniqueId, player.name, auction.id)
                        player.sendMessage(messageConfig.getMessage("auction.buy-now-success"))
                        player.closeInventory()
                    } catch (e: Exception) {
                        player.sendMessage(messageConfig.getMessage("error.buy-failed", e.message ?: "Unknown error"))
                    }
                }

                13 -> {
                    // 入札 (簡単なチャット入力)
                    player.closeInventory()
                    player.sendMessage(messageConfig.getMessage("auction.enter-bid-amount"))
                    // TODO: チャット入力をリッスンする仕組みが必要
                }

                22 -> {
                    // 戻る
                    val browserGui = browserGUIFactory.create(player)
                    player.openInventory(browserGui.inventory)
                }
            }
        }

        @AssistedFactory
        interface Factory {
            fun create(
                player: Player,
                auction: Auction,
            ): AuctionDetailGUI

            companion object {
                fun create(
                    player: Player,
                    auction: Auction,
                ): AuctionDetailGUI = throw UnsupportedOperationException("Dagger injection required")
            }
        }
    }
