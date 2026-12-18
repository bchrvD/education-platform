CREATE TABLE users
(
    id            UUID PRIMARY KEY             DEFAULT pg_catalog.gen_random_uuid(),
    email         VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255)        NOT NULL,
    role          VARCHAR(16)         NOT NULL CHECK ( role in ('STUDENT', 'TEACHER', 'ADMIN')),
    display_name  VARCHAR(100)        NOT NULL,
    enabled       BOOLEAN             NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ         NOT NULL
);

CREATE TABLE refresh_sessions
(
    id         UUID PRIMARY KEY DEFAULT pg_catalog.gen_random_uuid(),
    user_id    UUID REFERENCES users (id) NOT NULL,
    token_hash VARCHAR(64) UNIQUE         NOT NULL,
    expires_at TIMESTAMPTZ                NOT NULL,
    revoked_at TIMESTAMPTZ
);

CREATE INDEX idx_refresh_sessions_user_id on refresh_sessions (user_id);
