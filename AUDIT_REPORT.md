# SkillMapr — Phase 0 Repository Audit Report

> **Status 2026-12-14:** this report describes the code *as received*. Phase 1 has since fixed S1–S3, S5–S11, S13, S16 and S17 (verified by replayed probes and 39 backend + 47 frontend tests). Still open: S4 (secrets externalized, but the leaked values must be rotated by the owner), S12 (hard delete, Q4), S14 (token in OAuth URL / `localStorage`), S15 (partly: download scoping), S18 (no login rate limiting). See the `checklist.md` execution log for current state and the remaining open items.

**Date:** 2026-11-30
**Scope:** `skillMapr-api-spring/` (backend), `skillMapr-client/` (frontend), `project_desc.md`, `checklist.md`, `prompt.md`
**Code changes made during audit:** none. The only things created were build outputs that git ignores (`skillMapr-client/node_modules`, `skillMapr-client/dist`, `skillMapr-api-spring/target`) and this report. `checklist.md` Phase 0 was updated.

Severity legend: **CRIT** = exploitable now / release-blocking · **HIGH** · **MED** · **LOW**

---

## 1. Repository structure and architecture

```
skillMapr-java/
├── project_desc.md, checklist.md, prompt.md      (planning documents)
├── skillMapr-api-spring/                          (NOT a git repository)
│   ├── pom.xml, mvnw (Maven wrapper 3.3.2 → Maven 3.9.10)
│   ├── src/main/java/com/samad/skillMapr_api/
│   │   ├── auth/          login/register for User and Company, OAuth2 (Google/GitHub)
│   │   ├── config/        SecurityConfig, JwtAuthenticationFilter, JwtUtils, CorsConfig, OpenApiConfig
│   │   ├── controllers/   TestController, api/{Company,Project,User,Skill,Experience,File}Controller
│   │   ├── services/      CompanyService, ProjectService, FileStorageService
│   │   ├── repositories/  Spring Data JPA repositories (5)
│   │   ├── models/        Company, User, Role, Skill, UserSkill, Experience, Project, CRProfile
│   │   ├── dto/           Company/*, Project/*, Skill/SkillResponse, FileUploadResponse
│   │   ├── exceptions/    GlobalExceptionHandler (+2 custom exceptions)
│   │   └── data/          DataSeeder (CommandLineRunner) + 4 seeders
│   ├── src/main/resources/application.properties (single profile, secrets inline)
│   └── src/test/.../SkillMaprApiApplicationTests.java (contextLoads only)
└── skillMapr-client/                              (git repo, 1 commit "initial commit"; almost all work uncommitted)
    └── src/app/
        ├── core/        guards/auth.guard.ts, interceptors/auth.interceptor.ts,
        │                services/{auth,company,project}.service.ts
        ├── features/    admin/ (dashboard, company-list, company-form)
        │                auth/  (login, signup, oauth-buttons, oauth2-success)
        │                corp/  (dashboard, project-list, project-form, user-form, user-profile, users-list)
        │                landingPage/
        └── shared/      layout/auth-layout, unauthorized
```

**Backend request flow:** HTTP → CORS → `JwtAuthenticationFilter` (parses the Bearer token; if `userType == "COMPANY"` it loads `Company` by `email`, otherwise it loads `User` by `email`; puts the entity in the SecurityContext as the principal) → URL rules (`/api/auth/**`, OAuth, Swagger, `/` are public; everything else needs authentication) → `@PreAuthorize` role checks → controller. Some controllers call repositories directly; others go through services. Several controllers accept and return **JPA entities** directly.

**Frontend:** Angular 20 with standalone components, an eagerly loaded router, class-based `CanActivate` guards, a functional HTTP interceptor, and services with hard-coded `http://localhost:8080` URLs. Tokens and the user object are kept in `localStorage`. Styling uses Tailwind 4 through PostCSS, plus Font Awesome.

**Persistence:** Hibernate `ddl-auto`. There is **no migration tool** (no Flyway or Liquibase). `application.properties` sets `ddl-auto=update` and then `ddl-auto=create`, and the later value wins. **The schema is dropped and recreated on every start.**

## 2. Verified technology versions

