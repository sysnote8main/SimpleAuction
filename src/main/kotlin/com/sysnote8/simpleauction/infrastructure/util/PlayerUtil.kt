package com.sysnote8.simpleauction.infrastructure.util

import org.bukkit.Bukkit
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player
import java.util.UUID

/**
 * プレイヤー関連ユーティリティ
 */
object PlayerUtil {
    /**
     * プレイヤー名からUUIDを取得する
     */
    fun getUuidFromName(name: String): UUID? = Bukkit.getOfflinePlayer(name).uniqueId

    /**
     * UUIDからプレイヤー名を取得する
     */
    fun getNameFromUuid(uuid: UUID): String? = Bukkit.getOfflinePlayer(uuid).name

    /**
     * オンラインプレイヤーを取得する
     */
    fun getOnlinePlayer(uuid: UUID): Player? = Bukkit.getPlayer(uuid)

    /**
     * プレイヤーがオンラインかどうか
     */
    fun isOnline(uuid: UUID): Boolean = Bukkit.getPlayer(uuid)?.isOnline == true

    /**
     * OfflinePlayerを取得する
     */
    fun getOfflinePlayer(uuid: UUID): OfflinePlayer = Bukkit.getOfflinePlayer(uuid)
}
