CREATE TABLE observations (
    id                 UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    field_id           UUID             NOT NULL REFERENCES fields(id),
    crop_id            UUID             NOT NULL REFERENCES crops(id),
    observed_at        TIMESTAMP        NOT NULL,
    growth_stage       VARCHAR(100)     NOT NULL,
    plant_height       DOUBLE PRECISION,
    leaf_condition     VARCHAR(255),
    soil_condition     VARCHAR(255),
    notes              TEXT,
    created_by_user_id UUID             NOT NULL REFERENCES users(id),
    created_at         TIMESTAMP        NOT NULL DEFAULT now()
);

CREATE INDEX idx_observations_field_id ON observations(field_id);
CREATE INDEX idx_observations_field_crop ON observations(field_id, crop_id);
CREATE INDEX idx_observations_observed_at ON observations(observed_at DESC);
