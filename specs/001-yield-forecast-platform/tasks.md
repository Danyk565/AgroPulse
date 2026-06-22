# Tasks: 001-yield-forecast-platform

**Spec**: `specs/001-yield-forecast-platform/spec.md` | **Plan**: `specs/001-yield-forecast-platform/plan.md`

## Traceability

- `US1` — Capture Field Observations (P1)
- `US2` — Generate Yield Forecast (P2)
- `US3` — Review Reports And Forecast History (P3)
- `US4` — Maintain Reference Data (P4, deferred to PMVP admin UI)

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Project structure, build config, shared utilities

- [x] T001 Create multi-module Gradle project (app, backend, ml)
- [x] T002 Configure Spring Boot 3.5 with dependencies (Web, Security, JPA, Flyway, Validation)
- [x] T003 [P] Configure Android project with Retrofit, OkHttp, Material 3
- [x] T004 [P] Create `.env.example` and `application.yml` with profiles
- [x] T005 [P] Setup ML module structure (training/, data/, artifacts/, tests/)

**Checkpoint**: Build compiles, all modules resolve dependencies.

---

## Phase 2: Foundation (Blocking Prerequisites)

**Purpose**: Auth, DB schema, base infrastructure — MUST be complete before user stories.

### 2.1 Database Migrations

- [ ] T006 Create `V2__create_users_table.sql` — users (id, login, full_name, email, password_hash, role, status, failed_attempts, lock_until, last_login_at, created_at, updated_at)
- [ ] T007 Create `V3__create_fields_and_crops.sql` — fields (id, name, location_label, area, status, assigned_agronomist_id FK), crops (id, name, variety, seasonality, status), field_crop_assignments (id, field_id FK, crop_id FK, season_year, start_date, end_date, status, UNIQUE(field_id, crop_id, season_year))
- [ ] T008 Create `V4__create_observations.sql` — observations (id, field_id FK, crop_id FK, observed_at, growth_stage, plant_height, leaf_condition, soil_condition, notes, created_by_user_id FK, created_at)
- [ ] T009 Create `V5__create_weather_and_import.sql` — import_batches, weather_snapshots with FK
- [ ] T010 Create `V6__create_forecasts.sql` — yield_forecasts (id, field_id FK, crop_id FK, requested_by_user_id FK, forecast_date, yield_value, status, model_version, input_summary JSONB, created_at)
- [ ] T011 Create `V7__create_reports_and_audit.sql` — reports, audit_records tables
- [ ] T012 Create `V8__create_soil_and_operations.sql` — soil_samples, soil_sample_results, field_operations, crop_normatives, nutrient_removal_norms
- [ ] T013 Create `V9__seed_reference_data.sql` — demo users, fields, crops, assignments, historical yields

### 2.2 Authentication

- [x] T014 [P] Implement JwtTokenService (generate, validate, refresh)
- [x] T015 [P] Implement SecurityConfig (stateless session, JWT filter, public endpoints)
- [ ] T016 Create User entity and UserRepository
- [ ] T017 Implement AuthController — POST `/v1/auth/login` (validate credentials, check lockout, return JWT + UserProfile)
- [ ] T018 Implement login lockout logic (5 failures → 15 min lock)
- [ ] T019 [P] Implement GET `/v1/me` — return current user profile from JWT

### 2.3 Common Infrastructure

- [x] T020 [P] GlobalExceptionHandler with standardized ApiError response
- [x] T021 [P] BaseEntity with audit timestamps (createdAt, updatedAt)
- [ ] T022 Create AuditRecord entity and AuditService (append-only logging of actions)
- [ ] T023 [P] Create Field entity, Crop entity, FieldCropAssignment entity

### 2.4 Android Foundation

- [x] T024 [P] Implement SecureTokenStore (EncryptedSharedPreferences)
- [x] T025 [P] Implement SessionManager and ApiClientFactory with JWT interceptor
- [ ] T026 Implement token refresh interceptor (auto-refresh on 401)
- [ ] T027 [P] Create base API interface (Retrofit) from OpenAPI contract

**Checkpoint**: User can login via API, JWT works, DB schema is deployed, Android can call auth endpoint.

---

## Phase 3: User Story 1 — Capture Field Observations (P1)

**Goal**: Agronomist logs in, sees assigned fields, creates observation, views history.

**Independent Test**: Agronomist can select field → fill observation form → see saved record in history.

