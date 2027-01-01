-- ============================================================
-- Insurance Policy Management System
-- Database: PostgreSQL
-- Primary key strategy: UUID
--
-- Development database schema.
-- ============================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- ============================================================
-- 1. Customers
-- ============================================================

CREATE TABLE IF NOT EXISTS customers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE,
    phone VARCHAR(20),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_customers_email_not_blank
        CHECK (TRIM(email) <> '')
);

-- ============================================================
-- 2. Insurance Products
-- ============================================================

CREATE TABLE IF NOT EXISTS insurance_products (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_code VARCHAR(30) NOT NULL UNIQUE,
    product_name VARCHAR(150) NOT NULL,

    -- Configurable premium rate.
    -- Stored as a decimal fraction: 0.012500 = 1.25%.
    premium_rate NUMERIC(8, 6) NOT NULL,

    minimum_coverage_amount NUMERIC(14, 2) NOT NULL,
    maximum_coverage_amount NUMERIC(14, 2) NOT NULL,

    effective_from DATE NOT NULL,
    effective_to DATE,

    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_product_code_not_blank
        CHECK (TRIM(product_code) <> ''),

    CONSTRAINT chk_product_name_not_blank
        CHECK (TRIM(product_name) <> ''),

    CONSTRAINT chk_product_premium_rate
        CHECK (premium_rate > 0),

    CONSTRAINT chk_product_coverage_limits
        CHECK (
            minimum_coverage_amount > 0
            AND maximum_coverage_amount >= minimum_coverage_amount
        ),

    CONSTRAINT chk_product_effective_dates
        CHECK (
            effective_to IS NULL
            OR effective_to >= effective_from
        )
);

-- ------------------------------------------------------------
-- Add eligibility and pricing columns to an existing
-- development database.
--
-- These statements are safe to execute repeatedly.
-- ------------------------------------------------------------

ALTER TABLE insurance_products
    ADD COLUMN IF NOT EXISTS minimum_coverage_amount NUMERIC(14, 2);

ALTER TABLE insurance_products
    ADD COLUMN IF NOT EXISTS maximum_coverage_amount NUMERIC(14, 2);

ALTER TABLE insurance_products
    ADD COLUMN IF NOT EXISTS effective_from DATE;

ALTER TABLE insurance_products
    ADD COLUMN IF NOT EXISTS effective_to DATE;

ALTER TABLE insurance_products
    ADD COLUMN IF NOT EXISTS premium_rate NUMERIC(8, 6);

-- ------------------------------------------------------------
-- Backfill existing product records.
--
-- COALESCE preserves values that have already been configured.
-- The rates below are illustrative development values, not
-- actual insurance pricing.
-- ------------------------------------------------------------

UPDATE insurance_products
SET
    minimum_coverage_amount = COALESCE(
        minimum_coverage_amount,
        CASE product_code
            WHEN 'MOTOR-COMP' THEN 100000
            WHEN 'HEALTH-FAM' THEN 100000
            WHEN 'HOME-PROT' THEN 500000
        END
    ),

    maximum_coverage_amount = COALESCE(
        maximum_coverage_amount,
        CASE product_code
            WHEN 'MOTOR-COMP' THEN 10000000
            WHEN 'HEALTH-FAM' THEN 5000000
            WHEN 'HOME-PROT' THEN 20000000
        END
    ),

    effective_from = COALESCE(
        effective_from,
        DATE '2026-01-01'
    ),

    premium_rate = COALESCE(
        premium_rate,
        CASE product_code
            WHEN 'MOTOR-COMP' THEN 0.012500
            WHEN 'HEALTH-FAM' THEN 0.015000
            WHEN 'HOME-PROT' THEN 0.005000
        END
    )
WHERE
    minimum_coverage_amount IS NULL
    OR maximum_coverage_amount IS NULL
    OR effective_from IS NULL
    OR premium_rate IS NULL;

-- ------------------------------------------------------------
-- Eligibility and pricing fields must be populated.
-- Unknown product codes without configured values will cause
-- this migration to fail rather than receive invented rates.
-- ------------------------------------------------------------

ALTER TABLE insurance_products
    ALTER COLUMN minimum_coverage_amount SET NOT NULL;

ALTER TABLE insurance_products
    ALTER COLUMN maximum_coverage_amount SET NOT NULL;

ALTER TABLE insurance_products
    ALTER COLUMN effective_from SET NOT NULL;

ALTER TABLE insurance_products
    ALTER COLUMN premium_rate SET NOT NULL;


-- ============================================================
-- 3. Application Number Sequence
-- ============================================================

-- Global sequence for generating unique application numbers.
-- Sequence values are not reset annually.
-- Existing sequences are preserved.

