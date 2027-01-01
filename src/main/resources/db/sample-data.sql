-- Insurance Policy Management System
-- Sample development data for PostgreSQL
--
-- Run this AFTER schema.sql, against insurance_db.
-- This script uses fixed UUIDs so foreign-key relationships are easy to follow.
-- Run once on a clean development database. If you have already inserted records
-- with these sample email addresses/product codes/numbers, remove those records
-- or use a fresh development database before running this script.

BEGIN;

-- 1. Customers
INSERT INTO customers (
    id, first_name, last_name, email, phone
) VALUES
    ('10000000-0000-0000-0000-000000000001', 'Aarav', 'Sharma', 'aarav.sharma@example.com', '9876500001'),
    ('10000000-0000-0000-0000-000000000002', 'Priya', 'Raman', 'priya.raman@example.com', '9876500002'),
    ('10000000-0000-0000-0000-000000000003', 'Rahul', 'Menon', 'rahul.menon@example.com', '9876500003');

-- 2. Insurance products
--
-- Illustrative development premium rates:
-- MOTOR-COMP : 1.25%
-- HEALTH-FAM : 1.50%
-- HOME-PROT  : 0.50%
--
-- These values are examples for the project, not real insurance rates.

INSERT INTO insurance_products (
    id,
    product_code,
    product_name,
    premium_rate,
    minimum_coverage_amount,
    maximum_coverage_amount,
    effective_from,
    effective_to,
    active
) VALUES
    (
        '20000000-0000-0000-0000-000000000001',
        'MOTOR-COMP',
        'Comprehensive Motor Insurance',
        0.012500,
        100000.00,
        10000000.00,
        DATE '2026-01-01',
        NULL,
        TRUE
    ),
    (
        '20000000-0000-0000-0000-000000000002',
        'HEALTH-FAM',
        'Family Health Insurance',
        0.015000,
        100000.00,
        5000000.00,
        DATE '2026-01-01',
        NULL,
        TRUE
    ),
    (
        '20000000-0000-0000-0000-000000000003',
        'HOME-PROT',
        'Home Protection Insurance',
        0.005000,
        500000.00,
        20000000.00,
        DATE '2026-01-01',
        NULL,
        TRUE
    );

-- 3. Policy applications
INSERT INTO policy_applications (
    id, application_number, customer_id, product_id, status,
    requested_start_date, requested_end_date, requested_coverage_amount, submitted_at
) VALUES
    (
        '30000000-0000-0000-0000-000000000001',
        'APP-2026-000001',
        '10000000-0000-0000-0000-000000000001',
        '20000000-0000-0000-0000-000000000001',
        'ISSUED', DATE '2027-01-01', DATE '2027-12-31', 1000000.00,
        TIMESTAMP '2026-12-01 10:00:00'
    ),
    (
        '30000000-0000-0000-0000-000000000002',
        'APP-2026-000002',
        '10000000-0000-0000-0000-000000000002',
        '20000000-0000-0000-0000-000000000002',
        'UNDER_REVIEW', DATE '2027-01-15', DATE '2028-01-14', 500000.00,
        TIMESTAMP '2026-12-03 11:30:00'
    ),
    (
        '30000000-0000-0000-0000-000000000003',
        'APP-2026-000003',
        '10000000-0000-0000-0000-000000000003',
        '20000000-0000-0000-0000-000000000003',
        'SUBMITTED', DATE '2027-02-01', DATE '2028-01-31', 750000.00,
        TIMESTAMP '2026-12-05 09:15:00'
    );

-- 4. Issued policies
-- Only the application with ISSUED status has a policy in this sample.
INSERT INTO policies (
    id, policy_number, application_id, customer_id, product_id, status,
    start_date, end_date, premium, coverage_amount, issued_at
) VALUES
    (
        '40000000-0000-0000-0000-000000000001',
        'POL-2026-000001',
        '30000000-0000-0000-0000-000000000001',
        '10000000-0000-0000-0000-000000000001',
        '20000000-0000-0000-0000-000000000001',
        'ACTIVE', DATE '2027-01-01', DATE '2027-12-31',
        12500.00, 1000000.00, TIMESTAMP '2026-12-06 14:00:00'
    );

-- 5. Application status history
INSERT INTO application_status_history (
    id, application_id, previous_status, new_status, changed_by, changed_at, remarks
) VALUES
    (
        '50000000-0000-0000-0000-000000000001',
        '30000000-0000-0000-0000-000000000001',
        NULL, 'SUBMITTED', 'system', TIMESTAMP '2026-12-01 10:00:00',
        'Application submitted.'
    ),
    (
        '50000000-0000-0000-0000-000000000002',
        '30000000-0000-0000-0000-000000000001',
        'SUBMITTED', 'UNDER_REVIEW', 'underwriter01', TIMESTAMP '2026-12-02 12:00:00',
        'Application assigned for underwriting review.'
    ),
    (
        '50000000-0000-0000-0000-000000000003',
        '30000000-0000-0000-0000-000000000001',
        'UNDER_REVIEW', 'APPROVED', 'underwriter01', TIMESTAMP '2026-12-04 15:00:00',
        'Risk assessment completed; application approved.'
    ),
    (
        '50000000-0000-0000-0000-000000000004',
        '30000000-0000-0000-0000-000000000001',
        'APPROVED', 'ISSUED', 'policy-admin', TIMESTAMP '2026-12-06 14:00:00',
        'Policy issued successfully.'
    ),
    (
        '50000000-0000-0000-0000-000000000005',
        '30000000-0000-0000-0000-000000000002',
        NULL, 'SUBMITTED', 'system', TIMESTAMP '2026-12-03 11:30:00',
        'Application submitted.'
    ),
    (
        '50000000-0000-0000-0000-000000000006',
        '30000000-0000-0000-0000-000000000002',
        'SUBMITTED', 'UNDER_REVIEW', 'underwriter02', TIMESTAMP '2026-12-04 10:00:00',
        'Application is under review.'
    ),
    (
        '50000000-0000-0000-0000-000000000007',
        '30000000-0000-0000-0000-000000000003',
        NULL, 'SUBMITTED', 'system', TIMESTAMP '2026-12-05 09:15:00',
        'Application submitted.'
    );

COMMIT;

-- 6. Verification queries
SELECT COUNT(*) AS customer_count FROM customers;
SELECT COUNT(*) AS product_count FROM insurance_products;
SELECT COUNT(*) AS application_count FROM policy_applications;
SELECT COUNT(*) AS policy_count FROM policies;
SELECT COUNT(*) AS status_history_count FROM application_status_history;

-- View applications with customer and product details
SELECT
    pa.application_number,
    c.first_name || ' ' || c.last_name AS customer_name,
    ip.product_name,
    pa.status,
    pa.requested_coverage_amount
FROM policy_applications pa
JOIN customers c ON c.id = pa.customer_id
JOIN insurance_products ip ON ip.id = pa.product_id
ORDER BY pa.application_number;
