package com.sysnote8.simpleauction.infrastructure.persistence

import com.sysnote8.simpleauction.application.port.EconomyPort
import com.sysnote8.simpleauction.domain.model.MailItem
import com.sysnote8.simpleauction.domain.model.ReturnItem
import com.sysnote8.simpleauction.infrastructure.adapter.itemserializer.BukkitItemSerializerAdapter
import com.sysnote8.simpleauction.infrastructure.persistence.dao.MailItemDao
import com.sysnote8.simpleauction.infrastructure.persistence.dao.ReturnItemDao
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.jdbi.v3.core.Jdbi
import java.util.UUID
import java.util.logging.Logger
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MailManager
    @Inject
    constructor(
        private val jdbi: Jdbi,
        private val itemSerializer: BukkitItemSerializerAdapter,
        private val logger: Logger,
    ) {
        fun enqueue(
            playerUuid: UUID,
            itemData: String,
            reason: String,
        ) {
            val now = System.currentTimeMillis()
            val mail =
                MailItem(
                    playerUuid = playerUuid,
                    itemData = itemData,
                    reason = reason,
                    createdAt = now,
                    claimed = false,
                )
            jdbi.useHandle<Exception> { handle ->
                handle.attach(MailItemDao::class.java).insert(mail)
            }
        }

        fun deliver(
            player: Player,
            mail: MailItem,
        ) {
            try {
                val item = itemSerializer.deserialize(mail.itemData) as ItemStack
                val leftover = player.inventory.addItem(item)
                if (leftover.isNotEmpty()) {
                    player.world.dropItemNaturally(player.location, leftover.values.first())
                }
                jdbi.useHandle<Exception> { handle ->
                    handle.attach(MailItemDao::class.java).markClaimed(mail.id!!)
                }
            } catch (e: Exception) {
                logger.warning("Failed to deliver mail to ${player.name}: ${e.message}")
            }
        }

        fun deliverReturn(
            player: Player,
            returnItem: ReturnItem,
        ) {
            try {
                val item = itemSerializer.deserialize(returnItem.itemData) as ItemStack
                val leftover = player.inventory.addItem(item)
                if (leftover.isNotEmpty()) {
                    player.world.dropItemNaturally(player.location, leftover.values.first())
                }
                jdbi.useHandle<Exception> { handle ->
                    handle.attach(ReturnItemDao::class.java).markClaimed(returnItem.id!!)
                }
            } catch (e: Exception) {
                logger.warning("Failed to deliver return to ${player.name}: ${e.message}")
            }
        }

        fun getUnclaimedMail(playerUuid: UUID): List<MailItem> =
            jdbi.withHandle<List<MailItem>, Exception> { handle ->
                handle.attach(MailItemDao::class.java).findUnclaimedByPlayer(playerUuid)
            }

        fun getUnclaimedReturns(playerUuid: UUID): List<ReturnItem> =
            jdbi.withHandle<List<ReturnItem>, Exception> { handle ->
                handle.attach(ReturnItemDao::class.java).findUnclaimedByPlayer(playerUuid)
            }
    }