CREATE SEQUENCE IF NOT EXISTS public.application_number_seq
    START WITH 1
    INCREMENT BY 1
    NO CYCLE;

-- ============================================================
-- 3A. Policy Number Sequence
-- ============================================================

-- Global sequence for generating unique policy numbers.
-- Sequence values are not reset annually.
-- Existing sequences are preserved.

CREATE SEQUENCE IF NOT EXISTS public.policy_number_seq
    START WITH 1
    INCREMENT BY 1
    NO CYCLE;
-- ============================================================
-- 4. Policy Applications
-- ============================================================

CREATE TABLE IF NOT EXISTS policy_applications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    application_number VARCHAR(40) NOT NULL UNIQUE,
    customer_id UUID NOT NULL,
    product_id UUID NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    requested_start_date DATE NOT NULL,
    requested_end_date DATE,
    requested_coverage_amount NUMERIC(14, 2),
    submitted_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_application_customer
        FOREIGN KEY (customer_id) REFERENCES customers(id),

    CONSTRAINT fk_application_product
        FOREIGN KEY (product_id) REFERENCES insurance_products(id),

    CONSTRAINT chk_application_status
        CHECK (status IN (
            'DRAFT',
            'SUBMITTED',
            'UNDER_REVIEW',
            'APPROVED',
            'REJECTED',
            'WITHDRAWN',
            'ISSUED'
        )),

    CONSTRAINT chk_application_dates
        CHECK (
            requested_end_date IS NULL
            OR requested_end_date >= requested_start_date
        ),

    CONSTRAINT chk_requested_coverage
        CHECK (
            requested_coverage_amount IS NULL
            OR requested_coverage_amount > 0
        )
);

-- ============================================================
-- 5. Issued Policies
-- ============================================================

CREATE TABLE IF NOT EXISTS policies (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    policy_number VARCHAR(40) NOT NULL UNIQUE,
    application_id UUID NOT NULL UNIQUE,
    customer_id UUID NOT NULL,
    product_id UUID NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    premium NUMERIC(12, 2) NOT NULL,
    coverage_amount NUMERIC(14, 2),
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_policy_application
        FOREIGN KEY (application_id) REFERENCES policy_applications(id),

    CONSTRAINT fk_policy_customer
        FOREIGN KEY (customer_id) REFERENCES customers(id),

    CONSTRAINT fk_policy_product
        FOREIGN KEY (product_id) REFERENCES insurance_products(id),

    CONSTRAINT chk_policy_status
        CHECK (status IN (
            'ACTIVE',
            'EXPIRED',
            'CANCELLED',
            'LAPSED'
        )),

    CONSTRAINT chk_policy_dates
        CHECK (end_date >= start_date),

    CONSTRAINT chk_policy_premium
        CHECK (premium >= 0),

    CONSTRAINT chk_policy_coverage
        CHECK (
            coverage_amount IS NULL
            OR coverage_amount > 0
        )
);

-- ============================================================
-- 6. Application Status History
-- ============================================================

CREATE TABLE IF NOT EXISTS application_status_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    application_id UUID NOT NULL,
    previous_status VARCHAR(30),
    new_status VARCHAR(30) NOT NULL,
    changed_by VARCHAR(100),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    remarks VARCHAR(1000),

    CONSTRAINT fk_status_history_application
        FOREIGN KEY (application_id) REFERENCES policy_applications(id),

    CONSTRAINT chk_history_new_status
        CHECK (new_status IN (
            'DRAFT',
            'SUBMITTED',
            'UNDER_REVIEW',
            'APPROVED',
            'REJECTED',
            'WITHDRAWN',
            'ISSUED'
        )),

    CONSTRAINT chk_history_previous_status
        CHECK (
            previous_status IS NULL
            OR previous_status IN (
                'DRAFT',
                'SUBMITTED',
                'UNDER_REVIEW',
                'APPROVED',
                'REJECTED',
                'WITHDRAWN',
                'ISSUED'
            )
        )
);

-- ============================================================
-- 7. Indexes
-- ============================================================

CREATE INDEX IF NOT EXISTS idx_applications_customer_id
    ON policy_applications(customer_id);

CREATE INDEX IF NOT EXISTS idx_applications_product_id
    ON policy_applications(product_id);

CREATE INDEX IF NOT EXISTS idx_applications_status
    ON policy_applications(status);

CREATE INDEX IF NOT EXISTS idx_policies_customer_id
    ON policies(customer_id);

CREATE INDEX IF NOT EXISTS idx_policies_product_id
    ON policies(product_id);

CREATE INDEX IF NOT EXISTS idx_status_history_application_id
    ON application_status_history(application_id);

CREATE INDEX IF NOT EXISTS idx_status_history_changed_at
    ON application_status_history(changed_at);

-- ============================================================
-- END OF SCHEMA
-- ============================================================