# Описание базы данных AgroPulse (для ER-схемы)

**Назначение:** полное описание сущностей, атрибутов и связей БД для построения схемы данных.
**СУБД:** PostgreSQL 15+ (развёрнуто на 18). Миграции — Flyway (V1–V12).
**Связанные документы:** [spec.md](./spec.md), [data-model.md](./data-model.md), ВКР `Abdushaev_VKR_GOST.pdf` (концептуальная модель — табл. 17–18).

---

## 1. Соглашения

- **Первичный ключ** каждой таблицы — `id` типа `UUID` (по умолчанию `gen_random_uuid()`).
- **Внешние ключи** — `*_id` типа `UUID`.
- **Даты/время** — `TIMESTAMP` (`created_at`, `updated_at`, `*_at`); календарные даты — `DATE`.
- **Числовые показатели** (площадь, урожайность, дозы, метеопараметры) — `DOUBLE PRECISION`.
- **Гибкие структуры** (исходные данные прогноза, детали аудита, параметры интеграции) — `JSONB`.
- **Перечисления** хранятся как `VARCHAR` с `CHECK`-ограничением.
- Пометка **«(ВКР)»** — атрибут/таблица из концептуальной модели ВКР, которой в текущих миграциях ещё нет; включена для полноты схемы (рекомендуется добавить миграцией V13, см. §6).

---

## 2. Карта сущностей по модулям

| Модуль | Таблицы |
|--------|---------|
| Пользователи и доступ | `users`, `audit_records` |
| Справочники | `fields`, `crops`, `field_crop_assignments`, `crop_logos`, `crop_normatives`, `nutrient_removal_norms` |
| Полевые наблюдения и агроданные | `observations`, `field_operations`, `soil_samples`, `soil_sample_results` |
| Внешние данные (погода, импорт) | `weather_snapshots`, `import_batches`, `weather_integration_settings` (ВКР) |
| История, прогнозы, отчёты | `historical_yield_records`, `yield_forecasts`, `reports` |

---

## 3. Подробное описание таблиц

### 3.1 users — Пользователь (ВКР: «Пользователь»)
Учётные записи агрономов и администраторов.

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | UUID | **PK** | Идентификатор |
| login | VARCHAR(100) | NOT NULL, **UNIQUE** | Логин |
| full_name | VARCHAR(255) | NOT NULL | ФИО |
| email | VARCHAR(255) | UNIQUE | Email |
| password_hash | VARCHAR(255) | NOT NULL | Хэш пароля (bcrypt) |
| role | VARCHAR(50) | NOT NULL, CHECK in (AGRONOMIST, ADMIN) | Роль |
| status | VARCHAR(50) | NOT NULL, CHECK in (ACTIVE, BLOCKED, DELETED) | Статус |
| failed_attempts | INTEGER | NOT NULL, default 0 | Неудачных входов подряд |
| lock_until | TIMESTAMP | NULL | Блокировка до (после 5 попыток — 15 мин) |
| last_login_at | TIMESTAMP | NULL | Последний вход |
| created_at / updated_at | TIMESTAMP | NOT NULL | Аудитные метки |

### 3.2 audit_records — Журнал аудита (ВКР: журнал операций)
Существенные действия пользователей.

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | UUID | **PK** | Идентификатор |
| user_id | UUID | **FK → users.id**, NULL | Кто выполнил |
| action_type | VARCHAR(100) | NOT NULL | LOGIN, CREATE_USER, BLOCK_USER, … |
| entity_type | VARCHAR(100) | NOT NULL | Тип объекта (USER, …) |
| entity_id | UUID | NULL | Идентификатор объекта |
| occurred_at | TIMESTAMP | NOT NULL | Время события |
| result | VARCHAR(50) | NOT NULL, CHECK in (SUCCESS, FAILURE) | Результат |
| details | JSONB | NULL | Доп. сведения |

