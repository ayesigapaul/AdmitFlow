# CLAUDE.md — AdmitFlow

Guidance for Claude (and any teammate) working in this repository. Read this before changing anything.

AdmitFlow is the admissions and seat-allotment system for **Vidyanidhi Institute of Engineering, Nagpur** (VIE), built by a
two-person LogicVeda internship team (AYESIGA PAUL, team lead, and Dnyaneshwari Kolekar). Release **v1.0.0** is due **12 Jan 2027**.

**Core idea:** the merit and allotment rules are the product. Any applicant must be able to see why they got a seat or didn't, and
the same inputs must always give the same result. Last year a merit-list complaint against the college was upheld at the university.

---

## 1. Source documents (read these, don't guess)

All in `docs/`. There are two kinds:

- **From the client (Vidyanidhi, via LogicVeda):** the BRD, the document formats PDF and the xlsx export. These are the
  requirements. We can't change them, only ask questions about them.
- **Written by our team (`AdmitFlow_*`):** SRS, Logical Data Model, Database Design, Delivery Brief. These are **our design**.
  We can revise them when we have a reason, and record the reason in the decision log.

When they disagree, the **BRD wins**, then client answers from the Team Workspace (also requirements, recorded in the decision
log), then our own docs. BRD Annexure A.3: the fixed paths and their behaviour are set by LogicVeda; *"the rest of the design is
the team's."*

| File | What it is |
|---|---|
| `Vidyanidhi-BRD-v1.0.pdf` | *(client)* Business requirements (LV/DEL/BRD/2026-161). R1–R21, business rules BR-1..6, acceptance AC-1..8, Annexure A (fixed conditions). **Highest authority.** |
| `AdmitFlow_Software_Requirements_Specification_v1.0.pdf` | *(ours)* Testable requirements SRS-FR-001..052, SRS-NFR-001..014, open items SPEC-01..12 |
| `AdmitFlow_Logical_Data_Model_v1.0.pdf` | *(ours)* Entities, relationships, invariants LDM-01..15 |
| `AdmitFlow_Database_Design_v1.0.pdf` | *(ours)* Proposed PostgreSQL schema (30 tables), constraints, RLS, locking, Flyway plan, DB-01..17 blockers |
| `AdmitFlow_Project_Context_and_Delivery_Brief_v1.0.pdf` | *(ours)* Team orientation, calendar, proposed 4-person split |
| `Vidyanidhi_document_formats.pdf` | *(client)* Print formats: provisional allotment letter (p.1), notice-board merit list (p.2) |
| `VIE_admissions_2026_export.xlsx` | *(client)* **Real personal data.** Last year's export. Never commit it, never copy it into code or fixtures, never paste its rows into prompts. |

> ⚠️ The PDFs are marked *Confidential, project team only*, and the GitHub repo is meant to be **public**. Keep `docs/*.pdf` and
> `docs/*.xlsx` out of git (see §9) unless the team lead confirms the PDFs may be published.

---

## 2. Git workflow (team rule, not optional)

### Branches

| Branch | Purpose | Who writes to it |
|---|---|---|
| `main` | Released, demo-ready code. Tagged releases (`v1.0.0`). Render production deploys from here. | **Merge PRs from `develop` only.** No direct commits. |
| `develop` | Integration branch. All finished tasks land here. Test server deploys from here. | **Merge PRs from task branches only.** No direct commits. |
| `task/<short-name>` | One branch per task, cut from `develop`. Examples: `task/repo-skeleton`, `task/login-page`, `task/allotment-engine`. | The task owner. |

Use `task/` for everything, including fixes (`task/fix-seat-matrix-count`). Hotfixes for a released `main` go
`task/hotfix-<name>` from `main`, PR into `main`, then merge `main` back into `develop`.

### Flow

```bash
git switch develop && git pull
git switch -c task/<short-name>
# ...small commits, every day you work...
git push -u origin task/<short-name>
# open a PR  task/<short-name> -> develop
# CI must be green; the team lead reviews and merges
# after merge: delete the task branch
```

