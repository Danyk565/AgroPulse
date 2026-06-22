# Research: AgroPulse Yield Forecast Platform

## Decision 1: Keep the target architecture as Android client + Spring Boot monolith + PostgreSQL + offline Python training

- **Decision**: Use a Java-based Android client for the agronomist workspace, a Java Spring Boot monolith for runtime backend features, PostgreSQL for system data, and a separate Python training pipeline that produces a model artifact consumed by the backend.
- **Rationale**: This preserves the agreed course-project architecture, keeps runtime deployment simpler than a separate online ML service, and still uses Python where model training is strongest.
- **Alternatives considered**:
  - Separate Python inference service: rejected for MVP because it increases operational and integration complexity.
  - End-to-end Java ML implementation: rejected because training ergonomics and ecosystem support are weaker for the intended academic workflow.

## Decision 2: Center MVP on the agronomist workspace and defer full admin UI

- **Decision**: The first release only exposes the agronomist workflow in the mobile UI. Administrative data maintenance remains outside MVP and is treated as deferred functionality.
- **Rationale**: The agronomist path is the shortest end-to-end value chain: login, observe, forecast, review. It is easier to build, test, demonstrate, and defend.
- **Alternatives considered**:
  - Parallel agronomist and admin MVP: rejected because it dilutes scope and adds extra screens, permissions, and CRUD flows.
  - Admin-first MVP: rejected because it delays the main user value of field work and forecasting.

## Decision 3: Use a dashboard-style agronomist home screen with card-based information hierarchy

- **Decision**: Base the agronomist home screen on a card layout with key metrics, latest forecasts, weather summary, and quick actions.
- **Rationale**: The visual structure from the reviewed references is readable, mobile-adaptable, and appropriate for time-constrained field usage.
- **Alternatives considered**:
  - Table-first interface: rejected because it is too desktop-oriented and visually heavy for mobile field work.
  - Deep menu navigation without dashboard summary: rejected because it hides important state and slows core actions.

## Decision 4: Use preconfigured reference data in MVP

- **Decision**: Fields, crops, and baseline historical data are seeded or maintained outside the agronomist UI for the first release.
- **Rationale**: This keeps the MVP strictly focused on operational use rather than setup operations.
- **Alternatives considered**:
  - Full in-app management of fields and crops in MVP: rejected because it adds administrative workflows and validation burden.
  - Hardcoded demo data only: rejected because it does not support realistic extension toward a real deployment.

## Decision 5: Backend inference uses a published model artifact and stores forecast provenance

- **Decision**: The backend loads a trained model artifact and records forecast generation metadata together with result records.
- **Rationale**: This supports traceability, easier debugging, and later comparison of forecast quality while keeping runtime prediction inside the monolith.
- **Alternatives considered**:
  - Re-train at runtime: rejected because runtime training is unstable and inappropriate for the target architecture.
  - Store only the numeric forecast result: rejected because it weakens auditability and future model-quality analysis.

## Decision 6: Mobile client should optimize for field conditions rather than desktop parity

- **Decision**: Primary screens should favor large touch targets, prominent primary actions, concise data groups, and low-friction data entry.
- **Rationale**: Agronomists work on mobile devices, often outside and under time pressure.
- **Alternatives considered**:
  - Desktop-like multi-pane density everywhere: rejected because it hurts usability on smaller screens.
  - Highly decorative interface with weak hierarchy: rejected because it reduces clarity during operational use.
