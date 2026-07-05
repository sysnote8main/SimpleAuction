package com.github.sysnote8main.simpleauction.util;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * プレイヤー関連のユーティリティ。
 */
public final class PlayerUtil {

    private PlayerUtil() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * UUIDからオンラインプレイヤーを取得する。
     */
    public static @Nullable Player getOnlinePlayer(@NotNull UUID uuid) {
        return Bukkit.getPlayer(uuid);
    }

    /**
     * UUIDからオフラインプレイヤーを取得する。
     */
    public static @NotNull OfflinePlayer getOfflinePlayer(@NotNull UUID uuid) {
        return Bukkit.getOfflinePlayer(uuid);
    }

    /**
     * プレイヤーが現在オンラインか判定する。
     */
    public static boolean isOnline(@NotNull UUID uuid) {
        return Bukkit.getPlayer(uuid) != null;
    }

    /**
     * プレイヤー名からUUIDを解決する (オフラインでも可)。
     */
    public static @Nullable UUID lookupUuid(@NotNull String playerName) {
        Player player = Bukkit.getPlayerExact(playerName);
        if (player != null) {
            return player.getUniqueId();
        }
        // OfflinePlayer lookup
        @SuppressWarnings("deprecation")
        OfflinePlayer offline = Bukkit.getOfflinePlayerIfCached(playerName);
        return offline != null ? offline.getUniqueId() : null;
    }

    /**
     * UUIDからプレイヤー名を解決する (オフラインでも可)。
     */
    public static @NotNull String lookupName(@NotNull UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) {
            return player.getName();
        }
        @SuppressWarnings("deprecation")
        OfflinePlayer offline = Bukkit.getOfflinePlayer(uuid);
        String name = offline.getName();
        return name != null ? name : "Unknown";
    }
}
