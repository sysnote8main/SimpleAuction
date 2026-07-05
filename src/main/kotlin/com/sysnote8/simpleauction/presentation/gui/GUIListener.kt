package com.sysnote8.simpleauction.presentation.gui

import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GUIListener
    @Inject
    constructor() : Listener {
        @EventHandler
        fun onInventoryClick(event: InventoryClickEvent) {
            val holder = event.inventory.holder
            if (holder is ClickHandler) {
                holder.handleClick(event)
            }
        }
    }
