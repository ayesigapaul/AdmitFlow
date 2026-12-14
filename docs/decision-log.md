# Decision log

Required by BRD Annexure A.5. Record every client answer (Team Workspace) and every technical decision.
Client answers are part of the requirements.

| # | Date | Decision / answer | Source (who, where) | Affects | Ref |
|---|------|-------------------|---------------------|---------|-----|
| D-001 | 2026-12-14 | Branching: `main` (releases), `develop` (integration), `task/<name>` per task; PR + 1 review + green CI | Team | Repo | CLAUDE.md §2 |
| D-002 | 2026-12-14 | API responses use JSON:API v1.1 (`application/vnd.api+json`); exceptions: `/health` plain JSON, multipart for file uploads, `application/json` requests accepted. Payload design is the team's (BRD A.3) | Team | All endpoints | docs/design/api-conventions.md |
| D-003 | 2026-12-14 | **Temporary:** required PR approvals set to 0 until teammates are added as collaborators; PR + green CI still required. Restore to 1 once they join | Team lead | Repo rules | CLAUDE.md §2 |

| D-004 | 2026-12-14 | Skeleton: Spring Boot **3.5.16** (latest 3.x; start.spring.io now only offers 4.x, but the BRD mandates 3) with **Maven** wrapper, package `com.admitflow`; React 18 + TS on **Vite 8** (needs Node 22.12+, so CI uses Node 22); PostgreSQL 17 in Docker Compose; `/api/v1/health` is a plain controller that checks the DB | Team | Build | PR task/repo-skeleton |

## Open (awaiting client)

| ID | Question | Owner | Due | Status |
|----|----------|-------|-----|--------|
| OPEN-01 | NT-B, NT-C, NT-D, VJ separate seat categories? | Admissions In-charge | 19 Dec | Open |
| OPEN-02 | Maratha (SEBC) without validity certificate competes as OPEN? | Principal | 19 Dec | Open |
| OPEN-03 | Treatment of CET values given as marks out of 600 | Admissions In-charge | Before load | Open |
| OPEN-04 | Are Mgmt seats in this system? | Principal | 22 Dec | Open |
