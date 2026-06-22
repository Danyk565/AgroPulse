# ML Data Methodology and Database Breakdown

## Source Note

The source PDF `D:\Repositories\cursovoy\[]_M.K.Kayumov._Programmirovanie_produktivnosti_po(libcats.org).pdf` is used as the agronomic methodology reference. Text extraction is possible, although the source is still a scanned/recognized book and some OCR artifacts remain.

The reference describes productivity programming through three core limiting groups: solar energy, moisture supply, and effective soil fertility. For AgroPulse this means that the data model must store not only field observations, but also agroclimatic indicators, soil fertility measurements, crop-specific coefficients, fertilizer balance, and final yield facts.

## Kayumov-Based Methodology Basis

The forecast module should combine two layers:

- **Agronomic calculation layer**: deterministic calculations of potential yield by solar energy, moisture availability, and nutrient/fertility constraints.
- **Predictive ML layer**: statistical model trained on historical field-season records, using the same agronomic indicators as features.

This is better than using a blind ML model only. The agronomic calculations become explainable baseline features, while the ML model learns local deviations caused by field history, operations, variety, weather distribution, and observations.

### Required Agronomic Factor Groups

`Solar energy / FAR`

- incoming solar radiation or photosynthetically active radiation for the vegetation period
- vegetation period length
- crop-specific coefficient of solar energy utilization
- crop biomass energy content or conversion coefficient
- crop harvest index / ratio between total biomass and economic yield

`Moisture supply`

- precipitation during the vegetation period
- productive soil moisture reserve before or during the season
- non-productive water losses, if available as a coefficient
- crop-specific water consumption coefficient
- drought windows and dry-day counts

`Effective soil fertility`

- humus
- pH
- available nitrogen, phosphorus, and potassium
- nutrient removal per unit of yield
- fertilizer application doses
- nutrient utilization coefficients from soil and fertilizer

`Crop stand structure`

- plant density
- productive stems or plants per square meter
- grains/ears/beans/tubers per plant where applicable
- thousand grain weight or crop-specific mass indicator
- target stand structure for planned yield

`Technology and protection`

- sowing date and rate
- fertilizer timing and method
- crop protection treatments
- irrigation
- detected diseases, pests, and weed pressure

## Prediction Target

The model should predict actual crop yield for a specific field, crop, and agricultural season.

- **Prediction unit**: one `field + crop + season_year` cultivation cycle.
- **Target variable**: final yield, preferably in `t/ha`; if source data uses `centner/ha`, normalize it during import.
- **Forecast date**: the date when the prediction is generated; the model must use only data available on or before this date.
- **Main leakage rule**: final harvest data, post-harvest quality data, and observations after the forecast date must not be included in training features for that forecast point.

## MVP Data To Collect

### Field Passport

Collect stable information that describes the production unit.

- `field name`
- `area_ha`
- `region`, `district`, `locality` or free-form location label
- assigned agronomist
- basic soil type
- relief note, if known
- previous crop for the current season
- field status: active, archived

MVP can store location as text. Coordinates and field polygons should be PMVP unless they are already available.

### Crop Season

Each season should be stored separately even when the same crop is planted on the same field for multiple years.

- field
- crop
- variety or hybrid, if known
- season year
- sowing date
- expected harvest date
- target/planned yield, if defined by the agronomist
- predecessor crop
- cultivation status: planned, active, harvested, cancelled

### Soil And Fertility

For MVP, collect the most important soil indicators needed for yield estimation and agronomic explanation.

- sampling date
- sampling depth, for example `0-20 cm`
- humus percentage
- soil acidity `pH`
- available nitrogen `N`
- available phosphorus `P2O5`
- available potassium `K2O`
- soil moisture or productive moisture reserve, if measured
- source: lab, manual input, imported file

Use explicit units for each indicator. Do not store only a naked number.

### Weather

Weather and agroclimatic data should be stored daily, then aggregated into model features.

- source website or provider
- external location/station identifier
- date
- average/min/max temperature
- precipitation
- relative humidity
- wind speed, optional for MVP
- solar radiation or estimated PAR, PMVP if no reliable source is available
- source

For model features, calculate cumulative values:

- precipitation from sowing to forecast date
- precipitation for the last 7, 14, and 30 days
- average temperature for the same windows
- growing degree days from sowing
- accumulated solar radiation or PAR for the vegetation period
- count of hot/dry days
- humidity averages

Because weather data will be parsed from a website, do not make the parser write directly into model features. The pipeline should be:

1. parser downloads or reads source weather data
2. raw response metadata is stored in an import batch or raw weather table
3. data is normalized into `weather_daily`
4. model features are built from normalized daily records

