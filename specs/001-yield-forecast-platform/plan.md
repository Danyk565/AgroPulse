# Plan: 001-yield-forecast-platform

**Spec**: `specs/001-yield-forecast-platform/spec.md`  
**Created**: 2026-05-06  
**Status**: Active

---

## Summary

1. **Что**: MVP-платформа прогнозирования урожайности — Android-клиент + Spring Boot API + PostgreSQL + offline ML pipeline.
2. **Почему**: Агрономы ведут записи на бумаге/Excel, теряют данные, не имеют инструмента предиктивного анализа.
3. **Ключевые решения**: единственная роль (Агроном) в MVP; метеоданные через ручной импорт; ML-модель загружается как артефакт при старте backend.
4. **Кто затронут**: агрономы одного предприятия (десятки пользователей, десятки полей).
5. **Результат**: рабочий кабинет агронома с вводом наблюдений, прогнозами и историей.

---

## Scope (Boundaries)

**В скоупе MVP:**
- Аутентификация (login/JWT)
- Дашборд агронома
- Просмотр полей и культур
- CRUD наблюдений
- Генерация прогноза урожайности
- Просмотр истории прогнозов
- Базовый погодный блок (из импортированных данных)

**Вне скоупа MVP:**
- Административный кабинет (CRUD пользователей, полей, культур)
- Разделение ролей (Руководитель, Администратор)
- Автоматическая интеграция с метеосервисами
- Черновики/offline-режим
- Push-уведомления
- Экспорт отчётов
- Отслеживание качества прогнозов (факт vs прогноз)

---

## Technical Context

| Parameter | Value |
|-----------|-------|
| Language/Version | Java 17 (backend), Java 11+ / Kotlin (Android), Python 3.11 (ML) |
| Backend Framework | Spring Boot 3.5, Spring Web, Spring Security, Spring Data JPA |
| Mobile Framework | Android SDK API 24+, Retrofit, OkHttp, Material 3 |
| Database | PostgreSQL 15+ |
| Migrations | Flyway |
| Auth | JWT (jjwt 0.12.x), bcrypt |
| ML | scikit-learn, pandas, numpy, joblib artifacts |
| Testing | JUnit 5, Spring Boot Test, Mockito |
| Target Platform | Android mobile + JVM backend on Linux |
| Performance Goals | API p95 < 500ms, forecast < 10s, observation save < 2s |
| Scale | 50 concurrent users, 100 fields, single enterprise |

---

## Technical Approach

### Architecture Layers

| Layer | Backend Path | Responsibility |
|-------|-------------|----------------|
| Controller | `backend/src/main/java/com/agropulse/{module}/controller/` | HTTP routing, request validation, DTO mapping |
| DTO | `backend/src/main/java/com/agropulse/{module}/dto/` | Request/Response objects, validation annotations |
| Service | `backend/src/main/java/com/agropulse/{module}/service/` | Business logic, transaction boundaries |
| Repository | `backend/src/main/java/com/agropulse/{module}/repository/` | JPA data access |
| Entity | `backend/src/main/java/com/agropulse/{module}/model/` | JPA entities, domain constraints |
| Security | `backend/src/main/java/com/agropulse/auth/` | JWT, filters, SecurityConfig |
| Config | `backend/src/main/resources/` | application.yml, Flyway migrations |

### Data Flow

```
Android App
  → Retrofit HTTP call (with JWT in Authorization header)
    → Spring Security filter (validate JWT)
      → @RestController (parse DTO, validate @Valid)
        → Service (@Transactional business logic)
          → Repository (JPA/PostgreSQL)
          → [Optional] ModelArtifactLocator (for forecasts)
        ← Service returns domain object
      ← Controller maps to Response DTO
    ← JSON response
  ← Retrofit callback → UI update
```

### Transaction Boundaries

| Operation | Transactional? | Reason |
|-----------|---------------|--------|
| Create Observation | Yes | Observation + AuditRecord in single tx |
| Generate Forecast | Yes | Forecast + input snapshot + AuditRecord |
| Login | No | Read-only user lookup + JWT generation |
| List Fields/Observations | No | Read-only queries |

### Idempotency

- POST `/v1/fields/{fieldId}/observations` — не идемпотентен (multiple observations per day allowed)
- POST `/v1/fields/{fieldId}/forecasts` — не идемпотентен (каждый запуск создаёт новый прогноз)
- POST `/v1/auth/login` — идемпотентен (возвращает новый token без side effects)

### Immutable Fields (after creation)

| Entity | Immutable Fields |
|--------|-----------------|
| Observation | `fieldId`, `cropId`, `observedAt`, `createdByUserId` |
| Forecast | `fieldId`, `cropId`, `requestedByUserId`, `forecastDate` |
| AuditRecord | all fields (append-only) |

---

## Data & API Changes

### Database Migrations

| File | Description |
|------|-------------|
| `V2__create_users_table.sql` | users table with role, status, password_hash, failed_attempts, lock_until |
| `V3__create_fields_and_crops.sql` | fields, crops, field_crop_assignments tables |
| `V4__create_observations.sql` | observations table with FK to fields, crops, users |
| `V5__create_weather_and_import.sql` | weather_snapshots, import_batches tables |
| `V6__create_forecasts.sql` | yield_forecasts table with status, model_version, input_summary |
| `V7__create_reports_and_audit.sql` | reports, audit_records tables |
| `V8__create_soil_and_operations.sql` | soil_samples, soil_sample_results, field_operations, crop_normatives, nutrient_removal_norms |
| `V9__seed_reference_data.sql` | Initial crops, fields, historical yields for MVP demo |

