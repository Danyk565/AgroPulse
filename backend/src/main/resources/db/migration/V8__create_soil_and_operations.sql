-- V8: Create soil_samples, soil_sample_results, field_operations, crop_normatives, nutrient_removal_norms

CREATE TABLE soil_samples (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    field_id UUID NOT NULL REFERENCES fields(id),
    sampled_at DATE NOT NULL,
    depth_from DOUBLE PRECISION CHECK (depth_from >= 0),
    depth_to DOUBLE PRECISION CHECK (depth_to >= 0),
    source VARCHAR(255),
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    CHECK (depth_to IS NULL OR depth_to >= depth_from)
);

CREATE TABLE soil_sample_results (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    soil_sample_id UUID NOT NULL REFERENCES soil_samples(id) ON DELETE CASCADE,
    indicator_code VARCHAR(50) NOT NULL,
    value DOUBLE PRECISION NOT NULL,
    unit VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE field_operations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    field_crop_assignment_id UUID NOT NULL REFERENCES field_crop_assignments(id),
    operation_type VARCHAR(100) NOT NULL,
    operation_date DATE NOT NULL,
    product_name VARCHAR(255),
    dose DOUBLE PRECISION,
    dose_unit VARCHAR(50),
    method VARCHAR(255),
    notes TEXT,
    created_by_user_id UUID REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE crop_normatives (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    crop_id UUID NOT NULL REFERENCES crops(id),
    normative_type VARCHAR(100) NOT NULL,
    value DOUBLE PRECISION NOT NULL,
    unit VARCHAR(50) NOT NULL,
    source VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    UNIQUE (crop_id, normative_type)
);

CREATE TABLE nutrient_removal_norms (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    crop_id UUID NOT NULL REFERENCES crops(id),
    nutrient_code VARCHAR(20) NOT NULL,
    removal_per_yield_unit DOUBLE PRECISION NOT NULL CHECK (removal_per_yield_unit > 0),
    yield_unit VARCHAR(50) NOT NULL DEFAULT 'т',
    nutrient_unit VARCHAR(50) NOT NULL DEFAULT 'кг',
    source VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    UNIQUE (crop_id, nutrient_code)
);

-- Indexes
CREATE INDEX idx_soil_samples_field ON soil_samples(field_id);
CREATE INDEX idx_field_operations_assignment ON field_operations(field_crop_assignment_id);
