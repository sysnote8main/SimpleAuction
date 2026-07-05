CREATE TABLE IF NOT EXISTS bids (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    auction_id VARCHAR(36) NOT NULL,
    bidder_uuid VARCHAR(36) NOT NULL,
    amount DECIMAL(15,2) NOT NULL,
    is_auto_bid BOOLEAN NOT NULL DEFAULT 0,
    max_bid DECIMAL(15,2) NULL,
    created_at BIGINT NOT NULL,
    INDEX idx_auction_id (auction_id),
    INDEX idx_bidder (bidder_uuid),
    FOREIGN KEY (auction_id) REFERENCES auctions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
