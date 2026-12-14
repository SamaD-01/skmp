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

- [x] Define and confirm the company/tenant data fields. — Existing fields kept (name, email, contact, phone, address, website, logo, status) + `archived_at` (V2).
- [x] Implement or complete tenant creation by Super Administrator. — Phase 1 (`CompanyService.create`, provisions first admin); UI smoke-tested.
- [x] Implement tenant listing and tenant detail views for Super Administrator. — `/admin/dashboard`: Current/Archived tabs, detail view lists company administrators (`GET /api/companies/{id}/admins`). Browser smoke test.
- [x] Implement tenant update and lifecycle management. — Edit, suspend/activate, archive (`DELETE`), restore (`POST /{id}/restore`); archived companies are read-only (409). `CompanyLifecycleTest` (7).
- [x] Implement tenant activation/suspension behavior consistently across authentication and APIs. — `AccountStatusPolicy`: anything not ACTIVE blocks login and existing tokens. Tests + smoke (archive → login 403, restore → 200).
- [x] Implement provisioning of an individual Company Administrator account for a tenant. — On create (Phase 1) and later from the company view (“Add an administrator”).
- [x] Ensure company administrators cannot create or promote Super Administrators. — Phase 1 (role in payload ignored, P16); `UserAndCompanyAuthorizationTest`.
- [x] Ensure tenant provisioning is transactional and does not leave orphaned records. — `@Transactional` create; duplicate admin email rolls back the company (Phase 1 test).
- [x] Add validation and duplicate handling for company and account identifiers. — Bean validation + 409 on duplicate company name/email and user email.
- [x] Add backend tests for tenant lifecycle and platform-level authorization. — `CompanyLifecycleTest`, `UserAndCompanyAuthorizationTest`.
- [x] Add frontend loading, error, empty, and success states. — Existing list states kept; toasts now shown (previously console-only).
- [x] Verify a suspended tenant cannot use company features according to the approved policy. — Login and existing tokens rejected (Phase 1 tests; archive smoke test).
- [x] Decide hard delete vs archive for companies — **Q4 decided: archive.** Data kept, logins blocked, hidden by default, restorable by Super Admin.
- [x] Remove `Math.random()` growth %/chart from Super Admin dashboard. — Growth computed from `createdAt` (last 30 days vs earlier); unused random chart helper deleted. Fixed NG0100 seen in `ng test`.
- [x] Fix: archive and status toggle were each sent twice (list + dashboard both called the API); list loaded only the first 10 companies. — Dashboard now only reloads/notifies; list uses `size=100`.

## Phase 3 — Individual accounts and collaborator management

- [!] Confirm collaborator profile fields and privacy/visibility rules. — **Q10 still open** (can collaborators see teammates? which fields may they edit themselves?). Current: collaborators see only themselves.
- [x] Implement or complete individual user account creation for a company. — `/corp/users/new` → `POST /api/users`; smoke-tested.
- [x] Implement collaborator listing scoped to the administrator's company. — `/corp/users` → `GET /api/users/company`.
- [x] Implement collaborator detail view with appropriate field visibility. — `/corp/users/:id`: profile, skill declarations with status, actions.
- [x] Implement permitted collaborator profile updates. — `/corp/users/:id/edit` (CA).
- [x] Implement account activation/deactivation according to the approved policy. — `PATCH /api/users/{id}/status`; deactivation blocks login + tokens (Phase 1 tests).
- [x] Prevent role escalation through API payload manipulation. — Phase 1 (P16).
- [x] Prevent changing a user's tenant through unauthorized requests. — Company always taken from the principal; `TenantResourceIsolationTest`.
- [!] Implement collaborator self-service profile updates with field-level restrictions. — Blocked on Q10 (which fields). Collaborators can change only their password today.
- [x] Add tests for CRUD, role restrictions, and cross-tenant access. — `UserAndCompanyAuthorizationTest` (15), `TenantResourceIsolationTest` (11).
- [x] Verify the UI never exposes another tenant's collaborators. — UI only calls company-scoped endpoints; cross-tenant ids → 404 (tests).
- [x] Implement placeholder components `users-list`, `user-form`, `user-profile`. — Rewritten with real data.

## Phase 4 — Skills and competency management

