# SkillMapr — Implementation Checklist

**Purpose:** Track the completion of the existing SkillMapr application against `project_desc.md`.  
**Rule:** Do not mark an item complete until it has been implemented and verified.  
**Initial status:** Phase 0 audit performed 2026-11-30 — see `AUDIT_REPORT.md` for full evidence (section numbers referenced as §n).

Status convention:
- `[ ]` Not started / not verified
- `[x]` Implemented and verified
- `[!]` Blocked or requires product-owner decision
- `[~]` In progress

---

## Phase 0 — Repository audit (mandatory; no feature implementation yet)

### 0.1 Repository inventory
- [x] Inspect the complete repository structure, including backend, frontend, configuration, scripts, and documentation. — §1. No scripts/CI/Docker; READMEs are Angular boilerplate only.
- [x] Identify the backend build system and inspect dependency/version declarations. — Maven (wrapper 3.3.2/Maven 3.9.10), §2.
- [x] Verify Java version and Spring Boot version against the required baseline. — Java 21 ✔, Spring Boot 3.5.3 ✔. Discrepancy: springdoc 2.5.0 incompatible with Boot 3.5 (runtime NoSuchMethodError).
- [x] Identify frontend package manager, Angular version, TypeScript version, and Tailwind version. — npm; Angular 20.1.0; TS 5.8.3; Tailwind 4.1.11.
- [x] Identify database access technology, schema, and migration mechanism. — Spring Data JPA/Hibernate; NO migration tool; `ddl-auto=create` (drops schema each start). §3.
- [x] Identify existing test frameworks and test commands. — BE: JUnit5 `mvn test` (1 contextLoads test). FE: Karma/Jasmine `ng test` (scaffold specs + landing page specs).
- [x] Identify local development, build, and deployment instructions. — None beyond Angular boilerplate; no deployment config exists. Documenting is a Phase 9 task.
- [x] Identify environment variables and configuration profiles without exposing secret values. — Single profile; no env vars used; DB password, JWT secret and Google/GitHub OAuth client secrets are COMMITTED in `application.properties` (values not reproduced). `SPRING_DATASOURCE_*` env overrides verified to work.
- [x] Check Git status and avoid overwriting or reverting user changes. — Backend is not a git repo. Client: 1 commit, nearly all work uncommitted (20 modified, 6 untracked paths). Nothing modified by the audit; only ignored build outputs (`node_modules`, `dist`, `target`) created.

### 0.2 Existing feature inventory
- [x] Map existing authentication and account-management behavior. — §4. Two principal types (User and Company-as-login = shared credential).
- [x] Map existing roles, authorities, and authorization rules. — Role enum SUPER_ADMIN/COMPANY_ADMIN/USER; `@PreAuthorize` per endpoint; `ROLE_ADMIN` referenced but does not exist. §4.
- [x] Inventory existing entities, relationships, repositories, services, controllers, and DTOs. — §1, §3.
- [x] Inventory Angular routes, modules/components, services, guards, interceptors, and state patterns. — §1, §5. Double bootstrap in `app.config.ts`.
- [x] Identify existing dashboards and the data they use. — Super Admin: real company counts + `Math.random()` growth/chart; Corp: hard-coded zeros; Collaborator `/dashboard` renders the Super Admin component. §5.
- [x] Identify existing CRUD functionality and its completeness. — Company CRUD (partial), Project CRUD (backend only, company-login only), User CRUD (insecure), Skill (create/list/delete), Experience (unscoped). §5.
- [x] Identify unfinished, placeholder, mocked, or broken functionality. — §5, §6.
- [x] Identify duplicated logic, dead code, obvious defects, and security concerns. — §8 (S1–S18). Dead/unused: `CRProfile`, `TestController`, `project-list`/`project-form` (unrouted), `app_routes_guarded_todo.md`, commented CORS config.
- [x] Identify current API contracts and frontend/backend mismatches. — `project.service.ts` envelope/fields/endpoints don't exist in backend; `/api/auth/forgot-password` & `/reset-password` missing. §5.

