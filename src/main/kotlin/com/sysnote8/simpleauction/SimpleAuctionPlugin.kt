package com.sysnote8.simpleauction

import com.sysnote8.simpleauction.application.service.AuctionScheduler
import com.sysnote8.simpleauction.application.usecase.AuctionUseCase
import com.sysnote8.simpleauction.application.usecase.BidUseCase
import com.sysnote8.simpleauction.di.DaggerPluginComponent
import com.sysnote8.simpleauction.di.PluginComponent
import com.sysnote8.simpleauction.infrastructure.persistence.DatabaseManager
import com.sysnote8.simpleauction.infrastructure.persistence.RecoveryManager
import com.sysnote8.simpleauction.presentation.command.AuctionCommand
import com.sysnote8.simpleauction.presentation.command.AuctionTabCompleter
import com.sysnote8.simpleauction.presentation.gui.GUIListener
import org.bukkit.plugin.java.JavaPlugin

/**
 * SimpleAuction メインプラグインクラス
 *
 * Paper 1.26+ 向け Yahoo!オークション風オークション + Skyblock AH風GUI
 */
class SimpleAuctionPlugin : JavaPlugin() {
    private lateinit var component: PluginComponent

    override fun onEnable() {
        // 1. 設定ファイルの保存
        saveDefaultConfig()
        if (getResource("messages.yml") != null) {
            saveResource("messages.yml", false)
        }

        // 2. Dagger DI コンテナ構築
        logger.info("Initializing dependency injection...")
        component =
            DaggerPluginComponent
                .builder()
                .plugin(this)
                .logger(logger)
                .build()

        // 3. データベース初期化
        try {
            val databaseManager = component.databaseManager()
            databaseManager.initialize()
        } catch (e: Exception) {
            logger.severe("Failed to initialize database: ${e.message}")
            server.pluginManager.disablePlugin(this)
            return
        }

        // 4. 起動時リカバリ
        try {
            val recoveryManager = component.recoveryManager()
            recoveryManager.recoverAll()
        } catch (e: Exception) {
            logger.warning("Recovery process encountered errors: ${e.message}")
        }

        // 5. スケジューラ開始
        val scheduler = component.auctionScheduler()
        scheduler.start()

        // 6. コマンド登録
        val command = component.auctionCommand()
        val tabCompleter = component.auctionTabCompleter()
        getCommand("ah")?.apply {
            setExecutor(command)
            setTabCompleter(tabCompleter)
        } ?: logger.warning("Command 'ah' not found in plugin.yml")

        // 7. イベントリスナー登録
        val guiListener = component.guiListener()
        server.pluginManager.registerEvents(guiListener, this)

        logger.info("SimpleAuction v${pluginMeta.version} enabled")
    }

    override fun onDisable() {
        // スケジューラ停止
        try {
            val scheduler = component.auctionScheduler()
            scheduler.stop()
        } catch (e: Exception) {
            logger.warning("Error stopping scheduler: ${e.message}")
        }

        // データベースシャットダウン
        try {
            val databaseManager = component.databaseManager()
            databaseManager.shutdown()
        } catch (e: Exception) {
            logger.warning("Error shutting down database: ${e.message}")
        }

        logger.info("SimpleAuction disabled")
    }
}
