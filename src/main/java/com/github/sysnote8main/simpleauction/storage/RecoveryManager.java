package com.github.sysnote8main.simpleauction.storage;

import com.github.sysnote8main.simpleauction.economy.EconomyManager;
import com.github.sysnote8main.simpleauction.model.PendingAction;
import com.github.sysnote8main.simpleauction.storage.dao.MailItemDao;
import com.github.sysnote8main.simpleauction.storage.dao.PendingActionDao;
import com.github.sysnote8main.simpleauction.storage.dao.ReturnItemDao;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.logging.Logger;

/**
 * 起動時リカバリ: 未完了の経済処理・未配送アイテムを再実行する。
 *
 * onEnable 内で RecoveryManager.recoverAll() が呼ばれる。
 */
@Singleton
public class RecoveryManager {

    private final PendingActionDao pendingActionDao;
    private final MailItemDao mailItemDao;
    private final ReturnItemDao returnItemDao;
    private final MailManager mailManager;
    private final EconomyManager economy;
    private final Logger logger;

    @Inject
    public RecoveryManager(PendingActionDao pendingActionDao,
                           MailItemDao mailItemDao,
                           ReturnItemDao returnItemDao,
                           MailManager mailManager,
                           EconomyManager economy,
                           Logger logger) {
        this.pendingActionDao = pendingActionDao;
        this.mailItemDao = mailItemDao;
        this.returnItemDao = returnItemDao;
        this.mailManager = mailManager;
        this.economy = economy;
        this.logger = logger;
    }

    /**
     * 全リカバリ処理を実行する。
     * onEnable から呼ばれる。
     */
    public void recoverAll() {
        logger.info("Starting recovery process...");

        Phase1_recoverPendingActions();
        Phase2_deliverPendingMails();
        Phase3_deliverReturnItems();

        logger.info("Recovery process completed.");
    }

    /**
     * Phase 1: PENDING状態の経済操作を再実行する。
     */
    private void Phase1_recoverPendingActions() {
        var pendings = pendingActionDao.findByStatus("PENDING");
        if (pendings.isEmpty()) return;

        logger.info("Found " + pendings.size() + " pending actions to recover");
        int completed = 0;
        int failed = 0;

        for (var action : pendings) {
            try {
                OfflinePlayer offline = Bukkit.getOfflinePlayer(action.getPlayerUuid());
                boolean success = switch (action.getActionType()) {
                    case WITHDRAW -> economy.withdraw(offline, action.getAmount());
                    case DEPOSIT, REFUND -> economy.deposit(offline, action.getAmount());
                };

                if (success) {
                    pendingActionDao.updateStatus(action.getId().orElseThrow(),
                        "COMPLETED", System.currentTimeMillis(), null);
                    completed++;
                } else {
                    pendingActionDao.updateStatus(action.getId().orElseThrow(),
                        "FAILED", System.currentTimeMillis(), "Economy operation returned false");
                    failed++;
                }
            } catch (Exception e) {
                pendingActionDao.updateStatus(action.getId().orElseThrow(),
                    "FAILED", System.currentTimeMillis(), e.getMessage());
                failed++;
                logger.warning("Failed to recover pending action " + action.getId()
                    + ": " + e.getMessage());
            }
        }

        logger.info("Recovered " + completed + " pending actions, " + failed + " failed");
    }

    /**
     * Phase 2: オンラインプレイヤーの未配送mail_itemsを配送する。
     */
    private void Phase2_deliverPendingMails() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            var mails = mailItemDao.findUnclaimedByPlayer(player.getUniqueId());
            for (var mail : mails) {
                mailManager.deliver(player, mail);
            }
        }
    }

    /**
     * Phase 3: オンラインプレイヤーの未配送return_itemsを配送する。
     */
    private void Phase3_deliverReturnItems() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            var returns = returnItemDao.findUnclaimedByPlayer(player.getUniqueId());
            for (var ret : returns) {
                mailManager.deliverReturn(player, ret);
            }
        }
    }
}