- [x] Audit existing skill/competency entities, fields, and relationships. — `UserSkill` (unused duplicate of `Experience`) dropped in V2; `Experience` is the declaration.
- [x] Confirm the skill catalogue ownership and proficiency model. — **Q5 decided:** one global catalogue owned by the Super Admin; level BEGINNER–EXPERT + years.
- [x] Confirm whether collaborators can select only catalogue skills or propose new ones. — Catalogue only.
- [x] Implement collaborator self-declaration of a skill. — `/me/skills` → `POST /api/experiences`.
- [x] Ensure self-declared skills are unverified/pending and cannot be self-certified. — Always created/updated as PENDING; self-review → 403 (`SkillValidationTest`).
- [x] Implement the company administrator's pending-validation queue. — `/corp/skill-reviews` → `GET /api/experiences/pending`.
- [x] Implement skill approval and rejection according to the approved workflow. — **Q6 decided.** Approve / reject with optional reason; non-pending → 409.
- [x] Record validation status and, where approved, reviewer and decision timestamp. — `status`, `reviewed_by`, `reviewed_at`, `rejection_reason` (V2).
- [x] Implement collaborator visibility of skill validation status. — Status badges + rejection reason on `/me/skills`.
- [x] Enforce tenant scope on all skill operations. — Tests: other tenant's declaration → 404.
- [x] Add tests for pending, approved, and rejected states. — `SkillValidationTest` (9).
- [x] Add negative tests for self-certification, unauthorized validation, and cross-tenant access. — Same class.
- [x] Verify dashboards and profile views distinguish certified from unverified skills. — Dashboards count approved vs pending; badges everywhere. Browser flow: declare → Pending → admin approves → Approved.
- [x] Global skill catalogue ownership — Q5 decided. Catalogue page `/admin/skills`; delete → 409 when used by a declaration or learning path.
- [x] Fix ineffective unique constraint — `uk_experiences_user_skill UNIQUE(user_id, skill_id)`; duplicate declaration → 409.

## Phase 5 — Projects and project staffing

- [x] Audit existing project and assignment models. — No assignment model existed; added `project_requests`, `project_assignments` (V2).
- [x] Confirm project fields, lifecycle, visibility, capacity, dates, and allocation rules. — **Q7 decided:** OPEN/IN_PROGRESS/CLOSED, optional dates, no capacity limit.
- [x] Implement or complete company-scoped project CRUD. — `/corp/projects` (+ new/edit/detail); end before start → 400.
- [x] Implement project requirements, including required skills where approved. — Existing required-skills relation kept and shown.
- [x] Implement the collaborator-facing list of projects available to them. — `/me/projects`: company's OPEN projects + their own assignments.
- [x] Implement project detail view with appropriate visibility. — CA detail with team and requests; collaborators get `GET /api/me/projects/{id}` (OPEN or assigned only).
- [x] Implement collaborator participation requests. — Request with optional message; withdraw while pending.
- [x] Ensure a request is distinct from a confirmed project assignment. — Separate tables.
- [x] Implement administrator review of pending requests. — Project page + `GET /api/projects/requests?status=`.
- [x] Implement approval and rejection behavior. — Approve/decline with optional reason; CLOSED project → 409.
- [x] Ensure approval creates or confirms an assignment exactly once. — UNIQUE(project_id,user_id); one-pending partial unique index; direct assignment approves a pending request. `ProjectStaffingTest`.
- [x] Implement collaborator view of assigned projects and request statuses. — `/me/projects`.
- [x] Enforce tenant scope and role restrictions on all project endpoints. — Tests.
- [x] Add tests for request lifecycle, duplicate requests, assignment consistency, and cross-tenant access. — `ProjectStaffingTest` (11).
- [x] Verify project staffing UI reflects persisted backend state. — Browser flow: request → Withdraw visible → admin approves → “Team (1)”.
- [x] Align `project.service.ts` with the real API and route under `/corp`. — Rewritten.
- [x] Make project endpoints work for individual `User(COMPANY_ADMIN)` principals (P13). — Probe P13 → 200; isolation tests.

## Phase 6 — Learning paths and development tracking

- [x] Audit existing learning-path models. — None existed; V2 adds paths, ordered steps, assignments, step completions.
- [x] Confirm learning-path structure and completion/progress rules. — **Q8 decided:** ordered steps; progress = done/total; completion does not change skill status.
- [x] Implement or complete company-scoped learning-path CRUD. — `/corp/learning` (+ new/edit/detail); step edits reconcile by id.
- [x] Implement learning-path assignment to collaborators. — Bulk assign with optional due date; only active collaborators of the company.
- [x] Implement collaborator view of assigned learning paths. — `/me/learning`.
- [x] Implement progress updates according to the approved model. — Tick/untick steps; `completed_at` set/cleared automatically. Browser flow: 1/3 · 33%.
- [x] Implement company administrator progress overview. — Learning path detail: per-person progress, due/overdue, completion.
- [x] Enforce tenant scope and role restrictions. — `LearningPathTest`.
- [x] Add tests for assignment, access, progress, and completion calculations. — `LearningPathTest` (8).
- [x] Verify empty states and incomplete paths are represented accurately. — Empty states on every list; 0-step paths rejected (400).

