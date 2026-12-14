# SkillMapr — Product & Technical Specification

**Document purpose:** Source of truth for the product vision, business requirements, roles, workflows, and known technical constraints.  
**Project status:** Under development.  
**Current implementation to preserve:** Java 21, Spring Boot 3.5.3, Angular 20, TypeScript, PostgreSQL, JWT, Tailwind CSS 4.

---

## 1. Product vision

SkillMapr is a multi-tenant SaaS platform for enterprise skills management, employee development, and project staffing.

It helps organizations:

- Maintain a clear view of employees' skills, competencies, and professional profiles.
- Identify and develop skills through structured learning paths.
- Validate and certify employee skills.
- Understand the skills required by projects and identify suitable collaborators.
- Make project staffing and employee development more transparent and manageable.

SkillMapr connects three related areas: **people and skills**, **learning and development**, and **projects and resource allocation**.

The platform is intended for multiple independent companies. Each company manages its own collaborators, projects, learning paths, and skill-validation processes. Platform-level administration is handled separately by the SkillMapr platform team.

## 2. Product goals

1. Centralize employee profiles and skills within each company.
2. Distinguish self-declared skills from skills validated by an authorized company administrator.
3. Give employees visibility into their projects and learning paths.
4. Let employees express interest in available projects.
5. Help company administrators manage projects, staffing, and employee development.
6. Provide platform operators with the ability to provision and manage company tenants.
7. Protect company data through strict tenant isolation and role-based authorization.

## 3. Users and roles

SkillMapr has three principal roles. The backend is the authority for role and permission enforcement; hiding a UI control is not sufficient authorization.

### 3.1 Super Administrator

**Actor:** SkillMapr owner or internal platform team.  
**Scope:** Platform-wide.

Responsibilities and capabilities:

- Access platform administration features.
- Create and manage company/tenant accounts.
- Activate, suspend, and manage company accounts.
- Create, assign, and manage company administrator accounts.
- View platform-level information needed to operate the service.
- Manage global platform settings where such settings exist.
- Monitor platform activity and operational status where supported.

A super administrator is not restricted to one company tenant. Access to tenant business data should be limited to what is necessary for legitimate platform administration and must be auditable where appropriate.

### 3.2 Company Administrator

**Actor:** A company-designated administrator, such as an HR manager or skills/project manager.  
**Scope:** Exactly one company tenant by default, unless a future explicit multi-company membership requirement is approved.

Responsibilities and capabilities:

- Manage the company's collaborator accounts and profiles.
- Create, update, archive, and manage company projects.
- Define project requirements, including required skills or competencies.
- Review project participation requests from collaborators.
- Approve or reject requests and manage project assignments.
- Create and manage learning paths.
- Assign learning paths to collaborators.
- Review learning-path progress.
- Manage the company's skills and competency catalogue, subject to the final domain design.
- Review collaborator-declared skills and approve, reject, or request clarification.
- Certify skills when sufficient evidence and the company's validation process permit it.
- Review employee profiles and development needs within their company.

Company administrators must not access another company's data or administer platform-wide company accounts.

### 3.3 Collaborator

**Actor:** An employee or other company collaborator.  
**Scope:** Their own profile and the company resources explicitly made available to them.

Responsibilities and capabilities:

- View and update permitted fields of their own profile.
- View their own skills and competencies, including validation status.
- Add a self-declared skill; it must not become certified automatically.
- Submit a skill for validation where the workflow supports it.
- Browse projects made available to collaborators in their company.
- Request to participate in an available project.
- View their project assignments and relevant project information.
- View learning paths assigned to them.
- Track their learning-path progress and update progress where the learning model allows it.

Collaborators must not certify their own skills, approve their own project requests, administer other users, or access another collaborator's private information unless an explicitly approved business requirement grants that access.

## 4. Authentication and account model

**Chosen model: individual accounts.**

Every user authenticates with their own individual credentials. Users are associated with a company tenant where applicable.

- The Super Administrator is a platform-level account and is not an ordinary company-scoped user.
- Each Company Administrator has an individual account linked to a company.
- Each Collaborator has an individual account linked to a company.
- A company is a tenant, not a shared login.
- Company administrators manage collaborator accounts within their tenant.
- The Super Administrator provisions company tenants and their initial administrator account(s).

Do not implement shared company credentials.

The existing authentication implementation must be audited before changes are made. Preserve working security behavior where possible. Confirm how JWTs, password hashing, account status, token expiry, refresh/revocation (if present), and role claims currently work. Do not assume that a JWT role claim alone is sufficient for tenant isolation.

