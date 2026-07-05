package com.sysnote8.simpleauction.presentation.gui

import org.bukkit.event.inventory.InventoryClickEvent

/**
 * GUIクリックハンドラーインターフェース
 */
interface ClickHandler {
    fun handleClick(event: InventoryClickEvent)
}
