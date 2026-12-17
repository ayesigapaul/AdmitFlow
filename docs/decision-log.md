# Decision log

Required by BRD Annexure A.5. Record every client answer (Team Workspace) and every technical decision.
Client answers are part of the requirements.

| # | Date | Decision / answer | Source (who, where) | Affects | Ref |
|---|------|-------------------|---------------------|---------|-----|
| D-001 | 2026-12-14 | Branching: `main` (releases), `develop` (integration), `task/<name>` per task; PR + 1 review + green CI | Team | Repo | CLAUDE.md §2 |
| D-002 | 2026-12-14 | API responses use JSON:API v1.1 (`application/vnd.api+json`); exceptions: `/health` plain JSON, multipart for file uploads, `application/json` requests accepted. Payload design is the team's (BRD A.3) | Team | All endpoints | docs/design/api-conventions.md |
| D-003 | 2026-12-14 | **Temporary:** required PR approvals set to 0 until teammates are added as collaborators; PR + green CI still required. Restore to 1 once they join | Team lead | Repo rules | CLAUDE.md §2 |
| D-004 | 2026-12-14 | Skeleton: Spring Boot **3.5.16** (latest 3.x; start.spring.io now only offers 4.x, but the BRD mandates 3) with **Maven** wrapper, package `com.admitflow`; React 18 + TS on **Vite 8** (needs Node 22.12+, so CI uses Node 22); PostgreSQL 17 in Docker Compose; `/api/v1/health` is a plain controller that checks the DB | Team | Build | PR task/repo-skeleton |
| D-005 | 2026-12-17 | **Client answer:** NT-B, NT-C, NT-D and VJ are separate categories, each with its own seats. (Closes OPEN-01.) | Dr. Deshpande, Team Workspace, design review 17 Dec | Category seed, seat matrix, import | BRD §15.1, Q1 |
| D-006 | 2026-12-17 | **Client answer:** an SEBC applicant with no validity certificate competes as OPEN until validity is received. (Closes OPEN-02.) **Assumption (to confirm):** "received" means *verified* by a clerk (R7). Until then the applicant enters the round on the general documents only (marksheets, CET score card, domicile) and is considered for OPEN seats only | Dr. Deshpande, Team Workspace, 17 Dec; assumption: team | Eligibility, document rules | BRD §15.2, Rule 4, R7, Q2 |
| D-007 | 2026-12-17 | **Client answer:** values out of 600 in CET_PERCENTILE are HSC marks, not CET. Such rows (and blanks) are listed as incomplete, cannot be ranked, and are never converted. (Closes OPEN-03.) | Dr. Deshpande, Team Workspace, 17 Dec | Import (QUARANTINED, reason "incomplete") | BRD §15.3, Q3 |
| D-008 | 2026-12-17 | **Client answer:** Management (Mgmt) seats are not in this system. (Closes OPEN-04.) **Assumption:** Mgmt rows in the 2026 file get outcome REJECTED with reason "management seat, not in this system" and still count towards 1,866 | Dr. Deshpande, Team Workspace, 17 Dec; assumption: team | Scope, import | BRD §15.4, Q4 |
| D-009 | 2026-12-17 | **Assumption (team proposal, to confirm):** the final tie-break after CET, Maths, Physics and DOB is the **lower application number**. Application numbers are assigned at submission, increase, are unique per institution and are never reused. Never chance, UUID or row order | Team, at client's request to name the rule (17 Dec) | Merit comparator | BRD Rule 3, SPEC-04, DB-08, Q5 |
| D-010 | 2026-12-17 | **Assumption:** in the 2026 test merit list, applicants tied on CET are marked "Mathematics and Physics not in file". These values are never invented | Team | Import report, test merit list | Q28 |
| D-011 | 2026-12-17 | **Conflict, open:** the client's 17 Dec note asks the round to consider the applicant's category **before** OPEN. BRD Rule 2 and R10 say **OPEN first**. Pool order is built as a single engine setting. The design follows BRD Rule 2 until the client (and the Principal) confirm a change in writing | Dr. Deshpande, Team Workspace, 17 Dec vs BRD §11 | Allotment engine | BRD Rule 2, R10 |
| D-012 | 2026-12-17 | **Client answer:** the final tie-break (lower application number, D-009), the separate NT-B/NT-C/NT-D/VJ categories (D-005) and the handling of marks out of 600 (D-007) are **accepted as described** in design v1.1. (Closes OPEN-06.) | Dr. Deshpande, Team Workspace, 17 Dec 12:27 | Merit comparator, categories, import | BRD Rule 3, Q5 |
| D-013 | 2026-12-17 | **Assumption, by client instruction:** until the category-first request (D-011) is settled, the round uses the order in the signed BRD: **OPEN first, then own category**. The client cannot approve the design until the conflict is settled | Dr. Deshpande, Team Workspace, 17 Dec 12:27 | Allotment engine, design approval | BRD Rule 2, R10, D-011 |
| D-014 | 2026-12-17 | **Client answer:** "received" for SEBC validity means **verified by the office**. An uploaded but unverified (or rejected) certificate does not count. Finalises D-006 | Dr. Deshpande, Team Workspace, 17 Dec 12:27 | Eligibility | D-006, R7 |
| D-015 | 2026-12-17 | **Client answer:** Mgmt rows are listed as **"Not in this system"** and are never allotted. The import gives them outcome REJECTED, reason `NOT_IN_SYSTEM`. They are never loaded as applications and still count towards 1,866. Finalises D-008 | Dr. Deshpande, Team Workspace, 17 Dec 12:27 | Import, row report | D-008 |
| D-016 | 2026-12-17 | **Client answer:** the allotment order is **still undecided, and no date can be given**. Keep OPEN first, then own category, for each preference (signed BRD) as **open assumption A-1**, and record it as an open point. Keep building the first slice only. The worked example and Mgmt handling are accepted | Dr. Deshpande, Team Workspace, 17 Dec 12:32 | Allotment engine, design approval, build scope | D-011, D-013, OPEN-05 |
| D-017 | 2026-12-17 | **Team design:** the pool order is one setting, `admission_cycle.seat_pool_order` (`OPEN_FIRST` default, or `CATEGORY_FIRST`). It is part of each round's `input_fingerprint`. Only the team changes it, on the client's written instruction, logged here. It is locked once a round of that cycle is approved. Everything that depends on it is listed in design §3.6 | Team, at client's request (17 Dec 12:32) | Allotment engine, data model, tests | Design §3.6, A-1 |

## Open (awaiting client)

| ID | Question | Owner | Due | Status |
|----|----------|-------|-----|--------|
| OPEN-01 | NT-B, NT-C, NT-D, VJ separate seat categories? | Admissions In-charge | 19 Dec | Closed: D-005 |
| OPEN-02 | Maratha (SEBC) without validity certificate competes as OPEN? | Principal | 19 Dec | Closed: D-006, D-014 |
| OPEN-03 | Treatment of CET values given as marks out of 600 | Admissions In-charge | Before load | Closed: D-007 |
| OPEN-04 | Are Mgmt seats in this system? | Principal | 22 Dec | Closed: D-008 |
| OPEN-05 | Allotment pool order: OPEN first (BRD Rule 2) or category first (17 Dec note)? | Admissions In-charge + Principal | Not dated (client, 17 Dec) | **Open:** D-011. Open assumption A-1: OPEN first (D-013, D-016). Single setting (D-017). Blocks design approval |
| OPEN-06 | Confirm final tie-break = lower application number | Admissions In-charge | 19 Dec | Closed: D-012 |
