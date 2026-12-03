CREATE TABLE IF NOT EXISTS message_reactions (
    conv_id BIGINT UNSIGNED NOT NULL,
    msg_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    reaction_code VARCHAR(64) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (conv_id, msg_id, user_id, reaction_code),
    KEY idx_message_reactions_message (conv_id, msg_id)
) ENGINE = InnoDB;

INSERT IGNORE INTO schema_migrations (version, description)
VALUES ('V1', 'Create core messaging schema');

INSERT INTO schema_migrations (version, description)
VALUES ('V3', 'Add message reactions');
