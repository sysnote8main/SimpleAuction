package com.sysnote8.simpleauction.di

import com.sysnote8.simpleauction.application.service.AuctionScheduler
import com.sysnote8.simpleauction.application.usecase.AuctionUseCase
import com.sysnote8.simpleauction.application.usecase.BidUseCase
import com.sysnote8.simpleauction.infrastructure.persistence.DatabaseManager
import com.sysnote8.simpleauction.infrastructure.persistence.RecoveryManager
import com.sysnote8.simpleauction.presentation.command.AuctionCommand
import com.sysnote8.simpleauction.presentation.command.AuctionTabCompleter
import com.sysnote8.simpleauction.presentation.gui.AuctionBrowserGUI
import com.sysnote8.simpleauction.presentation.gui.AuctionDetailGUI
import com.sysnote8.simpleauction.presentation.gui.CreateAuctionGUI
import com.sysnote8.simpleauction.presentation.gui.GUIListener
import com.sysnote8.simpleauction.presentation.gui.MyAuctionsGUI
import com.sysnote8.simpleauction.presentation.gui.MyBidsGUI
import dagger.BindsInstance
import dagger.Component
import org.bukkit.plugin.Plugin
import java.util.logging.Logger
import javax.inject.Singleton

@Singleton
@Component(modules = [PluginModule::class])
interface PluginComponent {
    fun auctionCommand(): AuctionCommand

    fun auctionTabCompleter(): AuctionTabCompleter

    fun guiListener(): GUIListener

    fun auctionScheduler(): AuctionScheduler

    fun databaseManager(): DatabaseManager

    fun recoveryManager(): RecoveryManager

    fun auctionUseCase(): AuctionUseCase

    fun bidUseCase(): BidUseCase

    // GUI Factories
    fun auctionBrowserGUIFactory(): AuctionBrowserGUI.Factory

    fun auctionDetailGUIFactory(): AuctionDetailGUI.Factory

    fun createAuctionGUIFactory(): CreateAuctionGUI.Factory

    fun myAuctionsGUIFactory(): MyAuctionsGUI.Factory

    fun myBidsGUIFactory(): MyBidsGUI.Factory

    @Component.Builder
    interface Builder {
        @BindsInstance
        fun plugin(plugin: Plugin): Builder

        @BindsInstance
        fun logger(logger: Logger): Builder

        fun build(): PluginComponent
    }
}
