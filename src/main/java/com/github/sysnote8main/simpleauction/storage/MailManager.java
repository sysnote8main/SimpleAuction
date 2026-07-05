package com.github.sysnote8main.simpleauction.storage;

import com.github.sysnote8main.simpleauction.model.MailItem;
import com.github.sysnote8main.simpleauction.model.ReturnItem;
import com.github.sysnote8main.simpleauction.storage.dao.MailItemDao;
import com.github.sysnote8main.simpleauction.storage.dao.ReturnItemDao;
import com.github.sysnote8main.simpleauction.util.ItemSerializer;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * アイテム配送キュー管理。
 *
 * DBトランザクション内でエンキューし、
 * プレイヤーオンライン時にデリバーする。
 */
@Singleton
public class MailManager {

    private final MailItemDao mailItemDao;
    private final ReturnItemDao returnItemDao;
    private final Logger logger;

    @Inject
    public MailManager(MailItemDao mailItemDao, ReturnItemDao returnItemDao, Logger logger) {
        this.mailItemDao = mailItemDao;
        this.returnItemDao = returnItemDao;
        this.logger = logger;
    }

    /**
     * アイテム配送キューに追加。
     */
    public void enqueue(UUID playerUuid, String itemData, String reason) {
        long now = System.currentTimeMillis();
        MailItem mail = MailItem.builder()
            .playerUuid(playerUuid)
            .itemData(itemData)
            .reason(reason)
            .createdAt(now)
            .claimed(false)
            .build();
        mailItemDao.insert(mail);
    }

    /**
     * プレイヤーにオンライン配送 (RecoveryManager / PlayerJoinListener から)。
     * 余剰アイテムは地面にドロップ。
     */
    public void deliver(Player player, MailItem mail) {
        try {
            ItemStack item = ItemSerializer.deserialize(mail.getItemData());
            var leftover = player.getInventory().addItem(item);
            if (!leftover.isEmpty()) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftover.get(0));
            }
            mailItemDao.markClaimed(mail.getId().orElseThrow(() ->
                new IllegalStateException("MailItem without ID")));
        } catch (Exception e) {
            logger.warning("Failed to deliver mail to " + player.getName() + ": " + e.getMessage());
        }
    }

    /**
     * プレイヤーに返品アイテムを配送する。
     */
    public void deliverReturn(Player player, ReturnItem ret) {
        try {
            ItemStack item = ItemSerializer.deserialize(ret.getItemData());
            var leftover = player.getInventory().addItem(item);
            if (!leftover.isEmpty()) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftover.get(0));
            }
            returnItemDao.markClaimed(ret.getId().orElseThrow(() ->
                new IllegalStateException("ReturnItem without ID")));
        } catch (Exception e) {
            logger.warning("Failed to deliver return to " + player.getName() + ": " + e.getMessage());
        }
    }

    /**
     * 未配送のメール一覧を取得する。
     */
    public List<MailItem> getUnclaimedMail(UUID playerUuid) {
        return mailItemDao.findUnclaimedByPlayer(playerUuid);
    }

    /**
     * 未配送の返品一覧を取得する。
     */
    public List<ReturnItem> getUnclaimedReturns(UUID playerUuid) {
        return returnItemDao.findUnclaimedByPlayer(playerUuid);
    }
}
