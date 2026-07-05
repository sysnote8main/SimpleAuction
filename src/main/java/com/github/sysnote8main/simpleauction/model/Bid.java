package com.github.sysnote8main.simpleauction.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * 入札エンティティ (Builderパターン)
 */
public class Bid {

    @Nullable private final Long id;         // DB auto-increment、insert前はnull
    private final UUID auctionId;
    private final UUID bidderUuid;
    private final double amount;
    private final boolean isAutoBid;
    @Nullable private final Double maxBid;   // 自動入札の場合のみ有効
    private final long createdAt;

    private Bid(Builder builder) {
        this.id = builder.id;
        this.auctionId = Objects.requireNonNull(builder.auctionId, "auctionId must not be null");
        this.bidderUuid = Objects.requireNonNull(builder.bidderUuid, "bidderUuid must not be null");
        this.amount = builder.amount;
        this.isAutoBid = builder.isAutoBid;
        this.maxBid = builder.maxBid;
        this.createdAt = builder.createdAt;
    }

    // ─── Getters ───

    public Optional<Long> getId() { return Optional.ofNullable(id); }
    public UUID getAuctionId() { return auctionId; }
    public UUID getBidderUuid() { return bidderUuid; }
    public double getAmount() { return amount; }
    public boolean isAutoBid() { return isAutoBid; }
    public Optional<Double> getMaxBid() { return Optional.ofNullable(maxBid); }
    public long getCreatedAt() { return createdAt; }

    // ─── Builder ───

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        @Nullable private Long id;
        private UUID auctionId;
        private UUID bidderUuid;
        private double amount;
        private boolean isAutoBid;
        @Nullable private Double maxBid;
        private long createdAt;

        private Builder() {}

        public Builder id(@Nullable Long id) { this.id = id; return this; }
        public Builder auctionId(@NotNull UUID auctionId) { this.auctionId = auctionId; return this; }
        public Builder bidderUuid(@NotNull UUID bidderUuid) { this.bidderUuid = bidderUuid; return this; }
        public Builder amount(double amount) { this.amount = amount; return this; }
        public Builder isAutoBid(boolean isAutoBid) { this.isAutoBid = isAutoBid; return this; }
        public Builder maxBid(@Nullable Double maxBid) { this.maxBid = maxBid; return this; }
        public Builder createdAt(long createdAt) { this.createdAt = createdAt; return this; }

        public Bid build() {
            return new Bid(this);
        }
    }
}