| Item | Required | Verified | Source |
|---|---|---|---|
| Java | 21 | 21 (`java.version`); JDK 21.0.13 used | pom.xml |
| Spring Boot | 3.5.3 | **3.5.3** ✔ | pom.xml parent |
| Spring Security / Data JPA / Validation / OAuth2 client | — | Boot-managed | pom.xml |
| jjwt | — | 0.11.5 | pom.xml |
| Lombok | — | 1.18.32 | pom.xml |
| springdoc-openapi | — | 2.5.0, **incompatible with Boot 3.5** (runtime `NoSuchMethodError` in `ControllerAdviceBean`) | pom.xml + runtime log |
| PostgreSQL driver | — | Boot-managed; tested against PostgreSQL 16 | pom.xml |
| Angular | 20 | **20.1.0** ✔ (`^20.0.0` in package.json) | package-lock / node_modules |
| Angular CLI / build | — | 20.1.0 | node_modules |
| TypeScript | — | 5.8.3 | node_modules |
| Tailwind CSS | 4 | **4.1.11** ✔ | node_modules |
| RxJS | — | 7.8.2 | node_modules |
| Unit tests (FE) | — | Karma 6.4 + Jasmine 5 | package.json |
| Unit tests (BE) | — | JUnit 5 via spring-boot-starter-test | pom.xml |
| Package manager | — | npm (package-lock.json) | repo |

## 3. Data model

| Entity (table) | Key fields | Relationships | Tenant link |
|---|---|---|---|
| `Company` (companies) | name, email (contact, **not unique**), loginEmail (unique), **password**, phone, address, website, description, logo, contactPerson, status `ACTIVE/INACTIVE`, isActive | 1-N User (`employees`), 1-N Project, both `cascade=ALL` | **is the tenant and also a login principal** (`implements UserDetails`, role `COMPANY_ADMIN`) |
| `User` (users) | fullName, email (unique), password, role, provider, isActive | N-1 Company (**nullable**), 1-N Experience, 1-N UserSkill, 1-N CRProfile | `company_id`, nullable |
| `Role` (enum) | `SUPER_ADMIN`, `COMPANY_ADMIN`, `USER` | — | — |
| `Skill` (skills) | name, description, category | 1-N Experience, 1-N UserSkill, N-N Project | **global, no tenant** |
| `UserSkill` (user_skills) | user, skill, `certified` (Boolean, default false) | — | via User. The intended unique (user, skill) constraint sits on an inner dummy class and **has no effect** |
| `Experience` (experiences) | description, yearsOfExperience, level `BEGINNER…EXPERT` | N-1 User, N-1 Skill | via User |
| `Project` (projects) | name, description | N-1 Company (not null), N-N Skill (`project_required_skills`), 1-N CRProfile | `company_id` ✔ |
| `CRProfile` (cr_profiles) | content (TEXT) | N-1 User, N-1 Project | via Project. Comment says "for AI"; **no API or UI uses it** |

**Missing domain concepts required by `project_desc.md`:**
- Skill validation state (only a boolean `certified`; no PENDING/APPROVED/REJECTED, reviewer, or timestamp)
- Project participation requests
- Project assignments/membership
- Learning paths, learning-path assignments, and progress
- Audit records

## 4. Authentication and authorization (as observed)

There are **two parallel principal types**:
1. **`User`** logs in at `POST /api/auth/login`. The JWT has `sub=email`, `role`, `userType=USER`, `userId`, and `fullName`.
2. **`Company`** logs in at `POST /api/auth/company/login` using `loginEmail` and the company's password. The JWT has `sub=company.email` (the *contact* email), `userType=COMPANY`, and `companyId`. **This is a shared company login, which the spec explicitly forbids** (§4).

Other properties:
- **Passwords:** BCrypt (strength 10) for self-registration, company creation, and seeders. **`POST/PUT /api/users` store whatever the client sends, unhashed or null.**
- **JWT:** HS256 with a secret in `application.properties` (committed). Access tokens last 24h; refresh tokens last 7 days. There is no revocation, rotation, or logout on the server side.
- **The filter does not check `token type`, `isEnabled()`, or company status.** Deactivated users and suspended tenants keep access until their token expires (verified, P10). Refresh tokens are accepted as access tokens (verified, P3).
- **Company token lookup bug:** the filter loads a Company by `email` (contact email, not unique) but the token subject is also `email`. Company tokens therefore only work while `email` is unique, and `refreshCompanyToken` looks up by `loginEmail`, which breaks when `email ≠ loginEmail`.
- **OAuth2 (Google/GitHub):** this auto-creates a `USER` with no company and an empty password. It redirects to `http://localhost:4200/oauth2/success?token=<JWT>`, which puts the token in the URL and browser history. No refresh token is issued.
- **Public self-registration:** `POST /api/auth/register` creates a tenant-less `USER`. `POST /api/auth/company/register` **lets anyone create a tenant together with a company-admin login** (verified, P2).
- **Unauthenticated or failed requests:** because `oauth2Login` is configured and `/error` is not permitted, every 401, every unhandled exception (`RuntimeException`, `ClassCastException`, serialization errors, malformed JWTs) **becomes a `302` redirect to `/login`** (verified, P8/P9/P11/P12/P13). The SPA's 401 refresh logic therefore never fires, and real errors are invisible.
- **Role checks:** URL rules only require authentication; the real checks are `@PreAuthorize`. `SkillController` refers to a non-existent `ROLE_ADMIN`.
- **Tenant scope:** derived from the principal only in `ProjectService` (casts the principal to `Company`) and `UserController` (looks up the company by `auth.getName()` → `loginEmail`). **A `User` with role `COMPANY_ADMIN` cannot use projects at all** (`ClassCastException`, verified P13), and `UserController` cannot resolve that user's company either. The individual-account company-admin model that the spec requires therefore does not work today.

