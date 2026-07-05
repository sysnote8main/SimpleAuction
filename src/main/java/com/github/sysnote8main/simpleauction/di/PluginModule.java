package com.github.sysnote8main.simpleauction.di;

import com.github.sysnote8main.simpleauction.SimpleAuctionPlugin;
import com.github.sysnote8main.simpleauction.auction.AuctionFeeCalculator;
import com.github.sysnote8main.simpleauction.auction.AuctionLockManager;
import com.github.sysnote8main.simpleauction.auction.AuctionManager;
import com.github.sysnote8main.simpleauction.auction.AuctionScheduler;
import com.github.sysnote8main.simpleauction.auction.BidManager;
import com.github.sysnote8main.simpleauction.command.AuctionCommand;
import com.github.sysnote8main.simpleauction.config.MessageConfig;
import com.github.sysnote8main.simpleauction.config.PluginConfig;
import com.github.sysnote8main.simpleauction.economy.EconomyManager;
import com.github.sysnote8main.simpleauction.economy.VaultEconomyProvider;
import com.github.sysnote8main.simpleauction.gui.AuctionBrowserGUI;
import com.github.sysnote8main.simpleauction.gui.AuctionDetailGUI;
import com.github.sysnote8main.simpleauction.gui.CreateAuctionGUI;
import com.github.sysnote8main.simpleauction.gui.MyAuctionsGUI;
import com.github.sysnote8main.simpleauction.gui.MyBidsGUI;
import com.github.sysnote8main.simpleauction.storage.DatabaseManager;
import com.github.sysnote8main.simpleauction.storage.MailManager;
import com.github.sysnote8main.simpleauction.storage.RecoveryManager;
import com.github.sysnote8main.simpleauction.storage.dao.AuctionDao;
import com.github.sysnote8main.simpleauction.storage.dao.BidDao;
import com.github.sysnote8main.simpleauction.storage.dao.MailItemDao;
import com.github.sysnote8main.simpleauction.storage.dao.PendingActionDao;
import com.github.sysnote8main.simpleauction.storage.dao.ReturnItemDao;
import com.google.inject.AbstractModule;
import com.google.inject.Provides;
import com.google.inject.Singleton;
import com.google.inject.assistedinject.FactoryModuleBuilder;
import org.bukkit.plugin.Plugin;
import org.jdbi.v3.core.Jdbi;

import java.util.logging.Logger;

/**
 * Guice Module — 全バインディングを集約。
 *
 * SingletonスコープのManager/DAO/Configと、
 * AssistedInjectを使うGUI Holder Factoryを定義する。
 */
public class PluginModule extends AbstractModule {

    private final SimpleAuctionPlugin plugin;

    public PluginModule(SimpleAuctionPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    protected void configure() {
        // ─── プラグイン ───
        bind(SimpleAuctionPlugin.class).toInstance(plugin);
        bind(Plugin.class).toInstance(plugin);
        bind(Logger.class).toInstance(plugin.getLogger());

        // ─── Config (Singleton) ───
        bind(PluginConfig.class).in(Singleton.class);
        bind(MessageConfig.class).in(Singleton.class);

        // ─── Infrastructure (Singleton) ───
        bind(DatabaseManager.class).in(Singleton.class);
        bind(AuctionLockManager.class).in(Singleton.class);
        bind(RecoveryManager.class).in(Singleton.class);
        bind(MailManager.class).in(Singleton.class);

        // ─── Economy (Singleton) ───
        bind(EconomyManager.class).to(VaultEconomyProvider.class).in(Singleton.class);

        // ─── Business (Singleton) ───
        bind(AuctionManager.class).in(Singleton.class);
        bind(BidManager.class).in(Singleton.class);
        bind(AuctionScheduler.class).in(Singleton.class);
        bind(AuctionFeeCalculator.class).in(Singleton.class);

        // ─── Command (Singleton) ───
        bind(AuctionCommand.class).in(Singleton.class);

        // ─── GUI Holder Factory (AssistedInject) ───
        install(new FactoryModuleBuilder()
            .implement(AuctionBrowserGUI.class, AuctionBrowserGUI.class)
            .build(AuctionBrowserGUI.Factory.class));
        install(new FactoryModuleBuilder()
            .implement(AuctionDetailGUI.class, AuctionDetailGUI.class)
            .build(AuctionDetailGUI.Factory.class));
        install(new FactoryModuleBuilder()
            .implement(CreateAuctionGUI.class, CreateAuctionGUI.class)
            .build(CreateAuctionGUI.Factory.class));
        install(new FactoryModuleBuilder()
            .implement(MyAuctionsGUI.class, MyAuctionsGUI.class)
            .build(MyAuctionsGUI.Factory.class));
        install(new FactoryModuleBuilder()
            .implement(MyBidsGUI.class, MyBidsGUI.class)
            .build(MyBidsGUI.Factory.class));
    }

    // ─── DAO Provider (Singleton, JDBI onDemand経由) ───

    @Provides
    @Singleton
    public Jdbi provideJdbi(DatabaseManager databaseManager) {
        return databaseManager.getJdbi();
    }

    @Provides
    @Singleton
    public AuctionDao provideAuctionDao(Jdbi jdbi) {
        return jdbi.onDemand(AuctionDao.class);
    }

    @Provides
    @Singleton
    public BidDao provideBidDao(Jdbi jdbi) {
        return jdbi.onDemand(BidDao.class);
    }

    @Provides
    @Singleton
    public PendingActionDao providePendingActionDao(Jdbi jdbi) {
        return jdbi.onDemand(PendingActionDao.class);
    }

    @Provides
    @Singleton
    public MailItemDao provideMailItemDao(Jdbi jdbi) {
        return jdbi.onDemand(MailItemDao.class);
    }

    @Provides
    @Singleton
    public ReturnItemDao provideReturnItemDao(Jdbi jdbi) {
        return jdbi.onDemand(ReturnItemDao.class);
    }
}
