CREATE TABLE IF NOT EXISTS user_account (
    user_id BIGINT UNSIGNED NOT NULL,
    account VARCHAR(64) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (user_id),
    UNIQUE KEY uk_user_account_account (account)
) ENGINE = InnoDB;

INSERT IGNORE INTO schema_migrations (version, description)
VALUES ('V5', 'Create authentication account credentials');