### 3.3 fields — Поле (ВКР: «Поле»)
Сельскохозяйственный участок.

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | UUID | **PK** | Идентификатор |
| name | VARCHAR(255) | NOT NULL, **UNIQUE** | Название |
| location_label | VARCHAR(500) | NULL | Текстовое расположение (район/область) |
| latitude | DOUBLE PRECISION | NULL | **(ВКР)** Широта (координаты) |
| longitude | DOUBLE PRECISION | NULL | **(ВКР)** Долгота (координаты) |
| soil_type | VARCHAR(100) | NULL | **(ВКР)** Тип почвы |
| area | DOUBLE PRECISION | NOT NULL, CHECK area > 0 | Площадь, га |
| status | VARCHAR(50) | NOT NULL, default ACTIVE | Статус |
| assigned_agronomist_id | UUID | **FK → users.id**, NULL | Закреплённый агроном |
| created_at / updated_at | TIMESTAMP | NOT NULL | Аудитные метки |

### 3.4 crops — Культура (ВКР: «Культура»)
Справочник сельскохозяйственных культур.

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | UUID | **PK** | Идентификатор |
| name | VARCHAR(255) | NOT NULL | Наименование |
| variety | VARCHAR(255) | NULL | Сорт |
| seasonality | VARCHAR(100) | NULL | Сезонность (WINTER/SPRING) — агротех. характеристика |
| logo_code | VARCHAR(50) | **FK → crop_logos.crop_code**, NULL | Код логотипа |
| status | VARCHAR(50) | NOT NULL, default ACTIVE | Статус |
| created_at / updated_at | TIMESTAMP | NOT NULL | Аудитные метки |

### 3.5 field_crop_assignments — Привязка культуры к полю (сезон)
Связь «поле ↔ культура» в рамках сезона (ВКР-ассоциации «Содержит», «Выращивается на»).

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | UUID | **PK** | Идентификатор |
| field_id | UUID | **FK → fields.id**, NOT NULL | Поле |
| crop_id | UUID | **FK → crops.id**, NOT NULL | Культура |
| season_year | INTEGER | NOT NULL | Год сезона |
| start_date | DATE | NULL | Дата посева |
| end_date | DATE | NULL, CHECK end_date ≥ start_date | Плановая дата сбора |
| status | VARCHAR(50) | NOT NULL, default ACTIVE | Статус |
| created_at | TIMESTAMP | NOT NULL | Метка создания |
| | | **UNIQUE (field_id, crop_id, season_year)** | Один сезон — одна связка |

### 3.6 crop_logos — Логотипы культур
Каталог логотипов (изображения хранятся как `bytea`).

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | UUID | **PK** | Идентификатор |
| crop_code | VARCHAR(50) | NOT NULL, **UNIQUE** | Код культуры (wheat, corn, …) |
| title | VARCHAR(255) | NOT NULL | Название |
| file_name | VARCHAR(255) | NULL | Имя файла |
| content_type | VARCHAR(100) | NOT NULL, default image/png | MIME-тип |
| image | BYTEA | NOT NULL | Двоичное изображение |
| source | VARCHAR(255) | NULL | Источник |
| created_at | TIMESTAMP | NOT NULL | Метка создания |

### 3.7 crop_normatives — Нормативы культуры
Нормативные коэффициенты (КПД ФАР, водопотребление, индекс урожая) для программирования урожая.

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | UUID | **PK** | Идентификатор |
| crop_id | UUID | **FK → crops.id**, NOT NULL | Культура |
| normative_type | VARCHAR(100) | NOT NULL | Вид норматива |
| value | DOUBLE PRECISION | NOT NULL | Значение |
| unit | VARCHAR(50) | NOT NULL | Единица |
| source | VARCHAR(255) | NULL | Источник |
| created_at | TIMESTAMP | NOT NULL | Метка |
| | | **UNIQUE (crop_id, normative_type)** | |

### 3.8 nutrient_removal_norms — Нормы выноса питательных веществ
Вынос N/P/K на единицу урожая (для агро-коэффициента прогноза).

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | UUID | **PK** | Идентификатор |
| crop_id | UUID | **FK → crops.id**, NOT NULL | Культура |
| nutrient_code | VARCHAR(20) | NOT NULL | Код элемента (N, P, K) |
| removal_per_yield_unit | DOUBLE PRECISION | NOT NULL, CHECK > 0 | Вынос на единицу урожая |
| yield_unit | VARCHAR(50) | NOT NULL, default 'т' | Единица урожая |
| nutrient_unit | VARCHAR(50) | NOT NULL, default 'кг' | Единица элемента |
| source | VARCHAR(255) | NULL | Источник |
| created_at | TIMESTAMP | NOT NULL | Метка |
| | | **UNIQUE (crop_id, nutrient_code)** | |

