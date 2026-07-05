package com.sysnote8.simpleauction.di

import com.sysnote8.simpleauction.application.port.ClockPort
import com.sysnote8.simpleauction.application.port.EconomyPort
import com.sysnote8.simpleauction.application.port.ItemSerializerPort
import com.sysnote8.simpleauction.application.port.MailPort
import com.sysnote8.simpleauction.application.port.TransactionPort
import com.sysnote8.simpleauction.application.usecase.AuctionUseCase
import com.sysnote8.simpleauction.domain.repository.AuctionRepository
import com.sysnote8.simpleauction.domain.repository.BidRepository
import com.sysnote8.simpleauction.domain.repository.MailItemRepository
import com.sysnote8.simpleauction.domain.repository.PendingActionRepository
import com.sysnote8.simpleauction.domain.repository.ReturnItemRepository
import com.sysnote8.simpleauction.domain.service.AuctionLockManager
import com.sysnote8.simpleauction.domain.service.FeeCalculator
import com.sysnote8.simpleauction.infrastructure.adapter.SystemClockAdapter
import com.sysnote8.simpleauction.infrastructure.adapter.config.MessageConfigAdapter
import com.sysnote8.simpleauction.infrastructure.adapter.config.PluginConfigAdapter
import com.sysnote8.simpleauction.infrastructure.adapter.economy.VaultEconomyAdapter
import com.sysnote8.simpleauction.infrastructure.adapter.itemserializer.BukkitItemSerializerAdapter
import com.sysnote8.simpleauction.infrastructure.adapter.mail.BukkitMailAdapter
import com.sysnote8.simpleauction.infrastructure.persistence.JdbiAuctionRepository
import com.sysnote8.simpleauction.infrastructure.persistence.JdbiBidRepository
import com.sysnote8.simpleauction.infrastructure.persistence.JdbiMailItemRepository
import com.sysnote8.simpleauction.infrastructure.persistence.JdbiPendingActionRepository
import com.sysnote8.simpleauction.infrastructure.persistence.JdbiReturnItemRepository
import com.sysnote8.simpleauction.infrastructure.persistence.JdbiTransactionAdapter
import com.sysnote8.simpleauction.presentation.command.AuctionCommand
import com.sysnote8.simpleauction.presentation.command.AuctionTabCompleter
import com.sysnote8.simpleauction.presentation.gui.AuctionBrowserGUI
import com.sysnote8.simpleauction.presentation.gui.AuctionDetailGUI
import com.sysnote8.simpleauction.presentation.gui.CreateAuctionGUI
import com.sysnote8.simpleauction.presentation.gui.GUIListener
import com.sysnote8.simpleauction.presentation.gui.MyAuctionsGUI
import com.sysnote8.simpleauction.presentation.gui.MyBidsGUI
import dagger.Module
import dagger.Provides
import org.bukkit.plugin.Plugin
import javax.inject.Singleton

@Module
class PluginModule {
    @Provides
    @Singleton
    fun provideAuctionLockManager(): AuctionLockManager = AuctionLockManager()

    @Provides
    @Singleton
    fun provideFeeCalculator(config: PluginConfigAdapter): FeeCalculator =
        FeeCalculator(
            listingFee = config.listingFee,
            listingFeePercent = config.listingFeePercent,
            commission = config.commission,
            minimumCommission = config.minimumCommission,
            maximumCommission = config.maximumCommission,
        )

    @Provides
    @Singleton
    fun provideAuctionRepository(impl: JdbiAuctionRepository): AuctionRepository = impl

    @Provides
    @Singleton
    fun provideBidRepository(impl: JdbiBidRepository): BidRepository = impl

    @Provides
    @Singleton
    fun providePendingActionRepository(impl: JdbiPendingActionRepository): PendingActionRepository = impl

    @Provides
    @Singleton
    fun provideMailItemRepository(impl: JdbiMailItemRepository): MailItemRepository = impl

    @Provides
    @Singleton
    fun provideReturnItemRepository(impl: JdbiReturnItemRepository): ReturnItemRepository = impl

    @Provides
    @Singleton
    fun provideClockPort(impl: SystemClockAdapter): ClockPort = impl

    @Provides
    @Singleton
    fun provideEconomyPort(impl: VaultEconomyAdapter): EconomyPort = impl

    @Provides
    @Singleton
    fun provideItemSerializerPort(impl: BukkitItemSerializerAdapter): ItemSerializerPort = impl

    @Provides
    @Singleton
    fun provideMailPort(impl: BukkitMailAdapter): MailPort = impl

    @Provides
    @Singleton
    fun provideTransactionPort(impl: JdbiTransactionAdapter): TransactionPort = impl

    @Provides
    @Singleton
    fun providePluginConfigPort(impl: PluginConfigAdapter): AuctionUseCase.PluginConfigPort = impl

    @Provides
    @Singleton
    fun provideGUIListener(): GUIListener = GUIListener()
}
