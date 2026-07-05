package com.github.sysnote8main.simpleauction.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * オークションエンティティ (Builderパターン)
 * 状態と時間の問合せメソッドを持つ。
 */
public class Auction {

    private final UUID id;
    private final UUID sellerUuid;
    private final String itemData;
    private final int amount;
    private final double startPrice;
    @Nullable private final Double buyNowPrice;
    @Nullable private final Double currentBid;
    @Nullable private final UUID bidderUuid;
    private final AuctionCategory category;
    private final AuctionStatus status;
    private final long startTime;
    private final long endTime;
    private final boolean isExtended;
    private final long createdAt;
    private final long updatedAt;

    private Auction(Builder builder) {
        this.id = Objects.requireNonNull(builder.id, "id must not be null");
        this.sellerUuid = Objects.requireNonNull(builder.sellerUuid, "sellerUuid must not be null");
        this.itemData = Objects.requireNonNull(builder.itemData, "itemData must not be null");
        this.amount = builder.amount;
        this.startPrice = builder.startPrice;
        this.buyNowPrice = builder.buyNowPrice;
        this.currentBid = builder.currentBid;
        this.bidderUuid = builder.bidderUuid;
        this.category = Objects.requireNonNullElse(builder.category, AuctionCategory.OTHER);
        this.status = Objects.requireNonNullElse(builder.status, AuctionStatus.ACTIVE);
        this.startTime = builder.startTime;
        this.endTime = builder.endTime;
        this.isExtended = builder.isExtended;
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
    }

    // ─── Getters ───

    public UUID getId() { return id; }
    public UUID getSellerUuid() { return sellerUuid; }
    public String getItemData() { return itemData; }
    public int getAmount() { return amount; }
    public double getStartPrice() { return startPrice; }
    public Optional<Double> getBuyNowPrice() { return Optional.ofNullable(buyNowPrice); }
    public Optional<Double> getCurrentBid() { return Optional.ofNullable(currentBid); }
    public Optional<UUID> getBidderUuid() { return Optional.ofNullable(bidderUuid); }
    public AuctionCategory getCategory() { return category; }
    public AuctionStatus getStatus() { return status; }
    public long getStartTime() { return startTime; }
    public long getEndTime() { return endTime; }
    public boolean isExtended() { return isExtended; }
    public long getCreatedAt() { return createdAt; }
    public long getUpdatedAt() { return updatedAt; }

    // ─── Query methods ───

    /**
     * 現在の価格を返す。入札があれば currentBid、なければ startPrice。
     */
    public double getCurrentPrice() {
        return currentBid != null ? currentBid : startPrice;
    }

    /**
     * 残り時間をミリ秒で返す。既に終了していれば 0。
     */
    public long getRemainingTime(long now) {
        return Math.max(0, endTime - now);
    }

    /**
     * 自動延長が必要か判定する。
     */
    public boolean needsExtension(long thresholdMillis, long now) {
        if (status != AuctionStatus.ACTIVE) return false;
        return (endTime - now) <= thresholdMillis;
    }

    /**
     * 即決が利用可能か (即決価格あり & ACTIVE状態)。
     */
    public boolean isBuyNowAvailable() {
        return buyNowPrice != null && status == AuctionStatus.ACTIVE;
    }

    /**
     * 入札があるか。
     */
    public boolean hasBids() {
        return bidderUuid != null;
    }

    /**
     * 即決価格を持つか。
     */
    public boolean hasBuyNow() {
        return buyNowPrice != null;
    }

    // ─── Builder ───

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private UUID id;
        private UUID sellerUuid;
        private String itemData;
        private int amount = 1;
        private double startPrice;
        @Nullable private Double buyNowPrice;
        @Nullable private Double currentBid;
        @Nullable private UUID bidderUuid;
        private AuctionCategory category = AuctionCategory.OTHER;
        private AuctionStatus status = AuctionStatus.ACTIVE;
        private long startTime;
        private long endTime;
        private boolean isExtended;
        private long createdAt;
        private long updatedAt;

        private Builder() {}

        public Builder id(@NotNull UUID id) { this.id = id; return this; }
        public Builder sellerUuid(@NotNull UUID sellerUuid) { this.sellerUuid = sellerUuid; return this; }
        public Builder itemData(@NotNull String itemData) { this.itemData = itemData; return this; }
        public Builder amount(int amount) { this.amount = amount; return this; }
        public Builder startPrice(double startPrice) { this.startPrice = startPrice; return this; }
        public Builder buyNowPrice(@Nullable Double buyNowPrice) { this.buyNowPrice = buyNowPrice; return this; }
        public Builder currentBid(@Nullable Double currentBid) { this.currentBid = currentBid; return this; }
        public Builder bidderUuid(@Nullable UUID bidderUuid) { this.bidderUuid = bidderUuid; return this; }
        public Builder category(@NotNull AuctionCategory category) { this.category = category; return this; }
        public Builder status(@NotNull AuctionStatus status) { this.status = status; return this; }
        public Builder startTime(long startTime) { this.startTime = startTime; return this; }
        public Builder endTime(long endTime) { this.endTime = endTime; return this; }
        public Builder isExtended(boolean isExtended) { this.isExtended = isExtended; return this; }
        public Builder createdAt(long createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(long updatedAt) { this.updatedAt = updatedAt; return this; }

        public Auction build() {
            return new Auction(this);
        }
    }
}