### 3.1 Backend

- [ ] T028 Implement FieldService — `getFieldsByAgronomist(userId)` with access check
- [ ] T029 Implement FieldController — GET `/v1/fields` (returns FieldSummary list)
- [ ] T030 Create ObservationCreateRequest DTO with @Valid annotations (cropId required, observedAt required, growthStage required)
- [ ] T031 Implement ObservationService — `createObservation(fieldId, dto, userId)` with validation + audit
- [ ] T032 Implement ObservationService — `getObservationHistory(fieldId, userId)` with access check
- [ ] T033 Implement ObservationController — POST `/v1/fields/{fieldId}/observations` → 201
- [ ] T034 Implement ObservationController — GET `/v1/fields/{fieldId}/observations` → 200
- [ ] T035 [P] Field access guard — verify agronomist owns the field (return 403 otherwise)

### 3.2 Android

- [ ] T036 Implement FieldsApiService (Retrofit interface: getFields, getObservations, createObservation)
- [ ] T037 Implement LoginActivity logic — call auth API, store token, navigate to dashboard
- [ ] T038 Implement AgronomistWorkspaceActivity — load fields, show dashboard cards with real data
- [ ] T039 Implement MyFieldsScreen — list fields from API with crop/status info
- [ ] T040 Implement CreateObservationScreen — form with validation, submit to API
- [ ] T041 Implement ObservationHistoryScreen — chronological list for selected field
- [ ] T042 Wire navigation: Dashboard → Fields → Observation form / History

**Checkpoint**: Full flow works end-to-end: login → see fields → create observation → see in history.

---

## Phase 4: User Story 2 — Generate Yield Forecast (P2)

**Goal**: Agronomist selects field+crop, runs forecast, sees result with confidence and source data reference.

**Independent Test**: Agronomist can trigger forecast → see yield prediction or "insufficient data" message.

### 4.1 ML Pipeline

- [ ] T043 Prepare seed training data (historical yields + weather + observations for demo fields)
- [ ] T044 Implement training script — RandomForestRegressor on seed data
- [ ] T045 Export trained model as `demo-model.joblib` to `ml/artifacts/`
- [ ] T046 [P] Write model validation test (predict on holdout, check reasonable range)

### 4.2 Backend

- [ ] T047 Implement ModelArtifactLoader — load .joblib model at startup via ProcessBuilder/Python bridge OR implement equivalent Java-based prediction
- [ ] T048 Implement ForecastService — `checkSufficientData(fieldId, cropId)` → returns missing categories or OK
- [ ] T049 Implement ForecastService — `generateForecast(fieldId, cropId, userId)` → invoke model, save result + audit
- [ ] T050 Implement ForecastController — POST `/v1/fields/{fieldId}/forecasts` → 201 or 409 (missing data)
- [ ] T051 Implement ForecastController — GET `/v1/fields/{fieldId}/forecasts` → forecast history
- [ ] T052 [P] Handle 503 when model artifact is unavailable

### 4.3 Android

- [ ] T053 Implement ForecastApiService (Retrofit: createForecast, getForecastHistory)
- [ ] T054 Implement ForecastLaunchScreen — select crop, trigger forecast, show loading
- [ ] T055 Implement ForecastResultScreen — display yield value, date, model version, input summary
- [ ] T056 Implement InsufficientDataDialog — show missing data categories from 409 response
- [ ] T057 Wire navigation: Fields → Forecast launch → Result

**Checkpoint**: Forecast generation works end-to-end with demo model. Insufficient data case handled gracefully.

---

## Phase 5: User Story 3 — Reports & Forecast History (P3)

**Goal**: Agronomist views dashboard with summary, browses forecast history with filters.

**Independent Test**: Agronomist opens dashboard → sees field count, latest forecasts, weather block. Can filter history.

### 5.1 Backend

- [ ] T058 Implement DashboardService — aggregate fieldCount, activeForecastCount, latestForecasts, weather summary
- [ ] T059 Implement DashboardController — GET `/v1/dashboard` → DashboardResponse
- [ ] T060 Implement WeatherController — GET `/v1/weather/summary` → latest imported weather data
- [ ] T061 [P] Add filtering to GET `/v1/fields/{fieldId}/forecasts` (query params: cropId, dateFrom, dateTo)

### 5.2 Android

