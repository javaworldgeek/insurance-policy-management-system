BEGIN;

-- =========================================================
-- DAY 15: POLICY TRANSACTION FOUNDATION
-- =========================================================

-- 1. POLICY PERIODS
-- One policy can have multiple coverage periods.

CREATE TABLE IF NOT EXISTS policy_periods (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    policy_id UUID NOT NULL,
    term_number INTEGER NOT NULL,

    start_date DATE NOT NULL,
    end_date DATE NOT NULL,

    premium NUMERIC(12,2) NOT NULL,
    coverage_amount NUMERIC(14,2),

    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',

    issued_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_policy_period_policy
        FOREIGN KEY (policy_id)
        REFERENCES policies(id),

    CONSTRAINT uk_policy_period_term
        UNIQUE (policy_id, term_number),

    CONSTRAINT chk_policy_period_term
        CHECK (term_number > 0),

    CONSTRAINT chk_policy_period_dates
        CHECK (end_date >= start_date),

    CONSTRAINT chk_policy_period_premium
        CHECK (premium >= 0),

    CONSTRAINT chk_policy_period_coverage
        CHECK (coverage_amount IS NULL OR coverage_amount > 0),

    CONSTRAINT chk_policy_period_status
        CHECK (status IN ('ACTIVE', 'EXPIRED', 'CANCELLED', 'LAPSED'))
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_policy_one_active_period
    ON policy_periods(policy_id)
    WHERE status = 'ACTIVE';


-- 2. POLICY TRANSACTIONS
-- Permanent record of policy business transactions.

CREATE TABLE IF NOT EXISTS policy_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    transaction_number VARCHAR(50) NOT NULL UNIQUE,

    policy_id UUID NOT NULL,
    source_period_id UUID NOT NULL,
    resulting_period_id UUID,

    transaction_type VARCHAR(30) NOT NULL,
    transaction_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',

    effective_date DATE NOT NULL,
    transaction_date DATE NOT NULL DEFAULT CURRENT_DATE,

    reason TEXT,
    created_by VARCHAR(100) NOT NULL DEFAULT 'SYSTEM',

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    original_transaction_id UUID,

    CONSTRAINT fk_policy_transaction_policy
        FOREIGN KEY (policy_id)
        REFERENCES policies(id),

    CONSTRAINT fk_policy_transaction_source_period
        FOREIGN KEY (source_period_id)
        REFERENCES policy_periods(id),

    CONSTRAINT fk_policy_transaction_result_period
        FOREIGN KEY (resulting_period_id)
        REFERENCES policy_periods(id),

    CONSTRAINT fk_policy_transaction_original
        FOREIGN KEY (original_transaction_id)
        REFERENCES policy_transactions(id),

    CONSTRAINT chk_policy_transaction_type
        CHECK (
            transaction_type IN (
                'MTA',
                'RENEWAL',
                'CANCELLATION',
                'REINSTATEMENT',
                'OOS'
            )
        ),

    CONSTRAINT chk_policy_transaction_status
        CHECK (
            transaction_status IN (
                'PENDING',
                'COMPLETED',
                'REJECTED'
            )
        )
);

CREATE INDEX IF NOT EXISTS idx_policy_transaction_policy
    ON policy_transactions(policy_id);

CREATE INDEX IF NOT EXISTS idx_policy_transaction_source_period
    ON policy_transactions(source_period_id);

CREATE INDEX IF NOT EXISTS idx_policy_transaction_effective_date
    ON policy_transactions(effective_date);


-- 3. POLICY VERSIONS
-- Immutable snapshots of policy-period state.

CREATE TABLE IF NOT EXISTS policy_versions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    policy_period_id UUID NOT NULL,
    transaction_id UUID,

    version_number INTEGER NOT NULL,
    snapshot_type VARCHAR(20) NOT NULL,

    policy_snapshot JSONB NOT NULL,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_policy_version_period
        FOREIGN KEY (policy_period_id)
        REFERENCES policy_periods(id),

    CONSTRAINT fk_policy_version_transaction
        FOREIGN KEY (transaction_id)
        REFERENCES policy_transactions(id),

    CONSTRAINT uk_policy_version_number
        UNIQUE (policy_period_id, version_number),

    CONSTRAINT chk_policy_version_number
        CHECK (version_number > 0),

    CONSTRAINT chk_policy_snapshot_type
        CHECK (
            snapshot_type IN ('INITIAL', 'BEFORE', 'AFTER')
        )
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_policy_transaction_snapshot
    ON policy_versions(
        transaction_id,
        policy_period_id,
        snapshot_type
    )
    WHERE transaction_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_policy_version_period
    ON policy_versions(policy_period_id);


-- =========================================================
-- 4. MIGRATE EXISTING POLICIES INTO TERM 1
-- =========================================================

INSERT INTO policy_periods (
    policy_id,
    term_number,
    start_date,
    end_date,
    premium,
    coverage_amount,
    status,
    issued_at,
    created_at,
    updated_at
)
SELECT
    p.id,
    1,
    p.start_date,
    p.end_date,
    p.premium,
    p.coverage_amount,
    p.status,
    p.issued_at,
    p.created_at,
    p.updated_at
FROM policies p
WHERE NOT EXISTS (
    SELECT 1
    FROM policy_periods pp
    WHERE pp.policy_id = p.id
      AND pp.term_number = 1
);


-- =========================================================
-- 5. CREATE INITIAL POLICY VERSION SNAPSHOTS
-- =========================================================

INSERT INTO policy_versions (
    policy_period_id,
    transaction_id,
    version_number,
    snapshot_type,
    policy_snapshot
)
SELECT
    pp.id,
    NULL,
    1,
    'INITIAL',
    jsonb_build_object(
        'policyId', p.id,
        'policyNumber', p.policy_number,
        'termNumber', pp.term_number,
        'startDate', pp.start_date,
        'endDate', pp.end_date,
        'premium', pp.premium,
        'coverageAmount', pp.coverage_amount,
        'status', pp.status,
        'issuedAt', pp.issued_at
    )
FROM policy_periods pp
JOIN policies p ON p.id = pp.policy_id
WHERE NOT EXISTS (
    SELECT 1
    FROM policy_versions pv
    WHERE pv.policy_period_id = pp.id
      AND pv.version_number = 1
);


COMMIT;