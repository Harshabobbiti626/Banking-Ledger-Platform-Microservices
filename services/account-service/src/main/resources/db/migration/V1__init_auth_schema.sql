-- Flyway Migration: V1__init_auth_schema.sql
-- User and Authentication Management Schema

CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    email VARCHAR(128) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(32) NOT NULL DEFAULT 'ROLE_CUSTOMER',
    full_name VARCHAR(128) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_users_username ON users(username);
CREATE INDEX IF NOT EXISTS idx_users_email ON users(email);

-- Seed Initial Users (Password: "password123", BCrypt hashed: $2a$10$w09u7C2Q19hB3tV4T1aZ0.0gLwL8rG.zC9v5M4zN3B7C2Q19hB3tV)
-- BCrypt for password123: $2a$10$w6z9V31xWj6B9HlE2rD1zOF9.Vw9yqN2T6wz7F8rK3M9J4hT8L0.S
INSERT INTO users (id, username, email, password_hash, role, full_name, created_at, updated_at)
VALUES (
    'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
    'alice',
    'alice@prismledger.com',
    '$2a$10$w6z9V31xWj6B9HlE2rD1zOF9.Vw9yqN2T6wz7F8rK3M9J4hT8L0.S',
    'ROLE_CUSTOMER',
    'Alice Henderson',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
) ON CONFLICT (id) DO NOTHING;

INSERT INTO users (id, username, email, password_hash, role, full_name, created_at, updated_at)
VALUES (
    'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
    'bob',
    'bob@prismledger.com',
    '$2a$10$w6z9V31xWj6B9HlE2rD1zOF9.Vw9yqN2T6wz7F8rK3M9J4hT8L0.S',
    'ROLE_CUSTOMER',
    'Bob Martinez',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
) ON CONFLICT (id) DO NOTHING;

INSERT INTO users (id, username, email, password_hash, role, full_name, created_at, updated_at)
VALUES (
    'cccccccc-cccc-cccc-cccc-cccccccccccc',
    'auditor',
    'auditor@prismledger.com',
    '$2a$10$w6z9V31xWj6B9HlE2rD1zOF9.Vw9yqN2T6wz7F8rK3M9J4hT8L0.S',
    'ROLE_AUDITOR',
    'Lead Auditor Vance',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
) ON CONFLICT (id) DO NOTHING;
