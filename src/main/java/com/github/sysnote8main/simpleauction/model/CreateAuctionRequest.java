package com.github.sysnote8main.simpleauction.model;

import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * 出品作成リクエストの値オブジェクト。
 * GUIまたはコマンドから入力された出品情報を保持する。
 */
public class CreateAuctionRequest {

    private final ItemStack item;
    private final int amount;
    private final double startPrice;
    @Nullable private final Double buyNowPrice;
    private final long duration;

    private CreateAuctionRequest(Builder builder) {
        this.item = Objects.requireNonNull(builder.item, "item must not be null");
        this.amount = builder.amount;
        this.startPrice = builder.startPrice;
        this.buyNowPrice = builder.buyNowPrice;
        this.duration = builder.duration;
    }

    // ─── Getters ───

    public ItemStack getItem() { return item; }
    public int getAmount() { return amount; }
    public double getStartPrice() { return startPrice; }
    @Nullable public Double getBuyNowPrice() { return buyNowPrice; }
    public long getDuration() { return duration; }

    // ─── Builder ───

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private ItemStack item;
        private int amount = 1;
        private double startPrice;
        @Nullable private Double buyNowPrice;
        private long duration;

        private Builder() {}

        public Builder item(@NotNull ItemStack item) { this.item = item; return this; }
        public Builder amount(int amount) { this.amount = amount; return this; }
        public Builder startPrice(double startPrice) { this.startPrice = startPrice; return this; }
        public Builder buyNowPrice(@Nullable Double buyNowPrice) { this.buyNowPrice = buyNowPrice; return this; }
        public Builder duration(long duration) { this.duration = duration; return this; }

        public CreateAuctionRequest build() {
            return new CreateAuctionRequest(this);
        }
    }
}