- [ ] T062 Implement DashboardApiService (Retrofit: getDashboard, getWeatherSummary)
- [ ] T063 Update AgronomistWorkspaceActivity — populate with real dashboard data (field count, latest forecasts, weather)
- [ ] T064 Implement ForecastHistoryScreen — list with filters (field, crop, period)
- [ ] T065 Implement ForecastDetailCard — show input data, yield value, date
- [ ] T066 Wire navigation: Dashboard weather block, Forecasts → History → Detail

**Checkpoint**: Dashboard shows real aggregated data. Forecast history browsable with filters.

---

## Phase 6: Testing

### 6.1 Backend Unit Tests

- [ ] T067 [P] JwtTokenServiceTest — generation, validation, expiry, invalid token
- [ ] T068 [P] ObservationServiceTest — validation rules, access check, audit creation
- [ ] T069 [P] ForecastServiceTest — sufficient data check, model invocation mock, result mapping
- [ ] T070 [P] FieldServiceTest — agronomist access filter, empty result

### 6.2 Integration Tests (Spring Boot Test + TestContainers)

- [ ] T071 AuthControllerIntegrationTest — login success, invalid credentials, lockout
- [ ] T072 ObservationControllerIntegrationTest — create, list, validation error, access denied
- [ ] T073 ForecastControllerIntegrationTest — generate success, insufficient data (409), model unavailable (503)
- [ ] T074 DashboardControllerIntegrationTest — aggregation correctness

### 6.3 Migration Tests

- [ ] T075 Verify all Flyway migrations apply cleanly on empty PostgreSQL (via TestContainers)
- [ ] T076 Verify seed data (V9) is queryable after migration

---

## Phase 7: Observability & Hardening

- [ ] T077 [P] Configure Spring Boot Actuator (health, metrics endpoints)
- [ ] T078 [P] Add structured logging (userId, fieldId in MDC) for key operations
- [ ] T079 [P] Configure CORS for mobile client
- [ ] T080 Add rate limiting for login endpoint (Spring Security or custom filter)
- [ ] T081 [P] Ensure all API errors use standardized ApiError format (no stack traces in response)

---

## Phase 8: Documentation & Release

- [ ] T082 Update `quickstart.md` — verified local setup instructions
- [ ] T083 [P] Verify OpenAPI contract matches actual implementation
- [ ] T084 [P] Build release APK and verify on physical Android device
- [ ] T085 Prepare demo seed data for thesis defense presentation

---

## Dependencies & Execution Order

### Phase Dependencies

```
Phase 1 (Setup) ──── DONE
     │
Phase 2 (Foundation) ──── BLOCKS ALL user stories
     │
     ├── Phase 3 (US1: Observations) ─── P1, start first
     │        │
     │        ├── Phase 4 (US2: Forecasts) ─── depends on fields/observations existing
     │        │        │
     │        │        └── Phase 5 (US3: Dashboard/History) ─── depends on forecasts existing
     │        │
     │        └── Phase 6.1-6.2 (Tests) ─── can start after US1 backend is done
     │
     └── Phase 4.1 (ML Pipeline) ─── can run in PARALLEL with Phase 3
```

### Parallel Opportunities

- **T006–T013** (migrations): sequential (Flyway ordering), but can be written in parallel
- **Phase 3.1 + Phase 3.2**: backend and Android can develop in parallel against contract
- **Phase 4.1** (ML): fully independent, can run alongside Phase 3
- **Phase 6** (tests): can start as soon as corresponding service code exists
- **Phase 7** (observability): independent, can happen anytime after Phase 2

### Critical Path

```
T006-T013 (migrations) → T016-T019 (auth) → T028-T035 (observation backend) → T047-T052 (forecast backend) → T058-T061 (dashboard backend) → T067-T076 (tests)
```

---

## Summary

| Phase | Tasks | Done | Remaining |
|-------|-------|------|-----------|
| 1. Setup | 5 | 5 | 0 |
| 2. Foundation | 16 | 6 | 10 |
| 3. US1 Observations | 15 | 0 | 15 |
| 4. US2 Forecasts | 15 | 0 | 15 |
| 5. US3 Dashboard | 9 | 0 | 9 |
| 6. Testing | 10 | 0 | 10 |
| 7. Observability | 5 | 0 | 5 |
| 8. Documentation | 4 | 0 | 4 |
| **Total** | **79** | **11** | **68** |