This keeps the ML pipeline stable if the website markup or API format changes.

### Field Observations

These are the agronomist-entered operational measurements.

- observation date
- growth stage
- plant height
- plant density or stand condition
- leaf condition
- soil surface/moisture condition
- weed pressure score
- disease/pest score
- stress note
- free-form agronomist note
- photos, PMVP

The MVP screen can start with a compact form, but the database should keep observations as dated records, not as overwritten field attributes.

### Agronomic Operations

For MVP, prioritize operations that directly affect yield.

- sowing operation: date, seeding rate, row spacing, seed material note
- fertilizer application: date, product, nutrient type, dose, unit, method
- irrigation event, if applicable: date, water amount, unit
- crop protection event: date, product, target issue, dose
- tillage operation, optional for MVP but useful for history

If implementation time is limited, start with a generic `field_operations` table and add specialized fertilizer/irrigation/protection tables in PMVP.

### Final Yield Fact

Training is impossible without reliable final yield history.

- field
- crop
- season year
- harvest date
- actual yield value
- unit
- harvested area
- moisture at harvest, optional
- quality indicators, optional
- source: manual input, report, import

## PMVP Data To Add

- Field boundaries using PostGIS geometry.
- Remote sensing vegetation indices: NDVI, EVI, SAVI, cloud cover, satellite date.
- Detailed soil lab results as a flexible indicator table.
- Phenological phase dates: emergence, tillering, flowering, grain filling, maturity.
- More complete quality metrics: protein, oil content, thousand kernel weight.
- Machinery and operation cost data for economic analysis.
- Import batches and data provenance for Excel/CSV/weather imports.
- Photos and attachments for field observations.

## Training Methodology

### 1. Build A Training Dataset

Create one row per forecastable point. The simplest MVP option is one row per harvested `field_crop_season`.

Required joins:

- field passport
- crop season
- latest soil sample before season or before forecast date
- weather aggregates from sowing to forecast date
- agronomic operation totals before forecast date
- latest field observations before forecast date
- final yield fact as the target

Later, generate several training rows per season using different forecast dates. For example: 30, 60, and 90 days after sowing. This allows the system to forecast at different crop development stages.

### 2. Normalize And Validate Data

- Convert all yield values to one unit, preferably `t/ha`.
- Convert fertilizer doses to comparable active nutrient values where possible.
- Reject impossible values, for example negative rainfall or negative area.
- Mark missing values explicitly instead of silently replacing them with zero.
- Keep source and import batch metadata for traceability.

### 3. Feature Engineering

Recommended MVP feature groups:

- Static field features: area, soil type, region, assigned zone.
- Soil features: humus, pH, N, P2O5, K2O, moisture reserve.
- Crop features: crop, variety, predecessor, sowing date, season year.
- Weather features: cumulative precipitation, average temperature, heat sum, dry-day count.
- Operation features: total nitrogen/phosphorus/potassium applied, irrigation total, protection event count.
- Observation features: latest growth stage, plant height, density score, disease score, weed score.
- Kayumov-style agronomic baseline features: potential yield by radiation, potential yield by moisture, nutrient-limited yield, and minimum limiting-factor yield.

For categorical values, use one-hot encoding or target-safe encoders inside the Python training pipeline.

### 4. Split Data Correctly

Do not randomly split individual rows if the same field-season can appear multiple times.

Recommended MVP validation:

- train on earlier years
- validate on the latest available year
- additionally check error by crop and by field

This is stricter than a random split and better matches real forecasting.

### 5. Start With Baselines

The ML model must be compared against simple baselines:

- average yield by crop
- average yield by field and crop
- last known yield for the same field and crop
- calculated potential yield by solar radiation
- calculated potential yield by moisture supply
- calculated nutrient-limited yield

If the model does not beat these baselines, it is not useful yet.

### 6. MVP Model Choice

For the course project, use Python training with `pandas` and `scikit-learn`.

Recommended first models:

- `LinearRegression` or `Ridge` as explainable baseline
- `RandomForestRegressor` as practical non-linear MVP model
- `GradientBoostingRegressor` if dataset size is sufficient

Track metrics:

- `MAE` in `t/ha`
- `RMSE`
- `MAPE`, only when yields are not near zero
- `R2`

### 7. Publish The Model

Training remains offline in Python. The Spring Boot backend should not train the model at runtime.

MVP publication options:

- store model artifact in `ml/artifacts`
- register the artifact in `model_versions`
- backend uses the active model version for forecast requests
- store forecast result, input summary, and model version in PostgreSQL

For a strict Java backend, avoid Python runtime inference in the first release unless necessary. If the final model cannot be easily executed in Java, PMVP can introduce a separate Python inference service.

