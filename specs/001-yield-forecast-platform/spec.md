# Feature Specification: AgroPulse Yield Forecast Platform

**Feature Branch**: `master`  
**Created**: 2026-05-03  
**Updated**: 2026-06-20  
**Status**: Draft  
**Input**: User description: "AgroPulse as a mobile-first system for collecting field observations, maintaining agronomic data, generating yield forecasts, and separating scope into MVP and PMVP while following the agreed mobile client + backend + offline model training architecture."

**Reference of record (ВКР)**: `D:\Repositories\cursovoy\Abdushaev_VKR_GOST.pdf` — «Информационная система прогнозирования роста и урожайности сельскохозяйственных культур» (Абдушаев Д. А., КГУ, 2026). Этот документ является источником **полного** набора требований к системе. Раздел [VKR Full-Scope Requirements](#vkr-full-scope-requirements-источник-вкр) ниже фиксирует требования, которые предыдущая редакция спецификации откладывала в PMVP, но которые ВКР предписывает как обязательные.

**Готовность реализации**: текущее состояние кода относительно требований ВКР оценено в [vkr-readiness.md](./vkr-readiness.md) (на дату 2026-06-20 готова только подсистема аутентификации/профиля и схема БД; целевая функция — прогноз урожайности — не реализована).

---

## Architecture

### System Overview

AgroPulse — трёхкомпонентная система для прогнозирования урожайности сельскохозяйственных культур.

```
┌──────────────────┐       HTTPS/JWT        ┌──────────────────────┐
│  Android Client  │ ◄────────────────────► │   Spring Boot API    │
│  (Java/Kotlin)   │                        │   (Java 17, монолит) │
└──────────────────┘                        └──────────┬───────────┘
                                                       │
                                            ┌──────────▼───────────┐
                                            │     PostgreSQL       │
                                            │  (operational data)  │
                                            └──────────────────────┘

┌─────────��────────┐       .joblib artifact
│  ML Pipeline     │ ──────────────────────► Backend loads model at startup
│  (Python 3.11)   │
└──────────────────┘

┌──────────────────┐       TBD integration
│  Weather Service │ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ► Backend (import batch)
│  (external, TBD) │
└──────────────────┘
```

### Technology Stack

| Компонент | Технология | Версия |
|-----------|-----------|--------|
| Mobile client | Android SDK, Java/Kotlin, Material 3 | API 24+ (target 36) |
| HTTP client | Retrofit + OkHttp | latest stable |
| Backend | Spring Boot, Spring Web, Spring Security, Spring Data JPA | 3.5.x |
| Database | PostgreSQL | 15+ |
| Migrations | Flyway | latest stable |
| Auth | JWT (jjwt) | 0.12.x |
| ML training | Python, scikit-learn, pandas, numpy | Python 3.11 |
| Model format | joblib / pkl | — |

### Deployment Model

- **MVP**: single-instance backend (монолит), одна БД PostgreSQL, один Android APK
- **Масштаб**: одно сельскохозяйственное предприятие, десятки пользователей, десятки полей
- **ML model**: обучается offline, артефакт загружается backend'ом при старте

### Base Path

Все API-эндпоинты используют префикс `/v1/`. Полный формат: `/v1/{resource}`.

---

## Roles & Access

ВКР (раздел 1.3.9) определяет **двух акторов**: Агроном и Администратор. Обе роли входят в полный объём системы. Роль Руководитель остаётся направлением развития (PMVP).

| Роль | Доступ |
|------|--------|
| Агроном | Авторизация; управление полями и культурами; привязка культур к полям; ввод агрономических данных и наблюдений; загрузка исторической урожайности; запуск прогноза урожайности; формирование и просмотр отчётов; просмотр погоды и истории |
| Администратор | Авторизация; управление учётными записями (создание, редактирование, блокировка/разблокировка, сброс пароля, удаление); просмотр журнала аудита с фильтрацией; настройка интеграции с метеосервисом |
| Руководитель (PMVP) | Просмотр сводных отчётов и аналитики без права ввода данных |

> Примечание по готовности: в коде роль Агронома реализована частично (вход + профиль), административные экраны (`UsersActivity`, `AuditActivity`) присутствуют как заглушки без серверного API. См. [vkr-readiness.md](./vkr-readiness.md).

---

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Capture Field Observations (Priority: P1)

Агроном авторизуется в системе, выбирает поле и культуру, вносит актуальные наблюдения по состоянию посевов и сохраняет их в единой истории без бумажного дублирования.

**Why this priority**: Без оперативного и централизованного ввода полевых данных система не создаёт базовую ценность и не может поддерживать дальнейший анализ.

**Independent Test**: История наблюдений считается работоспособной, если агроном может выбрать поле, внести показатели и затем открыть сохранённую запись в журнале наблюдений.

**Acceptance Scenarios**:

1. **Given** у агронома есть доступ к своим полям, **When** он выбирает поле и заполняет обязательные показатели наблюдения, **Then** система сохраняет запись и подтверждает успешное сохранение.
2. **Given** по полю уже есть предыдущие записи, **When** агроном открывает историю наблюдений, **Then** система показывает сохранённые наблюдения в хронологическом порядке.

---

### User Story 2 - Generate Yield Forecast (Priority: P2)

Агроном или руководитель выбирает поле и культуру и получает прогноз урожайности на основе накопленных наблюдений, исторических данных и внешних факторов.

**Why this priority**: Прогноз урожайности является основной целевой функцией системы и превращает собранные данные в практическое решение для планирования.

**Independent Test**: Сценарий считается завершённым, если пользователь может выбрать поле, запустить расчёт и увидеть результат прогноза с датой расчёта и исходными параметрами.

**Acceptance Scenarios**:

1. **Given** по выбранному полю есть достаточно данных для расчёта, **When** пользователь запускает формирование прогноза, **Then** система отображает ожидаемую урожайность и сохраняет результат в истории прогнозов.
2. **Given** по выбранному полю не хватает обязательных данных, **When** пользователь запускает формирование прогноза, **Then** система сообщает, каких данных не хватает, и не создаёт прогноз.

---

### User Story 3 - Review Reports And Forecast History (Priority: P3)

Агроном просматривает ранее сформированные прогнозы и свои накопленные данные по полям, чтобы оценивать динамику состояния посевов и принимать решения без повторного ручного пересчёта.

**Why this priority**: После ввода наблюдений и получения прогноза агроному нужен собственный рабочий кабинет, в котором видна история изменений и результатов по его участкам.

**Independent Test**: Сценарий считается завершённым, если агроном может открыть список ранее сформированных результатов, выбрать нужный период и просмотреть детали прогноза по полю.

**Acceptance Scenarios**:

1. **Given** в системе есть сохранённые прогнозы, **When** агроном открывает историю прогнозов, **Then** система показывает список результатов с фильтрацией по полю, культуре и периоду.
2. **Given** агроном выбрал конкретный прогноз, **When** он открывает его карточку, **Then** система показывает ключевые входные данные, итоговый прогноз и дату формирования.

---

### User Story 4 - Maintain Reference Data (Priority: P4)

Администратор или уполномоченный специалист поддерживает в актуальном состоянии справочники полей и культур, а также исторические показатели, чтобы прогнозирование выполнялось на корректной основе.

**Why this priority**: Этот сценарий важен для устойчивой эксплуатации, но не должен блокировать первую реализацию кабинета агронома, если начальные данные могут быть подготовлены заранее.

**Independent Test**: Сценарий считается завершённым, если пользователь с соответствующими правами может добавить или изменить поле, культуру и историческую запись урожайности, после чего эти данные доступны в связанных сценариях.

**Acceptance Scenarios**:

1. **Given** у пользователя есть права на администрирование данных, **When** он создаёт новое поле или культуру с обязательными атрибутами, **Then** запись становится доступной для выбора в рабочих сценариях.
2. **Given** исторические показатели урожайности загружены или введены вручную, **When** пользователь открывает карточку поля и культуры, **Then** система показывает доступную историю для последующего анализа и прогнозирования.

---

### Edge Cases

| Ситуация | Поведение системы |
|----------|-------------------|
| Агроном пытается сохранить наблюдение с пропущенными обязательными показателями | Backend возвращает 400 с перечнем отсутствующих полей. Мобильный клиент показывает валидационные ошибки у конкретных полей формы. Запись не сохраняется. |
| Повторный ввод наблюдения за ту же дату и то же поле | Система разрешает несколько наблюдений в один день (например, утреннее и вечернее). Уникальность не по дате, а по `id`. |
| Данных о погоде или исторической урожайности недостаточно для расчёта прогноза | Backend возвращает 409 Conflict с полем `missingData[]`, перечисляющим недостающие категории. Клиент показывает понятное сообщение без технических деталей. |
| Потеря соединения в момент отправки данных с мобильного устройства | Retrofit возвращает ошибку сети. Клиент показывает toast/snackbar «Нет соединения, попробуйте позже». Данные формы сохраняются локально до успешной отправки (PMVP: полноценные черновики). |
| Пользователь открывает прогноз по полю, к которому у него больше нет доступа | Backend возвращает 403 Forbidden. Клиент показывает сообщение «Доступ к этому полю ограничен» и возвращает на список полей. |
| JWT-токен истёк во время работы | OkHttp interceptor пытается обновить токен через refresh endpoint. Если refresh тоже истёк — перенаправление на экран логина. |
| Прогноз запускается, но ML-модель недоступна (артефакт не загружен) | Backend возвращает 503 Service Unavailable. Клиент показывает «Сервис прогнозирования временно недоступен». |

---

## Release Scope

> **Согласование с ВКР (2026-06-20)**: разбиение MVP/PMVP ниже отражает приоритеты внедрения, но **не сужает** обязательный объём. Все возможности, перечисленные в [VKR Full-Scope Requirements](#vkr-full-scope-requirements-источник-вкр) (FR-021…FR-036), входят в полный объём системы по требованиям ВКР. Если возникает конфликт, приоритет имеет полный объём ВКР; разбиение MVP/PMVP служит лишь порядком разработки.

### MVP

- Авторизация агронома и вход в персональный рабочий кабинет.
- Просмотр закреплённых за агрономом полей и культур.
- Ввод, просмотр и хранение полевых наблюдений.
- Просмотр доступной истории наблюдений по своим полям.
- Использование заранее подготовленных исходных данных для прогноза.
- Формирование прогноза урожайности по выбранному полю и культуре.
- Просмотр истории прогнозов и базовых отчётов по своим полям.
- Базовый дашборд с погодным блоком (данные из заранее импортированных записей).

### PMVP

- Полноценный административный кабинет для управления пользователями, полями, культурами и историческими данными.
- Разделение интерфейсов по ролям для агронома, руководителя и администратора.
- Расширенные уведомления о критических отклонениях и готовности новых прогнозов.
- Черновики наблюдений и более устойчивый сценарий работы при нестабильной связи.
- Расширенная аналитика по динамике полей, сезонам и качеству прогнозов.
- Экспорт и распространение отчётов в удобных форматах для руководства.
- Отслеживание качества прогнозов на основе фактических результатов сезона.
- Рекомендации по дальнейшим действиям на основе выявленных отклонений и исторических паттернов.
- Интеграция с метеосервисом в реальном времени.

---

## Integrations

### Weather Service (TBD)

**Статус**: Провайдер метеоданных не выбран. Архитектура предусматривает абстрактный интерфейс.

**Абстрактный контракт:**

```java
public interface WeatherDataProvider {
    /**
     * Получить метеоданные для координат поля за указанный период.
     */
    List<WeatherSnapshot> fetchWeatherData(
        double latitude, double longitude,
        LocalDate from, LocalDate to
    );

    /**
     * Проверить доступность сервиса.
     */
    boolean isAvailable();
}
```

**Текущее решение для MVP**: метеоданные загружаются вручную через импорт (ImportBatch) — парсинг CSV/JSON файлов с метеостанций. Автоматическая интеграция с внешним API откладывается до выбора провайдера.

**Критерии выбора провайдера (для будущего решения)**:
- Покрытие территории РФ (сельскохозяйственные регионы)
- Гранулярность: дневные данные минимум, почасовые желательно
- Параметры: температура, влажность, осадки, скорость ветра, солнечная радиация
- Стоимость API для объёма MVP (десятки полей, ежедневный запрос)
- Наличие исторических данных за 3-5 лет

---

## API Contracts Summary

Base path: `/v1/`

| Method | Endpoint | Назначение |
|--------|----------|-----------|
| POST | `/v1/auth/login` | Аутентификация, получение JWT |
| GET | `/v1/me` | Профиль текущего пользователя |
| GET | `/v1/dashboard` | Данные дашборда агронома |
| GET | `/v1/fields` | Поля, закреплённые за агрономом |
| GET | `/v1/fields/{fieldId}/observations` | История наблюдений по полю |
| POST | `/v1/fields/{fieldId}/observations` | Создание наблюдения |
| GET | `/v1/fields/{fieldId}/forecasts` | История прогнозов по полю |
| POST | `/v1/fields/{fieldId}/forecasts` | Запуск расчёта прогноза |
| GET | `/v1/weather/summary` | Метеосводка для дашборда |

Полная OpenAPI-спецификация: [contracts/agropulse-api.yaml](./contracts/agropulse-api.yaml)

---

## UX Direction

### Visual Style

- Визуальная основа первой версии должна опираться на спокойную природную палитру с доминированием тёмно-зелёных, светло-зелёных и нейтральных светлых тонов.
- Интерфейс должен быть визуально лёгким, с крупными заголовками, контрастными primary-кнопками и карточной компоновкой ключевых блоков.
- Стилистическим референсом для первой версии являются экраны авторизации, главного меню и профиля из материалов `D:\Repositories\cursovoy`, без переноса административных сценариев в MVP.
- Интерфейс должен избегать перегруженности таблицами на основных пользовательских маршрутах агронома и отдавать приоритет кратким сводкам, карточкам и простым спискам.

### Agronomist Workspace Screens

- **Экран авторизации**: информационный блок о системе и компактная форма входа без лишних действий и вторичных сценариев.
- **Главный экран агронома**: сводка по закреплённым полям, последние прогнозы, погодный блок, быстрый переход к вводу наблюдения и созданию нового прогноза.
- **Экран моих полей**: список полей агронома с кратким состоянием, культурой текущего сезона и быстрым входом в детали.
- **Экран наблюдений**: форма ввода наблюдения и история последних записей по выбранному полю.
- **Экран прогноза**: запуск расчёта, отображение результата и просмотр истории прогнозов по полю.
- **Экран профиля**: данные текущего пользователя, статус доступа и базовые действия, относящиеся к личной учётной записи.

### Navigation Principles

- Основная навигация MVP должна строиться вокруг рабочих задач агронома, а не вокруг административной структуры системы.
- В состав первичной навигации рекомендуется включить разделы `Главная`, `Мои поля`, `Наблюдения`, `Прогнозы`, `Погода`, `Профиль`.
- Главный экран должен давать доступ к основным действиям не более чем в два касания от момента входа в систему.
- Критически важные действия, такие как ввод наблюдения и запуск прогноза, должны быть визуально выделены и доступны без перехода в глубокие вложенные разделы.

---

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: System MUST authenticate users via login/password and issue JWT tokens for session management.
- **FR-002**: System MUST provide an agronomist-focused workspace that opens after authentication and shows the data and actions relevant to that user.
- **FR-003**: System MUST allow an agronomist to view the fields and crops assigned or available to that agronomist for operational work.
- **FR-004**: System MUST allow the initial release to operate with preconfigured reference data without requiring a full administrative interface.
- **FR-005**: System MUST allow agronomists to record field observations linked to a specific field, crop, and observation date.
- **FR-006**: System MUST validate required observation inputs before saving and return clear feedback when the record is incomplete or inconsistent.
- **FR-007**: System MUST preserve a chronological history of observations for each field and crop combination.
- **FR-008**: System MUST allow the forecasting workflow to use historical yield records that are available for each field and crop.
- **FR-009**: System MUST collect and retain external contextual data required to support forecast calculation for a selected field and period.
- **FR-010**: System MUST calculate a yield forecast when sufficient input data is available for the selected field and crop.
- **FR-011**: System MUST prevent forecast creation when mandatory source data is missing and return a structured explanation of what is missing.
- **FR-012**: System MUST store each generated forecast together with the calculation date and the source context used for that result.
- **FR-013**: Users MUST be able to review forecast history and filter results by field, crop, and reporting period.
- **FR-014**: System MUST present a structured report that combines current field condition, recent observations, and forecast result.
- **FR-015**: System MUST keep an auditable record of key user actions that affect observations and forecast results.
- **FR-016**: System MUST support the MVP scope listed in this specification as the minimum releasable product.
- **FR-017**: System MUST treat the PMVP scope listed in this specification as deferred functionality that does not block initial release readiness.
- **FR-018**: System MUST support a later expansion to an administrative workspace for maintaining users, reference data, and historical source data.
- **FR-019**: System MUST refresh JWT access tokens transparently when they expire, using a refresh token mechanism.
- **FR-020**: System MUST restrict field data access so that an agronomist can only see fields assigned to them.

### VKR Full-Scope Requirements (источник: ВКР) {#vkr-full-scope-requirements-источник-вкр}

Следующие требования прямо предписаны пояснительной запиской ВКР (разделы 1.3.2–1.3.4, 1.3.9, 3.2, 3.3) и являются **обязательными** для полного соответствия. Часть из них ранее проходила как PMVP — здесь они подняты до обязательного объёма.

**Справочники и управление данными:**

- **FR-021**: Агроном MUST be able to create, edit, and delete fields with attributes: name, geographic coordinates, area, and soil type. (ВКР UC «Управлять полями»)
- **FR-022**: Агроном MUST be able to maintain a crop catalogue (create/edit/delete) with attributes: name, variety, and agronomic characteristics. (ВКР UC «Управлять культурами»)
- **FR-023**: System MUST allow linking a crop to a specific field with the sowing year and the planned harvest date. (ВКР раздел 1.3.2)
- **FR-024**: Агроном MUST be able to enter agronomic activity data — fertilizer application, irrigation, pesticide treatment, and agrochemical analysis results — linked to a field and crop, with validation that rejects incomplete or malformed records. (ВКР UC «Ввести агрономические данные»)
- **FR-025**: System MUST allow loading and storing historical yield records per field and crop, including manual entry and file import, with format validation. (ВКР UC «Загрузить историческую урожайность»)

**Метеоданные:**

- **FR-026**: System MUST automatically fetch and integrate current and historical weather data (temperature, precipitation, humidity, wind speed) from an external weather service over HTTPS. (ВКР разделы 1.3.2, 1.3.5; кандидаты-провайдеры: OpenWeatherMap, Weatherbit)
- **FR-027**: System MUST display a clear error message and continue operating in a degraded mode when the external weather service is unavailable. (ВКР альт. поток А2)
- **FR-028**: Администратор MUST be able to configure the weather-service integration (service URL, access key, request parameters) and the system MUST persist these settings. (ВКР UC «Настроить интеграцию с метеосервисом»)

**Прогнозирование и отчёты:**

- **FR-029**: System MUST compute the yield forecast from accumulated data (historical yield, weather, field, and agronomic inputs) for the selected field and crop. The **primary, live model** is a transparent, explainable formula computed in the backend:
  `прогноз = базовая_урожайность × погодный_коэф × агро_коэф`, где базовая_урожайность — взвешенное среднее по `yield_history` (поле+культура), погодный_коэф — отклонение осадков и температуры сезона от нормы, агро_коэф — внесённые удобрения/орошение относительно норматива выноса. При отсутствии обязательных данных модель возвращает структурированный `missingData[]` (см. FR-011).
- **FR-029a**: System MUST additionally ship a reference machine-learning model — scikit-learn `RandomForestRegressor` (`n_estimators=100, max_depth=10, min_samples_split=5, random_state=42`) on the 9 features of ВКР раздел 3.3.2 — trained offline (`ml/training/forecast_model.py`) and saved as `ml/artifacts/demo-model.joblib`. Этот артефакт обеспечивает паритет с методологией ВКР (раздел 3.3) и доступен бэкенду через `ModelArtifactLocator`; в MVP он не является основным источником прогноза.
- **FR-030**: System MUST produce model accuracy metrics MAE, RMSE, and R². Для эталонной RF-модели метрики вычисляются на тестовой выборке при обучении (ВКР раздел 3.3.4); для рабочей формулы метрики могут оцениваться ретроспективно на исторических данных. (ВКР раздел 1.3.4)
- **FR-031**: System SHOULD provide a short-term crop growth forecast (1–2 weeks) in addition to the end-of-season yield forecast. (ВКР раздел 1.1)
- **FR-032**: System MUST generate structured reports covering current field condition, growth progress, and predicted yield, selectable by report type and period; reports MUST be viewable and exportable. (ВКР UC «Сформировать отчёт», карта навигации 3.4.2)
- **FR-033**: System MUST visualise the dynamics of weather indicators for a field over a selected period. (ВКР раздел 1.3.4)

**Администрирование:**

- **FR-034**: Администратор MUST be able to manage user accounts: create, edit, block/unblock, reset password, and delete. (ВКР карта навигации 5.2)
- **FR-035**: System MUST record an audit trail of significant operations (login, account changes, data changes) and let an администратор view and filter it by operation type, user, and period. (ВКР UC аудита, карта навигации 5.3)
- **FR-036**: System MUST lock an account for 15 minutes after 5 consecutive failed login attempts and reject login for accounts in a BLOCKED status. (ВКР раздел 4.1.2)

### VKR Traceability

| Требование/UC ВКР | Спецификация | Статус кода (см. vkr-readiness.md) |
|-------------------|--------------|-------------------------------------|
| Авторизация (JWT, токены) | FR-001, FR-019, FR-036 | ✅ DONE |
| Управлять полями | FR-003, FR-021 | ❌ MISSING |
| Управлять культурами | FR-022 | ❌ MISSING |
| Привязка культур к полям | FR-023 | ❌ MISSING |
| Ввести агрономические данные | FR-005, FR-006, FR-024 | ❌ MISSING |
| Загрузить историческую урожайность | FR-008, FR-025 | ⚠️ только seed |
| Получить метеоданные | FR-009, FR-026, FR-027 | ❌ MISSING |
| Настроить интеграцию с метеосервисом | FR-028 | ❌ MISSING |
| Сформировать прогноз урожайности | FR-010, FR-011, FR-012, FR-029, FR-030, FR-031 | ❌ MISSING (нет модели) |
| Сформировать отчёт | FR-014, FR-032, FR-033 | ❌ MISSING |
| Управление пользователями | FR-034 | ⚠️ STUB (только UI) |
| Журнал аудита | FR-015, FR-035 | ⚠️ STUB (только UI) |

### Non-Functional Requirements

#### Performance

- **NFR-001**: API response time for read endpoints (fields list, observations history, forecasts) MUST NOT exceed 500ms at p95 under normal load (up to 50 concurrent users).
- **NFR-002**: Observation save (POST) MUST complete within 2 seconds including validation and persistence.
- **NFR-003**: Forecast generation MUST complete within 10 seconds for MVP-sized datasets (up to 5 years of history per field).
- **NFR-004**: Mobile app cold start to interactive dashboard MUST NOT exceed 5 seconds on mid-range Android devices (API 28+).

#### Reliability

- **NFR-005**: System MUST remain operational with 99% uptime during agricultural season (April–October).
- **NFR-006**: Database MUST be backed up daily with point-in-time recovery capability.
- **NFR-007**: ML model unavailability MUST NOT affect other system functions (observations, field browsing).

#### Security

- **NFR-008**: Passwords MUST be stored using bcrypt with cost factor >= 10.
- **NFR-009**: JWT access tokens MUST expire within 30 minutes; refresh tokens within 7 days.
- **NFR-010**: API MUST enforce authentication on all endpoints except `/v1/auth/login`.
- **NFR-011**: Failed login attempts MUST be rate-limited: 5 failures per account trigger a 15-minute lockout.
- **NFR-012**: All API communication MUST use HTTPS in production.

#### Scalability

- **NFR-013**: MVP architecture MUST support up to 50 concurrent users and 100 fields without degradation.
- **NFR-014**: Database schema MUST support future partitioning of weather and observation data by year if needed.

#### Usability

- **NFR-015**: Primary agronomist workflow (login → select field → create observation) MUST be completable in under 5 taps from app launch.
- **NFR-016**: All form validation errors MUST be displayed inline next to the relevant field, not as generic alerts.
- **NFR-017**: Mobile UI MUST be usable in direct sunlight (sufficient contrast ratios per WCAG AA).

---

### Key Entities *(include if feature involves data)*

- **User**: Сотрудник, работающий с системой; имеет роль, статус доступа и историю действий.
- **Field**: Участок сельскохозяйственного назначения с идентификационными и производственными характеристиками.
- **Crop**: Сельскохозяйственная культура с набором описательных и нормативных свойств, используемых в наблюдении и анализе.
- **Field Crop Assignment**: Связь поля и культуры в рамках сезона или цикла выращивания.
- **Observation**: Запись о состоянии посевов на конкретную дату с измеренными и описательными показателями.
- **Historical Yield Record**: Архивное значение фактической урожайности по полю, культуре и периоду.
- **Weather Snapshot**: Набор метеоданных для поля на конкретную дату (источник: ручной импорт в MVP, внешний API в PMVP).
- **Import Batch**: Метаданные операции массовой загрузки внешних данных (метео, исторические записи).
- **Soil Sample + Results**: Проба почвы и результаты анализа (гумус, pH, N, P, K, влага).
- **Field Operation**: Агротехническое мероприятие (внесение удобрений, обработка, полив).
- **Crop Normative**: Нормативные коэффициенты культуры (водопотребление, КПД ФАР, индекс урожая).
- **Nutrient Removal Norm**: Нормы выноса питательных веществ на единицу урожая.
- **Yield Forecast**: Результат расчёта ожидаемой урожайности с привязкой к полю, культуре, дате расчёта и исходным данным.
- **Report**: Представление состояния поля и результатов прогнозирования в форме, удобной для просмотра.
- **Audit Record**: Журнал существенных действий пользователей и изменений данных.

Полная модель данных с атрибутами: [data-model.md](./data-model.md)

---

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Не менее 90% типовых полевых наблюдений могут быть внесены пользователем не более чем за 3 минуты с момента выбора поля.
- **SC-002**: Не менее 95% запросов на формирование прогноза при наличии всех обязательных данных завершаются показом результата без повторного запуска пользователем.
- **SC-003**: Пользователь может найти ранее сформированный прогноз по полю, культуре и периоду не более чем за 1 минуту.
- **SC-004**: Не менее 90% обязательных ошибок ввода обнаруживаются системой до сохранения записи, без необходимости последующей ручной корректировки в базе данных.
- **SC-005**: Время от сохранения нового наблюдения до его доступности в общей истории по полю не превышает 10 секунд в штатном режиме работы.
- **SC-006**: Не менее 80% целевых пользователей успешно завершают основной сценарий "внести наблюдение и получить прогноз" с первой попытки во время приёмочного тестирования.

---

## Assumptions

- Основной пользователь первой версии — агроном. В MVP единственная роль.
- Основной рабочий сценарий предполагает использование мобильного клиента в полевых условиях и доступ к централизованной системе предприятия.
- Прогноз строится на основе уже обученной модели, а обновление подхода к расчёту выполняется вне пользовательского рабочего сценария.
- Для расчёта прогноза доступны как минимум наблюдения по полю, исторические показатели урожайности и внешние контекстные данные за релевантный период.
- Поля, культуры и исходные исторические данные для первой версии предварительно заводятся через SQL seed / миграции.
- В MVP система ориентирована на одно сельскохозяйственное предприятие, без межорганизационного обмена данными.
- Метеоданные в MVP загружаются вручную (CSV/JSON), автоматическая интеграция — PMVP.
- PMVP-функции не являются обязательными для защиты первой рабочей версии проекта, но учитываются как направление развития продукта.

---

## Glossary

| Термин | Определение |
|--------|------------|
| Агроном | Основной пользователь системы, ответственный за полевые наблюдения и анализ |
| Поле (Field) | Физический участок земли сельскохозяйственного назначения |
| Культура (Crop) | Вид растений, выращиваемых на поле в рамках сезона |
| Наблюдение (Observation) | Фиксация состояния посевов агрономом в конкретную дату |
| Прогноз (Forecast) | Результат расчёта ожидаемой урожайности на основе модели ML |
| КПД ФАР | Коэффициент полезного действия фотосинтетически активной радиации |
| Seed data | Предзагруженные справочные данные для работы MVP |
| Import Batch | Пакетная загрузка внешних данных (метео, история урожайности) |
