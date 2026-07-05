package com.github.sysnote8main.simpleauction;

import com.github.sysnote8main.simpleauction.auction.AuctionScheduler;
import com.github.sysnote8main.simpleauction.command.AuctionCommand;
import com.github.sysnote8main.simpleauction.command.AuctionTabCompleter;
import com.github.sysnote8main.simpleauction.di.PluginInjector;
import com.github.sysnote8main.simpleauction.di.PluginModule;
import com.github.sysnote8main.simpleauction.gui.GUIListener;
import com.github.sysnote8main.simpleauction.storage.DatabaseManager;
import com.github.sysnote8main.simpleauction.storage.RecoveryManager;
import com.google.inject.Guice;
import com.google.inject.Injector;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Logger;

/**
 * SimpleAuction メインプラグインクラス。
 *
 * Paper 1.26+ 向け Yahoo!オークション風オークション + Skyblock AH風GUI。
 */
public class SimpleAuctionPlugin extends JavaPlugin {

    private Injector injector;
    private Logger logger;

    @Override
    public void onEnable() {
        logger = getLogger();

        // 1. 設定ファイルの保存
        saveDefaultConfig();
        if (getResource("messages.yml") != null) {
            saveResource("messages.yml", false);
        }

        // 2. Guice DI コンテナ構築
        logger.info("Initializing dependency injection...");
        injector = Guice.createInjector(new PluginModule(this));
        PluginInjector.setInjector(injector);

        // 3. データベース初期化
        try {
            DatabaseManager databaseManager = injector.getInstance(DatabaseManager.class);
            databaseManager.initialize();
        } catch (Exception e) {
            logger.severe("Failed to initialize database: " + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        // 4. 起動時リカバリ
        try {
            RecoveryManager recoveryManager = injector.getInstance(RecoveryManager.class);
            recoveryManager.recoverAll();
        } catch (Exception e) {
            logger.warning("Recovery process encountered errors: " + e.getMessage());
            // リカバリの失敗は致命的ではない
        }

        // 5. スケジューラ開始
        AuctionScheduler scheduler = injector.getInstance(AuctionScheduler.class);
        scheduler.start();

        // 6. コマンド登録
        AuctionCommand command = injector.getInstance(AuctionCommand.class);
        AuctionTabCompleter tabCompleter = injector.getInstance(AuctionTabCompleter.class);
        var commandObj = getCommand("ah");
        if (commandObj != null) {
            commandObj.setExecutor(command);
            commandObj.setTabCompleter(tabCompleter);
        } else {
            logger.warning("Command 'ah' not found in plugin.yml");
        }

        // 7. イベントリスナー登録
        GUIListener guiListener = injector.getInstance(GUIListener.class);
        getServer().getPluginManager().registerEvents(guiListener, this);

        logger.info("SimpleAuction v" + getPluginMeta().getVersion() + " enabled");
    }

    @Override
    public void onDisable() {
        if (injector != null) {
            // スケジューラ停止
            try {
                AuctionScheduler scheduler = injector.getInstance(AuctionScheduler.class);
                scheduler.stop();
            } catch (Exception e) {
                if (logger != null) {
                    logger.warning("Error stopping scheduler: " + e.getMessage());
                }
            }

            // データベースシャットダウン
            try {
                DatabaseManager databaseManager = injector.getInstance(DatabaseManager.class);
                databaseManager.shutdown();
            } catch (Exception e) {
                if (logger != null) {
                    logger.warning("Error shutting down database: " + e.getMessage());
                }
            }
        }

        if (logger != null) {
            logger.info("SimpleAuction disabled");
        }
    }
}
