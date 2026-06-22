CREATE TABLE users (
    id              UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    login           VARCHAR(100)    NOT NULL UNIQUE,
    full_name       VARCHAR(255)    NOT NULL,
    email           VARCHAR(255)    UNIQUE,
    password_hash   VARCHAR(255)    NOT NULL,
    role            VARCHAR(50)     NOT NULL DEFAULT 'AGRONOMIST',
    status          VARCHAR(50)     NOT NULL DEFAULT 'ACTIVE',
    failed_attempts INTEGER         NOT NULL DEFAULT 0,
    lock_until      TIMESTAMP,
    last_login_at   TIMESTAMP,
    created_at      TIMESTAMP       NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP       NOT NULL DEFAULT now(),

    CONSTRAINT chk_users_role   CHECK (role   IN ('AGRONOMIST', 'ADMIN')),
    CONSTRAINT chk_users_status CHECK (status IN ('ACTIVE', 'BLOCKED', 'DELETED'))
);

CREATE INDEX idx_users_login ON users (login);
