-- Flyway Migration: V1__init_ledger_schema.sql
-- Enterprise High-Throughput Double-Entry Ledger Schema

CREATE TABLE IF NOT EXISTS accounts (
    id UUID PRIMARY KEY,
    account_number VARCHAR(34) NOT NULL UNIQUE,
    user_id UUID NOT NULL,
    type VARCHAR(32) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    balance NUMERIC(19, 4) NOT NULL DEFAULT 0.0000,
    reserved_balance NUMERIC(19, 4) NOT NULL DEFAULT 0.0000,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_positive_available_balance CHECK (balance - reserved_balance >= 0)
);

CREATE TABLE IF NOT EXISTS transfers (
    id UUID PRIMARY KEY,
    idempotency_key VARCHAR(128) NOT NULL UNIQUE,
    source_account_id UUID NOT NULL REFERENCES accounts(id),
    destination_account_id UUID NOT NULL REFERENCES accounts(id),
    amount NUMERIC(19, 4) NOT NULL CHECK (amount > 0),
    currency VARCHAR(3) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'INITIATED',
    failure_reason TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS journal_entries (
    id UUID PRIMARY KEY,
    transfer_id UUID NOT NULL REFERENCES transfers(id),
    description VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS ledger_entries (
    id UUID PRIMARY KEY,
    journal_entry_id UUID NOT NULL REFERENCES journal_entries(id),
    account_id UUID NOT NULL REFERENCES accounts(id),
    direction VARCHAR(16) NOT NULL,
    amount NUMERIC(19, 4) NOT NULL CHECK (amount > 0),
    running_hash VARCHAR(64) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS outbox_events (
    id UUID PRIMARY KEY,
    aggregate_type VARCHAR(64) NOT NULL,
    aggregate_id VARCHAR(64) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    payload TEXT NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    retry_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMP WITH TIME ZONE
);

CREATE TABLE IF NOT EXISTS idempotency_records (
    idempotency_key VARCHAR(128) PRIMARY KEY,
    request_hash VARCHAR(64) NOT NULL,
    response_body TEXT,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- High-performance indexes
CREATE INDEX IF NOT EXISTS idx_accounts_user ON accounts(user_id);
CREATE INDEX IF NOT EXISTS idx_transfers_idempotency ON transfers(idempotency_key);
CREATE INDEX IF NOT EXISTS idx_ledger_entries_account ON ledger_entries(account_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_ledger_entries_journal ON ledger_entries(journal_entry_id);
CREATE INDEX IF NOT EXISTS idx_outbox_pending ON outbox_events(status, created_at);

-- Seed System & Demo Accounts
-- Account 1: Central Reserve Asset Account
INSERT INTO accounts (id, account_number, user_id, type, currency, balance, reserved_balance, version, created_at, updated_at)
VALUES ('00000000-0000-0000-0000-000000000001', 'ACT-VAULT-RESERVE-001', '00000000-0000-0000-0000-000000000000', 'ASSET', 'USD', 1000000.0000, 0.0000, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (id) DO NOTHING;

-- Account 2: Alice Checking Account (Liability)
INSERT INTO accounts (id, account_number, user_id, type, currency, balance, reserved_balance, version, created_at, updated_at)
VALUES ('11111111-1111-1111-1111-111111111111', 'ACT-ALICE-CHK-1001', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'LIABILITY', 'USD', 15000.0000, 0.0000, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (id) DO NOTHING;

-- Account 3: Bob Savings Account (Liability)
INSERT INTO accounts (id, account_number, user_id, type, currency, balance, reserved_balance, version, created_at, updated_at)
VALUES ('22222222-2222-2222-2222-222222222222', 'ACT-BOB-SAV-2002', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'LIABILITY', 'USD', 5000.0000, 0.0000, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (id) DO NOTHING;

-- Account 4: Treasury Clearing Account (Liability)
INSERT INTO accounts (id, account_number, user_id, type, currency, balance, reserved_balance, version, created_at, updated_at)
VALUES ('33333333-3333-3333-3333-333333333333', 'ACT-TREASURY-CLEARING-3003', '00000000-0000-0000-0000-000000000000', 'LIABILITY', 'USD', 980000.0000, 0.0000, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (id) DO NOTHING;
