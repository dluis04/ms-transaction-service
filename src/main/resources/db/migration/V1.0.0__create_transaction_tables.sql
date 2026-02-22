CREATE TABLE transactions (
    transaction_id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    transaction_type        VARCHAR(15)      NOT NULL,
    source_account_number   VARCHAR(20),
    destination_account_number VARCHAR(20),
    amount                  DOUBLE PRECISION NOT NULL,
    currency                VARCHAR(3)       NOT NULL DEFAULT 'USD',
    fee                     DOUBLE PRECISION NOT NULL DEFAULT 0,
    total_amount            DOUBLE PRECISION NOT NULL,
    status                  VARCHAR(15)      NOT NULL DEFAULT 'PENDING',
    description             VARCHAR(500),
    reference_number        VARCHAR(100),
    initiated_by            VARCHAR(255),
    deposit_method          VARCHAR(20),
    withdrawal_method       VARCHAR(20),
    reversal_reason         VARCHAR(500),
    reversal_notes          VARCHAR(1000),
    error_message           VARCHAR(500),
    original_transaction_id UUID,
    metadata                TEXT,
    created_at              TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at            TIMESTAMP,
    completed_at            TIMESTAMP,

    CONSTRAINT chk_transactions_type CHECK (
        transaction_type IN ('TRANSFER', 'DEPOSIT', 'WITHDRAWAL', 'PAYMENT', 'REFUND', 'FEE', 'ADJUSTMENT')
    ),
    CONSTRAINT chk_transactions_status CHECK (
        status IN ('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED', 'REVERSED', 'CANCELLED')
    ),
    CONSTRAINT chk_transactions_amount CHECK (amount > 0),
    CONSTRAINT chk_transactions_fee CHECK (fee >= 0)
);

CREATE INDEX idx_transactions_status ON transactions (status);
CREATE INDEX idx_transactions_type ON transactions (transaction_type);
CREATE INDEX idx_transactions_source_account ON transactions (source_account_number);
CREATE INDEX idx_transactions_destination_account ON transactions (destination_account_number);
CREATE INDEX idx_transactions_created_at ON transactions (created_at);
CREATE INDEX idx_transactions_reference_number ON transactions (reference_number);
CREATE INDEX idx_transactions_original_id ON transactions (original_transaction_id);
