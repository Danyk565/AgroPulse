# Data Model: AgroPulse Yield Forecast Platform

## User

- **Purpose**: Represents a person using the system.
- **Key Fields**:
  - `id`
  - `login`
  - `fullName`
  - `email`
  - `role`
  - `status`
  - `lastLoginAt`
- **Validation Rules**:
  - `login` must be unique.
  - `email` must be unique and valid when present.
  - `role` must be one of the supported system roles.
  - `status` must reflect whether the user can access the system.
- **Relationships**:
  - One user may own or be assigned many fields.
  - One user may create many observations.
  - One user may request many forecasts.
  - One user may produce many audit records.

## Field

- **Purpose**: Represents an agricultural field managed within the enterprise.
- **Key Fields**:
  - `id`
  - `name`
  - `locationLabel`
  - `area`
  - `status`
  - `assignedAgronomistId`
- **Validation Rules**:
  - `name` must be unique within the enterprise context.
  - `area` must be positive.
  - `assignedAgronomistId` must reference an active user when assigned.
- **Relationships**:
  - One field belongs to zero or one agronomist in MVP.
  - One field has many field-crop assignments.
  - One field has many observations.
  - One field has many historical yield records.
  - One field has many forecasts.

## Crop

- **Purpose**: Represents a crop type tracked by the system.
- **Key Fields**:
  - `id`
  - `name`
  - `variety`
  - `seasonality`
  - `status`
- **Validation Rules**:
  - `name` is required.
  - `status` indicates whether the crop may be used in operational workflows.
- **Relationships**:
  - One crop participates in many field-crop assignments.
  - One crop has many observations.
  - One crop has many historical yield records.
  - One crop has many forecasts.

## FieldCropAssignment

- **Purpose**: Links a field and a crop for a season or cultivation cycle.
- **Key Fields**:
  - `id`
  - `fieldId`
  - `cropId`
  - `seasonYear`
  - `startDate`
  - `endDate`
  - `status`
- **Validation Rules**:
  - `fieldId + cropId + seasonYear` combination must not duplicate an active assignment.
  - `endDate` cannot precede `startDate`.
- **Relationships**:
  - Belongs to one field.
  - Belongs to one crop.
  - Provides context for observations and forecasts.

## Observation

- **Purpose**: Stores agronomist field observations for a particular date and field context.
- **Key Fields**:
  - `id`
  - `fieldId`
  - `cropId`
  - `observedAt`
  - `growthStage`
  - `plantHeight`
  - `leafCondition`
  - `soilCondition`
  - `notes`
  - `createdByUserId`
- **Validation Rules**:
  - `fieldId`, `cropId`, and `observedAt` are required.
  - Mandatory agronomic indicators must be present before save.
  - Repeated observation for the same field and date must follow duplicate-handling rules.
- **Relationships**:
  - Belongs to one field.
  - Belongs to one crop.
  - Created by one user.
  - May be referenced by many forecasts.
- **State Transitions**:
  - `draft` -> `saved` in PMVP if drafts are introduced.
  - MVP may persist directly as `saved`.

## HistoricalYieldRecord

- **Purpose**: Stores known past yield values for a field and crop.
- **Key Fields**:
  - `id`
  - `fieldId`
  - `cropId`
  - `seasonYear`
  - `yieldValue`
  - `source`
- **Validation Rules**:
  - `yieldValue` must be positive.
  - `seasonYear` must be within allowed business range.
- **Relationships**:
  - Belongs to one field.
  - Belongs to one crop.
  - Used by forecasts as source context.

## WeatherSnapshot

- **Purpose**: Stores contextual weather data associated with a field and period.
- **Key Fields**:
  - `id`
  - `fieldId`
  - `capturedForDate`
  - `sourceProvider`
  - `externalStationId`
  - `externalLocationName`
  - `temperature`
  - `humidity`
  - `precipitation`
  - `windSpeed`
  - `solarRadiation`
  - `photosyntheticallyActiveRadiation`
  - `source`
  - `importBatchId`
- **Validation Rules**:
  - `fieldId` and `capturedForDate` are required.
  - Parsed weather records must keep provider/source metadata for traceability.
  - Numerical weather values must remain within realistic ranges when validated.
- **Relationships**:
  - Belongs to one field.
  - May belong to one import batch.
  - May be referenced by many forecasts.

## ImportBatch

- **Purpose**: Tracks imported external data such as parsed weather from a website.
- **Key Fields**:
  - `id`
  - `sourceType`
  - `sourceProvider`
  - `sourceUrl`
  - `fileName`
  - `importedByUserId`
  - `importedAt`
  - `status`
  - `errorReport`
