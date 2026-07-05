CREATE TABLE IF NOT EXISTS pending_actions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    auction_id VARCHAR(36) NOT NULL,
    action_type VARCHAR(16) NOT NULL,
    player_uuid VARCHAR(36) NOT NULL,
    amount DECIMAL(15,2) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    created_at BIGINT NOT NULL,
    completed_at BIGINT NULL,
    error_message TEXT NULL,
    INDEX idx_status (status),
    INDEX idx_auction (auction_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