### 0.3 Audit output and baseline
- [x] Run the existing backend build and tests without changing code. — B1 `mvn -B test` no DB: FAIL (connection refused). B2 with local PostgreSQL 16 via env override: PASS 1/1. §7.
- [x] Run the existing frontend build and tests without changing code. — `npm ci` PASS; `ng build` PASS (2 budget warnings); `ng test` FAIL to compile (3 stale specs). §7.
- [x] Record baseline failures separately from failures introduced later. — Baseline table §7 (B1–B3, F1–F4); runtime probes P1–P16.
- [x] Verify whether the application can connect to a local/test PostgreSQL instance using documented setup. — No documented setup exists; app connects to a local PostgreSQL 16 DB `skillMapr` when `SPRING_DATASOURCE_PASSWORD` is supplied; starts in ~6s.
- [x] Produce a concise repository audit report with file paths and evidence. — `AUDIT_REPORT.md`.
- [x] Map existing features to the requirements in `project_desc.md`. — §5.
- [x] Classify each requirement as implemented, partial, missing, broken, or unclear. — §5, §6.
- [x] Identify high-risk security and data-integrity gaps. — §8; CRIT privilege escalation verified at runtime (P16).
- [x] List product questions that block safe implementation. — §9 (Q1–Q12).
- [x] Propose a phased implementation plan and dependencies. — §10.
- [x] Wait for product-owner approval before major architectural changes or decisions that resolve open product questions. — Owner approved 2026-12 ("go ahead"); Q1 answered (individual company-admin accounts, Flyway allowed, no prod data). Q2 left unanswered → interim reversible defaults recorded in Execution log; Q3–Q12 still open.

### 0.4 Newly discovered tasks (pre-implementation safety net)
- [x] Put the backend under version control and commit the current client baseline before any change. — BE git init, baseline `b4a2b91` (original `application.properties` withheld: contained secrets). Client baseline `9244a30`.
- [!] Rotate committed secrets (DB password, JWT secret, Google & GitHub OAuth client secrets) — **owner action**. Values are now read from env vars only (`DB_PASSWORD`, `JWT_SECRET`, `GOOGLE_*`, `GITHUB_*`) and were never committed to the new BE repo; the old values must still be considered leaked.
- [x] Add a backend test profile that runs without committed credentials. — `src/test/resources/application-test.properties` (`TEST_DB_URL/USERNAME/PASSWORD`, test-only JWT secret). Docker unavailable here, so env-var PostgreSQL rather than Testcontainers. `mvn -B clean test` 39/39 PASS.
- [x] Fix 3 stale frontend specs (TS2305) and missing `HttpClient` test providers so `ng test` compiles and runs headless. — Class names fixed; providers added; 4 wrong landing-page expectations corrected. `ng test` headless: **47/47 SUCCESS** (baseline: compile FAIL). Client commit `236667b`.

**Phase 0 exit criteria:** The agent can explain the current architecture, what works, what does not, the baseline build/test state, and the proposed plan. No broad rewrite has been performed. **Status: audit complete; phase gated on owner approval (last 0.3 item).**

## Phase 1 — Architecture, domain model, and security foundation

