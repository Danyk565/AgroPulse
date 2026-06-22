-- Import batches table for tracking data import operations
CREATE TABLE import_batches (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_type VARCHAR(100) NOT NULL,
    source_provider VARCHAR(255),
    source_url TEXT,
    file_name VARCHAR(500),
    imported_by_user_id UUID REFERENCES users(id),
    imported_at TIMESTAMP NOT NULL DEFAULT now(),
    status VARCHAR(50) NOT NULL DEFAULT 'COMPLETED',
    error_report TEXT,
    CONSTRAINT chk_import_batches_status CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'FAILED'))
);

-- Weather snapshots table for storing weather data per field per date
CREATE TABLE weather_snapshots (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    field_id UUID NOT NULL REFERENCES fields(id),
    captured_for_date DATE NOT NULL,
    source_provider VARCHAR(255),
    external_station_id VARCHAR(100),
    external_location_name VARCHAR(255),
    temperature DOUBLE PRECISION,
    humidity DOUBLE PRECISION,
    precipitation DOUBLE PRECISION,
    wind_speed DOUBLE PRECISION,
    solar_radiation DOUBLE PRECISION,
    photosynthetically_active_radiation DOUBLE PRECISION,
    source VARCHAR(100),
    import_batch_id UUID REFERENCES import_batches(id),
    created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_weather_field_date ON weather_snapshots(field_id, captured_for_date);
CREATE INDEX idx_weather_import_batch ON weather_snapshots(import_batch_id);