## Database Breakdown

### MVP Tables

#### User And Access Tables

`users`

- `id`
- `full_name`
- `email`
- `password_hash`
- `role`
- `status`
- `created_at`
- `last_login_at`

For MVP, `role` can be a constrained text value: `AGRONOMIST` or `ADMIN`. If role management becomes more complex, move roles into separate `roles` and `user_roles` tables in PMVP.

`user_sessions`

- `id`
- `user_id`
- `refresh_token_hash`
- `device_name`
- `ip_address`
- `created_at`
- `expires_at`
- `revoked_at`

This table is needed if the mobile app uses refresh tokens. If MVP uses only short-lived JWT without refresh sessions, it can be postponed.

`password_reset_tokens`

- `id`
- `user_id`
- `token_hash`
- `created_at`
- `expires_at`
- `used_at`

This table is optional for the first local MVP, but it matches the login screen flow that contains "Forgot password?".

#### Agronomic Domain Tables

`fields`

- `id`
- `name`
- `location_label`
- `area_ha`
- `soil_type`
- `relief_note`
- `assigned_agronomist_id`
- `status`
- `created_at`

`crops`

- `id`
- `name`
- `variety`
- `status`

`field_crop_seasons`

- `id`
- `field_id`
- `crop_id`
- `season_year`
- `sowing_date`
- `expected_harvest_date`
- `predecessor_crop`
- `planned_yield_t_ha`
- `status`

`soil_samples`

- `id`
- `field_id`
- `sampled_at`
- `depth_cm_from`
- `depth_cm_to`
- `source`
- `notes`

`soil_sample_results`

- `id`
- `soil_sample_id`
- `indicator_code`
- `value`
- `unit`

Use this table for `humus_percent`, `ph`, `n_available`, `p2o5_available`, `k2o_available`, and `moisture_reserve`.

`weather_daily`

- `id`
- `field_id`
- `source_provider`
- `external_station_id`
- `external_location_name`
- `weather_date`
- `temperature_avg`
- `temperature_min`
- `temperature_max`
- `precipitation_mm`
- `humidity_percent`
- `wind_speed_ms`
- `solar_radiation_mj_m2`
- `par_mj_m2`
- `source`
- `import_batch_id`

`crop_normatives`

- `id`
- `crop_id`
- `normative_type`
- `value`
- `unit`
- `source`
- `valid_from`
- `valid_to`

Use this table for crop-specific coefficients from agronomic references: water consumption coefficient, radiation utilization coefficient, harvest index, dry matter conversion, and similar values. For MVP it can be filled manually for the crops used in demo data.

`nutrient_removal_norms`

- `id`
- `crop_id`
- `nutrient_code`
- `removal_per_yield_unit`
- `yield_unit`
- `nutrient_unit`
- `source`

Use this table to calculate nutrient demand for planned or forecast yield.

`field_observations`

- `id`
- `field_crop_season_id`
- `observed_at`
- `growth_stage`
- `plant_height_cm`
- `plant_density`
- `productive_stems_m2`
- `thousand_grain_weight_g`
- `leaf_condition`
- `soil_condition`
- `weed_pressure_score`
- `disease_pressure_score`
- `pest_pressure_score`
- `stress_note`
- `notes`
- `created_by_user_id`

`field_operations`

- `id`
- `field_crop_season_id`
- `operation_type`
- `operation_date`
- `product_name`
- `dose`
- `dose_unit`
- `method`
- `notes`
- `created_by_user_id`

`yield_records`

- `id`
- `field_crop_season_id`
- `harvest_date`
- `yield_value`
- `yield_unit`
- `yield_t_ha`
- `harvested_area_ha`
- `source`
- `notes`

`model_versions`

- `id`
- `version_name`
- `algorithm`
- `artifact_path`
- `trained_at`
- `training_dataset_hash`
- `metrics_json`
- `status`

`yield_forecasts`

- `id`
- `field_crop_season_id`
- `requested_by_user_id`
- `forecast_date`
- `forecast_yield_t_ha`
- `radiation_limited_yield_t_ha`
- `moisture_limited_yield_t_ha`
- `nutrient_limited_yield_t_ha`
- `model_version_id`
- `status`
- `input_summary_json`
- `created_at`

`audit_records`

- `id`
- `user_id`
- `action_type`
- `entity_type`
- `entity_id`
- `occurred_at`
- `result`
- `details_json`

### PMVP Tables

`roles`

- `id`
- `code`
- `name`
- `description`

`user_roles`

- `id`
- `user_id`
- `role_id`

Use these tables only if one user can have several roles or if permissions must be changed without redeploying backend code.

`permissions`

- `id`
- `code`
- `description`

`role_permissions`