### 3.9 observations — Наблюдение
Фиксация состояния посевов агрономом на дату.

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | UUID | **PK** | Идентификатор |
| field_id | UUID | **FK → fields.id**, NOT NULL | Поле |
| crop_id | UUID | **FK → crops.id**, NOT NULL | Культура |
| observed_at | TIMESTAMP | NOT NULL | Дата/время наблюдения |
| growth_stage | VARCHAR(100) | NOT NULL | Фаза роста |
| plant_height | DOUBLE PRECISION | NULL | Высота растений |
| leaf_condition | VARCHAR(255) | NULL | Состояние листвы |
| soil_condition | VARCHAR(255) | NULL | Состояние почвы |
| notes | TEXT | NULL | Заметки |
| created_by_user_id | UUID | **FK → users.id**, NOT NULL | Автор |
| created_at | TIMESTAMP | NOT NULL | Метка |

### 3.10 field_operations — Агрономическое мероприятие (ВКР: «Агрономические данные»)
Удобрения, орошение, обработка пестицидами и т. п.

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | UUID | **PK** | Идентификатор |
| field_crop_assignment_id | UUID | **FK → field_crop_assignments.id**, NOT NULL | Поле+культура+сезон |
| operation_type | VARCHAR(100) | NOT NULL | Вид мероприятия |
| operation_date | DATE | NOT NULL | Дата проведения |
| product_name | VARCHAR(255) | NULL | Препарат/удобрение |
| dose | DOUBLE PRECISION | NULL | Доза |
| dose_unit | VARCHAR(50) | NULL | Единица дозы |
| method | VARCHAR(255) | NULL | Способ |
| notes | TEXT | NULL | Описание |
| created_by_user_id | UUID | **FK → users.id**, NULL | Автор |
| created_at | TIMESTAMP | NOT NULL | Метка |

### 3.11 soil_samples — Проба почвы
Отбор пробы для агрохимического анализа.

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | UUID | **PK** | Идентификатор |
| field_id | UUID | **FK → fields.id**, NOT NULL | Поле |
| sampled_at | DATE | NOT NULL | Дата отбора |
| depth_from | DOUBLE PRECISION | CHECK ≥ 0 | Глубина от |
| depth_to | DOUBLE PRECISION | CHECK ≥ 0 и ≥ depth_from | Глубина до |
| source | VARCHAR(255) | NULL | Источник |
| notes | TEXT | NULL | Заметки |
| created_at | TIMESTAMP | NOT NULL | Метка |

### 3.12 soil_sample_results — Результаты анализа пробы
Показатели агрохимии (гумус, pH, N, P, K, влага).

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | UUID | **PK** | Идентификатор |
| soil_sample_id | UUID | **FK → soil_samples.id (ON DELETE CASCADE)**, NOT NULL | Проба |
| indicator_code | VARCHAR(50) | NOT NULL | Код показателя (HUMUS, PH, N, P, K, …) |
| value | DOUBLE PRECISION | NOT NULL | Значение |
| unit | VARCHAR(50) | NOT NULL | Единица |
| created_at | TIMESTAMP | NOT NULL | Метка |

### 3.13 weather_snapshots — Метеоданные (ВКР: «Метеоданные»)
Погода для поля на дату.

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | UUID | **PK** | Идентификатор |
| field_id | UUID | **FK → fields.id**, NOT NULL | Поле |
| captured_for_date | DATE | NOT NULL | Дата данных |
| source_provider | VARCHAR(255) | NULL | Провайдер |
| external_station_id | VARCHAR(100) | NULL | ID метеостанции |
| external_location_name | VARCHAR(255) | NULL | Название локации |
| temperature | DOUBLE PRECISION | NULL | Температура |
| humidity | DOUBLE PRECISION | NULL | Влажность |
| precipitation | DOUBLE PRECISION | NULL | Осадки |
| wind_speed | DOUBLE PRECISION | NULL | Скорость ветра |
| solar_radiation | DOUBLE PRECISION | NULL | Солнечная радиация |
| photosynthetically_active_radiation | DOUBLE PRECISION | NULL | ФАР |
| source | VARCHAR(100) | NULL | Источник (manual/api) |
| import_batch_id | UUID | **FK → import_batches.id**, NULL | Пакет импорта |
| created_at | TIMESTAMP | NOT NULL | Метка |

