package com.github.sysnote8main.simpleauction.config;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.Plugin;

import java.util.List;

/**
 * config.yml マッピング。
 * reload対応。時間文字列パーサを内蔵。
 */
@Singleton
public class PluginConfig {

    private final Plugin plugin;
    private FileConfiguration config;

    @Inject
    public PluginConfig(Plugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        plugin.reloadConfig();
        this.config = plugin.getConfig();
    }

    // ─── Database ───

    public String getDatabaseType() {
        return config.getString("database.type", "sqlite");
    }

    public MySQLConfig getMySQLConfig() {
        return new MySQLConfig(
            config.getString("database.mysql.host", "localhost"),
            config.getInt("database.mysql.port", 3306),
            config.getString("database.mysql.database", "simpleauction"),
            config.getString("database.mysql.user", "root"),
            config.getString("database.mysql.password", "")
        );
    }

    // ─── Auction ───

    public int getMaxListingsPerPlayer() {
        return config.getInt("auction.max-listings-per-player", 10);
    }

    public long getDefaultDuration() {
        return parseDuration(config.getString("auction.default-duration", "24h"));
    }

    public List<Long> getDurations() {
        return config.getStringList("auction.durations").stream()
            .map(this::parseDuration)
            .toList();
    }

    public double getBidStep() {
        return config.getDouble("auction.bid-step", 100);
    }

    public long getExtensionTime() {
        return parseDuration(config.getString("auction.extension-time", "5m"));
    }

    public long getExtensionThreshold() {
        return parseDuration(config.getString("auction.extension-threshold", "5m"));
    }

    // ─── Fees ───

    public double getListingFee() {
        return config.getDouble("fees.listing-fee", 0);
    }

    public double getListingFeePercent() {
        return config.getDouble("fees.listing-fee-percent", 0);
    }

    public double getCommission() {
        return config.getDouble("fees.commission", 0.05);
    }

    public double getMinimumCommission() {
        return config.getDouble("fees.minimum-commission", 0);
    }

    public double getMaximumCommission() {
        return config.getDouble("fees.maximum-commission", 0);
    }

    // ─── GUI ───

    public int getGuiRows() {
        return config.getInt("gui.rows", 6);
    }

    public int getItemsPerPage() {
        return config.getInt("gui.items-per-page", 36);
    }

    // ─── Duration Parser ───

    public long parseDuration(String str) {
        if (str == null || str.isEmpty()) return 86400000L; // default 24h
        try {
            if (str.endsWith("d")) {
                return Long.parseLong(str.replace("d", "")) * 86400000L;
            }
            if (str.endsWith("h")) {
                return Long.parseLong(str.replace("h", "")) * 3600000L;
            }
            if (str.endsWith("m")) {
                return Long.parseLong(str.replace("m", "")) * 60000L;
            }
            if (str.endsWith("s")) {
                return Long.parseLong(str.replace("s", "")) * 1000L;
            }
            return Long.parseLong(str) * 1000L;
        } catch (NumberFormatException e) {
            plugin.getLogger().warning("Invalid duration format: " + str);
            return 86400000L;
        }
    }

    // ─── Value Objects ───

    public record MySQLConfig(String host, int port, String database, String user, String password) {}
}
