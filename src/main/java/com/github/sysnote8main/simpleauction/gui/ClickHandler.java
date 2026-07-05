package com.github.sysnote8main.simpleauction.gui;

import org.bukkit.event.inventory.InventoryClickEvent;

/**
 * GUIスロットクリック時のハンドラ。
 */
@FunctionalInterface
public interface ClickHandler {
    void handle(InventoryClickEvent event);
}