Release: PR `develop -> main` once the milestone is stable, then tag on `main` (`git tag -a v1.0.0 -m "Release 1.0"`).

### Rules

- **Never commit straight to `main` or `develop`.** Before editing code, Claude checks the current branch. If it's `main` or
  `develop`, Claude creates a `task/...` branch first, or asks which one to use.
- Every change goes through a PR with a **green CI build** (build plus all tests). No approval is required (D-019).
- **Only the team lead (repo admin) reviews and merges** into `develop` and `main`. A ruleset blocks updates to both branches
  for everyone else, and the lead can bypass it only by merging a PR (D-019). The teammate opens PRs; she doesn't approve or merge.
- **Everyone commits from their own GitHub account** (BRD Annexure A.5). Don't commit for a teammate.
- **Small commits with clear messages, every working day.** Use imperative mood and say what changed:
  `Add tie-break by Physics percentile to MeritComparator`.
- **Never commit passwords, keys, `.env` files, DB URLs or the client workbook.**
- Claude does not push, merge, force-push, or rewrite shared history unless the user asks in that conversation.
- At the final presentation each member presents their own part and makes a **live change** to it. Code Claude helps write must be
  code the author understands and can explain. Prefer clear and simple over clever.

---

## 3. Fixed technical constraints (Annexure A, not negotiable)

- **Backend:** Java 21, Spring Boot 3 (Web, Data JPA, Security, Validation)
- **DB:** PostgreSQL + **Flyway** migrations (schema `admitflow`)
- **Frontend:** React 18 + TypeScript
- **Tests:** JUnit 5 + **Testcontainers** (real PostgreSQL, not H2)
- **Packaging/hosting:** Docker, hosted on **Render**
- **CI/CD:** GitHub Actions, with build and tests on **every PR**
- **Starter kit extras:** Redis and RabbitMQ are listed in the LogicVeda starter kit. They are **not required by the BRD**. Add them
  only when there is a concrete need, such as the import background job, and record it in the decision log.

