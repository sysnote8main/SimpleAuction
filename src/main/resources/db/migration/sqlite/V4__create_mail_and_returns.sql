CREATE TABLE IF NOT EXISTS mail_items (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    player_uuid VARCHAR(36) NOT NULL,
    item_data TEXT NOT NULL,
    reason VARCHAR(32) NOT NULL,
    created_at BIGINT NOT NULL,
    claimed BOOLEAN NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS return_items (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    player_uuid VARCHAR(36) NOT NULL,
    item_data TEXT NOT NULL,
    reason VARCHAR(32) NOT NULL,
    created_at BIGINT NOT NULL,
    claimed BOOLEAN NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_mail_player ON mail_items(player_uuid, claimed);
CREATE INDEX IF NOT EXISTS idx_return_player ON return_items(player_uuid, claimed);
