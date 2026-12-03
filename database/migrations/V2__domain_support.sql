CREATE TABLE IF NOT EXISTS schema_migrations (
    version VARCHAR(32) NOT NULL,
    description VARCHAR(255) NOT NULL,
    applied_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (version)
) ENGINE = InnoDB;

ALTER TABLE users
    ADD COLUMN privacy_settings JSON NULL AFTER status,
    ADD COLUMN last_active_at DATETIME(3) NULL AFTER privacy_settings;

ALTER TABLE conversations
    ADD COLUMN created_by BIGINT UNSIGNED NULL AFTER title;

ALTER TABLE conversation_members
    CHANGE COLUMN member_role role VARCHAR(16) NOT NULL DEFAULT 'MEMBER',
    CHANGE COLUMN is_pinned pinned BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN left_at DATETIME(3) NULL AFTER joined_at;

ALTER TABLE messages
    ADD COLUMN recalled_at DATETIME(3) NULL AFTER status;

CREATE TABLE IF NOT EXISTS friendships (
    user_low_id BIGINT UNSIGNED NOT NULL,
    user_high_id BIGINT UNSIGNED NOT NULL,
    requested_by BIGINT UNSIGNED NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    blocked_by_user_id BIGINT UNSIGNED NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (user_low_id, user_high_id),
    KEY idx_friendships_requested_by (requested_by, status),
    KEY idx_friendships_blocked_by (blocked_by_user_id, status),
    CONSTRAINT chk_friendships_user_order CHECK (user_low_id < user_high_id)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS user_devices (
    user_id BIGINT UNSIGNED NOT NULL,
    device_id VARCHAR(128) NOT NULL,
    platform VARCHAR(24) NOT NULL,
    client_version VARCHAR(64) NULL,
    refresh_token_hash BINARY(32) NOT NULL,
    refresh_token_expires_at DATETIME(3) NOT NULL,
    last_active_at DATETIME(3) NULL,
    revoked_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (user_id, device_id),
    UNIQUE KEY uk_user_devices_refresh_hash (refresh_token_hash),
    KEY idx_user_devices_expiry (refresh_token_expires_at, revoked_at)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS device_push_tokens (
    push_token_hash BINARY(32) NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    device_id VARCHAR(128) NOT NULL,
    platform VARCHAR(24) NOT NULL,
    app_version VARCHAR(64) NULL,
    push_token_ciphertext VARBINARY(2048) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    last_registered_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (push_token_hash),
    KEY idx_device_push_tokens_user (user_id, device_id, is_active)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS media_objects (
    file_key VARCHAR(255) NOT NULL,
    owner_user_id BIGINT UNSIGNED NOT NULL,
    storage_provider VARCHAR(24) NOT NULL,
    object_key VARCHAR(512) NOT NULL,
    content_type VARCHAR(128) NOT NULL,
    size_bytes BIGINT UNSIGNED NOT NULL,
    width INT UNSIGNED NULL,
    height INT UNSIGNED NULL,
    duration_ms INT UNSIGNED NULL,
    scan_status VARCHAR(24) NOT NULL DEFAULT 'SCAN_PENDING',
    scan_completed_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (file_key),
    KEY idx_media_objects_owner (owner_user_id, created_at),
    KEY idx_media_objects_scan (scan_status, created_at)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS message_read_cursors (
    conv_id BIGINT UNSIGNED NOT NULL,
    msg_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    read_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (conv_id, msg_id, user_id),
    KEY idx_message_read_cursors_user (conv_id, user_id, read_at)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS message_edit_histories (
    msg_id BIGINT UNSIGNED NOT NULL,
    version INT UNSIGNED NOT NULL,
    editor_id BIGINT UNSIGNED NOT NULL,
    content JSON NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (msg_id, version),
    KEY idx_message_edit_histories_editor (editor_id, created_at)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS audit_events (
    audit_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    actor_user_id BIGINT UNSIGNED NULL,
    action VARCHAR(64) NOT NULL,
    target_type VARCHAR(32) NOT NULL,
    target_id VARCHAR(128) NULL,
    reason VARCHAR(512) NULL,
    metadata JSON NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (audit_id),
    KEY idx_audit_events_actor (actor_user_id, created_at),
    KEY idx_audit_events_target (target_type, target_id, created_at)
) ENGINE = InnoDB;

INSERT INTO schema_migrations (version, description)
VALUES ('V2', 'Add device, push, media, relationship and audit domain tables');
