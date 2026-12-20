BEGIN;

-- =====================================================
-- 1. COMMON RISK ASSESSMENT
-- =====================================================

CREATE TABLE public.risk_assessments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    application_id UUID NOT NULL,
    assessment_number INTEGER NOT NULL,

    outcome VARCHAR(20) NOT NULL,
    risk_score NUMERIC(5,2),
    reason VARCHAR(1000),

    assessed_by VARCHAR(100) NOT NULL DEFAULT 'SYSTEM',
    assessed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_risk_assessment_application
        FOREIGN KEY (application_id)
        REFERENCES public.policy_applications(id),

    CONSTRAINT uq_application_assessment_number
        UNIQUE (application_id, assessment_number),

    CONSTRAINT chk_assessment_number
        CHECK (assessment_number > 0),

    CONSTRAINT chk_risk_assessment_outcome
        CHECK (outcome IN ('ACCEPTED', 'REFERRED', 'REJECTED')),

    CONSTRAINT chk_risk_score
        CHECK (risk_score IS NULL OR risk_score BETWEEN 0 AND 100)
);


-- =====================================================
-- 2. MOTOR RISK DETAILS
-- =====================================================

CREATE TABLE public.motor_risk_details (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    risk_assessment_id UUID NOT NULL UNIQUE,

    vehicle_registration_number VARCHAR(20) NOT NULL,
    vehicle_make VARCHAR(100) NOT NULL,
    vehicle_model VARCHAR(100) NOT NULL,
    manufacturing_year INTEGER NOT NULL,
    vehicle_value NUMERIC(14,2) NOT NULL,

    vehicle_usage VARCHAR(30) NOT NULL,
    previous_claims_count INTEGER NOT NULL DEFAULT 0,

    CONSTRAINT fk_motor_risk_assessment
        FOREIGN KEY (risk_assessment_id)
        REFERENCES public.risk_assessments(id),

    CONSTRAINT chk_motor_manufacturing_year
        CHECK (manufacturing_year > 1885),

    CONSTRAINT chk_motor_vehicle_value
        CHECK (vehicle_value > 0),

    CONSTRAINT chk_motor_vehicle_usage
        CHECK (vehicle_usage IN ('PRIVATE', 'COMMERCIAL')),

    CONSTRAINT chk_motor_previous_claims
        CHECK (previous_claims_count >= 0)
);


-- =====================================================
-- 3. HEALTH RISK DETAILS
-- =====================================================

CREATE TABLE public.health_risk_details (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    risk_assessment_id UUID NOT NULL UNIQUE,

    number_of_members INTEGER NOT NULL,
    family_medical_declaration BOOLEAN NOT NULL,
    previous_family_claims_count INTEGER NOT NULL DEFAULT 0,

    CONSTRAINT fk_health_risk_assessment
        FOREIGN KEY (risk_assessment_id)
        REFERENCES public.risk_assessments(id),

    CONSTRAINT chk_health_number_of_members
        CHECK (number_of_members > 0),

    CONSTRAINT chk_health_previous_claims
        CHECK (previous_family_claims_count >= 0)
);


-- =====================================================
-- 4. HEALTH RISK MEMBERS
-- =====================================================

CREATE TABLE public.health_risk_members (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    health_risk_detail_id UUID NOT NULL,

    member_name VARCHAR(150) NOT NULL,
    relationship VARCHAR(20) NOT NULL,
    date_of_birth DATE NOT NULL,

    pre_existing_conditions BOOLEAN NOT NULL,
    previous_claims_count INTEGER NOT NULL DEFAULT 0,

    CONSTRAINT fk_health_member_details
        FOREIGN KEY (health_risk_detail_id)
        REFERENCES public.health_risk_details(id),

    CONSTRAINT chk_health_member_relationship
        CHECK (relationship IN ('SELF', 'SPOUSE', 'CHILD', 'PARENT')),

    CONSTRAINT chk_health_member_previous_claims
        CHECK (previous_claims_count >= 0)
);


-- =====================================================
-- 5. HOME RISK DETAILS
-- =====================================================

CREATE TABLE public.home_risk_details (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    risk_assessment_id UUID NOT NULL UNIQUE,

    property_type VARCHAR(30) NOT NULL,
    property_usage VARCHAR(30) NOT NULL,

    construction_year INTEGER NOT NULL,
    property_value NUMERIC(14,2) NOT NULL,
    property_location VARCHAR(255) NOT NULL,

    previous_claims_count INTEGER NOT NULL DEFAULT 0,

    CONSTRAINT fk_home_risk_assessment
        FOREIGN KEY (risk_assessment_id)
        REFERENCES public.risk_assessments(id),

    CONSTRAINT chk_home_property_type
        CHECK (property_type IN ('APARTMENT', 'INDEPENDENT_HOUSE')),

    CONSTRAINT chk_home_property_usage
        CHECK (property_usage IN ('RESIDENTIAL', 'COMMERCIAL')),

    CONSTRAINT chk_home_construction_year
        CHECK (construction_year > 1800),

    CONSTRAINT chk_home_property_value
        CHECK (property_value > 0),

    CONSTRAINT chk_home_previous_claims
        CHECK (previous_claims_count >= 0)
);


-- =====================================================
-- 6. INDEXES
-- =====================================================

CREATE INDEX idx_risk_assessments_application
    ON public.risk_assessments(application_id, assessment_number DESC);

CREATE INDEX idx_risk_assessments_outcome
    ON public.risk_assessments(outcome);

CREATE INDEX idx_health_risk_members_detail
    ON public.health_risk_members(health_risk_detail_id);

COMMIT;