- [x] Confirm the existing architecture and document its main layers and request/data flow. — `AUDIT_REPORT.md` §1/§4; BE `README.md`.
- [x] Confirm the existing data model and map company-owned entities to a tenant. — `V1__baseline_schema.sql`: users/projects → `company_id`; experiences via user; skills global (Q5).
- [x] Identify all API operations that read or mutate company-owned data. — All in `UserController`, `ProjectController`, `ExperienceController`, `CompanyController`; each now scoped in its service.
- [x] Define a tenant-context strategy based on the authenticated principal. — `AuthUser` principal reloaded from DB per request; `CurrentUser.requireCompanyId()`; tenant never taken from the request body; out-of-scope ids → 404.
- [x] Confirm individual-account authentication for all users. — Company login removed; `POST /api/auth/login` for all roles; dev seed creates a COMPANY_ADMIN per former company login. BE tests: `AuthenticationSecurityTest`, `UserAndCompanyAuthorizationTest`, `TenantResourceIsolationTest`.
- [x] Define platform-level versus company-level roles using existing conventions where possible. — Existing enum kept; DB check `ck_users_role_tenant` (SUPER_ADMIN ⇔ no company).
- [x] Define authorization rules for Super Administrator, Company Administrator, and Collaborator. — URL gates in `SecurityConfig` + `@PreAuthorize` + service checks; matrix in BE `README.md`.
- [~] Review password hashing, JWT creation/validation, expiry, and logout/revocation behavior. — BCrypt everywhere; ACCESS/REFRESH token types; ≥32-byte secret enforced; deactivation/suspension revokes immediately. Open: no server-side logout/refresh rotation; OAuth token in URL (S14).
- [x] Review account activation/suspension behavior. — `AccountStatusPolicy` checked at login and on every request (probe P10: suspended tenant's old token → 401).
- [~] Review CORS, CSRF applicability, security headers, and secret configuration. — CORS origin from `APP_FRONTEND_URL`; CSRF disabled (stateless bearer, no cookies); secrets externalized. Security headers beyond Spring defaults not yet reviewed.
- [x] Define safe API error responses and input-validation conventions. — `ApiException` + `GlobalExceptionHandler` JSON contract; 500s return a generic message.
- [x] Add or update database migrations only after the domain changes are approved. — Flyway V1 after Q1 approval; `ddl-auto=validate`.
- [x] Add tests proving that users cannot access another tenant's records. — `TenantResourceIsolationTest` (11), `UserAndCompanyAuthorizationTest`.
- [x] Add tests proving collaborators cannot invoke administrator or super-administrator actions. — BE tests: `AuthenticationSecurityTest`, `UserAndCompanyAuthorizationTest`, `TenantResourceIsolationTest`.
- [x] Add tests proving company administrators cannot invoke platform-level actions. — `UserAndCompanyAuthorizationTest` (incl. P5/P16 regressions).
- [x] Document any unresolved security or product decisions. — Execution log 2026-12-14 + open `[!]` items.
- [x] Migrate from shared Company login to individual `User(COMPANY_ADMIN)` accounts — Q1. Company create provisions its first admin atomically; FE form updated. Verified: `admin@techcorp.com` logs in as COMPANY_ADMIN (dev run).
- [x] Introduce Flyway and stop `ddl-auto=create` — Q1. Dev run: Flyway migrated V1 on empty DB.
- [x] Return JSON 401/403/404 instead of 302 redirects. — `JsonAuthHandlers`; probes P11/P12 → 401 JSON.
- [x] Reject refresh tokens as access tokens; check active and tenant status on every request. — Probe P3 → 401; P10 → 401.
- [x] Replace entity request/response bodies with DTOs; never serialize password hashes. — Probe P4: no `password` in `/api/users/me`.
- [x] Fix verified escalation via `role` on `POST/PUT /api/users` (P5/P16). — P5 → 403; P16 role ignored; regression tests in `UserAndCompanyAuthorizationTest`.
- [x] Hash passwords on admin-created users. — `UserService.newAccount()`/`resetPassword`; covered by login tests.
- [x] Add ownership + tenant checks to all `/api/experiences` operations (P7). — Probe P7: collaborator sees own only; isolation tests.
- [x] Restrict seeders to a dev profile. — Single `DevDataSeeder`, `@Profile("dev")`, empty DB + `APP_SEED_PASSWORD` required.
- [!] Decide fate of public `/api/auth/register`, `/api/auth/company/register`, and OAuth auto-provisioning — Q2 unanswered. **Interim (reversible):** both registrations removed (spec: only Super Admin creates tenants; DB forbids tenant-less users); OAuth signs in existing active accounts only, enabled only with the `oauth` profile. Probe P2 → 401.

## Phase 2 — Platform administration and tenant onboarding

- [ ] Define and confirm the company/tenant data fields.
- [ ] Implement or complete tenant creation by Super Administrator.
- [ ] Implement tenant listing and tenant detail views for Super Administrator.
- [ ] Implement tenant update and lifecycle management.
- [ ] Implement tenant activation/suspension behavior consistently across authentication and APIs.
- [ ] Implement provisioning of an individual Company Administrator account for a tenant.
- [ ] Ensure company administrators cannot create or promote Super Administrators.
- [ ] Ensure tenant provisioning is transactional and does not leave orphaned records.
- [ ] Add validation and duplicate handling for company and account identifiers.
- [ ] Add backend tests for tenant lifecycle and platform-level authorization.
- [ ] Add frontend loading, error, empty, and success states.
- [ ] Verify a suspended tenant cannot use company features according to the approved policy.
- [!] Decide hard delete vs archive for companies (current delete cascades to all users/projects) — Q4.
- [x] Remove `Math.random()` growth %/chart from Super Admin dashboard. — Growth computed from `createdAt` (last 30 days vs earlier); unused random chart helper deleted. Fixed NG0100 seen in `ng test`.

## Phase 3 — Individual accounts and collaborator management

- [ ] Confirm collaborator profile fields and privacy/visibility rules.
- [ ] Implement or complete individual user account creation for a company.
- [ ] Implement collaborator listing scoped to the administrator's company.
- [ ] Implement collaborator detail view with appropriate field visibility.
- [ ] Implement permitted collaborator profile updates.
- [ ] Implement account activation/deactivation according to the approved policy.
- [ ] Prevent role escalation through API payload manipulation.
- [ ] Prevent changing a user's tenant through unauthorized requests.
- [ ] Implement collaborator self-service profile updates with field-level restrictions.
- [ ] Add tests for CRUD, role restrictions, and cross-tenant access.
- [ ] Verify the UI never exposes another tenant's collaborators.
- [ ] Implement placeholder components `users-list`, `user-form`, `user-profile` (currently "works!" stubs).

## Phase 4 — Skills and competency management

- [ ] Audit existing skill/competency entities, fields, and relationships.
- [ ] Confirm the skill catalogue ownership and proficiency model.
- [ ] Confirm whether collaborators can select only catalogue skills or propose new ones.
- [ ] Implement collaborator self-declaration of a skill.
- [ ] Ensure self-declared skills are unverified/pending and cannot be self-certified.
- [ ] Implement the company administrator's pending-validation queue.
- [ ] Implement skill approval and rejection according to the approved workflow.
- [ ] Record validation status and, where approved, reviewer and decision timestamp.
- [ ] Implement collaborator visibility of skill validation status.
- [ ] Enforce tenant scope on all skill operations.
- [ ] Add tests for pending, approved, and rejected states.
- [ ] Add negative tests for self-certification, unauthorized validation, and cross-tenant access.
- [ ] Verify dashboards and profile views distinguish certified from unverified skills.
- [!] Global skill catalogue ownership — Q5. **Interim:** writes restricted to SUPER_ADMIN (probe P14 → 403); skill delete returns 409 when in use.
- [~] Fix ineffective `UserSkill (user_id, skill_id)` unique constraint — DB `UNIQUE(user_id, skill_id)` in V1. Status workflow still awaits Q6.

## Phase 5 — Projects and project staffing

- [ ] Audit existing project and assignment models.
- [ ] Confirm project fields, lifecycle, visibility, capacity, dates, and allocation rules.
- [ ] Implement or complete company-scoped project CRUD.
- [ ] Implement project requirements, including required skills where approved.
- [ ] Implement the collaborator-facing list of projects available to them.
- [ ] Implement project detail view with appropriate visibility.
- [ ] Implement collaborator participation requests.
- [ ] Ensure a request is distinct from a confirmed project assignment.
- [ ] Implement administrator review of pending requests.
- [ ] Implement approval and rejection behavior.
- [ ] Ensure approval creates or confirms an assignment exactly once.
- [ ] Implement collaborator view of assigned projects and request statuses.
- [ ] Enforce tenant scope and role restrictions on all project endpoints.
- [ ] Add tests for request lifecycle, duplicate requests, assignment consistency, and cross-tenant access.
- [ ] Verify project staffing UI reflects persisted backend state.
- [ ] Align `project.service.ts` with the real API (no `{success,data}` envelope; remove calls to non-existent endpoints) and route `project-list`/`project-form` under `/corp`.
- [x] Make project endpoints work for individual `User(COMPANY_ADMIN)` principals (P13). — Probe P13 → 200; isolation tests.

## Phase 6 — Learning paths and development tracking

- [ ] Audit existing learning-path, learning-content, assignment, and progress models.
- [ ] Confirm learning-path structure and completion/progress rules with the product owner if not already present.
- [ ] Implement or complete company-scoped learning-path CRUD.
- [ ] Implement learning-path assignment to collaborators.
- [ ] Implement collaborator view of assigned learning paths.
- [ ] Implement progress updates according to the approved model.
- [ ] Implement company administrator progress overview.
- [ ] Enforce tenant scope and role restrictions.
- [ ] Add tests for assignment, access, progress, and completion calculations.
- [ ] Verify empty states and incomplete paths are represented accurately.

## Phase 7 — Role-specific dashboards and navigation

- [ ] Audit current dashboard routes, components, APIs, and metrics.
- [ ] Define dashboard content from real available data for each role.
- [ ] Complete Super Administrator platform dashboard.
- [ ] Complete Company Administrator company dashboard.
- [ ] Complete Collaborator personal dashboard.
- [ ] Ensure each role sees only authorized navigation items.
- [ ] Ensure backend authorization remains effective even if routes or UI controls are bypassed.
- [ ] Remove or clearly label placeholder metrics and mock data.
- [ ] Add loading, error, empty, and responsive states.
- [ ] Add tests for dashboard data scoping and role-based navigation.
- [ ] Give collaborators their own dashboard (`/dashboard` currently renders the Super Admin component).
- [~] Remove double `bootstrapApplication` in `app.config.ts`; centralise API base URL. — Double bootstrap fixed (client `236667b`); API base URL centralisation pending.

## Phase 8 — Cross-cutting quality, security, and UX

- [ ] Review all API endpoints for authentication and authorization.
- [ ] Review all tenant-scoped queries for cross-tenant leakage.
- [ ] Review IDOR, mass assignment, privilege escalation, and insecure file/data access risks.
- [ ] Review validation, transaction boundaries, concurrency, and database constraints.
- [ ] Review logging to ensure secrets and sensitive data are not exposed.
- [ ] Review frontend forms for validation and useful error feedback.
- [ ] Review accessibility, keyboard navigation, labels, and responsive behavior.
- [ ] Review consistency of loading, empty, success, and error states.
- [ ] Remove obsolete code only when its replacement is verified.
- [ ] Check dependencies for known vulnerabilities using available project tooling.
- [~] Verify configuration and secrets are externalized and no credentials are committed. — Done in BE repo (env vars; jar refuses to start without `JWT_SECRET`). Rotation pending (owner).
- [~] Harden file upload: sanitize filename, block/neutralize SVG, scope downloads. — UUID names, png/jpg/gif/webp only, path normalisation, `nosniff`, writes SA-only. Download scoping pending.
- [!] Align springdoc version with Spring Boot 3.5 (minor dependency bump — needs approval).
- [ ] Remove or implement frontend calls to `/api/auth/forgot-password` and `/reset-password` (Q3).
- [!] Decide fate of unused `CRProfile` entity — Q9.

## Phase 9 — Regression, integration, and release readiness

- [ ] Run all backend unit tests.
- [ ] Run all backend integration/security tests.
- [ ] Run all frontend unit tests.
- [ ] Run frontend production build.
- [ ] Run backend production/package build.
- [ ] Run end-to-end tests if the repository has an established framework.
- [ ] Test Super Administrator workflows.
- [ ] Test Company Administrator workflows.
- [ ] Test Collaborator workflows.
- [ ] Test cross-tenant access denial using at least two separate test companies.
- [ ] Test suspended tenant behavior.
- [ ] Test invalid, expired, and unauthorized authentication scenarios.
- [ ] Verify database migrations from a clean database and from the supported existing schema.
- [ ] Verify documented local setup from a clean environment where feasible.
- [ ] Update API and developer documentation.
- [ ] Update this checklist with evidence for completed items.
- [ ] Produce a final delivery report: completed, incomplete, blocked, tests run, known risks, and next steps.

---

## Execution log

| Date | Phase / task | Change or evidence | Result |
|---|---|---|---|
| 2026-11-30 | Phase 0 / audit | Read all BE/FE source; `mvn -B test` (no DB: FAIL; with local PG16: PASS 1/1); `npm ci` PASS; `ng build` PASS (2 budget warnings); `ng test` compile FAIL (3 stale specs); scratch-copy run 45 specs/37 executed/7 failed/disconnect; runtime probes P1–P16 on local instance. Report: `AUDIT_REPORT.md`. No source changes. | Audit complete — awaiting approval |
| 2026-12-14 | Phase 0.4 + Phase 1 | BE: git baseline `b4a2b91`; Phase 1 commit `a880bcb` (individual accounts, Flyway V1, DTOs, JSON errors, token types, tenant scoping, env-var secrets, dev-only seeder, BE `README.md`). `mvn -B clean test` **39/39 PASS** (local PG16). Probes replayed: P2/P3/P10/P11/P12 → 401; P5/P14 → 403; P9 → 404; P4 no password; P7 own-only; P13 → 200; P16 role ignored. Swagger `/v3/api-docs` still 500 (springdoc 2.5.0 vs Boot 3.5 — needs approval). FE commit `236667b`: company form provisions admin; sign-up removed; interceptor refresh-once; double bootstrap fixed; random dashboard metric removed. `ng build` PASS (same 2 budget warnings as baseline); `ng test` **47/47 PASS** headless. **Interim decisions (Q2/Q4/Q5/Q10 unanswered, all reversible):** no public registration; OAuth = existing accounts only; suspension/deactivation blocks login and existing tokens immediately; company delete still hard-delete cascade; skill catalogue writes SA-only; Super Admin has no experience access; collaborators see only their own experiences. | Phase 1 done except `[!]`/`[~]` items |

## Rules for maintaining this checklist

1. Keep this file as the single progress tracker.
2. Do not check an item merely because code was written.
3. For each completed item, identify the relevant implementation and test evidence in the execution log or final report.
4. If a task is blocked by an unresolved business rule, mark it `[!]` and record the exact question.
5. If the audit finds an existing feature already complete, verify it and mark it complete with evidence; do not rebuild it unnecessarily.
6. Add newly discovered tasks under the appropriate phase instead of silently expanding scope.
7. Keep tasks small enough to implement and verify independently.
8. Do not mark a whole phase complete while required tasks remain unchecked or blocked.