## 5. Feature inventory mapped to `project_desc.md`

| Requirement | Status | Evidence |
|---|---|---|
| **5.1 Tenant create/list/update/delete/status/reset password/search (Super Admin)** | **Partial** | `CompanyController` + `CompanyService`, Angular `admin/dashboard`, `company-list`, `company-form`. Works for CRUD, but the "company" record *is* the login (shared credential); delete cascades to all users and projects; status change is not enforced on existing tokens. |
| Provision an individual Company Administrator for a tenant | **Missing** | No endpoint creates a `User` with `COMPANY_ADMIN` linked to a company. |
| Tenant suspension policy enforced | **Broken** | P10: a suspended tenant's token still works. |
| **5.2 Collaborator account management** | **Broken / insecure** | `UserController` exists. Created users get plaintext passwords and cannot log in. Mass assignment of `role` (P5). Responses include password hashes (P3/P4). Frontend `users-list`, `user-form`, and `user-profile` are empty placeholders ("works!"). |
| Collaborator self-service profile | **Missing** | No `/me` endpoint. `GET /api/users/{id}` works for the user's own record but leaks the hash. |
| **5.3 Skills: catalogue** | **Partial / insecure** | `GET/POST /api/skills` (global catalogue). Any company admin writes to the shared global catalogue (P14). |
| Self-declared skill → pending → admin approve/reject | **Missing** | `UserSkill.certified` exists, but there are no endpoints or UI. |
| Experience records | **Partial / insecure** | `ExperienceController` CRUD takes and returns entities with no ownership or tenant checks (P7: any user lists every tenant's data, including password hashes of nested users). No UI. |
| **5.4 Learning paths** | **Missing** | No entities, endpoints, or UI. |
| **5.5 Projects: company-scoped CRUD + required skills** | **Partial** | Backend `ProjectController/Service` is correctly scoped for *Company* principals (cross-tenant read denied in P9, though it surfaces as a 302). Only works for the shared company login. |
| Projects: Angular UI | **Broken** | `project.service.ts` expects a `{success,data,message}` envelope and fields (status, dates, budget, priority, manager, teamMembers, progress, `/stats`, `/manager/{id}`, `/team-members`) that the backend does not have. `project-list` and `project-form` are **not routed or used anywhere**. |
| Collaborator browse projects / request to join / approval / assignment | **Missing** | Nothing in the backend or frontend. |
| **5.6 Dashboards: Super Admin** | **Partial** | Real company counts, but the "growth %" and chart use **`Math.random()`** fake data. |
| Dashboards: Company Admin | **Placeholder** | `corp/dashboard` has hard-coded `0` stats (Employees, Skills, *Departments*, Skill gaps) and buttons that do nothing. |
| Dashboards: Collaborator | **Broken** | The `/dashboard` route renders the **Super Admin** dashboard component, which calls `/api/companies` (forbidden). |
| File upload (company logos) | **Partial / risky** | `FileController`: SUPER_ADMIN upload, the original filename is used in the path, SVG is served inline, any authenticated user can download. |
| Swagger / OpenAPI | **Broken** | springdoc 2.5.0 vs Boot 3.5.3 `NoSuchMethodError`. |
| Password reset (frontend) | **Broken** | The Angular code calls `/api/auth/forgot-password` and `/reset-password`, which do not exist. |

## 6. Complete / partial / missing / broken summary

- **Works:** backend compiles; Super Admin company CRUD (data layer); company-scoped project CRUD for the company login; BCrypt on main paths; Angular production build; landing, login, and signup pages render.
- **Partial:** tenant management, skill catalogue, experiences, admin dashboard, frontend guards (UI-only role checks).
- **Missing:** individual company-admin provisioning, collaborator self-service, the skill validation workflow, project requests and assignments, learning paths, a collaborator dashboard, migrations, and real tests.
- **Broken:** user creation (plaintext passwords), role security, token handling, error responses (302s), the project UI contract, the corp dashboard, the collaborator route, Swagger, the frontend test suite, and the double bootstrap (`app.config.ts` also calls `bootstrapApplication`).
- **Unclear:** the purpose of `CRProfile` (AI profiles?); whether `Experience` (years + level) is the intended "proficiency model"; whether OAuth login and public self-registration should be kept.

## 7. Build/test baseline (exact commands)

| # | Command | Result |
|---|---|---|
| B1 | `cd skillMapr-api-spring && mvn -B test` (no DB running) | **FAIL**: compiles; `contextLoads` errors with `Connection to localhost:5432 refused` |
| B2 | Started a throwaway PostgreSQL 16 (trust auth), created DB `skillMapr`, then `SPRING_DATASOURCE_PASSWORD=<local> mvn -B test` | **PASS**: 1 test, 0 failures. This is the only backend test. |
| B3 | `mvn -B spring-boot:run` against the same DB | Starts in ~6s; seeders run; schema recreated |
| F1 | `cd skillMapr-client && npm ci` | **PASS** |
| F2 | `npx ng build` (production) | **PASS** with 2 budget warnings: initial bundle 686 kB > 500 kB; `landing-page.css` 4.39 kB > 4 kB |
| F3 | `npx ng test --watch=false` (headless Chromium with `--no-sandbox` via a scratch Karma config; nothing added to the repo) | **FAIL (compile)**: `company-form.spec.ts`, `company-list.spec.ts`, and `oauth2-success.spec.ts` import class names that no longer exist (TS2305) |
| F4 | Same as F3 on a **scratch copy** with those 3 specs removed | **FAIL**: 45 specs, 37 executed, **7 failed** (App title; Dashboard and Login `No provider for HttpClient`; 4 landing-page specs), then the browser disconnected (timeout) |

No frontend or backend test covers authentication, authorization, tenants, or services.
**Local DB setup:** there is no documented setup (the READMEs are Angular boilerplate only). The app requires a PostgreSQL database named `skillMapr` on `localhost:5432`, user `postgres`, and the committed password, unless overridden with `SPRING_DATASOURCE_*` env vars (verified to work).

### Runtime security probes (local throwaway instance, test accounts made through public endpoints)

| Probe | Result |
|---|---|
| P1 Anonymous `POST /api/auth/register` | 200, creates a tenant-less USER |
| P2 Anonymous `POST /api/auth/company/register` | 200, **anyone can create a tenant + admin login** |
| P3 **Refresh token used as access token** | 200 ✔ accepted |
| P4 `GET /api/users/{id}` | 200, **response contains the BCrypt `password` hash** and internal fields |
| P5 Company admin `POST /api/users` with `role: SUPER_ADMIN` | 200, user saved as **SUPER_ADMIN** with a **plaintext password** |
| P6 Login as that user | 401 (plaintext password fails BCrypt), so the "create user" flow is unusable for password login |
| **P16 Company admin `PUT /api/users/{id}` with `role: SUPER_ADMIN` on own collaborator** | Response 302, **but committed**. The collaborator's *existing* token then returned 200 on `GET /api/companies`, listing **all 7 tenants**. Password also set to NULL. **CRITICAL privilege escalation.** |
| P7 Collaborator `GET /api/experiences` | 200, every tenant's experiences, including nested user **password hashes** |
| P9 Tenant B `GET /api/projects/{tenantA project}` | Denied (but as a 302, not 403/404). Project scoping holds. |
| P10 Tenant A set INACTIVE, old token reused | **200**: suspension not enforced |
| P11/P12 No token / garbage token | 302 → `/login` instead of 401 |
| P13 `User` with role COMPANY_ADMIN calls `/api/projects` | 302 (ClassCastException) |
| P14 Tenant B admin `POST /api/skills` | 200: writes to the global catalogue that all tenants share |

## 8. Security and tenant-isolation risks (ranked)

| # | Sev | Finding | Location |
|---|---|---|---|
| S1 | **CRIT** | Mass assignment on `User` entity: company admins can set `role` (incl. SUPER_ADMIN), `password`, `isActive`, `id`. **Verified escalation to platform admin.** | `UserController.create/update` |
| S2 | **CRIT** | Password hashes and internal entity graph returned by API | `UserController`, `ExperienceController` (entities serialized directly) |
| S3 | **CRIT** | `ExperienceController`: no ownership or tenant checks on any operation (IDOR across tenants) | `ExperienceController` |
| S4 | **CRIT** | Secrets committed in plain text: DB password, JWT signing secret, **Google and GitHub OAuth client secrets**. These must be treated as compromised and **rotated**, whatever happens in the code. | `application.properties` |
| S5 | **CRIT** | Shared company credential model (Company = login), contrary to spec §4 | `Company implements UserDetails`, `CompanyAuth*` |
| S6 | **HIGH** | Anonymous tenant creation via `/api/auth/company/register` | `CompanyAuthController` |
| S7 | **HIGH** | Refresh tokens accepted as access tokens; no token-type claim check | `JwtAuthenticationFilter`, `JwtUtils` |
| S8 | **HIGH** | Disabled users and suspended tenants retain access (no `isEnabled()` / status check per request) | `JwtAuthenticationFilter` |
| S9 | **HIGH** | `ddl-auto=create` drops the database on every start; seeders run in every environment with known default accounts | `application.properties`, `data/*` |
| S10 | **HIGH** | Global skill catalogue writable by any tenant (cross-tenant data pollution) | `SkillController` |
| S11 | **HIGH** | Users created by company admins get plaintext/null passwords | `UserController` |
| S12 | **MED** | Company delete cascades to all users and projects (destructive, no soft delete) | `Company` `cascade=ALL`, `CompanyService.deleteCompany` |
| S13 | **MED** | All errors become 302 redirects; no consistent JSON error contract; `RuntimeException` used for not-found | `SecurityConfig`, services |
| S14 | **MED** | JWT in OAuth redirect URL; tokens in `localStorage`; OAuth auto-provisions tenant-less users | `OAuth2SuccessHandler`, `auth.service.ts` |
| S15 | **MED** | File upload: client-supplied filename in path (traversal possible for SUPER_ADMIN), SVG served inline (stored XSS), any authenticated user downloads any file | `FileStorageService`, `FileController` |
| S16 | **MED** | Seeded users/companies have no tenant link; `UserSkill` unique constraint ineffective; `Company.email` not unique but used for lookup | models, seeders |
| S17 | **LOW** | DEBUG logging + `show-sql`; verbose `console.log` of token presence in the SPA; `frameOptions().disable()` left over for H2; arbitrary `sortBy` causes 500 | config, client |
| S18 | **LOW** | No rate limiting or lockout on login (noted in `authProdTodo.md`) | auth |

## 9. Product questions that block implementation

**Q1 – Account model migration (blocks Phase 1).** The spec requires individual accounts, but today the `Company` row is the company-admin login.
- **Option A (recommended):** keep `Company` as a pure tenant. Create a `User(role=COMPANY_ADMIN, company=X)` for each existing company login, copying its `loginEmail` and BCrypt hash so existing admins can still sign in. Then remove `Company implements UserDetails`, `/api/auth/company/*`, and the `loginEmail`/`password` columns (after a migration).
- **Option B:** keep both login types temporarily behind a deprecation flag.
Which do you prefer, and is there production data to preserve? This also decides whether we adopt **Flyway** (recommended; replaces `ddl-auto`).

**Q2 – Public registration.** Remove `POST /api/auth/company/register` (tenants created only by Super Admin)? Remove or keep `POST /api/auth/register` (tenant-less users)? Keep Google/GitHub OAuth, and if so, may OAuth only log in *existing* provisioned users?

**Q3 – Account provisioning.** Should admins set initial passwords, or should there be invitation/reset emails? (Email would add an SMTP dependency that needs your approval.) Can a company have multiple admins? Can a company admin create other company admins?

**Q4 – Tenant suspension policy.** When a tenant is suspended: block all its users' logins and existing tokens immediately (recommended)? Read-only access? And should "delete company" be a hard delete or a soft archive?

**Q5 – Skill catalogue ownership.** Global catalogue managed by Super Admin, per-tenant catalogues, or global plus tenant extensions? Can collaborators propose new skills or only pick from the catalogue?

**Q6 – Skill validation model.** Replace `certified` with `status = PENDING | APPROVED | REJECTED` plus `reviewedBy` and `reviewedAt`? Rejection reason or "request more information"? Is the existing `Experience.level` (BEGINNER…EXPERT) + `yearsOfExperience` the proficiency model, and should it attach to the user-skill?

**Q7 – Projects.** Lifecycle states, visibility to collaborators (all projects or only "open" ones?), dates, capacity, allocation %. Can admins assign without a request? Can requests be withdrawn or resubmitted after rejection? (The frontend models status, priority, budget, and dates; the backend doesn't. Which side is the intended design?)

**Q8 – Learning paths.** Structure (ordered steps or modules with title + link?), progress model (collaborator marks steps done → % complete?), deadlines, and target skills. Does completion affect skill status?

**Q9 – `CRProfile`.** What is it for? Keep, or remove as dead code?

**Q10 – Profile fields and privacy.** Which collaborator fields exist beyond name and email? Can collaborators see other collaborators (e.g. project teammates)?

**Q11 – Audit and notifications.** Which actions must be audited (I suggest skill decisions, request decisions, role/tenant changes), and are in-app notifications needed now?

**Q12 – Secrets.** Please confirm you will rotate the committed OAuth client secrets, DB password, and JWT secret. I'll move them to environment variables with no defaults for secrets.

## 10. Proposed implementation sequence (for approval)

Each step is small, separately verifiable, and adds tests. Phase numbers match `checklist.md`.

**Step 0 – Safety net (no behavior change, can start immediately on approval)**
- 0a. Initialise git for the backend (or confirm the intended repo layout) and commit the current client work as a baseline, so every later change is reviewable.
- 0b. Add a `test` profile (Testcontainers PostgreSQL, or a local DB via env vars) so backend tests run without the committed password. Fix the 3 stale frontend specs and add an `HttpClient` test provider: test-only fixes.
- 0c. Externalise secrets to env vars; set `ddl-auto=validate` behind a profile; make seeders dev-profile only. *(Needs Q12.)*

**Step 1 – Security foundation (Phase 1). Highest priority; unblocks everything.**
- 1a. Introduce Flyway with a baseline migration of the current schema. *(Needs Q1.)*
- 1b. JSON `AuthenticationEntryPoint` / `AccessDeniedHandler` (401/403), permit `/error`, `ApiException` → `GlobalExceptionHandler` (404/409/400). Stops the 302s.
- 1c. JWT hardening: `tokenType` claim (access vs refresh), per-request `isEnabled()` + tenant-status check, single principal type.
- 1d. **Account model migration to individual users** (per Q1): `User(COMPANY_ADMIN, company)`, remove the shared company login, keep existing admins able to sign in.
- 1e. `CurrentUser`/`TenantContext` helper that resolves company scope from the authenticated `User`; refactor `ProjectService` and `UserController` to use it.
- 1f. Replace entity I/O with DTOs in `UserController`, `ExperienceController`, `SkillController`; hash passwords; forbid role/company changes by non-super-admins; remove public tenant registration (Q2).
- 1g. Security test suite (MockMvc + 2 tenants): positive and negative tests for every endpoint, including the verified exploits P3, P5, P7, P10, P14, and P16 as regression tests.

**Step 2 – Platform admin (Phase 2):** tenant CRUD on the new model; provision company admin; suspension enforced; fix admin dashboard fake metrics (remove `Math.random()`).
**Step 3 – Collaborator management (Phase 3):** company-scoped user CRUD + `/api/me` profile; implement the empty `users-list`/`user-form`/`user-profile` components.
**Step 4 – Skills (Phase 4):** validation status migration, declare → review queue → approve/reject (per Q5/Q6).
**Step 5 – Projects (Phase 5):** align `project.service.ts` with the real API, wire `project-list`/`project-form` into `/corp`, then add requests and assignments (per Q7).
**Step 6 – Learning paths (Phase 6):** new domain per Q8.
**Step 7 – Dashboards (Phase 7):** real per-role data; dedicated collaborator dashboard; fix the double bootstrap; centralise the API base URL in environment config.
**Steps 8–9:** cross-cutting review (file upload hardening, springdoc version alignment *(minor dependency bump that needs your approval)*, budgets, accessibility), full regression, and docs.

**Dependencies and risks**
- Step 1d (account migration) is the riskiest change: it alters login for every existing company admin and needs Q1 answered and Flyway in place first.
- Steps 4–6 depend on product answers Q5–Q8. Building them before those answers would mean inventing business rules, which `prompt.md` forbids.
- The frontend project UI currently models fields the backend lacks. Q7 decides whether the backend grows or the UI shrinks.
- Without git on the backend, rollback is not possible. Step 0a should happen first.
