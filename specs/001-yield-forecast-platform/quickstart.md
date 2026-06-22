# Quickstart: AgroPulse Yield Forecast Platform

## Goal

Поднять локально контур первой версии кабинета агронома: мобильный клиент, backend API и подготовленный ML-артефакт для прогноза.

## Planned Runtime Components

- Android mobile client for agronomist workflows
- Spring Boot backend API
- PostgreSQL database
- Offline-trained model artifact consumed by backend

## Recommended Local Flow

1. Create or update the backend module under `backend/` with Spring Boot configuration, database connectivity, and API endpoints from `contracts/agropulse-api.yaml`.
2. Create the operational schema in PostgreSQL for users, fields, crops, observations, weather snapshots, forecasts, and audit records.
3. Seed MVP reference data:
   - one agronomist user
   - several fields
   - several crops
   - historical yield records
   - basic weather context data
4. Prepare the Python training workflow under `ml/` and export a model artifact into `ml/artifacts/`.
5. Wire the backend forecast module to load the published model artifact and expose forecast endpoints.
6. Refactor or replace the current Android bootstrap so the mobile app follows the agreed agronomist screen set:
   - authentication
   - dashboard
   - my fields
   - observations
   - forecasts
   - profile
7. Connect the Android app to the backend API and implement token-based authenticated flows.
8. Validate the end-to-end MVP scenario:
   - login as agronomist
   - open assigned fields
   - create observation
   - request forecast
   - review forecast history

## MVP Acceptance Walkthrough

1. Launch the backend and confirm the API responds for health and auth endpoints.
2. Launch the Android app and authenticate as the seeded agronomist.
3. Open the dashboard and confirm cards, weather summary, and latest forecasts appear.
4. Create a new observation for an assigned field.
5. Generate a yield forecast for that field and crop.
6. Open forecast history and confirm the new result is visible with timestamp and summary context.

## Notes

- Admin UI is intentionally out of MVP and should not block the agronomist flow.
- Training remains offline; only inference is part of runtime behavior.
- Visual implementation should preserve the agreed green palette, dashboard cards, and mobile-first hierarchy from the selected references.
