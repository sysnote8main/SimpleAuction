package com.github.sysnote8main.simpleauction.gui;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;

/**
 * InventoryClickEvent を各GUI Holderに振り分ける。
 */
@Singleton
public class GUIListener implements Listener {

    @Inject
    public GUIListener() {
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getInventory() == null) return;
        var holder = event.getInventory().getHolder(false);

        if (holder instanceof AuctionBrowserGUI h) {
            h.handleClick(event);
        } else if (holder instanceof AuctionDetailGUI h) {
            h.handleClick(event);
        } else if (holder instanceof CreateAuctionGUI h) {
            h.handleClick(event);
        } else if (holder instanceof MyAuctionsGUI h) {
            h.handleClick(event);
        } else if (holder instanceof MyBidsGUI h) {
            h.handleClick(event);
        }
    }
}
