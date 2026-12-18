# Volunteer Shift Hub (Lab 02)

Spring Boot REST API for managing organizer profiles and volunteer shifts, persisted in PostgreSQL with Spring Data JPA.

## Setup

### Requirements
- Java 21+
- PostgreSQL running on `localhost:5432`

### Database
Create the database:

```bash
psql -d postgres -c "CREATE DATABASE volunteer_shift_hub;"
```

By default, `src/main/resources/application.properties` connects to `jdbc:postgresql://localhost:5432/volunteer_shift_hub` using your OS username (`$USER`, fallback `postgres`) and an empty password. You can override these with environment variables:

```bash
export DB_URL="jdbc:postgresql://localhost:5432/volunteer_shift_hub"
export DB_USERNAME="postgres"
export DB_PASSWORD="your_password"
```

### Run & Test

```bash
./mvnw spring-boot:run
./mvnw test
```

Tests run against an in-memory H2 database in PostgreSQL mode (`src/test/resources/application.properties`), so they do not affect your local PostgreSQL data.

## Endpoints

### Organizer Profiles (`/api/profiles`)
- `POST /api/profiles` — create profile (`201`, `400`, `409`)
- `GET /api/profiles` — list all profiles (`200`)
- `GET /api/profiles/{id}` — get profile by id (`200`, `404`)
- `PUT /api/profiles/{id}` — replace all editable fields (`200`, `400`, `404`, `409`)
- `PATCH /api/profiles/{id}` — update supplied fields (`200`, `400`, `404`, `409`)
- `GET /api/profiles/search?tag=...` — case-insensitive exact tag search (`200`, `400`)

### Volunteer Shifts (`/api/listings`)
- `POST /api/listings` — create shift under an existing owner (`201`, `400`, `404`)
- `GET /api/listings` — list all shifts (`200`)
- `GET /api/listings/{id}` — get shift by id (`200`, `404`)
- `PUT /api/listings/{id}` — replace all editable fields (`200`, `400`, `404`)
- `PATCH /api/listings/{id}` — update supplied fields (`200`, `400`, `404`)
- `GET /api/listings/search?tag=...` — case-insensitive exact tag search (`200`, `400`)
- `GET /api/listings/by-owner/{ownerId}` — list shifts for an owner (`200`, `404` if owner doesn't exist)

## DTO & Update Decisions

- Each module has separate `CreateRequest`, `ReplaceRequest`, `PatchRequest`, and `Response` DTOs in `edu.sst.volunteershifthub.dto`. Entities stay inside the service and repository layers.
- `PUT` requires the full editable state and keeps the existing generated `id`.
- `PATCH` updates only non-null fields. Both omitted fields and explicit `null` values are treated as "no change" so existing values are preserved. Non-null blank/invalid values return `400`.
- Contact emails are checked case-insensitively (`findByEmailIgnoreCase`) and return `409` on conflict.
- Tag searches use bound JPQL parameters with `SELECT DISTINCT` and `LOWER(...) = LOWER(:tag)` so complete tags match case-insensitively without duplicates.

## Sample Requests

```bash
# Create organizer profile
curl -i -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{"organizationName":"River Cleanup Collective","email":"river-team@example.test","mission":"Organizes riverside cleanups","causes":["environment"]}'

# Create volunteer shift under profile 1
curl -i -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{"title":"Riverside sorting shift","description":"Saturday 09:00 at the east entrance","causeTags":["cleanup"],"ownerId":1}'

# Search by mixed-case tag
curl -i "http://localhost:8080/api/profiles/search?tag=EnViRoNmEnT"
curl -i "http://localhost:8080/api/listings/search?tag=ClEaNuP"

# Get shifts by owner
curl -i "http://localhost:8080/api/listings/by-owner/1"

# Patch one field (explicit null preserves existing email and causes)
curl -i -X PATCH http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{"mission":"Organizes weekly riverside cleanups","email":null,"causes":null}'
```

Postman collection: [`postman/volunteer-shift-hub-lab02.postman_collection.json`](postman/volunteer-shift-hub-lab02.postman_collection.json)

## Verification

- `./mvnw test` passes all 5 tests covering CRUD, `PUT` vs `PATCH` (including explicit `null` handling), mixed-case tag search, owner lookups, and `400`/`404`/`409` error cases.
- Persistence across restarts was verified by creating the sample profile and shift against PostgreSQL, restarting the app, and confirming `GET /api/profiles`, tag searches, and `/api/listings/by-owner/{ownerId}` still return the saved records.
