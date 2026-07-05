CREATE TABLE IF NOT EXISTS bids (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    auction_id VARCHAR(36) NOT NULL REFERENCES auctions(id),
    bidder_uuid VARCHAR(36) NOT NULL,
    amount DECIMAL(15,2) NOT NULL,
    is_auto_bid BOOLEAN NOT NULL DEFAULT 0,
    max_bid DECIMAL(15,2) NULL,
    created_at BIGINT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_bids_auction_id ON bids(auction_id);
CREATE INDEX IF NOT EXISTS idx_bids_bidder ON bids(bidder_uuid);
