package com.sysnote8.simpleauction.infrastructure.adapter.economy

import com.sysnote8.simpleauction.application.port.EconomyPort
import net.milkbowl.vault.economy.Economy
import net.milkbowl.vault.economy.EconomyResponse
import org.bukkit.Bukkit
import org.bukkit.OfflinePlayer
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VaultEconomyAdapter
    @Inject
    constructor() : EconomyPort {
        private val economy: Economy by lazy {
            val rsp =
                Bukkit.getServicesManager().getRegistration(Economy::class.java)
                    ?: throw IllegalStateException("Vault economy not found! Disabling plugin.")
            rsp.provider
        }

        override fun hasBalance(
            playerUuid: UUID,
            amount: Double,
        ): Boolean {
            val player = getOfflinePlayer(playerUuid)
            return economy.has(player, amount)
        }

        override fun withdraw(
            playerUuid: UUID,
            amount: Double,
        ): Boolean {
            val player = getOfflinePlayer(playerUuid)
            val response: EconomyResponse = economy.withdrawPlayer(player, amount)
            return response.transactionSuccess()
        }

        override fun deposit(
            playerUuid: UUID,
            amount: Double,
        ): Boolean {
            val player = getOfflinePlayer(playerUuid)
            val response: EconomyResponse = economy.depositPlayer(player, amount)
            return response.transactionSuccess()
        }

        override fun getBalance(playerUuid: UUID): Double {
            val player = getOfflinePlayer(playerUuid)
            return economy.getBalance(player)
        }

        override fun format(amount: Double): String = economy.format(amount)

        private fun getOfflinePlayer(playerUuid: UUID): OfflinePlayer = Bukkit.getOfflinePlayer(playerUuid)
    }
