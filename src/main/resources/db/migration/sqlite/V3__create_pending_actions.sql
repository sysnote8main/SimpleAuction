CREATE TABLE IF NOT EXISTS pending_actions (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    auction_id VARCHAR(36) NOT NULL,
    action_type VARCHAR(16) NOT NULL,
    player_uuid VARCHAR(36) NOT NULL,
    amount DECIMAL(15,2) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    created_at BIGINT NOT NULL,
    completed_at BIGINT NULL,
    error_message TEXT NULL
);

CREATE INDEX IF NOT EXISTS idx_pending_status ON pending_actions(status);
CREATE INDEX IF NOT EXISTS idx_pending_auction ON pending_actions(auction_id);
