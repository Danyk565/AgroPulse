-- V3: Create fields, crops, and field_crop_assignments tables

CREATE TABLE fields (
    id                    UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
    name                  VARCHAR(255)   NOT NULL,
    location_label        VARCHAR(500),
    area                  DOUBLE PRECISION NOT NULL CHECK (area > 0),
    status                VARCHAR(50)    NOT NULL DEFAULT 'ACTIVE',
    assigned_agronomist_id UUID          REFERENCES users(id),
    created_at            TIMESTAMP      NOT NULL DEFAULT now(),
    updated_at            TIMESTAMP      NOT NULL DEFAULT now(),
    UNIQUE(name)
);

CREATE TABLE crops (
    id          UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(255)   NOT NULL,
    variety     VARCHAR(255),
    seasonality VARCHAR(100),
    status      VARCHAR(50)    NOT NULL DEFAULT 'ACTIVE',
    created_at  TIMESTAMP      NOT NULL DEFAULT now(),
    updated_at  TIMESTAMP      NOT NULL DEFAULT now()
);

CREATE TABLE field_crop_assignments (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    field_id    UUID        NOT NULL REFERENCES fields(id),
    crop_id     UUID        NOT NULL REFERENCES crops(id),
    season_year INTEGER     NOT NULL,
    start_date  DATE,
    end_date    DATE,
    status      VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at  TIMESTAMP   NOT NULL DEFAULT now(),
    UNIQUE(field_id, crop_id, season_year),
    CHECK(end_date IS NULL OR end_date >= start_date)
);

CREATE INDEX idx_fields_assigned_agronomist_id ON fields(assigned_agronomist_id);
CREATE INDEX idx_field_crop_assignments_field_crop ON field_crop_assignments(field_id, crop_id);
