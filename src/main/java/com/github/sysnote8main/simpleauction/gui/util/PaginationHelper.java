package com.github.sysnote8main.simpleauction.gui.util;

/**
 * ページネーション共通計算ユーティリティ。
 */
public final class PaginationHelper {

    private PaginationHelper() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * 総ページ数を計算する。
     */
    public static int getTotalPages(int totalItems, int itemsPerPage) {
        if (totalItems <= 0) return 1;
        return (int) Math.ceil((double) totalItems / itemsPerPage);
    }

    /**
     * 指定ページが有効かチェックする。
     */
    public static boolean isValidPage(int page, int totalPages) {
        return page >= 0 && page < totalPages;
    }

    /**
     * 前のページが存在するかチェックする。
     */
    public static boolean hasPrevious(int page) {
        return page > 0;
    }

    /**
     * 次のページが存在するかチェックする。
     */
    public static boolean hasNext(int page, int totalPages) {
        return page < totalPages - 1;
    }

    /**
     * 現在のデータ範囲を計算する。
     */
    public static Range getRange(int page, int itemsPerPage, int totalItems) {
        int start = page * itemsPerPage;
        int end = Math.min(start + itemsPerPage, totalItems);
        return new Range(start, end);
    }

    public record Range(int start, int end) {
        public int count() {
            return end - start;
        }
    }
}
