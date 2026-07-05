package com.sysnote8.simpleauction.infrastructure.persistence

import com.sysnote8.simpleauction.application.port.EconomyPort
import com.sysnote8.simpleauction.domain.model.PendingAction
import com.sysnote8.simpleauction.infrastructure.persistence.dao.MailItemDao
import com.sysnote8.simpleauction.infrastructure.persistence.dao.PendingActionDao
import com.sysnote8.simpleauction.infrastructure.persistence.dao.ReturnItemDao
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import java.util.logging.Logger
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecoveryManager
    @Inject
    constructor(
        private val databaseManager: DatabaseManager,
        private val mailManager: MailManager,
        private val economyPort: EconomyPort,
        private val logger: Logger,
    ) {
        fun recoverAll() {
            logger.info("Starting recovery process...")

            phase1_recoverPendingActions()
            phase2_deliverPendingMails()
            phase3_deliverReturnItems()

            logger.info("Recovery process completed")
        }

        private fun phase1_recoverPendingActions() {
            val jdbi = databaseManager.getJdbi()
            val pendingActions =
                jdbi.withHandle<List<PendingAction>, Exception> { handle ->
                    handle.attach(PendingActionDao::class.java).findByStatus("PENDING")
                }

            logger.info("Recovering ${pendingActions.size} pending actions...")

            for (action in pendingActions) {
                try {
                    val offline = Bukkit.getOfflinePlayer(action.playerUuid)
                    val success =
                        when (action.actionType) {
                            PendingAction.ActionType.WITHDRAW -> {
                                economyPort.withdraw(action.playerUuid, action.amount)
                            }

                            PendingAction.ActionType.DEPOSIT, PendingAction.ActionType.REFUND -> {
                                economyPort.deposit(
                                    action.playerUuid,
                                    action.amount,
                                )
                            }
                        }

                    if (success) {
                        jdbi.useHandle<Exception> { handle ->
                            handle
                                .attach(PendingActionDao::class.java)
                                .updateStatus(action.id!!, "COMPLETED", System.currentTimeMillis(), null)
                        }
                        logger.info("Recovered pending action ${action.id} for ${action.playerUuid}")
                    } else {
                        jdbi.useHandle<Exception> { handle ->
                            handle
                                .attach(PendingActionDao::class.java)
                                .updateStatus(action.id!!, "FAILED", System.currentTimeMillis(), "Economy operation returned false")
                        }
                        logger.warning("Failed to recover pending action ${action.id}: Economy returned false")
                    }
                } catch (e: Exception) {
                    logger.warning("Error recovering pending action ${action.id}: ${e.message}")
                }
            }
        }

        private fun phase2_deliverPendingMails() {
            for (player in Bukkit.getOnlinePlayers()) {
                val mails = mailManager.getUnclaimedMail(player.uniqueId)
                for (mail in mails) {
                    mailManager.deliver(player, mail)
                }
            }
        }

        private fun phase3_deliverReturnItems() {
            for (player in Bukkit.getOnlinePlayers()) {
                val returns = mailManager.getUnclaimedReturns(player.uniqueId)
                for (returnItem in returns) {
                    mailManager.deliverReturn(player, returnItem)
                }
            }
        }
    }
