package com.sysnote8.simpleauction.infrastructure.util

/**
 * 時間フォーマットユーティリティ
 */
object TimeUtil {
    /**
     * 残り時間をフォーマットする ("2h 30m" / "残り3分")
     */
    fun formatRemainingTime(remainingMillis: Long): String {
        if (remainingMillis <= 0) return "終了"

        val totalSeconds = remainingMillis / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60

        return when {
            hours > 0 -> "${hours}h ${minutes}m"
            minutes > 0 -> "${minutes}m ${seconds}s"
            else -> "${seconds}s"
        }
    }

    /**
     * 残り時間を短い形式でフォーマットする
     */
    fun formatRemainingTimeShort(remainingMillis: Long): String {
        if (remainingMillis <= 0) return "終了"

        val totalSeconds = remainingMillis / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60

        return when {
            hours > 0 -> "${hours}時間${minutes}分"
            minutes > 0 -> "${minutes}分"
            else -> "まもなく"
        }
    }

    /**
     * 経過時間をフォーマットする
     */
    fun formatElapsedTime(elapsedMillis: Long): String {
        val totalSeconds = elapsedMillis / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60

        return when {
            hours > 0 -> "${hours}時間${minutes}分前"
            minutes > 0 -> "${minutes}分前"
            else -> "${seconds}秒前"
        }
    }
}
