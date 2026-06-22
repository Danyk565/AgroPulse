CREATE TABLE yield_forecasts (
    id                      UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    field_id                UUID             NOT NULL REFERENCES fields(id),
    crop_id                 UUID             NOT NULL REFERENCES crops(id),
    requested_by_user_id    UUID             NOT NULL REFERENCES users(id),
    forecast_date           TIMESTAMP        NOT NULL DEFAULT now(),
    yield_value             DOUBLE PRECISION NOT NULL CHECK (yield_value >= 0),
    radiation_limited_yield DOUBLE PRECISION,
    moisture_limited_yield  DOUBLE PRECISION,
    nutrient_limited_yield  DOUBLE PRECISION,
    status                  VARCHAR(50)      NOT NULL DEFAULT 'READY',
    model_version           VARCHAR(100),
    input_summary           JSONB,
    created_at              TIMESTAMP        NOT NULL DEFAULT now(),

    CONSTRAINT chk_forecasts_status CHECK (status IN ('PENDING', 'READY', 'FAILED'))
);

CREATE INDEX idx_forecasts_field_id ON yield_forecasts(field_id);
CREATE INDEX idx_forecasts_field_crop ON yield_forecasts(field_id, crop_id);
CREATE INDEX idx_forecasts_date ON yield_forecasts(forecast_date DESC);
CREATE INDEX idx_forecasts_requested_by ON yield_forecasts(requested_by_user_id);