### 3.14 import_batches — Пакет импорта внешних данных
Метаданные операции массовой загрузки (метео/история).

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | UUID | **PK** | Идентификатор |
| source_type | VARCHAR(100) | NOT NULL | Тип источника |
| source_provider | VARCHAR(255) | NULL | Провайдер |
| source_url | TEXT | NULL | URL |
| file_name | VARCHAR(500) | NULL | Имя файла |
| imported_by_user_id | UUID | **FK → users.id**, NULL | Кто загрузил |
| imported_at | TIMESTAMP | NOT NULL | Время загрузки |
| status | VARCHAR(50) | NOT NULL, CHECK in (IN_PROGRESS, COMPLETED, FAILED) | Статус |
| error_report | TEXT | NULL | Отчёт об ошибках |

### 3.15 weather_integration_settings — Настройки интеграции с метеосервисом **(ВКР)**
По варианту использования «Настроить интеграцию с метеосервисом» (администратор). В текущих миграциях отсутствует.

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | UUID | **PK** | Идентификатор |
| provider | VARCHAR(100) | NOT NULL | Провайдер (OpenWeatherMap, Weatherbit) |
| base_url | TEXT | NOT NULL | Адрес API |
| api_key | VARCHAR(255) | NULL | Ключ доступа |
| request_params | JSONB | NULL | Доп. параметры запроса |
| enabled | BOOLEAN | NOT NULL, default false | Включена ли интеграция |
| updated_by_user_id | UUID | **FK → users.id**, NULL | Кто изменил |
| updated_at | TIMESTAMP | NOT NULL | Метка изменения |

### 3.16 historical_yield_records — Историческая урожайность (ВКР: «Историческая урожайность»)
Архив фактической урожайности по полю и культуре за сезон.

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | UUID | **PK** | Идентификатор |
| field_id | UUID | **FK → fields.id**, NOT NULL | Поле |
| crop_id | UUID | **FK → crops.id**, NOT NULL | Культура |
| season_year | INTEGER | NOT NULL | Год |
| yield_value | DOUBLE PRECISION | NOT NULL, CHECK > 0 | Урожайность |
| source | VARCHAR(255) | NULL | Источник |
| created_at | TIMESTAMP | NULL | Метка |
| | | **UNIQUE (field_id, crop_id, season_year)** | |

### 3.17 yield_forecasts — Прогноз урожайности (ВКР: «Прогноз урожайности»)
Результат расчёта прогноза.

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | UUID | **PK** | Идентификатор |
| field_id | UUID | **FK → fields.id**, NOT NULL | Поле |
| crop_id | UUID | **FK → crops.id**, NOT NULL | Культура |
| requested_by_user_id | UUID | **FK → users.id**, NOT NULL | Кто запросил |
| forecast_date | TIMESTAMP | NOT NULL | Дата расчёта |
| yield_value | DOUBLE PRECISION | NOT NULL, CHECK ≥ 0 | Прогноз урожайности |
| radiation_limited_yield | DOUBLE PRECISION | NULL | Лимит по ФАР |
| moisture_limited_yield | DOUBLE PRECISION | NULL | Лимит по влаге |
| nutrient_limited_yield | DOUBLE PRECISION | NULL | Лимит по питанию |
| status | VARCHAR(50) | NOT NULL, CHECK in (PENDING, READY, FAILED) | Статус |
| model_version | VARCHAR(100) | NULL | Версия модели |
| input_summary | JSONB | NULL | Исходные данные расчёта |
| created_at | TIMESTAMP | NOT NULL | Метка |

### 3.18 reports — Отчёт (ВКР: «Отчёт»)
Структурированный отчёт о состоянии поля и прогнозе.

| Колонка | Тип | Ограничения | Описание |
|---------|-----|-------------|----------|
| id | UUID | **PK** | Идентификатор |
| field_id | UUID | **FK → fields.id**, NOT NULL | Поле |
| crop_id | UUID | **FK → crops.id**, NOT NULL | Культура |
| forecast_id | UUID | **FK → yield_forecasts.id**, NULL | Прогноз |
| report_type | VARCHAR(100) | NULL | **(ВКР)** Тип отчёта |
| generated_at | TIMESTAMP | NOT NULL | Дата формирования |
| summary | TEXT | NULL | Содержание |
| risk_level | VARCHAR(50) | NULL | Уровень риска |
| created_at | TIMESTAMP | NOT NULL | Метка |

