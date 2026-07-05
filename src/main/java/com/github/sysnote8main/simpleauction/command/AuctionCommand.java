package com.github.sysnote8main.simpleauction.command;

import com.github.sysnote8main.simpleauction.auction.AuctionManager;
import com.github.sysnote8main.simpleauction.config.MessageConfig;
import com.github.sysnote8main.simpleauction.config.PluginConfig;
import com.github.sysnote8main.simpleauction.gui.AuctionBrowserGUI;
import com.github.sysnote8main.simpleauction.gui.CreateAuctionGUI;
import com.github.sysnote8main.simpleauction.gui.MyAuctionsGUI;
import com.github.sysnote8main.simpleauction.gui.MyBidsGUI;
import com.github.sysnote8main.simpleauction.model.CreateAuctionRequest;
import com.github.sysnote8main.simpleauction.storage.RecoveryManager;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * /ah コマンドのルーター。
 * サブコマンドを各GUI/Mgrに委譲する。
 */
@Singleton
public class AuctionCommand implements CommandExecutor {

    private final AuctionBrowserGUI.Factory browserFactory;
    private final MyAuctionsGUI.Factory myAuctionsFactory;
    private final MyBidsGUI.Factory myBidsFactory;
    private final CreateAuctionGUI.Factory createFactory;
    private final AuctionManager auctionManager;
    private final PluginConfig config;
    private final MessageConfig messages;
    private final RecoveryManager recoveryManager;

    @Inject
    public AuctionCommand(AuctionBrowserGUI.Factory browserFactory,
                          MyAuctionsGUI.Factory myAuctionsFactory,
                          MyBidsGUI.Factory myBidsFactory,
                          CreateAuctionGUI.Factory createFactory,
                          AuctionManager auctionManager,
                          PluginConfig config,
                          MessageConfig messages,
                          RecoveryManager recoveryManager) {
        this.browserFactory = browserFactory;
        this.myAuctionsFactory = myAuctionsFactory;
        this.myBidsFactory = myBidsFactory;
        this.createFactory = createFactory;
        this.auctionManager = auctionManager;
        this.config = config;
        this.messages = messages;
        this.recoveryManager = recoveryManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(messages.format("commands.player-only"));
            return true;
        }

        if (!player.hasPermission("simpleauction.use")) {
            player.sendMessage(messages.format("commands.no-permission"));
            return true;
        }

        if (args.length == 0) {
            // /ah → メインGUI
            player.openInventory(browserFactory.create(player).getInventory());
            return true;
        }

        return switch (args[0].toLowerCase()) {
            case "sell" -> handleSell(player, args);
            case "view" -> handleView(player, args);
            case "mine", "my" -> handleMine(player);
            case "bids" -> handleBids(player);
            case "cancel" -> handleCancel(player, args);
            case "reload" -> handleReload(player);
            default -> {
                player.sendMessage(messages.format("commands.usage"));
                yield true;
            }
        };
    }

    private boolean handleSell(Player player, String[] args) {
        if (!player.hasPermission("simpleauction.create")) {
            player.sendMessage(messages.format("commands.no-permission"));
            return true;
        }

        // 引数が足りなければCreateAuctionGUIを開く
        if (args.length < 2) {
            player.openInventory(createFactory.create(player).getInventory());
            return true;
        }

        // /ah sell <price> [buyNow] [duration]
        try {
            double price = Double.parseDouble(args[1]);
            Double buyNow = args.length >= 3 ? Double.parseDouble(args[2]) : null;
            long duration = args.length >= 4
                ? config.parseDuration(args[3])
                : config.getDefaultDuration();

            ItemStack heldItem = player.getInventory().getItemInMainHand();
            if (heldItem.isEmpty()) {
                player.sendMessage(messages.format("commands.bid-error", "reason", "アイテムを手に持ってください"));
                return true;
            }

            var request = CreateAuctionRequest.builder()
                .item(heldItem)
                .amount(heldItem.getAmount())
                .startPrice(price)
                .buyNowPrice(buyNow)
                .duration(duration)
                .build();

            var auction = auctionManager.createAuction(player, request);
            player.sendMessage(messages.format("commands.auction-created", "id", auction.getId().toString()));
        } catch (NumberFormatException e) {
            player.sendMessage("§c価格は数値で入力してください");
        } catch (IllegalStateException e) {
            player.sendMessage("§c" + e.getMessage());
        }

        return true;
    }

    private boolean handleView(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§c使用法: /ah view <id>");
            return true;
        }
        try {
            UUID auctionId = UUID.fromString(args[1]);
            var detailFactory = com.github.sysnote8main.simpleauction.di.PluginInjector.getInjector()
                .getInstance(com.github.sysnote8main.simpleauction.gui.AuctionDetailGUI.Factory.class);
            player.openInventory(detailFactory.create(player, auctionId).getInventory());
        } catch (IllegalArgumentException e) {
            player.sendMessage("§c無効なID形式です");
        }
        return true;
    }

    private boolean handleMine(Player player) {
        player.openInventory(myAuctionsFactory.create(player).getInventory());
        return true;
    }

    private boolean handleBids(Player player) {
        player.openInventory(myBidsFactory.create(player).getInventory());
        return true;
    }

    private boolean handleCancel(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§c使用法: /ah cancel <id>");
            return true;
        }
        try {
            UUID auctionId = UUID.fromString(args[1]);
            auctionManager.cancelAuction(player, auctionId);
            player.sendMessage(messages.format("commands.cancelled"));
        } catch (IllegalArgumentException e) {
            player.sendMessage("§c無効なID形式です");
        } catch (IllegalStateException e) {
            player.sendMessage("§c" + e.getMessage());
        }
        return true;
    }

    private boolean handleReload(Player player) {
        if (!player.hasPermission("simpleauction.reload")) {
            player.sendMessage(messages.format("commands.no-permission"));
            return true;
        }
        config.reload();
        recoveryManager.recoverAll();
        player.sendMessage(messages.format("commands.reloaded"));
        return true;
    }
}
