package com.github.sysnote8main.simpleauction.command;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * /ah コマンドのTab補完。
 */
@Singleton
public class AuctionTabCompleter implements TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of(
        "sell", "view", "mine", "my", "bids", "cancel", "reload"
    );
    private static final List<String> DURATIONS = List.of(
        "1h", "6h", "12h", "24h", "3d", "7d"
    );

    @Inject
    public AuctionTabCompleter() {
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command cmd,
                                                 @NotNull String label, @NotNull String[] args) {
        if (args.length <= 1) {
            return SUBCOMMANDS.stream()
                .filter(s -> s.startsWith(args[0].toLowerCase()))
                .toList();
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("sell")) {
            return DURATIONS.stream()
                .filter(s -> s.startsWith(args[3].toLowerCase()))
                .toList();
        }
        return List.of();
    }
}