---

## 4. Связи (внешние ключи) и кардинальность

| Родитель (1) | Потомок (N) | Внешний ключ | Смысл |
|--------------|-------------|--------------|-------|
| users | fields | fields.assigned_agronomist_id | агроном закреплён за полями |
| users | observations | observations.created_by_user_id | автор наблюдения |
| users | field_operations | field_operations.created_by_user_id | автор мероприятия |
| users | yield_forecasts | yield_forecasts.requested_by_user_id | инициатор прогноза |
| users | import_batches | import_batches.imported_by_user_id | кто импортировал |
| users | audit_records | audit_records.user_id | субъект события |
| users | weather_integration_settings | updated_by_user_id | кто настроил **(ВКР)** |
| fields | field_crop_assignments | field_id | поле в сезонной связке |
| crops | field_crop_assignments | crop_id | культура в связке |
| crop_logos | crops | crops.logo_code → crop_logos.crop_code | логотип культуры |
| fields | observations | field_id | наблюдения поля |
| crops | observations | crop_id | наблюдения по культуре |
| fields | weather_snapshots | field_id | погода поля |
| import_batches | weather_snapshots | import_batch_id | партия импорта |
| fields | soil_samples | field_id | пробы поля |
| soil_samples | soil_sample_results | soil_sample_id (CASCADE) | результаты пробы |
| field_crop_assignments | field_operations | field_crop_assignment_id | мероприятия связки |
| crops | crop_normatives | crop_id | нормативы культуры |
| crops | nutrient_removal_norms | crop_id | нормы выноса |
| fields | historical_yield_records | field_id | история поля |
| crops | historical_yield_records | crop_id | история по культуре |
| fields | yield_forecasts | field_id | прогнозы поля |
| crops | yield_forecasts | crop_id | прогнозы по культуре |
| fields | reports | field_id | отчёты поля |
| crops | reports | crop_id | отчёты по культуре |
| yield_forecasts | reports | forecast_id | отчёт по прогнозу |

---

## 5. ER-диаграмма (Mermaid)

> Можно отрендерить (mermaid.live) и использовать как основу для ручной отрисовки. Атрибуты сокращены до ключевых; полный список — в §3.