## 5. Core functional domains

The following domains describe the intended product. They are product requirements, not a claim that every feature already exists.

### 5.1 Company and tenant management

Platform-level capabilities:

- Create a company tenant.
- Maintain company details and lifecycle status.
- Provision at least one Company Administrator for a tenant.
- Activate or suspend a tenant.
- Ensure tenant status affects access according to a clearly defined policy.

Open design details to confirm during repository audit or with the product owner: company fields, invitation versus administrator-created credentials, account recovery, tenant suspension behavior, and whether a company may have multiple administrators.

### 5.2 User and collaborator management

Company-level capabilities:

- Create and manage individual collaborator accounts.
- Maintain collaborator profile information.
- Assign the correct company and role.
- Activate or deactivate accounts according to company policy.
- Prevent a company administrator from changing their own role to Super Administrator or accessing another tenant.

The exact profile fields must be derived from the existing model or confirmed with the product owner. Do not invent sensitive employee data fields.

### 5.3 Skills and competencies

The platform must distinguish at least two concepts:

- **Self-declared skill:** Added by a collaborator and not yet validated.
- **Certified/validated skill:** Reviewed and approved by an authorized Company Administrator.

A skill record should have an explicit, unambiguous validation state. Candidate states may include `PENDING`, `APPROVED`, and `REJECTED`, but inspect existing enums and conventions before choosing or migrating values.

Expected workflow:

1. Collaborator adds a skill to their profile.
2. The skill is marked as pending or otherwise clearly unverified.
3. An authorized Company Administrator reviews it.
4. The administrator approves, rejects, or requests further information if supported.
5. The system records the decision and relevant metadata.
6. The collaborator can see the current status.

Only authorized company administrators can certify skills. A collaborator must never be able to set their own skill to a certified state through a modified frontend request or direct API call.

The evidence required for certification, expiration/re-certification rules, proficiency scale, and whether certificates/files are attached are not yet specified. Do not invent these rules.

### 5.4 Learning paths

Company administrators can:

- Create and maintain learning paths.
- Define the intended skills or competencies to develop.
- Assign learning paths to collaborators.
- Review assignment and progress information.

Collaborators can:

- View learning paths assigned to them.
- View the learning objectives and available learning content.
- Track their progress using the progress model implemented by the product.

The exact structure of a learning path (modules, lessons, resources, milestones, deadlines, completion criteria, external links, and assessments) must be discovered in the existing application or clarified before implementation. Do not invent a complex learning-management system without approval.

### 5.5 Projects and staffing

Company administrators can:

- Create and manage projects.
- Define project descriptions and requirements.
- Specify required skills or competencies where supported.
- Review requests from collaborators.
- Approve or reject participation requests.
- Assign or remove collaborators from projects.

Collaborators can:

- Browse projects available to them.
- View relevant project details.
- Request to join a project.
- View their confirmed project assignments.

A request to join a project is not itself an assignment. The system must represent request status separately from confirmed project membership. Candidate request states may include `PENDING`, `APPROVED`, and `REJECTED`; follow existing conventions or obtain approval before changing the domain model.

Project visibility, project lifecycle states, capacity limits, dates, allocation percentages, and whether employees can be assigned without requesting must be confirmed from the existing product or with the product owner.

### 5.6 Dashboards

The application already includes dashboard functionality according to the current project understanding. Audit its current content and behavior before redesigning it.

Dashboard content should be role-appropriate:

- Super Administrator: platform/tenant overview.
- Company Administrator: company collaborators, projects, skill-validation workload, and learning-path overview where the underlying data exists.
- Collaborator: personal skills, assigned projects, pending requests, and learning paths where the underlying data exists.

Do not display fabricated metrics or placeholder statistics as if they were real. Empty states should be explicit and useful.

## 6. High-level workflows

### 6.1 Company onboarding

1. Super Administrator creates a company tenant.
2. Super Administrator provisions an individual Company Administrator account for that tenant.
3. The Company Administrator authenticates with their own credentials.
4. The Company Administrator creates or manages individual collaborator accounts.
5. All company-owned records are associated with that tenant.

The precise invitation, password setup, and email verification process must be confirmed against existing capabilities before implementation.

### 6.2 Skill validation

1. Collaborator declares a skill.
2. The system records it as unverified/pending.
3. Company Administrator reviews it within their tenant.
4. Company Administrator approves or rejects it.
5. The decision and status are visible to the collaborator.
6. The system records who made the decision and when, if the data model supports it or the audit requirement is approved.

### 6.3 Project participation