## Phase 7 — Role-specific dashboards and navigation

- [x] Audit current dashboard routes, components, APIs, and metrics.
- [x] Define dashboard content from real available data for each role. — `GET /api/dashboard/platform|company|me`.
- [x] Complete Super Administrator platform dashboard. — Company management page with real counts.
- [x] Complete Company Administrator company dashboard. — Collaborators, pending reviews/requests, projects by status, top approved skills, learning completion.
- [x] Complete Collaborator personal dashboard. — `/me/dashboard`.
- [x] Ensure each role sees only authorized navigation items. — `AppShell` nav per role; routes guarded by role.
- [x] Ensure backend authorization remains effective even if routes or UI controls are bypassed. — URL gates + `@PreAuthorize` + service checks; `DashboardTest` (3) + all role tests.
- [x] Remove or clearly label placeholder metrics and mock data. — No mock data remains in the new pages.
- [x] Add loading, error, empty, and responsive states. — `app-state` wrapper; mobile menu in the shell.
- [x] Add tests for dashboard data scoping and role-based navigation. — `DashboardTest`; browser smoke test of every route per role.
- [x] Give collaborators their own dashboard. — `/dashboard` now redirects by role (`roleHomeGuard`).
- [x] Remove double `bootstrapApplication`; centralise API base URL. — `core/api.config.ts`.

## Phase 8 — Cross-cutting quality, security, and UX

- [x] Review all API endpoints for authentication and authorization. — Every new endpoint has a URL gate + method/service check; tests per role.
- [x] Review all tenant-scoped queries for cross-tenant leakage. — All new queries take the principal's company id; cross-tenant ids → 404 (tests in every new class).
- [x] Review IDOR, mass assignment, privilege escalation, and insecure file/data access risks. — Request DTOs only; ids resolved within tenant.
- [x] Review validation, transaction boundaries, concurrency, and database constraints. — Bean validation; `@Transactional` services; uniqueness enforced in the DB (partial unique index for pending requests).
- [x] Review logging to ensure secrets and sensitive data are not exposed. — No new logging of payloads; frontend `console.log` of company data removed.
- [x] Review frontend forms for validation and useful error feedback. — Reactive forms with field errors; API messages surfaced via `errorMessage()`.
- [~] Review accessibility, keyboard navigation, labels, and responsive behavior. — New pages: labelled inputs, `role=progressbar`, focus rings, mobile nav. Legacy landing/login pages not reviewed.
- [x] Review consistency of loading, empty, success, and error states. — Shared `app-state`, toasts.
- [x] Remove obsolete code only when its replacement is verified. — `UserSkill` removed after `Experience` workflow passed tests.
- [!] Check dependencies for known vulnerabilities. — `npm audit --omit=dev` (2026-12-14): 11 advisories (1 critical `tar`, 10 high incl. `@angular/common` / `@angular/compiler` < 20.3.x patch, `postcss`, `nanoid`). Fixing means dependency upgrades → **needs approval**. No backend scanner configured.
- [~] Verify configuration and secrets are externalized and no credentials are committed. — Done in code (env vars; jar refuses to start without `JWT_SECRET`). Rotation pending (owner).
- [~] Harden file upload: sanitize filename, block/neutralize SVG, scope downloads. — UUID names, png/jpg/gif/webp only, path normalisation, `nosniff`, writes SA-only. Download scoping pending.
- [!] Align springdoc version with Spring Boot 3.5 (minor dependency bump — needs approval). `/v3/api-docs` still 500.
- [!] Remove or implement frontend calls to `/api/auth/forgot-password` and `/reset-password` — Q3 open (needs an email provider decision).
- [!] Decide fate of unused `CRProfile` entity — Q9.
- [!] OAuth tokens passed in the redirect URL (S14) and no login rate limiting (S18) — not changed; need a decision on approach.

## Phase 9 — Regression, integration, and release readiness

