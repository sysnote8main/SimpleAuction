package com.github.sysnote8main.simpleauction.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Vault操作のジャーナルエントリ (Builderパターン)
 *
 * DBトランザクション内で記録され、起動時リカバリで再実行される。
 * status: PENDING → COMPLETED または FAILED
 */
public class PendingAction {

    @Nullable private final Long id;
    private final UUID auctionId;
    private final ActionType actionType;
    private final UUID playerUuid;
    private final double amount;
    private final String status;        // PENDING, COMPLETED, FAILED
    private final long createdAt;
    @Nullable private final Long completedAt;
    @Nullable private final String errorMessage;

    private PendingAction(Builder builder) {
        this.id = builder.id;
        this.auctionId = Objects.requireNonNull(builder.auctionId, "auctionId must not be null");
        this.actionType = Objects.requireNonNull(builder.actionType, "actionType must not be null");
        this.playerUuid = Objects.requireNonNull(builder.playerUuid, "playerUuid must not be null");
        this.amount = builder.amount;
        this.status = Objects.requireNonNullElse(builder.status, "PENDING");
        this.createdAt = builder.createdAt;
        this.completedAt = builder.completedAt;
        this.errorMessage = builder.errorMessage;
    }

    // ─── ActionType ───

    public enum ActionType {
        WITHDRAW,
        DEPOSIT,
        REFUND
    }

    // ─── Factory methods ───

    public static PendingAction withdraw(UUID auctionId, UUID playerUuid, double amount) {
        return builder()
            .auctionId(auctionId)
            .actionType(ActionType.WITHDRAW)
            .playerUuid(playerUuid)
            .amount(amount)
            .createdAt(System.currentTimeMillis())
            .build();
    }

    public static PendingAction deposit(UUID auctionId, UUID playerUuid, double amount) {
        return builder()
            .auctionId(auctionId)
            .actionType(ActionType.DEPOSIT)
            .playerUuid(playerUuid)
            .amount(amount)
            .createdAt(System.currentTimeMillis())
            .build();
    }

    public static PendingAction refund(UUID auctionId, UUID playerUuid, double amount) {
        return builder()
            .auctionId(auctionId)
            .actionType(ActionType.REFUND)
            .playerUuid(playerUuid)
            .amount(amount)
            .createdAt(System.currentTimeMillis())
            .build();
    }

    // ─── Getters ───

    public Optional<Long> getId() { return Optional.ofNullable(id); }
    public UUID getAuctionId() { return auctionId; }
    public ActionType getActionType() { return actionType; }
    public UUID getPlayerUuid() { return playerUuid; }
    public double getAmount() { return amount; }
    public String getStatus() { return status; }
    public long getCreatedAt() { return createdAt; }
    public Optional<Long> getCompletedAt() { return Optional.ofNullable(completedAt); }
    public Optional<String> getErrorMessage() { return Optional.ofNullable(errorMessage); }

    // ─── Builder ───

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        @Nullable private Long id;
        private UUID auctionId;
        private ActionType actionType;
        private UUID playerUuid;
        private double amount;
        private String status = "PENDING";
        private long createdAt;
        @Nullable private Long completedAt;
        @Nullable private String errorMessage;

        private Builder() {}

        public Builder id(@Nullable Long id) { this.id = id; return this; }
        public Builder auctionId(@NotNull UUID auctionId) { this.auctionId = auctionId; return this; }
        public Builder actionType(@NotNull ActionType actionType) { this.actionType = actionType; return this; }
        public Builder playerUuid(@NotNull UUID playerUuid) { this.playerUuid = playerUuid; return this; }
        public Builder amount(double amount) { this.amount = amount; return this; }
        public Builder status(@NotNull String status) { this.status = status; return this; }
        public Builder createdAt(long createdAt) { this.createdAt = createdAt; return this; }
        public Builder completedAt(@Nullable Long completedAt) { this.completedAt = completedAt; return this; }
        public Builder errorMessage(@Nullable String errorMessage) { this.errorMessage = errorMessage; return this; }

        public PendingAction build() {
            return new PendingAction(this);
        }
    }
}