1. Company Administrator creates a project and makes it visible to eligible collaborators.
2. Collaborator views the project and submits a participation request.
3. Company Administrator reviews the request.
4. Company Administrator approves or rejects it.
5. Approval creates or confirms a project assignment; rejection does not.
6. Collaborator can see the resulting status.

### 6.4 Learning-path assignment

1. Company Administrator creates a learning path.
2. Company Administrator assigns it to one or more collaborators.
3. Collaborator views the assigned learning path.
4. Collaborator progresses through its defined content or milestones.
5. Company Administrator can review progress using actual recorded data.

## 7. Authorization and tenant isolation requirements

These are critical non-functional requirements.

- Every company-owned record must have a reliable tenant relationship, directly or through a parent entity.
- Every tenant-scoped read and write must enforce the authenticated user's company scope on the backend.
- Never trust a company ID supplied by the frontend without checking it against the authenticated principal and authorization policy.
- Company administrators must not read, create, update, or delete another tenant's data.
- Collaborators must not access other collaborators' private records or perform administrator actions.
- Only Super Administrators may create, suspend, or manage tenant accounts and platform-level administrators.
- Only authorized Company Administrators may validate skills, manage company projects/learning paths, and approve project requests.
- Protect against insecure direct object references (IDOR), mass assignment, privilege escalation, and cross-tenant data leakage.
- Apply authorization consistently to every relevant API endpoint and service operation.
- Add automated tests for both allowed and denied access, including cross-tenant attempts.
- Avoid exposing passwords, password hashes, JWTs, secrets, or unnecessary personal data in API responses and logs.

## 8. Known technical baseline

The project is the original Java/Angular implementation. Keep it separate from any later TypeScript/Express migration.

| Layer | Current known technology |
|---|---|
| Backend language | Java 21 |
| Backend framework | Spring Boot 3.5.3 |
| Frontend | Angular 20 |
| Frontend language | TypeScript |
| Database | PostgreSQL |
| Authentication | JWT-based authentication |
| Styling | Tailwind CSS 4 |

The versions and dependencies must be verified against the repository's build files. Do not upgrade or replace the stack without explicit approval.

Other libraries, architectural patterns, deployment tooling, test frameworks, ORM, migration tooling, and API documentation tooling are intentionally unspecified until the repository audit.

## 9. Engineering expectations

- Preserve existing working functionality.
- Follow the conventions and architecture already established in the repository unless there is a demonstrable reason to change them.
- Prefer small, reviewable, incremental changes.
- Keep frontend and backend contracts consistent.
- Validate input on the backend; frontend validation is supplementary.
- Use appropriate database constraints and transactions.
- Handle errors consistently and avoid leaking internal details.
- Use secure password hashing and safe token handling.
- Write meaningful automated tests for business rules, authorization, tenant isolation, and regressions.
- Provide accessible, responsive, and understandable UI states.
- Include loading, error, empty, and success states.
- Do not add mock data to production behavior.
- Do not silently remove or weaken existing features or security controls.
- Do not introduce new infrastructure or paid services without approval.

## 10. Definition of done

A task is complete only when all applicable conditions are met:

1. The behavior matches an explicit requirement or an approved decision.
2. Backend authorization and tenant isolation are enforced where relevant.
3. Input validation and error handling are implemented.
4. Frontend behavior is connected to real backend functionality.
5. Relevant automated tests pass, including negative authorization tests.
6. Existing relevant tests and functionality are not regressed.
7. The application builds successfully using the repository's documented commands.
8. No secrets, credentials, or fabricated business data are committed.
9. Documentation and `checklist.md` are updated.
10. Any remaining limitation or unverified behavior is clearly reported.

## 11. Product decisions still requiring confirmation

The coding agent must inspect the codebase for existing decisions and must not silently invent answers to unresolved questions. Record unresolved items and ask the product owner when they materially affect implementation.

- Company profile fields and tenant lifecycle rules.
- How company administrators invite/create accounts and how users set or recover passwords.
- Whether users can belong to more than one company.
- Exact employee profile fields and visibility rules.
- Skill catalogue ownership, proficiency levels, evidence, and certification expiry.
- Whether skill validation supports rejection reasons or requests for more information.
- Learning-path structure, content types, progress calculation, deadlines, and completion rules.
- Project lifecycle, visibility, capacity, dates, allocation, and assignment rules.
- Whether project requests can be withdrawn or resubmitted.
- Notification channels and events (in-app, email, or both).
- Audit-log retention and which actions must be auditable.
- Data export, deletion, retention, and privacy requirements.

When a decision is needed, present the options, explain the impact, and wait for approval rather than implementing a speculative business rule.
