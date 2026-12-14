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
`admin@techcorp.com` … (one Company Admin per demo company), `user@skillmapr.com` (collaborator, TechCorp).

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
* Suspending a company or deactivating a user blocks access immediately, including tokens already issued.
* Errors use one JSON shape: `{status, error, message, timestamp}` (+ `fieldErrors` for validation).
