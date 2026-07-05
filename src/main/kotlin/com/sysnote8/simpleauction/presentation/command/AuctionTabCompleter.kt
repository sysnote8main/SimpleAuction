package com.sysnote8.simpleauction.presentation.command

import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.command.TabCompleter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuctionTabCompleter
    @Inject
    constructor() : TabCompleter {
        private val subCommands = listOf("browser", "my", "bids", "create", "cancel", "buy", "bid")

        override fun onTabComplete(
            sender: org.bukkit.command.CommandSender,
            command: Command,
            label: String,
            args: Array<out String>,
        ): List<String>? {
            if (args.size == 1) {
                return subCommands.filter { it.startsWith(args[0].lowercase(), ignoreCase = true) }
            }

            return null
        }
    }
