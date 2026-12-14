# SkillMapr API (Spring Boot 3.5.3 / Java 21 / PostgreSQL)

## Configuration (environment variables)

| Variable | Required | Default | Purpose |
|---|---|---|---|
| `DB_PASSWORD` | yes | – | PostgreSQL password |
| `JWT_SECRET` | yes | – | HS256 signing key, **at least 32 bytes**. App refuses to start without it. |
| `DB_URL` | no | `jdbc:postgresql://localhost:5432/skillMapr` | JDBC URL |
| `DB_USERNAME` | no | `postgres` | DB user |
| `JWT_EXPIRATION_MS` / `JWT_REFRESH_EXPIRATION_MS` | no | 24 h / 7 days | Token lifetimes |
| `APP_FRONTEND_URL` | no | `http://localhost:4200` | CORS origin and OAuth redirect target |
| `SPRING_PROFILES_ACTIVE` | no | – | `dev` (demo seed data), `oauth` (Google/GitHub login) |
| `APP_SEED_PASSWORD` | dev only | – | Password for all demo accounts; seeding is skipped if unset |
| `GOOGLE_CLIENT_ID/SECRET`, `GITHUB_CLIENT_ID/SECRET` | with `oauth` | – | OAuth2 providers |

Never commit real values. Generate a JWT secret with e.g. `openssl rand -base64 48`.

## Database

The schema is managed by **Flyway** (`src/main/resources/db/migration`). Hibernate only validates
(`ddl-auto=validate`). Create an empty database once, then start the app:

```bash
createdb -U postgres skillMapr
```

## Run (local development)

```bash
export DB_PASSWORD=... JWT_SECRET=... SPRING_PROFILES_ACTIVE=dev APP_SEED_PASSWORD=...
./mvnw spring-boot:run
```

Demo accounts (dev profile, password = `APP_SEED_PASSWORD`): `admin@skillmapr.com` (Super Admin),
`admin@techcorp.com` … (one Company Admin per demo company), `user@skillmapr.com` and `user2@skillmapr.com`
(collaborators, TechCorp). TechCorp also gets two projects and one learning path assigned to `user@skillmapr.com`.

## Tests

Integration tests use a real PostgreSQL database (default `jdbc:postgresql://localhost:5432/skillmapr_test`,
override with `TEST_DB_URL`, `TEST_DB_USERNAME`, `TEST_DB_PASSWORD`). Tables are truncated before each test.

```bash
createdb -U postgres skillmapr_test
./mvnw clean test
```

## Account and security model

* Every person has an individual account (`users`). A company is a tenant, not a login.
* Roles: `SUPER_ADMIN` (platform, no company), `COMPANY_ADMIN` and `USER` (collaborator), both bound to one company
  (enforced by a database check constraint).
* Tenants and their first Company Admin are created by a Super Admin (`POST /api/companies`); collaborators are
  created by their Company Admin (`POST /api/users`). There is no public sign-up.
* Tenant scope always comes from the authenticated user, never from request data. Out-of-scope records return 404.
* Suspending or archiving a company, or deactivating a user, blocks access immediately, including tokens already issued.
* Deleting a company archives it: data is kept, it is hidden from the default list, and a Super Admin can restore it.
* Errors use one JSON shape: `{status, error, message, timestamp}` (+ `fieldErrors` for validation).

## Business rules

* **Skills.** One global catalogue, managed by the Super Admin. A collaborator declares a catalogue skill
  (level BEGINNER–EXPERT, years of experience). The declaration is `PENDING` until a Company Admin of the
  same company approves or rejects it (optional reason). Only `APPROVED` counts as certified; reviewer and
  time are recorded. Editing a declaration sends it back to `PENDING`. Nobody can review their own.
* **Projects.** Status `OPEN` / `IN_PROGRESS` / `CLOSED`, optional start/end dates, no capacity limit.
  Collaborators see their company's `OPEN` projects and can request to join (one pending request per project,
  withdrawable). Approving a request creates exactly one assignment. Admins can also assign directly.
* **Learning paths.** Ordered steps (title, optional link). Assigned to collaborators with an optional due date.
  Progress = completed steps / total. Completing a path does not change any skill status.

## Endpoints by role

| Area | Endpoint | Role |
|---|---|---|
| Companies | `GET/POST /api/companies`, `GET/PUT/DELETE /api/companies/{id}` (DELETE = archive), `POST /{id}/restore`, `PATCH /{id}/status`, `GET /{id}/admins`; list takes `status=active\|inactive\|archived` | SUPER_ADMIN |
| Skill catalogue | `GET /api/skills` | any signed-in user |
| | `POST /api/skills`, `DELETE /api/skills/{id}` | SUPER_ADMIN |
| Users | `GET/POST /api/users`, `/company`, `/{id}`, `/{id}/status`, `/{id}/password` | COMPANY_ADMIN (own company); SUPER_ADMIN may create company admins |
| Skill declarations | `GET /api/experiences/mine`, `POST /api/experiences`, `PUT/DELETE /api/experiences/{id}` | USER (own) |
| | `GET /api/experiences/pending`, `POST /{id}/approve`, `POST /{id}/reject`, `GET /api/experiences/user/{userId}` | COMPANY_ADMIN |
| Projects | `GET/POST /api/projects`, `GET/PUT/DELETE /api/projects/{id}` | COMPANY_ADMIN |
| Staffing | `GET /api/projects/requests?status=`, `POST /api/projects/requests/{id}/approve\|reject`, `GET /api/projects/{id}/requests`, `GET/POST /api/projects/{id}/assignments`, `DELETE /api/projects/{id}/assignments/{userId}` | COMPANY_ADMIN |
| Learning paths | `/api/learning-paths/**` (CRUD, `POST /{id}/assignments`, `DELETE /{id}/assignments/{userId}`) | COMPANY_ADMIN |
| Self-service | `GET /api/me/projects`, `GET /api/me/projects/{id}`, `POST /api/me/projects/{id}/requests`, `GET /api/me/project-requests`, `POST /api/me/project-requests/{id}/withdraw`, `GET /api/me/learning`, `PUT /api/me/learning/{assignmentId}/steps/{stepId}` | USER |
| Dashboards | `GET /api/dashboard/platform` · `/company` · `/me` | SUPER_ADMIN · COMPANY_ADMIN · USER |
