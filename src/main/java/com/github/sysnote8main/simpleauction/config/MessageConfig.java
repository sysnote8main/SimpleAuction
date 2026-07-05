package com.github.sysnote8main.simpleauction.config;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.logging.Logger;

/**
 * messages.yml マッピング。
 *
 * 全てのメッセージは {@link #format(String, Object...)} からアクセスする。
 * カラーコード(&)は自動的に {@link ChatColor} に変換される。
 */
@Singleton
public class MessageConfig {

    private final Plugin plugin;
    private final Logger logger;
    private YamlConfiguration messages;
    private String prefix;

    @Inject
    public MessageConfig(Plugin plugin, Logger logger) {
        this.plugin = plugin;
        this.logger = logger;
        reload();
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        this.messages = YamlConfiguration.loadConfiguration(file);
        this.prefix = colorize(messages.getString("prefix", "&7[&6SimpleAuction&7]&r "));
    }

    /**
     * メッセージを prefix + カラーコード変換 付きで取得する。
     * {key} プレースホルダーは args で置換される。
     */
    public String format(String path, Object... args) {
        String msg = messages.getString(path);
        if (msg == null) {
            logger.warning("Missing message key: " + path);
            return prefix + "Missing message: " + path;
        }
        String result = colorize(msg);
        for (int i = 0; i < args.length; i += 2) {
            if (i + 1 < args.length) {
                String placeholder = "{" + args[i] + "}";
                String value = args[i + 1] != null ? args[i + 1].toString() : "";
                result = result.replace(placeholder, value);
            }
        }
        return prefix + result;
    }

    /**
     * プレフィックス無しでメッセージを取得する。
     */
    public String raw(String path) {
        String msg = messages.getString(path);
        if (msg == null) {
            logger.warning("Missing message key: " + path);
            return "Missing message: " + path;
        }
        return colorize(msg);
    }

    /**
     * & 記法のカラーコードを {@link ChatColor} に変換する。
     */
    private String colorize(String text) {
        if (text == null) return "";
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}
