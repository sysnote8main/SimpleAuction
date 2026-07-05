package com.sysnote8.simpleauction.infrastructure.adapter.config

import org.bukkit.ChatColor
import org.bukkit.configuration.file.FileConfiguration
import org.bukkit.plugin.Plugin
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MessageConfigAdapter
    @Inject
    constructor(
        private val plugin: Plugin,
    ) {
        private var messages: FileConfiguration

        init {
            plugin.saveResource("messages.yml", false)
            messages =
                org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(
                    java.io.File(plugin.dataFolder, "messages.yml"),
                )
        }

        fun reload() {
            messages =
                org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(
                    java.io.File(plugin.dataFolder, "messages.yml"),
                )
        }

        fun getMessage(
            key: String,
            vararg args: Any,
        ): String {
            val message = messages.getString(key, key) ?: key
            return ChatColor.translateAlternateColorCodes('&', formatMessage(message, *args))
        }

        private fun formatMessage(
            message: String,
            vararg args: Any,
        ): String {
            var result = message
            args.forEachIndexed { index, arg ->
                result = result.replace("{$index}", arg.toString())
            }
            return result
        }
    }