- [x] Run all backend unit tests. — `mvn -B -o test` **77/77 PASS**.
- [x] Run all backend integration/security tests. — Included above (MockMvc on a two-tenant fixture, local PG16).
- [x] Run all frontend unit tests. — `ng test` headless **54/54 PASS**.
- [x] Run frontend production build. — `ng build` PASS (initial-bundle and landing CSS budget warnings, pre-existing).
- [x] Run backend production/package build. — `mvn package -DskipTests` PASS.
- [~] Run end-to-end tests if the repository has an established framework. — None established; ad-hoc Playwright smoke + flow scripts run (not committed).
- [x] Test Super Administrator workflows. — Browser: list, archive, Archived tab, restore, admins view.
- [x] Test Company Administrator workflows. — Browser: every `/corp` page; approve skill; approve join request.
- [x] Test Collaborator workflows. — Browser: declare skill, request to join, tick learning step.
- [x] Test cross-tenant access denial using at least two separate test companies. — Integration tests.
- [x] Test suspended tenant behavior. — Tests + archived login 403 in browser run.
- [x] Test invalid, expired, and unauthorized authentication scenarios. — `AuthenticationSecurityTest` (12).
- [~] Verify database migrations from a clean database and from the supported existing schema. — Clean DB: V1+V2 applied (smoke run). Existing V1 dev DB upgrade not exercised separately.
- [ ] Verify documented local setup from a clean environment where feasible.
- [x] Update API and developer documentation. — Backend `README.md` endpoint/role table.
- [x] Update this checklist with evidence for completed items.
- [~] Produce a final delivery report. — Summary in the 2026-12-14 (b) execution-log row; open questions listed below.

---

## Execution log

| Date | Phase / task | Change or evidence | Result |
|---|---|---|---|
| 2026-11-30 | Phase 0 / audit | Read all BE/FE source; `mvn -B test` (no DB: FAIL; with local PG16: PASS 1/1); `npm ci` PASS; `ng build` PASS (2 budget warnings); `ng test` compile FAIL (3 stale specs); scratch-copy run 45 specs/37 executed/7 failed/disconnect; runtime probes P1–P16 on local instance. Report: `AUDIT_REPORT.md`. No source changes. | Audit complete — awaiting approval |
| 2026-12-14 | Phase 0.4 + Phase 1 | BE: git baseline `b4a2b91`; Phase 1 commit `a880bcb` (individual accounts, Flyway V1, DTOs, JSON errors, token types, tenant scoping, env-var secrets, dev-only seeder, BE `README.md`). `mvn -B clean test` **39/39 PASS** (local PG16). Probes replayed: P2/P3/P10/P11/P12 → 401; P5/P14 → 403; P9 → 404; P4 no password; P7 own-only; P13 → 200; P16 role ignored. Swagger `/v3/api-docs` still 500 (springdoc 2.5.0 vs Boot 3.5 — needs approval). FE commit `236667b`: company form provisions admin; sign-up removed; interceptor refresh-once; double bootstrap fixed; random dashboard metric removed. `ng build` PASS (same 2 budget warnings as baseline); `ng test` **47/47 PASS** headless. **Interim decisions (Q2/Q4/Q5/Q10 unanswered, all reversible):** no public registration; OAuth = existing accounts only; suspension/deactivation blocks login and existing tokens immediately; company delete still hard-delete cascade; skill catalogue writes SA-only; Super Admin has no experience access; collaborators see only their own experiences. | Phase 1 done except `[!]`/`[~]` items |
| 2026-12-14 (b) | Phases 2–8 | Decisions Q4 archive, Q5 global catalogue, Q6 approval workflow, Q7 simple staffing, Q8 ordered-step learning. BE: Flyway V2; archive/restore; skill declarations with review; project requests/assignments; learning paths; dashboards; seeder extended. `mvn -B -o test` **77/77 PASS**. FE: app shell + role navigation, real-data pages for all three roles, shared UI kit; fixed double API calls, 10-company list cap, console-only notifications, `/dashboard` showing Super Admin UI to everyone. `ng build` PASS; `ng test` **54/54 PASS**. Clean-DB run (V1+V2) + Playwright: every route for 3 roles with no console/HTTP errors; declare→approve, request→approve, step tick, archive→403→restore→200. **Open:** Q3 password reset, Q9 `CRProfile`, Q10 collaborator visibility/self-service, Q11 audit/notifications, springdoc bump, npm advisories, S14/S18, secret rotation. | Phases 2–7 done; Phase 8/9 partial (see `[!]`/`[~]`) |

## Rules for maintaining this checklist

1. Keep this file as the single progress tracker.
2. Do not check an item merely because code was written.
3. For each completed item, identify the relevant implementation and test evidence in the execution log or final report.
4. If a task is blocked by an unresolved business rule, mark it `[!]` and record the exact question.
5. If the audit finds an existing feature already complete, verify it and mark it complete with evidence; do not rebuild it unnecessarily.
6. Add newly discovered tasks under the appropriate phase instead of silently expanding scope.
7. Keep tasks small enough to implement and verify independently.
8. Do not mark a whole phase complete while required tasks remain unchecked or blocked.
