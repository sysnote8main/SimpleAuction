package com.github.sysnote8main.simpleauction.model;

public enum SortType {
    PRICE_ASC,
    PRICE_DESC,
    TIME_ASC,
    TIME_DESC;

    public SortType next() {
        return switch (this) {
            case PRICE_ASC -> PRICE_DESC;
            case PRICE_DESC -> TIME_ASC;
            case TIME_ASC -> TIME_DESC;
            case TIME_DESC -> PRICE_ASC;
        };
    }

    public String displayName() {
        return switch (this) {
            case PRICE_ASC -> "価格の低い順";
            case PRICE_DESC -> "価格の高い順";
            case TIME_ASC -> "残り時間の短い順";
            case TIME_DESC -> "残り時間の長い順";
        };
    }
}
