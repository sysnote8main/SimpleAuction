package com.sysnote8.simpleauction.infrastructure.adapter.mail

import com.sysnote8.simpleauction.application.port.MailPort
import com.sysnote8.simpleauction.infrastructure.adapter.itemserializer.BukkitItemSerializerAdapter
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BukkitMailAdapter
    @Inject
    constructor(
        private val itemSerializer: BukkitItemSerializerAdapter,
    ) : MailPort {
        override fun deliverMail(
            playerUuid: UUID,
            itemData: String,
            reason: String,
        ) {
            val player = Bukkit.getPlayer(playerUuid) ?: return
            val item = itemSerializer.deserialize(itemData) as ItemStack
            deliverToPlayer(player, item)
        }

        override fun deliverReturn(
            playerUuid: UUID,
            itemData: String,
            reason: String,
        ) {
            val player = Bukkit.getPlayer(playerUuid) ?: return
            val item = itemSerializer.deserialize(itemData) as ItemStack
            deliverToPlayer(player, item)
        }

        private fun deliverToPlayer(
            player: Player,
            item: ItemStack,
        ) {
            val leftover = player.inventory.addItem(item)
            if (leftover.isNotEmpty()) {
                player.world.dropItemNaturally(player.location, leftover.values.first())
            }
        }
    }
