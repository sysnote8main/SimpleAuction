CREATE TABLE IF NOT EXISTS auctions (
    id VARCHAR(36) PRIMARY KEY,
    seller_uuid VARCHAR(36) NOT NULL,
    item_data TEXT NOT NULL,
    amount INT NOT NULL DEFAULT 1,
    start_price DECIMAL(15,2) NOT NULL,
    buy_now_price DECIMAL(15,2) NULL,
    current_bid DECIMAL(15,2) NULL,
    bidder_uuid VARCHAR(36) NULL,
    category VARCHAR(32) NOT NULL DEFAULT 'OTHER',
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    start_time BIGINT NOT NULL,
    end_time BIGINT NOT NULL,
    is_extended BOOLEAN NOT NULL DEFAULT 0,
    created_at BIGINT NOT NULL,
    updated_at BIGINT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_auctions_status ON auctions(status);
CREATE INDEX IF NOT EXISTS idx_auctions_end_time ON auctions(end_time);
CREATE INDEX IF NOT EXISTS idx_auctions_seller ON auctions(seller_uuid);