- `id`
- `role_id`
- `permission_id`

Use these tables for granular administrator access control in PMVP.

`field_boundaries`

- `id`
- `field_id`
- `geometry`
- `source`
- `created_at`

Use PostGIS when real field polygons become necessary.

`remote_sensing_indices`

- `id`
- `field_id`
- `captured_at`
- `source`
- `ndvi`
- `evi`
- `savi`
- `cloud_cover_percent`

`agroclimatic_aggregates`

- `id`
- `field_crop_season_id`
- `period_type`
- `date_from`
- `date_to`
- `precipitation_sum_mm`
- `temperature_avg`
- `gdd_sum`
- `solar_radiation_sum_mj_m2`
- `par_sum_mj_m2`
- `dry_days_count`
- `source`

This can be a materialized table or generated dataset output. It is PMVP unless performance requires it earlier.

`yield_structure_targets`

- `id`
- `crop_id`
- `target_yield_t_ha`
- `plants_m2`
- `productive_stems_m2`
- `grains_per_ear`
- `thousand_grain_weight_g`
- `source`

Use this table for planned crop stand structure and agronomic explanation of whether the observed stand can support the target yield.

`phenology_events`

- `id`
- `field_crop_season_id`
- `event_type`
- `event_date`
- `source`
- `notes`

`fertilizer_applications`

- `id`
- `field_operation_id`
- `n_kg_ha`
- `p2o5_kg_ha`
- `k2o_kg_ha`
- `active_ingredient_note`

`irrigation_events`

- `id`
- `field_operation_id`
- `water_amount_mm`
- `method`

`crop_protection_applications`

- `id`
- `field_operation_id`
- `target_type`
- `active_ingredient`
- `product_name`

`training_runs`

- `id`
- `model_version_id`
- `started_at`
- `finished_at`
- `dataset_period_from`
- `dataset_period_to`
- `train_rows`
- `validation_rows`
- `status`
- `log_path`

`forecast_feature_snapshots`

- `id`
- `forecast_id`
- `feature_json`
- `feature_schema_version`
- `created_at`

`import_batches`

- `id`
- `source_type`
- `file_name`
- `source_url`
- `source_provider`
- `imported_by_user_id`
- `imported_at`
- `status`
- `error_report`

`weather_import_raw`

- `id`
- `import_batch_id`
- `source_provider`
- `source_url`
- `external_location_name`
- `weather_date`
- `raw_payload`
- `parsed_at`
- `parse_status`
- `error_message`

Use this PMVP table if the parser needs debugging and traceability. For a simple MVP parser, `import_batches` plus normalized `weather_daily` can be enough.

## Recommended Relationships

- `fields.assigned_agronomist_id -> users.id`
- `user_sessions.user_id -> users.id`
- `password_reset_tokens.user_id -> users.id`
- `audit_records.user_id -> users.id`
- `field_crop_seasons.field_id -> fields.id`
- `field_crop_seasons.crop_id -> crops.id`
- `soil_samples.field_id -> fields.id`
- `soil_sample_results.soil_sample_id -> soil_samples.id`
- `weather_daily.field_id -> fields.id`
- `field_observations.field_crop_season_id -> field_crop_seasons.id`
- `field_observations.created_by_user_id -> users.id`
- `field_operations.field_crop_season_id -> field_crop_seasons.id`
- `field_operations.created_by_user_id -> users.id`
- `yield_records.field_crop_season_id -> field_crop_seasons.id`
- `yield_forecasts.field_crop_season_id -> field_crop_seasons.id`
- `yield_forecasts.requested_by_user_id -> users.id`
- `yield_forecasts.model_version_id -> model_versions.id`

## Indexing Notes

Add indexes early for the tables used in forecasts:

- `field_crop_seasons(field_id, crop_id, season_year)`
- `soil_samples(field_id, sampled_at)`
- `weather_daily(field_id, weather_date)`
- `weather_daily(source_provider, external_station_id, weather_date)`
- `crop_normatives(crop_id, normative_type)`
- `nutrient_removal_norms(crop_id, nutrient_code)`
- `field_observations(field_crop_season_id, observed_at)`
- `field_operations(field_crop_season_id, operation_date)`
- `yield_records(field_crop_season_id)`
- `yield_forecasts(field_crop_season_id, forecast_date)`

## MVP Implementation Priority

1. Create field, crop, and season tables.
2. Add soil, weather, observation, operation, and yield fact tables.
3. Implement manual entry and sample seed data.
4. Build Python dataset export from PostgreSQL.
5. Train baseline and RandomForest models.
6. Register model version and save forecast outputs.
7. Add PMVP provenance and remote sensing only after the MVP flow works end to end.
