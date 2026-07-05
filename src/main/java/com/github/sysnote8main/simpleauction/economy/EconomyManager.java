package com.github.sysnote8main.simpleauction.economy;

import org.bukkit.OfflinePlayer;

/**
 * 経済操作のインターフェース。
 *
 * Vaultに依存せずテスト可能にするため抽象化する。
 * 実装は {@link VaultEconomyProvider}。
 */
public interface EconomyManager {

    /**
     * プレイヤーが指定額の残高を持っているか確認する。
     */
    boolean hasBalance(OfflinePlayer player, double amount);

    /**
     * プレイヤーから指定額を引き落とす。
     *
     * @return 成功したら true
     */
    boolean withdraw(OfflinePlayer player, double amount);

    /**
     * プレイヤーに指定額を入金する。
     *
     * @return 成功したら true
     */
    boolean deposit(OfflinePlayer player, double amount);

    /**
     * プレイヤーの現在残高を取得する。
     */
    double getBalance(OfflinePlayer player);

    /**
     * 金額をフォーマットして文字列にする。
     */
    String format(double amount);
}
