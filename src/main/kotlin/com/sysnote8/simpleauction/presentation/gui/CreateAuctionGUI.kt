package com.sysnote8.simpleauction.presentation.gui

import com.sysnote8.simpleauction.application.dto.CreateAuctionRequest
import com.sysnote8.simpleauction.application.usecase.AuctionUseCase
import com.sysnote8.simpleauction.infrastructure.adapter.config.MessageConfigAdapter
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
import org.bukkit.inventory.ItemStack

class CreateAuctionGUI
    @AssistedInject
    constructor(
        @Assisted private val player: Player,
        private val auctionUseCase: AuctionUseCase,
        private val messageConfig: MessageConfigAdapter,
    ) : InventoryHolder,
        ClickHandler {
        private var selectedItem: ItemStack? = null
        private var startPrice: Double = 100.0
        private var buyNowPrice: Double? = null
        private var duration: Long = 3600000 // 1時間

        val inventory: Inventory = Bukkit.createInventory(this, 54, "§6オークション出品")

        init {
            render()
        }

        private fun render() {
            inventory.clear()

            // 選択アイテムスロット (スロット4)
            selectedItem?.let {
                inventory.setItem(4, it)
            } ?: run {
                inventory.setItem(
                    4,
                    ItemBuilder.createDisplayItem(
                        Material.BARRIER,
                        "§cアイテムを選択してください",
                        "§7手持ちのアイテムをここにドロップ",
                    ),
                )
            }

            // 設定アイテム
            inventory.setItem(
                10,
                ItemBuilder.createDisplayItem(
                    Material.GOLD_INGOT,
                    "§e開始価格",
                    "§f$startPrice",
                    "",
                    "§7クリックで変更",
                ),
            )

            inventory.setItem(
                12,
                ItemBuilder.createDisplayItem(
                    Material.EMERALD,
                    "§a即決価格",
                    buyNowPrice?.let { "§f$it" } ?: "§7未設定",
                    "",
                    "§7クリックで変更",
                ),
            )

            inventory.setItem(
                14,
                ItemBuilder.createDisplayItem(
                    Material.CLOCK,
                    "§b期間",
                    "§f${duration / 3600000}時間",
                    "",
                    "§7クリックで変更",
                ),
            )

            // 出品ボタン (スロット31)
            inventory.setItem(
                31,
                ItemBuilder.createDisplayItem(
                    Material.LIME_WOOL,
                    "§a出品する",
                    "§7クリックで出品",
                ),
            )

            // キャンセルボタン (スロット35)
            inventory.setItem(
                35,
                ItemBuilder.createDisplayItem(
                    Material.BARRIER,
                    "§cキャンセル",
                    "§7クリックで閉じる",
                ),
            )
        }

        override fun getInventory(): Inventory = inventory

        override fun handleClick(event: InventoryClickEvent) {
            event.isCancelled = true

            when (event.slot) {
                4 -> {
                    // アイテムスロット - クリックで手持ちから選択
                    // TODO: 実際の実装では、インベントリアイテムとの連携が必要
                }

                10 -> {
                    // 開始価格変更
                    // TODO: チャット入力をリッスン
                    startPrice += 100
                    render()
                }

                12 -> {
                    // 即決価格変更
                    // TODO: チャット入力をリッスン
                    buyNowPrice = (buyNowPrice ?: startPrice) + 100
                    render()
                }

                14 -> {
                    // 期間変更
                    // TODO: チャット入力をリッスン
                    duration += 3600000
                    render()
                }

                31 -> {
                    // 出品
                    val item =
                        selectedItem ?: run {
                            player.sendMessage(messageConfig.getMessage("error.no-item-selected"))
                            return
                        }

                    try {
                        val request =
                            CreateAuctionRequest(
                                item = item,
                                amount = item.amount,
                                startPrice = startPrice,
                                buyNowPrice = buyNowPrice,
                                duration = duration,
                            )
                        auctionUseCase.createAuction(player.uniqueId, player.name, request, false)
                        player.sendMessage(messageConfig.getMessage("auction.created"))
                        player.closeInventory()
                    } catch (e: Exception) {
                        player.sendMessage(messageConfig.getMessage("error.create-failed", e.message ?: "Unknown error"))
                    }
                }

                35 -> {
                    // キャンセル
                    player.closeInventory()
                }
            }
        }

        fun setSelectedItem(item: ItemStack) {
            selectedItem = item
            render()
        }

        @AssistedFactory
        interface Factory {
            fun create(player: Player): CreateAuctionGUI
        }
    }
