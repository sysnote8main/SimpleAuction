package com.github.sysnote8main.simpleauction.util;

import org.jetbrains.annotations.NotNull;

/**
 * 残り時間のフォーマットユーティリティ。
 */
public final class TimeUtil {

    private TimeUtil() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * ミリ秒を人間が読める形式にフォーマットする。
     *
     * @param millis 経過/残り時間 (ミリ秒)
     * @return フォーマットされた文字列 (例: "2h 30m", "残り3分")
     */
    public static @NotNull String formatDuration(long millis) {
        if (millis <= 0) {
            return "0s";
        }

        long totalSeconds = millis / 1000;
        long days = totalSeconds / 86400;
        long hours = (totalSeconds % 86400) / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;

        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("d ");
        if (hours > 0) sb.append(hours).append("h ");
        if (minutes > 0) sb.append(minutes).append("m ");
        if (seconds > 0 && days == 0) sb.append(seconds).append("s");

        return sb.toString().trim();
    }

    /**
     * 残り時間を短縮形式でフォーマットする (GUI表示用)。
     *
     * @param millis 残り時間 (ミリ秒)
     * @return フォーマットされた文字列 (例: "2h", "30m", "残り3分")
     */
    public static @NotNull String formatRemaining(long millis) {
        if (millis <= 0) {
            return "終了";
        }

        long totalSeconds = millis / 1000;
        long days = totalSeconds / 86400;
        long hours = (totalSeconds % 86400) / 3600;
        long minutes = (totalSeconds % 3600) / 60;

        if (days > 0) return days + "d " + hours + "h";
        if (hours > 0) return hours + "h " + minutes + "m";
        if (minutes > 0) return minutes + "m";
        return "残り" + (totalSeconds) + "秒";
    }
}
