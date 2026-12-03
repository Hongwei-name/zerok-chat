CREATE DATABASE IF NOT EXISTS echo_chat
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE echo_chat;

CREATE TABLE IF NOT EXISTS users (
    user_id BIGINT UNSIGNED NOT NULL,
    username VARCHAR(64) NOT NULL,
    nickname VARCHAR(64) NOT NULL,
    avatar_url VARCHAR(512) NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (user_id),
    UNIQUE KEY uk_users_username (username)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS conversations (
    conv_id BIGINT UNSIGNED NOT NULL,
    conversation_type VARCHAR(16) NOT NULL,
    title VARCHAR(128) NULL,
    last_seq BIGINT UNSIGNED NOT NULL DEFAULT 0,
    last_msg_id BIGINT UNSIGNED NULL,
    last_msg_preview VARCHAR(500) NULL,
    last_msg_time DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (conv_id),
    KEY idx_conversations_last_msg_time (last_msg_time)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS conversation_members (
    conv_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    member_role VARCHAR(16) NOT NULL DEFAULT 'MEMBER',
    muted_until DATETIME(3) NULL,
    is_pinned BOOLEAN NOT NULL DEFAULT FALSE,
    last_read_seq BIGINT UNSIGNED NOT NULL DEFAULT 0,
    draft JSON NULL,
    draft_updated_at DATETIME(3) NULL,
    joined_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (conv_id, user_id),
    KEY idx_conversation_members_user (user_id, joined_at)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS messages (
    msg_id BIGINT UNSIGNED NOT NULL,
    conv_id BIGINT UNSIGNED NOT NULL,
    seq BIGINT UNSIGNED NOT NULL,
    sender_id BIGINT UNSIGNED NOT NULL,
    client_msg_id VARCHAR(128) NOT NULL,
    content_type VARCHAR(32) NOT NULL,
    content JSON NOT NULL,
    reply_to_msg_id BIGINT UNSIGNED NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'SENT',
    version INT UNSIGNED NOT NULL DEFAULT 1,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (msg_id),
    UNIQUE KEY uk_messages_conv_seq (conv_id, seq),
    UNIQUE KEY uk_messages_conv_sender_client (conv_id, sender_id, client_msg_id),
    KEY idx_messages_conv_created (conv_id, created_at)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS schema_migrations (
    version VARCHAR(32) NOT NULL,
    description VARCHAR(255) NOT NULL,
    applied_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (version)
) ENGINE = InnoDB;

INSERT INTO schema_migrations (version, description)
VALUES ('V1', 'Create core messaging schema');

-- Foreign keys are intentionally omitted so these tables can later be sharded by conv_id.
