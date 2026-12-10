-- Insurance Policy Management System
-- Database: PostgreSQL
-- Primary key strategy: UUID
--
-- This script is intended for a development database.
-- gen_random_uuid() is provided by PostgreSQL (pgcrypto on older versions).

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- 1. Customers
CREATE TABLE IF NOT EXISTS customers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE,
    phone VARCHAR(20),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_customers_email_not_blank CHECK (TRIM(email) <> '')
);

-- 2. Insurance products
CREATE TABLE IF NOT EXISTS insurance_products (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_code VARCHAR(30) NOT NULL UNIQUE,
    product_name VARCHAR(150) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_product_code_not_blank CHECK (TRIM(product_code) <> ''),
    CONSTRAINT chk_product_name_not_blank CHECK (TRIM(product_name) <> '')
);

-- 3. Policy applications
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
            'DRAFT', 'SUBMITTED', 'UNDER_REVIEW',
            'APPROVED', 'REJECTED', 'WITHDRAWN', 'ISSUED'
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

-- 4. Issued policies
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
            'ACTIVE', 'EXPIRED', 'CANCELLED', 'LAPSED'
        )),
    CONSTRAINT chk_policy_dates
        CHECK (end_date >= start_date),
    CONSTRAINT chk_policy_premium
        CHECK (premium >= 0),
    CONSTRAINT chk_policy_coverage
        CHECK (coverage_amount IS NULL OR coverage_amount > 0)
);

-- 5. Application status history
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
            'DRAFT', 'SUBMITTED', 'UNDER_REVIEW',
            'APPROVED', 'REJECTED', 'WITHDRAWN', 'ISSUED'
        )),
    CONSTRAINT chk_history_previous_status
        CHECK (
            previous_status IS NULL
            OR previous_status IN (
                'DRAFT', 'SUBMITTED', 'UNDER_REVIEW',
                'APPROVED', 'REJECTED', 'WITHDRAWN', 'ISSUED'
            )
        )
);

-- Indexes for commonly used foreign-key and search columns.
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