- **Validation Rules**:
  - `sourceType`, `importedAt`, and `status` are required.
  - Weather parser imports must store enough source metadata to reproduce or debug the import.
- **Relationships**:
  - May be created by one user.
  - May have many weather snapshots.

## SoilSample

- **Purpose**: Stores soil sampling events for a field.
- **Key Fields**:
  - `id`
  - `fieldId`
  - `sampledAt`
  - `depthFrom`
  - `depthTo`
  - `source`
  - `notes`
- **Validation Rules**:
  - `fieldId` and `sampledAt` are required.
  - Sampling depth values must be non-negative and ordered.
- **Relationships**:
  - Belongs to one field.
  - Has many soil sample results.

## SoilSampleResult

- **Purpose**: Stores individual soil fertility indicators used for yield programming.
- **Key Fields**:
  - `id`
  - `soilSampleId`
  - `indicatorCode`
  - `value`
  - `unit`
- **Validation Rules**:
  - `indicatorCode`, `value`, and `unit` are required.
  - Supported MVP indicators include humus, pH, available nitrogen, available phosphorus, available potassium, and productive moisture reserve.
- **Relationships**:
  - Belongs to one soil sample.

## FieldOperation

- **Purpose**: Stores agronomic operations that affect crop productivity.
- **Key Fields**:
  - `id`
  - `fieldCropAssignmentId`
  - `operationType`
  - `operationDate`
  - `productName`
  - `dose`
  - `doseUnit`
  - `method`
  - `notes`
  - `createdByUserId`
- **Validation Rules**:
  - `fieldCropAssignmentId`, `operationType`, and `operationDate` are required.
  - Operation date must fall within or near the cultivation season.
- **Relationships**:
  - Belongs to one field-crop assignment.
  - Created by one user.

## CropNormative

- **Purpose**: Stores crop-specific coefficients needed for agronomic productivity calculations.
- **Key Fields**:
  - `id`
  - `cropId`
  - `normativeType`
  - `value`
  - `unit`
  - `source`
- **Validation Rules**:
  - `cropId`, `normativeType`, `value`, and `unit` are required.
  - Supported normative types include water consumption coefficient, radiation utilization coefficient, harvest index, and dry matter conversion coefficient.
- **Relationships**:
  - Belongs to one crop.

## NutrientRemovalNorm

- **Purpose**: Stores crop nutrient removal norms for calculating nutrient-limited yield and fertilizer demand.
- **Key Fields**:
  - `id`
  - `cropId`
  - `nutrientCode`
  - `removalPerYieldUnit`
  - `yieldUnit`
  - `nutrientUnit`
  - `source`
- **Validation Rules**:
  - `nutrientCode` must be one of the supported nutrients such as N, P2O5, or K2O.
  - Removal value must be positive.
- **Relationships**:
  - Belongs to one crop.

## YieldForecast

- **Purpose**: Represents a forecast result for a field and crop.
- **Key Fields**:
  - `id`
  - `fieldId`
  - `cropId`
  - `requestedByUserId`
  - `forecastDate`
  - `yieldValue`
  - `radiationLimitedYield`
  - `moistureLimitedYield`
  - `nutrientLimitedYield`
  - `status`
  - `modelVersion`
  - `inputSummary`
- **Validation Rules**:
  - Forecast may be created only when all required source data is available.
  - `yieldValue` must be non-negative.
  - `status` must reflect whether the result is ready, under review, or blocked by missing data.
- **Relationships**:
  - Belongs to one field.
  - Belongs to one crop.
  - Requested by one user.
  - References many observations and zero-to-many weather snapshots through provenance metadata.
- **State Transitions**:
  - `pending` -> `ready`
  - `pending` -> `failed`
  - `ready` -> `review-required` when quality checks flag anomalies

## Report

- **Purpose**: User-facing structured representation of field condition and forecast outcome.
- **Key Fields**:
  - `id`
  - `fieldId`
  - `cropId`
  - `forecastId`
  - `generatedAt`
  - `summary`
  - `riskLevel`
- **Validation Rules**:
  - Must reference a completed forecast when generated from forecast output.
- **Relationships**:
  - Belongs to one field.
  - Belongs to one crop.
  - Usually references one forecast.

## AuditRecord

- **Purpose**: Tracks important actions affecting business traceability.
- **Key Fields**:
  - `id`
  - `userId`
  - `actionType`
  - `entityType`
  - `entityId`
  - `occurredAt`
  - `result`
- **Validation Rules**:
  - `actionType`, `entityType`, and `occurredAt` are required.
- **Relationships**:
  - Belongs to one user.
  - References the affected business entity indirectly.
