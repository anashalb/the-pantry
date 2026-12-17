CREATE SCHEMA IF NOT EXISTS users;

-- email is stored lower-cased and trimmed; password_hash is a BCrypt hash, never the password
CREATE TABLE users.user_account (
    id            BIGSERIAL PRIMARY KEY,
    user_id       UUID         NOT NULL UNIQUE,
    email         VARCHAR(254) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);
