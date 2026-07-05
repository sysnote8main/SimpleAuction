package com.sysnote8.simpleauction.presentation.command

import com.sysnote8.simpleauction.application.usecase.AuctionUseCase
import com.sysnote8.simpleauction.infrastructure.adapter.config.MessageConfigAdapter
import com.sysnote8.simpleauction.presentation.gui.AuctionBrowserGUI
import com.sysnote8.simpleauction.presentation.gui.CreateAuctionGUI
import com.sysnote8.simpleauction.presentation.gui.MyAuctionsGUI
import com.sysnote8.simpleauction.presentation.gui.MyBidsGUI
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuctionCommand
    @Inject
    constructor(
        private val auctionUseCase: AuctionUseCase,
        private val bidUseCase: com.sysnote8.simpleauction.application.usecase.BidUseCase,
        private val messageConfig: MessageConfigAdapter,
        private val browserGUIFactory: AuctionBrowserGUI.Factory,
        private val createAuctionGUIFactory: CreateAuctionGUI.Factory,
        private val myAuctionsGUIFactory: MyAuctionsGUI.Factory,
        private val myBidsGUIFactory: MyBidsGUI.Factory,
    ) : CommandExecutor {
        override fun onCommand(
            sender: CommandSender,
            command: Command,
            label: String,
            args: Array<out String>,
        ): Boolean {
            if (sender !is Player) {
                sender.sendMessage(messageConfig.getMessage("error.player-only"))
                return true
            }

            if (args.isEmpty()) {
                openBrowser(sender)
                return true
            }

            when (args[0].lowercase()) {
                "browser", "browse" -> openBrowser(sender)
                "my" -> openMyAuctions(sender)
                "bids" -> openMyBids(sender)
                "create" -> openCreateAuction(sender)
                "cancel" -> cancelAuction(sender, args)
                "buy" -> buyNow(sender, args)
                "bid" -> placeBid(sender, args)
                else -> sender.sendMessage(messageConfig.getMessage("error.unknown-command"))
            }

            return true
        }

        private fun openBrowser(player: Player) {
            val gui = browserGUIFactory.create(player)
            player.openInventory(gui.inventory)
        }

        private fun openMyAuctions(player: Player) {
            val gui = myAuctionsGUIFactory.create(player)
            player.openInventory(gui.inventory)
        }

        private fun openMyBids(player: Player) {
            val gui = myBidsGUIFactory.create(player)
            player.openInventory(gui.inventory)
        }

        private fun openCreateAuction(player: Player) {
            val gui = createAuctionGUIFactory.create(player)
            player.openInventory(gui.inventory)
        }

        private fun cancelAuction(
            player: Player,
            args: Array<out String>,
        ) {
            if (args.size < 2) {
                player.sendMessage(messageConfig.getMessage("error.usage-cancel"))
                return
            }

            try {
                val auctionId = UUID.fromString(args[1])
                auctionUseCase.cancelAuction(player.uniqueId, auctionId)
                player.sendMessage(messageConfig.getMessage("auction.cancelled"))
            } catch (e: Exception) {
                player.sendMessage(messageConfig.getMessage("error.cancel-failed", e.message ?: "Unknown error"))
            }
        }

        private fun buyNow(
            player: Player,
            args: Array<out String>,
        ) {
            if (args.size < 2) {
                player.sendMessage(messageConfig.getMessage("error.usage-buy"))
                return
            }

            try {
                val auctionId = UUID.fromString(args[1])
                auctionUseCase.buyNow(player.uniqueId, player.name, auctionId)
                player.sendMessage(messageConfig.getMessage("auction.buy-now-success"))
            } catch (e: Exception) {
                player.sendMessage(messageConfig.getMessage("error.buy-failed", e.message ?: "Unknown error"))
            }
        }

        private fun placeBid(
            player: Player,
            args: Array<out String>,
        ) {
            if (args.size < 3) {
                player.sendMessage(messageConfig.getMessage("error.usage-bid"))
                return
            }

            try {
                val auctionId = UUID.fromString(args[1])
                val amount = args[2].toDouble()
                bidUseCase.placeBid(player.uniqueId, player.name, auctionId, amount)
                player.sendMessage(messageConfig.getMessage("auction.bid-success", amount))
            } catch (e: Exception) {
                player.sendMessage(messageConfig.getMessage("error.bid-failed", e.message ?: "Unknown error"))
            }
        }
    }
