package com.sysnote8.simpleauction.domain.valueobject

/**
 * ソート種別
 */
enum class SortType {
    PRICE_ASC,
    PRICE_DESC,
    TIME_ASC,
    TIME_DESC,
    ;

    fun next(): SortType =
        when (this) {
            PRICE_ASC -> PRICE_DESC
            PRICE_DESC -> TIME_ASC
            TIME_ASC -> TIME_DESC
            TIME_DESC -> PRICE_ASC
        }

    fun displayName(): String =
        when (this) {
            PRICE_ASC -> "価格の低い順"
            PRICE_DESC -> "価格の高い順"
            TIME_ASC -> "残り時間の短い順"
            TIME_DESC -> "残り時間の長い順"
        }
}
