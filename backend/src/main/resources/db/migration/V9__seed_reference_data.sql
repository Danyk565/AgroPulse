-- V9: Seed demo/reference data for MVP

-- =============================================================================
-- 1. Create historical_yield_records table (not in previous migrations)
-- =============================================================================
CREATE TABLE IF NOT EXISTS historical_yield_records (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    field_id        UUID NOT NULL REFERENCES fields(id),
    crop_id         UUID NOT NULL REFERENCES crops(id),
    season_year     INTEGER NOT NULL,
    yield_value     DOUBLE PRECISION NOT NULL CHECK (yield_value > 0),
    source          VARCHAR(255),
    created_at      TIMESTAMP DEFAULT now(),
    UNIQUE (field_id, crop_id, season_year)
);

-- =============================================================================
-- 2. Seed all reference data using DO block with UUID variables
-- =============================================================================
DO $$
DECLARE
    v_user_ivanov   UUID;
    v_user_petrova  UUID;
    v_field_1       UUID;
    v_field_2       UUID;
    v_field_3       UUID;
    v_field_4       UUID;
    v_crop_wheat    UUID;
    v_crop_sunflwr  UUID;
    v_crop_corn     UUID;
BEGIN
    -- =========================================================================
    -- Users
    -- =========================================================================
    INSERT INTO users (id, login, full_name, email, password_hash, role, status)
    VALUES (gen_random_uuid(), 'ivanov', 'Иванов Пётр Сергеевич', 'ivanov@agropulse.local',
            '$2a$10$dummyHashForDemoOnly1234567890abcdef', 'AGRONOMIST', 'ACTIVE')
    RETURNING id INTO v_user_ivanov;

    INSERT INTO users (id, login, full_name, email, password_hash, role, status)
    VALUES (gen_random_uuid(), 'petrova', 'Петрова Анна Михайловна', 'petrova@agropulse.local',
            '$2a$10$dummyHashForDemoOnly1234567890abcdef', 'AGRONOMIST', 'ACTIVE')
    RETURNING id INTO v_user_petrova;

    -- =========================================================================
    -- Fields (all assigned to ivanov)
    -- =========================================================================
    INSERT INTO fields (id, name, location_label, area, assigned_agronomist_id)
    VALUES (gen_random_uuid(), 'Поле №1 Северное', 'Курская обл., Октябрьский р-н', 120.5, v_user_ivanov)
    RETURNING id INTO v_field_1;

    INSERT INTO fields (id, name, location_label, area, assigned_agronomist_id)
    VALUES (gen_random_uuid(), 'Поле №2 Южное', 'Курская обл., Октябрьский р-н', 85.0, v_user_ivanov)
    RETURNING id INTO v_field_2;

    INSERT INTO fields (id, name, location_label, area, assigned_agronomist_id)
    VALUES (gen_random_uuid(), 'Поле №3 Центральное', 'Курская обл., Медвенский р-н', 200.0, v_user_ivanov)
    RETURNING id INTO v_field_3;

    INSERT INTO fields (id, name, location_label, area, assigned_agronomist_id)
    VALUES (gen_random_uuid(), 'Поле №4 Восточное', 'Курская обл., Медвенский р-н', 150.0, v_user_ivanov)
    RETURNING id INTO v_field_4;

    -- =========================================================================
    -- Crops
    -- =========================================================================
    INSERT INTO crops (id, name, variety, seasonality)
    VALUES (gen_random_uuid(), 'Пшеница озимая', 'Московская 39', 'WINTER')
    RETURNING id INTO v_crop_wheat;

    INSERT INTO crops (id, name, variety, seasonality)
    VALUES (gen_random_uuid(), 'Подсолнечник', 'Лакомка', 'SPRING')
    RETURNING id INTO v_crop_sunflwr;

    INSERT INTO crops (id, name, variety, seasonality)
    VALUES (gen_random_uuid(), 'Кукуруза', 'Краснодарский 291', 'SPRING')
    RETURNING id INTO v_crop_corn;

    -- =========================================================================
    -- Field Crop Assignments (2026 season)
    -- =========================================================================
    INSERT INTO field_crop_assignments (id, field_id, crop_id, season_year, start_date, status)
    VALUES
        (gen_random_uuid(), v_field_1, v_crop_wheat,   2026, '2025-09-15', 'ACTIVE'),
        (gen_random_uuid(), v_field_2, v_crop_sunflwr, 2026, '2026-04-10', 'ACTIVE'),
        (gen_random_uuid(), v_field_3, v_crop_corn,    2026, '2026-04-20', 'ACTIVE'),
        (gen_random_uuid(), v_field_4, v_crop_wheat,   2026, '2025-09-20', 'ACTIVE');

    -- =========================================================================
    -- Historical Yield Records
    -- =========================================================================
    -- Fields 1 & 4 (wheat): 2022-2025
    INSERT INTO historical_yield_records (id, field_id, crop_id, season_year, yield_value, source)
    VALUES
        (gen_random_uuid(), v_field_1, v_crop_wheat, 2022, 3.8, 'manual'),
        (gen_random_uuid(), v_field_1, v_crop_wheat, 2023, 4.1, 'manual'),
        (gen_random_uuid(), v_field_1, v_crop_wheat, 2024, 4.5, 'manual'),
        (gen_random_uuid(), v_field_1, v_crop_wheat, 2025, 4.2, 'manual'),
        (gen_random_uuid(), v_field_4, v_crop_wheat, 2022, 3.8, 'manual'),
        (gen_random_uuid(), v_field_4, v_crop_wheat, 2023, 4.1, 'manual'),
        (gen_random_uuid(), v_field_4, v_crop_wheat, 2024, 4.5, 'manual'),
        (gen_random_uuid(), v_field_4, v_crop_wheat, 2025, 4.2, 'manual');

    -- Field 2 (sunflower): 2023-2025
    INSERT INTO historical_yield_records (id, field_id, crop_id, season_year, yield_value, source)
    VALUES
        (gen_random_uuid(), v_field_2, v_crop_sunflwr, 2023, 2.1, 'manual'),
        (gen_random_uuid(), v_field_2, v_crop_sunflwr, 2024, 2.4, 'manual'),
        (gen_random_uuid(), v_field_2, v_crop_sunflwr, 2025, 2.2, 'manual');

END $$;