### Fixed API contract (the platform tests these automatically: do not rename, remove or repurpose)

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/v1/auth/login` | Staff sign in |
| POST | `/api/v1/applications` | Submit an application |
| GET | `/api/v1/applications/{id}` | One application with its status |
| POST | `/api/v1/applications/{id}/documents/{docId}/verify` | Verify or reject one document |
| POST | `/api/v1/rounds/{id}/run` | Run an allotment round |
| GET | `/api/v1/rounds/{id}/allotments` | Result of a round |
| POST | `/api/v1/allotments/{id}/accept` | Applicant accepts a seat |
| GET | `/api/v1/seat-matrix?courseId=` | Seats filled and free by category |
| POST | `/api/v1/imports/applications` | Load client file as a **background job** |
| GET | `/api/v1/health` | Health check (must return UP; expose no tenant or applicant data) |

Extra endpoints are fine as long as they live alongside these. Payload shapes and status codes are **not** defined by the BRD
(SPEC-12). Our answer is **JSON:API v1.1** (`application/vnd.api+json`). Follow [docs/design/api-conventions.md](docs/design/api-conventions.md)
for document shape, naming, errors (cross-tenant = 404) and the documented exceptions (`/health`, multipart uploads).

---

## 4. Repository layout

The skeleton is in place (Week 1). Keep this section current when folders change.

```
/
├── backend/                 Spring Boot 3.5, Java 21, Maven (wrapper: ./mvnw), package com.admitflow
│   └── src/main/resources/db/migration/   Flyway V1__..., V2__...
├── frontend/                React 18 + TypeScript (Vite 8, oxlint), Node 22.12+
├── docker-compose.yml       PostgreSQL for local dev (healthcheck enabled)
├── .github/workflows/       CI: build + test backend & frontend on every PR
├── docs/
│   ├── decision-log.md      REQUIRED by BRD (A.5): every client answer & technical decision
│   ├── design/              design document (due 19 Dec)
│   └── (client PDFs/xlsx: local only, git-ignored)
└── CLAUDE.md
```

Backend package idea: group by domain, not by layer. Suggested domains: `tenant`, `auth`, `config` (Spring), `cycle` (cycles,
branches, categories), `applicant`, `application`, `document`, `round` (merit and allotment engine), `acceptance`, `importer`, `audit`, `print`.
Keep the **allotment engine as plain Java** with no Spring or JPA inside the algorithm, so unit tests are fast and deterministic.

---

## 5. Domain essentials

### Roles

| Role | Who | Does |
|---|---|---|
| ADMINISTRATOR | Admissions In-charge (Dr. Meenal Deshpande) | Branches, intake, seat matrix, rounds |
| VERIFIER | 4 office clerks | Verify or reject documents with a reason |
| ACCOUNTS | Accounts Officer | Record bank fee receipt number (no online payment) |
| PRINCIPAL | Principal | Approve a round result before anyone sees it |
| Applicant | ~2,000 public users on phones | Register (mobile and email), apply, upload, see status and reasons, accept |

### Business rules (BRD §11). Encode exactly, one test per rule.

1. **Merit:** CET percentile, highest first.
2. **Seat pools:** for each preference, try an **OPEN** seat first, then a seat in the applicant's **own category**.
   ⚠️ The client's 17 Dec note asks for category first, which conflicts with this rule (D-011, OPEN-05). The client told us to
   assume OPEN first until it is settled (open assumption A-1, D-013, D-016). The order is the single setting
   `admission_cycle.seat_pool_order` (D-017), passed into the engine and part of the input fingerprint.
3. **Tie-break:** higher Maths percentile, then higher Physics percentile, then **older** applicant (earlier DOB). If all four are
   equal: **lower application number** (D-009, accepted by the client 17 Dec, D-012). **Never** break ties by UUID,
   insertion order or randomness.
4. **Documents:** everyone needs marksheets, CET score card and domicile. Reserved categories also need a caste certificate and
   caste validity. EWS applicants also need an EWS certificate.
5. **Acceptance deadline:** 3 working days from result publication, at 5:00 pm. Store the resolved deadline on the offer. The
   working-day calendar and timezone are still open (SPEC-07).
6. **Nothing is deleted.** Cancel by status change and keep the reason. No hard-delete endpoints for admissions data.

### Allotment engine invariants

- Applicants are processed in merit order. Each gets the **highest preference (max 5) with a free seat** in a pool they qualify for.
- **At most one seat per applicant per round.** A seat bucket is never over-allocated.
- **Only fully verified applications enter a round.** Re-check this when the round runs, not only at submission.
- **Deterministic:** same data and seat matrix give an identical result. Store `algorithm_version` and a SHA-256 `input_fingerprint`.
- **Concurrency:** lock the round row (`SELECT ... FOR UPDATE`) and keep a partial unique index allowing one active execution per
  round. A second concurrent run gets a safe conflict response.
- **Principal approval:** results are invisible to applicants until the exact `round_execution` is approved and published.
- **Explainability:** store a `preference_evaluation` row for every preference considered, with a decision code, the pool tried,
  a cut-off snapshot and readable text (e.g. *"The last OPEN seat in CSE went at 97.84."*). Publish cut-offs by branch and category.
- **Unaccepted seats** expire at the deadline and carry forward to the next round **exactly once** (unique on source allotment).
- **Performance:** a round with 2,000 applicants runs in under 1 minute. Status page handles 600 checks in the hour after publication.
  Read precomputed results; don't recompute per request.

### Should-haves (only if time allows, and only with confirmed rules)

TFWS (income threshold unknown, SPEC-06) and betterment (seat-transition policy unknown, SPEC-08/DB-12).

### Out of scope for Release 1.0

CAP rounds (the state runs them; the office only types in vacant seats), online fee payment, hostel allotment, exams and attendance.

---

## 6. Multi-tenancy and security (acceptance-critical)

- The platform hosts many institutions. VIE is just the first. **Every tenant-owned table has `institution_id NOT NULL`**, plus
  composite FKs `(institution_id, id)` so rows can't point across tenants. Repeat `admission_cycle_id` where same-cycle integrity matters.
- **A cross-institution request returns 404 "not found"**, never 403. It must look exactly like a record that doesn't exist (AC-1).
- Take the tenant from the **authenticated principal**, never from a request body or parameter.
- **How, in code (D-021):** a repository for a tenant-owned entity extends `TenantRepository<T>`, never `JpaRepository`
  (so no unscoped `findById`/`findAll`). Every method takes `UUID institutionId`; pass `CurrentTenant.institutionId()`, which
  reads the token only. Turn "not in my institution" into the shared 404 with `CurrentTenant.require(...)`. A deliberate
  exception (sign-in) is marked `@CrossTenant(reason = ...)`. `TenantRepositoryRulesTest` fails the build otherwise.
  Every new endpoint PR adds its own second-institution 404 test.
- Recommended defence in depth: PostgreSQL RLS with `SET LOCAL app.institution_id` per transaction. The runtime DB role must not own
  tables and must not have BYPASSRLS. Use a separate role for Flyway. Skipping RLS requires a recorded team-lead decision.
  RLS is **deferred** to the indexes/RLS migration, not skipped (D-021).
- Enforce authorization on the server. Hiding things in the UI is not security.
- Hash passwords with a standard adaptive hash such as BCrypt or Argon2 via Spring Security. Never store them in plaintext or reversibly.
- Store uploads (max 2 MB, PDF or photo) in private storage. The DB holds only reference, MIME type, size and SHA-256. Authorize
  every download by tenant and application.

### Personal data (BRD Annexure A.4)

Names, DOB, phone, email, marks/percentiles, category and CET roll are **personal data**:

- **Never log them.** Don't log request bodies for applicant or document endpoints. Log correlation IDs and opaque UUIDs only.
- Keep them out of exception messages, audit metadata, import summaries, screenshots and the demo video.
- **Test fixtures and demo data use invented people only.** Never derive fixtures from the client workbook.
- The public merit list shows **rank, app no., percentile, category and allotted branch only**. **No phone numbers.**

---

## 7. Database conventions (from DB Design v1.0)

- UUID PKs (`gen_random_uuid()`). Business numbers (application no., receipt no.) are separate unique columns scoped per institution.
- Percentiles use `numeric(6,3)` with CHECK 0–100. Never use float. Money uses `numeric(12,2)`. DOB is `date`. Events are `timestamptz` (UTC).
- Statuses are `varchar` + CHECK constraints, not PG ENUM. Use `snake_case` and singular table names.
  Name constraints like `fk_application_institution`, `uq_...`, `ix_...`, `ck_...`.
- `ON DELETE RESTRICT` on admissions history. Never cascade-delete.
- Append-only: `document_submission` (re-upload creates a new version), `document_review`, `round_approval`, `round_execution`, `audit_event`.
- **Flyway:** a migration is immutable once applied to a shared env. Fix forward with a new `V__`. Order: V1 schema, V2 tenant core,
  V3 config/cycles, V4 applicant/documents, V5 applicant sign-in, V6 application numbers (all applied), then rounds/allotments, acceptance/import/audit, indexes/RLS (planned).
  Append-only tables are guarded by a trigger that rejects UPDATE and DELETE (`reject_change_to_history`).
- Seed only **confirmed** reference data. No category aliases or score conversions until the client approves them.
- Integration tests run all migrations on a clean Testcontainers PostgreSQL.

---

## 8. Historical import (`VIE_admissions_2026_export.xlsx`)

Structure, for reference. Values must not be copied anywhere:

- **APPLICATIONS**: 1,866 data rows. Columns: `APP_NO, NAME, GENDER, DOB, CATEGORY, CET_PERCENTILE, ADMISSION_TYPE, TFWS,
  BRANCH_PREF, STATUS, ALLOTTED, FEE, MOBILE, REMARK`.
  - There are **no Maths or Physics percentile columns**, so historical rows can't run the full tie-break. Keep them nullable and never invent values.
  - `GENDER`, `TFWS` and `ALLOTTED` aren't described in the BRD's column table. Ask before mapping them.
- **INTAKE**: CSE 120, IT/AIDS/ENTC/MECH/CIVIL 60 each (total 420). Split "CAP 80% / Institute 20%", "TFWS 5% extra".
  **AIDS appears twice** (second row says "started 2025", note "check"). Ask the client.
- **Note**: "Some status not updated after cancellations."

Import rules:

- Runs as a background job via `POST /api/v1/imports/applications`.
- Idempotent: the same file checksum plus mapping version creates no duplicates the second time.
- **Every one of the 1,866 rows** gets exactly one outcome: IMPORTED, SKIPPED_DUPLICATE, REJECTED or QUARANTINED. The row report must sum to 1,866.
- Quarantine anything ambiguous. **Do not** convert marks/600 to percentile, merge categories, or infer document verification from
  REMARK or FEE without a recorded client decision.
- Decided 17 Dec: marks out of 600 are **HSC marks**, so the row is QUARANTINED as incomplete and never ranked (D-007). Mgmt rows are
  REJECTED with reason `NOT_IN_SYSTEM`, listed as "Not in this system", never allotted (D-008, D-015). NT-B, NT-C, NT-D and VJ are separate categories (D-005).
- Load into a cycle flagged `is_test_cycle = true` / `data_origin = HISTORICAL_TEST_IMPORT`. It must never feed a live round.
- **Never run the real import in CI.** CI uses a synthetic workbook with the same columns.

---

## 9. Files that must never be committed

Make sure `.gitignore` contains at least:

```gitignore
# client data & confidential docs
docs/*.xlsx
docs/*.pdf
*.xlsx
# secrets
.env
.env.*
*.pem
*.key
application-local.*
# build
target/
build/
node_modules/
dist/
.DS_Store
```

---

## 10. Open decisions: do NOT silently decide these

Flag them, raise them with Dr. Deshpande through the Team Workspace, and record each answer in `docs/decision-log.md`.
The question lists live in `docs/questions/`: `client-questions.md` (business rules, for Dr. Deshpande) and
`logicveda-questions.md` (hosting, platform, submission). Add new questions there, never as code comments.
Anything overdue goes in the Friday status note.

| ID | Question | Owner | Due |
|---|---|---|---|
| ~~OPEN-01~~ | Answered 17 Dec: separate categories, each with own seats (D-005) | Admissions In-charge | closed |
| ~~OPEN-02~~ | Answered 17 Dec: SEBC without validity competes as OPEN only until the office has verified validity (D-006, D-014) | Principal | closed |
| ~~OPEN-03~~ | Answered 17 Dec: they are HSC marks; row incomplete, never ranked (D-007) | Admissions In-charge | closed |
| ~~OPEN-04~~ | Answered 17 Dec: no Mgmt seats in this system (D-008) | Principal | closed |
| OPEN-05 | Pool order: OPEN first (BRD Rule 2) or category first (client note 17 Dec)? (D-011). Assume OPEN first (D-013). **Blocks design approval** | Admissions In-charge + Principal | not dated |
| ~~OPEN-06~~ | Answered 17 Dec: final tie-break = lower application number accepted (D-012) | Admissions In-charge | closed |
| SPEC-01 | Full applicant field list / mandatory fields | client/team | before form |
| SPEC-02 | Applicant auth, mobile/email verification, recovery | client/team | before auth |
| SPEC-03 | Branch codes and aliases (AI&DS, E&TC, AIDS duplicate row) | client | before import |
| SPEC-04 | Tie-break after CET, Maths, Physics and DOB all equal | client | before engine sign-off |
| SPEC-05 | Category eligibility mapping for OPEN and reserved pools | client | before engine sign-off |
| SPEC-06 | TFWS income threshold and evidence | client | before TFWS |
| SPEC-07 | Working-day/holiday calendar, timezone | client | before deadlines |
| SPEC-08 | Betterment seat-transition policy | client | before betterment |
| DB-13/14 | Uniqueness scope of mobile, email, CET roll | client/lead | before unique index |
| SPEC-09/DB-15 | Fee amounts and partial/multiple receipts | Accounts | before letter |

Where a rule is missing, make it **configurable or blocked** and label any proposal clearly as a proposal.

---

## 11. Testing expectations

- **One automated test per allotment rule** (BRD A.5): merit order, each tie-break level, OPEN-before-category, preference order,
  document eligibility (missing, pending, rejected, re-uploaded), one seat per applicant, capacity never exceeded, deterministic
  rerun, concurrent run conflict, deadline expiry and single carry-forward, approval gate.
- **Tenant tests:** a second institution gets 404 on every read and write path, including downloads, exports and status.
- **Acceptance targets:** AC-2 (a 200-applicant golden case matches the client's hand-checked answer), AC-7 (import twice gives the
  same result and 1,866 rows reconciled), a 2,000-applicant round in under 60 s, and 600 status checks per hour.
- **Privacy test:** scan logs and audit output for PII.
- Use JUnit 5 and Testcontainers PostgreSQL. All data is synthetic, with invented names.

---

## 12. Calendar and current status

Today's week: **Week 1 (11–17 Dec): Understand Brief and Set Up.**

| Date | Milestone |
|---|---|
| 16 Dec | Team confirms BRD read; first question list to client |
| **17 Dec** | Week 1 task due: repo, Spring Boot and React skeletons, Docker Compose PostgreSQL |
| 19 Dec | **Design document** submitted. Build can't go past the first slice until the client approves it in writing |
| 22 Dec | First slice on test server: login, one branch, one submitted application, one verified document |
| wk of 21 Dec | Client may raise one change request. Reply within 2 working days with impact, effort and risk |
| 26 Dec | Prior-year data loaded with row report |
| 31 Dec | Applications, verification, merit list, rounds, acceptance and status page working on test server |
| 5 Jan | UAT findings from client |
| 6 Jan | Submissions open |
| 8–11 Jan | Client walkthrough (5 unseen scenarios); each member presents and live-edits their part |
| **12 Jan** | **Release 1.0**: tag `v1.0.0` on `main` |

Platform roadmap: Wk2 (18–24 Dec) Core Applications & Multi-Tenancy · Wk3 (25–31 Dec) Rules, Allotment & Data Load ·
Wk4 (1–12 Jan) Release & Client Walkthrough.

**Week 1 "done when":**
- [x] GitHub repo exists (https://github.com/ayesigapaul/AdmitFlow). Every teammate can clone it once they're added as collaborators
- [x] Spring Boot app starts and `GET /api/v1/health` returns `{"status":"UP"}` on localhost
- [x] `docker compose up` starts PostgreSQL and the container shows **healthy**

**Rhythm:** status note every **Friday by 6 pm** (completed, planned, blocked, questions pending), plus the weekly mentor update in the platform.
Every Friday note must list **A-1 / OPEN-05 (allotment order) as open** until the client decides it in writing (D-018).

### Release deliverables (12 Jan)

Tagged source · live URL with a test login per role · import row report · approved design doc · release note · one-page staff guide ·
test and security-scan results · demo video ≤ 8 min · evidence of one backup restore.

---

## 13. How Claude should work here

1. Check the branch first. Never work on `main` or `develop` directly.
2. Before implementing a rule, find it in the BRD or SRS and cite the ID (R*, BR-*, SRS-FR-*, AC-*) in the PR description.
3. If a requirement is unclear or listed open, **stop and ask**. Don't invent a default.
4. Don't change fixed API paths, the mandated stack, or applied Flyway migrations.
5. Never read client workbook rows into the conversation or into code. Use synthetic data.
6. Keep changes small and reviewable: one task, one branch, one PR.
7. Add a decision-log entry when a decision is made.
