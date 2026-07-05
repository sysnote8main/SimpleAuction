package com.github.sysnote8main.simpleauction.economy;

import com.github.sysnote8main.simpleauction.SimpleAuctionPlugin;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.logging.Logger;

/**
 * Vault API を使った {@link EconomyManager} の実装。
 *
 * Vaultが見つからない場合はプラグインを無効化する。
 */
@Singleton
public class VaultEconomyProvider implements EconomyManager {

    private final Economy economy;
    private final Logger logger;

    @Inject
    public VaultEconomyProvider(SimpleAuctionPlugin plugin, Logger logger) {
        this.logger = logger;
        RegisteredServiceProvider<Economy> rsp =
            plugin.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            logger.severe("Vault economy not found! Disabling plugin.");
            plugin.getServer().getPluginManager().disablePlugin(plugin);
            this.economy = null;
        } else {
            this.economy = rsp.getProvider();
            logger.info("Vault economy hooked: " + economy.getName());
        }
    }

    private void checkEconomy() {
        if (economy == null) {
            throw new IllegalStateException("Vault economy not available");
        }
    }

    @Override
    public boolean hasBalance(OfflinePlayer player, double amount) {
        checkEconomy();
        return economy.has(player, amount);
    }

    @Override
    public boolean withdraw(OfflinePlayer player, double amount) {
        checkEconomy();
        EconomyResponse resp = economy.withdrawPlayer(player, amount);
        return resp.transactionSuccess();
    }

    @Override
    public boolean deposit(OfflinePlayer player, double amount) {
        checkEconomy();
        EconomyResponse resp = economy.depositPlayer(player, amount);
        return resp.transactionSuccess();
    }

    @Override
    public double getBalance(OfflinePlayer player) {
        checkEconomy();
        return economy.getBalance(player);
    }

    @Override
    public String format(double amount) {
        checkEconomy();
        return economy.format(amount);
    }
}
