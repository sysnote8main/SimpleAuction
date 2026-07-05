package com.github.sysnote8main.simpleauction.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * 出品者への返品キューエントリ (Builderパターン)
 *
 * 入札なし完了 / キャンセル / クラッシュリカバリ時に使用。
 */
public class ReturnItem {

    @Nullable private final Long id;
    private final UUID playerUuid;
    private final String itemData;
    private final String reason;     // NO_BID, CANCELLED, CRASH_RECOVERY
    private final long createdAt;
    private final boolean claimed;

    private ReturnItem(Builder builder) {
        this.id = builder.id;
        this.playerUuid = Objects.requireNonNull(builder.playerUuid, "playerUuid must not be null");
        this.itemData = Objects.requireNonNull(builder.itemData, "itemData must not be null");
        this.reason = Objects.requireNonNull(builder.reason, "reason must not be null");
        this.createdAt = builder.createdAt;
        this.claimed = builder.claimed;
    }

    // ─── Getters ───

    public Optional<Long> getId() { return Optional.ofNullable(id); }
    public UUID getPlayerUuid() { return playerUuid; }
    public String getItemData() { return itemData; }
    public String getReason() { return reason; }
    public long getCreatedAt() { return createdAt; }
    public boolean isClaimed() { return claimed; }

    // ─── Builder ───

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        @Nullable private Long id;
        private UUID playerUuid;
        private String itemData;
        private String reason;
        private long createdAt;
        private boolean claimed;

        private Builder() {}

        public Builder id(@Nullable Long id) { this.id = id; return this; }
        public Builder playerUuid(@NotNull UUID playerUuid) { this.playerUuid = playerUuid; return this; }
        public Builder itemData(@NotNull String itemData) { this.itemData = itemData; return this; }
        public Builder reason(@NotNull String reason) { this.reason = reason; return this; }
        public Builder createdAt(long createdAt) { this.createdAt = createdAt; return this; }
        public Builder claimed(boolean claimed) { this.claimed = claimed; return this; }

        public ReturnItem build() {
            return new ReturnItem(this);
        }
    }
}