All migrations include corresponding rollback comments (Flyway doesn't support down by default — rollback DDL documented in comments).

### API Routes

| Method | Path | Success | Error Codes | Story |
|--------|------|---------|-------------|-------|
| POST | `/v1/auth/login` | 200 | 401, 423 (locked) | US1 |
| GET | `/v1/me` | 200 | 401 | US1 |
| GET | `/v1/dashboard` | 200 | 401 | US3 |
| GET | `/v1/fields` | 200 | 401 | US1 |
| GET | `/v1/fields/{id}/observations` | 200 | 401, 403, 404 | US1 |
| POST | `/v1/fields/{id}/observations` | 201 | 400, 401, 403, 404 | US1 |
| GET | `/v1/fields/{id}/forecasts` | 200 | 401, 403, 404 | US2, US3 |
| POST | `/v1/fields/{id}/forecasts` | 201 | 401, 403, 409, 503 | US2 |
| GET | `/v1/weather/summary` | 200 | 401 | US3 |

### Events / Messaging

Not required in MVP. No async messaging or event bus.

---

## Risks & Mitigation

| Risk | Probability | Impact | Mitigation | Rollback |
|------|-------------|--------|------------|----------|
| ML model accuracy insufficient for demo | Medium | Medium | Use synthetic/historical data to train a reasonable demo model; clearly label as "demo" | Remove forecast feature from navigation, keep observations |
| Weather data unavailable for forecast | High (no API yet) | Medium | Seed weather data manually; abstract WeatherDataProvider interface | Forecast shows "insufficient data" gracefully |
| Android UI performance in field conditions | Low | High | Test on mid-range devices; minimize network calls; cache field list | Simplify UI, remove animations |
| JWT token handling edge cases on mobile | Medium | Low | Implement token refresh interceptor; test expiry scenarios | Redirect to login on any auth failure |
| Database schema changes during development | Medium | Low | Flyway versioned migrations; no manual DDL | Revert migration, redeploy previous version |

---

## Testing Strategy

### Unit Tests

| Target | File | What to test |
|--------|------|-------------|
| JwtTokenService | `auth/JwtTokenServiceTest.java` | Token generation, validation, expiry, claims extraction |
| ObservationService | `observation/ObservationServiceTest.java` | Validation rules, field access check, audit logging |
| ForecastService | `forecast/ForecastServiceTest.java` | Sufficient data check, model invocation, result mapping |
| SecurityConfig | `auth/SecurityConfigTest.java` | Public vs protected endpoints, role enforcement |

### Integration / API Tests

| Test | Covers Story | Endpoint |
|------|-------------|----------|
| LoginFlowTest | US1 | POST /v1/auth/login |
| CreateObservationTest | US1 | POST /v1/fields/{id}/observations |
| ObservationHistoryTest | US1 | GET /v1/fields/{id}/observations |
| GenerateForecastTest | US2 | POST /v1/fields/{id}/forecasts |
| ForecastInsufficientDataTest | US2 | POST /v1/fields/{id}/forecasts → 409 |
| DashboardTest | US3 | GET /v1/dashboard |
| ForecastHistoryTest | US3 | GET /v1/fields/{id}/forecasts |

### Migration Tests

- Verify all migrations apply cleanly on empty database
- Verify seed data is queryable after V9

---

## Observability

### Logging

| Level | When |
|-------|------|
| INFO | User login (userId, success/failure) |
| INFO | Observation created (fieldId, userId) |
| INFO | Forecast generated (fieldId, cropId, yieldValue) |
| WARN | Forecast blocked — insufficient data (fieldId, missingData) |
| WARN | Failed login attempt (login, attempt count) |
| ERROR | ML model load failure |
| ERROR | Unhandled exceptions |

### Metrics (Spring Boot Actuator)

- `agropulse_auth_login_total{status=success|failure|locked}` — login attempts
- `agropulse_observations_created_total{fieldId}` — observation creation
- `agropulse_forecasts_generated_total{status=success|insufficient_data|error}` — forecast generation
- `agropulse_api_request_duration_seconds{endpoint, method, status}` — standard request duration

### Health Checks

- `/actuator/health` — DB connectivity, ML model loaded

---

## Dependencies & Coordination

- **No external team dependencies** — single-developer project (course work)
- **ML pipeline**: must produce `demo-model.joblib` before backend forecast feature can be tested end-to-end
- **Seed data**: must be prepared before Android client can show meaningful content
- **OpenAPI contract** (`contracts/agropulse-api.yaml`): source of truth for Android ↔ Backend integration

---

## Open Questions

| # | Question | Status |
|---|----------|--------|
| 1 | Какой метеосервис использовать для автоматической загрузки данных? | TBD — отложено на PMVP |
| 2 | Нужно ли поддерживать offline-ввод наблюдений в MVP? | Нет — PMVP (черновики) |
| 3 | Какой формат CSV/JSON для ручного импорта метеоданных? | Определить при реализации ImportBatch |

---

## Implementation Notes

See [tasks.md](./tasks.md) for detailed task breakdown by phases.

**Execution strategy**: Incremental delivery by User Story. After foundation is ready, each story delivers independent value:
- US1 (Observations) → минимальный рабочий продукт
- US2 (Forecasts) → ключевая ценность
- US3 (History/Dashboard) → удобство работы