```mermaid
erDiagram
    users ||--o{ fields : "закреплён"
    users ||--o{ observations : "создаёт"
    users ||--o{ field_operations : "создаёт"
    users ||--o{ yield_forecasts : "запрашивает"
    users ||--o{ import_batches : "импортирует"
    users ||--o{ audit_records : "субъект"
    users ||--o{ weather_integration_settings : "настраивает"

    crop_logos ||--o{ crops : "логотип"

    fields ||--o{ field_crop_assignments : "имеет"
    crops  ||--o{ field_crop_assignments : "выращивается"
    field_crop_assignments ||--o{ field_operations : "мероприятия"

    fields ||--o{ observations : "наблюдения"
    crops  ||--o{ observations : "по культуре"

    fields ||--o{ weather_snapshots : "погода"
    import_batches ||--o{ weather_snapshots : "партия"

    fields ||--o{ soil_samples : "пробы"
    soil_samples ||--o{ soil_sample_results : "результаты"

    crops ||--o{ crop_normatives : "нормативы"
    crops ||--o{ nutrient_removal_norms : "вынос NPK"

    fields ||--o{ historical_yield_records : "история"
    crops  ||--o{ historical_yield_records : "история"

    fields ||--o{ yield_forecasts : "прогнозы"
    crops  ||--o{ yield_forecasts : "прогнозы"

    fields ||--o{ reports : "отчёты"
    crops  ||--o{ reports : "отчёты"
    yield_forecasts ||--o{ reports : "по прогнозу"

    users {
        uuid id PK
        string login UK
        string full_name
        string email UK
        string password_hash
        string role
        string status
    }
    fields {
        uuid id PK
        string name UK
        double latitude
        double longitude
        string soil_type
        double area
        uuid assigned_agronomist_id FK
    }
    crops {
        uuid id PK
        string name
        string variety
        string seasonality
        string logo_code FK
    }
    crop_logos {
        uuid id PK
        string crop_code UK
        string title
        bytea image
    }
    field_crop_assignments {
        uuid id PK
        uuid field_id FK
        uuid crop_id FK
        int season_year
        date start_date
        date end_date
    }
    observations {
        uuid id PK
        uuid field_id FK
        uuid crop_id FK
        timestamp observed_at
        string growth_stage
        uuid created_by_user_id FK
    }
    field_operations {
        uuid id PK
        uuid field_crop_assignment_id FK
        string operation_type
        date operation_date
        double dose
        uuid created_by_user_id FK
    }
    soil_samples {
        uuid id PK
        uuid field_id FK
        date sampled_at
    }
    soil_sample_results {
        uuid id PK
        uuid soil_sample_id FK
        string indicator_code
        double value
    }
    weather_snapshots {
        uuid id PK
        uuid field_id FK
        date captured_for_date
        double temperature
        double precipitation
        double humidity
        double wind_speed
        uuid import_batch_id FK
    }
    import_batches {
        uuid id PK
        string source_type
        string status
        uuid imported_by_user_id FK
    }
    weather_integration_settings {
        uuid id PK
        string provider
        string base_url
        string api_key
        bool enabled
        uuid updated_by_user_id FK
    }
    crop_normatives {
        uuid id PK
        uuid crop_id FK
        string normative_type
        double value
    }
    nutrient_removal_norms {
        uuid id PK
        uuid crop_id FK
        string nutrient_code
        double removal_per_yield_unit
    }
    historical_yield_records {
        uuid id PK
        uuid field_id FK
        uuid crop_id FK
        int season_year
        double yield_value
    }
    yield_forecasts {
        uuid id PK
        uuid field_id FK
        uuid crop_id FK
        uuid requested_by_user_id FK
        timestamp forecast_date
        double yield_value
        string status
    }
    reports {
        uuid id PK
        uuid field_id FK
        uuid crop_id FK
        uuid forecast_id FK
        string report_type
        timestamp generated_at
    }
    audit_records {
        uuid id PK
        uuid user_id FK
        string action_type
        string entity_type
        timestamp occurred_at
        string result
    }
```

---

## 6. Соответствие концептуальной модели ВКР

**Сущности ВКР (табл. 18) → таблицы БД:**

| Сущность ВКР | Таблица | Примечание |
|--------------|---------|------------|
| Поле (Field) | `fields` | координаты → `latitude/longitude`, тип почвы → `soil_type` **(добавить)** |
| Культура (Crop) | `crops` | агротех. характеристики → `seasonality` + `crop_normatives` |
| Историческая урожайность (YieldHistory) | `historical_yield_records` | — |
| Агрономические данные (AgronomicData) | `field_operations` + `soil_samples`/`soil_sample_results` | расширено агрохимией |
| Метеоданные (WeatherData) | `weather_snapshots` | + `import_batches` |
| Прогноз урожайности (YieldForecast) | `yield_forecasts` | — |
| Отчёт (Report) | `reports` | тип отчёта → `report_type` **(добавить)** |
| Пользователь (User) | `users` | пароль → `password_hash` (хэш) |

**Сценарий «Настроить интеграцию с метеосервисом»** → таблица `weather_integration_settings` **(добавить)**.

**Ассоциации ВКР (табл. 17):** «Содержит»/«Выращивается на» → `field_crop_assignments`; «Имеет» (характеристики поля) → атрибуты `fields`; «Описывается» → атрибуты `crops` + `crop_normatives`; «Формируется на основе» → FK `yield_forecasts` на `historical_yield_records`/`weather_snapshots`/`field_operations` (через поле+культуру); «Использует» → `reports`; «Вводит» → FK `created_by_user_id`; «Получает» → `weather_snapshots`/`import_batches`.

> **Статус сближения схемы с ВКР:** `fields.latitude/longitude/soil_type` уже добавлены **миграцией V13** (реализованы в БД). Остаются 2 пункта из помеченных **(ВКР)**: `reports.report_type` и таблица `weather_integration_settings` — их можно добавить отдельной миграцией, когда дойдём до фаз «Отчёты по типам» и «Интеграция с метеосервисом».
