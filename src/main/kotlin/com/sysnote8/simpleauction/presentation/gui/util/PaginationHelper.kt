package com.sysnote8.simpleauction.presentation.gui.util

/**
 * ページネーションヘルパー
 */
object PaginationHelper {
    fun calculateTotalPages(
        totalItems: Int,
        itemsPerPage: Int,
    ): Int = if (totalItems == 0) 1 else (totalItems + itemsPerPage - 1) / itemsPerPage

    fun <T> paginate(
        items: List<T>,
        page: Int,
        itemsPerPage: Int,
    ): List<T> {
        val startIndex = page * itemsPerPage
        val endIndex = minOf(startIndex + itemsPerPage, items.size)
        return if (startIndex >= items.size) emptyList() else items.subList(startIndex, endIndex)
    }
}
