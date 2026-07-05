package com.sysnote8.simpleauction.infrastructure.adapter.config

import com.sysnote8.simpleauction.application.usecase.AuctionUseCase
import org.bukkit.configuration.file.FileConfiguration
import org.bukkit.plugin.Plugin
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PluginConfigAdapter
    @Inject
    constructor(
        private val plugin: Plugin,
    ) : AuctionUseCase.PluginConfigPort {
        private var config: FileConfiguration = plugin.config

        fun reload() {
            plugin.reloadConfig()
            config = plugin.config
        }

        override val maxListingsPerPlayer: Int
            get() = config.getInt("auction.max-listings-per-player", 10)

        override val bidStep: Double
            get() = config.getDouble("auction.bid-step", 10.0)

        override val extensionThreshold: Long
            get() = parseDuration(config.getString("auction.extension-threshold", "30s") ?: "30s")

        override val extensionTime: Long
            get() = parseDuration(config.getString("auction.extension-time", "1m") ?: "1m")

        override val listingFee: Double
            get() = config.getDouble("fee.listing-fee", 0.0)

        override val listingFeePercent: Double
            get() = config.getDouble("fee.listing-fee-percent", 0.0)

        override val commission: Double
            get() = config.getDouble("fee.commission", 0.05)

        override val minimumCommission: Double
            get() = config.getDouble("fee.minimum-commission", 1.0)

        override val maximumCommission: Double
            get() = config.getDouble("fee.maximum-commission", 1000.0)

        fun getDatabaseType(): String = config.getString("database.type", "sqlite") ?: "sqlite"

        data class MySQLConfig(
            val host: String,
            val port: Int,
            val database: String,
            val user: String,
            val password: String,
        )

        fun getMySQLConfig(): MySQLConfig =
            MySQLConfig(
                host = config.getString("database.mysql.host", "localhost") ?: "localhost",
                port = config.getInt("database.mysql.port", 3306),
                database = config.getString("database.mysql.database", "simpleauction") ?: "simpleauction",
                user = config.getString("database.mysql.user", "root") ?: "root",
                password = config.getString("database.mysql.password", "") ?: "",
            )

        companion object {
            fun parseDuration(timeString: String): Long {
                val value = timeString.dropLast(1).toDoubleOrNull() ?: return 0L
                val unit = timeString.last()
                return when (unit) {
                    's' -> (value * 1000).toLong()
                    'm' -> (value * 60 * 1000).toLong()
                    'h' -> (value * 60 * 60 * 1000).toLong()
                    'd' -> (value * 24 * 60 * 60 * 1000).toLong()
                    else -> value.toLong()
                }
            }
        }
    }
