ALTER TABLE users
    ADD COLUMN account_role ENUM('USER', 'ADMIN') NOT NULL DEFAULT 'USER' AFTER status;

INSERT INTO schema_migrations (version, description)
VALUES ('V6', 'Add account roles for administrator access');
