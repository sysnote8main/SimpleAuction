CREATE TABLE IF NOT EXISTS mail_items (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    player_uuid VARCHAR(36) NOT NULL,
    item_data TEXT NOT NULL,
    reason VARCHAR(32) NOT NULL,
    created_at BIGINT NOT NULL,
    claimed BOOLEAN NOT NULL DEFAULT 0,
    INDEX idx_player (player_uuid, claimed)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS return_items (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    player_uuid VARCHAR(36) NOT NULL,
    item_data TEXT NOT NULL,
    reason VARCHAR(32) NOT NULL,
    created_at BIGINT NOT NULL,
    claimed BOOLEAN NOT NULL DEFAULT 0,
    INDEX idx_player (player_uuid, claimed)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
