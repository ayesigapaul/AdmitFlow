<div align="center">

# 🎓 AdmitFlow

**Fair, repeatable, explainable admissions and seat allotment**

*Built for Vidyanidhi Institute of Engineering, Nagpur · LogicVeda internship project*

[![CI](https://github.com/ayesigapaul/AdmitFlow/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/ayesigapaul/AdmitFlow/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/ayesigapaul/AdmitFlow?include_prereleases&label=release&color=blue)](https://github.com/ayesigapaul/AdmitFlow/releases)
[![Target](https://img.shields.io/badge/v1.0.0-12%20Jan%202027-orange)](#-milestones)
[![PRs](https://img.shields.io/github/issues-pr/ayesigapaul/AdmitFlow?label=open%20PRs)](https://github.com/ayesigapaul/AdmitFlow/pulls)
[![Last commit](https://img.shields.io/github/last-commit/ayesigapaul/AdmitFlow/develop)](https://github.com/ayesigapaul/AdmitFlow/commits/develop)

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Flyway-4169E1?logo=postgresql&logoColor=white)
![React](https://img.shields.io/badge/React-18-61DAFB?logo=react&logoColor=black)
![TypeScript](https://img.shields.io/badge/TypeScript-3178C6?logo=typescript&logoColor=white)
![JUnit](https://img.shields.io/badge/JUnit%205-Testcontainers-25A162?logo=junit5&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?logo=docker&logoColor=white)
![Render](https://img.shields.io/badge/Hosted%20on-Render-46E3B7?logo=render&logoColor=black)

</div>

---

## 📌 About

AdmitFlow replaces paper forms, spreadsheets and hand allotment with one digital workflow. Applicants apply online and upload
documents. Staff verify them in one place. Institute-level rounds then allot seats by **merit, preference and category**, the
same way every time, and every applicant can see **why** they did or did not get each preference.

> *"Our admissions must be fair and must look fair."*: the client's brief

## ✨ Features (Release 1.0)

| | Feature |
|---|---|
| 🏫 | **Multi-institution:** one installation, strict data isolation (another institution's record is simply "not found") |
| 📝 | **Online applications:** register with mobile and email, up to 5 ordered branch preferences, no duplicates |
| 📎 | **Document verification:** category-based requirements, verify or reject with a reason, re-upload |
| 🏆 | **Merit list:** CET percentile, tie-break by Maths, then Physics, then older applicant |
| 🎯 | **Allotment rounds:** OPEN seat first, then own category; deterministic and safe under concurrent runs |
| ✅ | **Principal approval:** no result is visible until approved |
| 🔍 | **Transparency:** per-preference explanations and published cut-offs by branch and category |
| 💺 | **Acceptance:** 3-working-day deadline; unaccepted seats roll into the next round |
| 📥 | **Data import:** last year's file as a background job, repeat-safe, with a row-by-row report |
| 🖨️ | **Print outputs:** provisional allotment letter and notice-board merit list (no phone numbers) |

**Not in scope:** CAP rounds, online fee payment, hostel allotment, exams and attendance.

## 🏗️ Architecture

```mermaid
flowchart LR
    A[📱 Applicant<br/>React + TS] --> API
    S[🧑‍💼 Staff console<br/>React + TS] --> API
    subgraph Backend [Spring Boot 3 · Java 21]
        API[REST /api/v1] --> SVC[Services<br/>tenant-scoped]
        SVC --> ENG[⚙️ Allotment engine<br/>pure, deterministic]
        SVC --> JOB[📥 Import job]
    end
    SVC --> DB[(PostgreSQL<br/>Flyway + RLS)]
    SVC --> FS[(Private file storage)]
```

## 🚀 Getting started

**You need:** JDK 21 (newer also works; CI uses 21) · Node 22.12+ (`.nvmrc` pins 22, so `nvm use` or Herd picks it automatically) · Docker (Desktop, Colima or similar). The Maven wrapper is included, so you don't need to install Maven.
New machine? Follow **[docs/setup.md](docs/setup.md)** (Windows, macOS and Linux install steps).

```bash
git clone https://github.com/ayesigapaul/AdmitFlow.git && cd AdmitFlow

# Backend: starts PostgreSQL (Docker Compose, port 5433) by itself, then the API on http://localhost:8080
cd backend && ./mvnw spring-boot:run

# Frontend: http://localhost:5173 (/api is proxied to :8080)
cd frontend && npm install && npm run dev
```

Check it: http://localhost:8080/api/v1/health returns `{"status":"UP"}`. Swagger UI is at http://localhost:8080/swagger-ui.html.
To run only the database: `docker compose up -d`.

**Tests:** `cd backend && ./mvnw verify` (needs Docker running: Testcontainers starts a throwaway PostgreSQL).

<details>
<summary>Troubleshooting</summary>

- **Port 5433 already in use:** pick another port for both the DB and the app: `DB_PORT=5440 ./mvnw spring-boot:run`.
- **Colima: Testcontainers says "Could not find a valid Docker environment":**
  `export DOCKER_HOST=unix://$HOME/.colima/default/docker.sock TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock`
- Config comes from environment variables (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `PORT`, `JWT_SECRET`, `TOKEN_LIFETIME`). Never commit a `.env` file.
- **`JWT_SECRET`** (32+ characters) signs sign-in tokens. Locally you can leave it unset: a random key is used, and you'll need to sign in again after each restart. Servers must set it.
</details>

## 🔌 API contract

These paths are fixed by the LogicVeda platform and **must not change**:

| Method | Path | Purpose |
|---|---|---|
| `POST` | `/api/v1/auth/login` | Staff sign in |
| `POST` | `/api/v1/applications` | Submit an application |
| `GET` | `/api/v1/applications/{id}` | Application with status |
| `POST` | `/api/v1/applications/{id}/documents/{docId}/verify` | Verify or reject a document |
| `POST` | `/api/v1/rounds/{id}/run` | Run an allotment round |
| `GET` | `/api/v1/rounds/{id}/allotments` | Round results |
| `POST` | `/api/v1/allotments/{id}/accept` | Accept a seat |
| `GET` | `/api/v1/seat-matrix?courseId=` | Seats filled and free by category |
| `POST` | `/api/v1/imports/applications` | Background import |
| `GET` | `/api/v1/health` | Health check |

## 🌿 Git workflow

```mermaid
gitGraph
    commit id: "setup"
    branch develop
    checkout develop
    branch task/login-page
    checkout task/login-page
    commit id: "login form"
    commit id: "tests"
    checkout develop
    merge task/login-page tag: "PR + review"
    branch task/allotment-engine
    checkout task/allotment-engine
    commit id: "merit order"
    checkout develop
    merge task/allotment-engine
    checkout main
    merge develop tag: "v1.0.0"
```

| Branch | Purpose | Rule |
|---|---|---|
| `main` | Releases only, tagged `vX.Y.Z` | PR from `develop` only 🔒 |
| `develop` | Integration (default branch) | PR from `task/*` only 🔒 |
| `task/<name>` | One branch per task | e.g. `task/login-page` |

- ✅ Every PR needs **1 teammate review** and green checks: `branch-policy` · `guard` · `backend` · `frontend`
- ✍️ Small, clear commits every day you work, from **your own** GitHub account
- 🚫 Never commit passwords, keys, `.env` files or client data (CI blocks `.xlsx`/`.pdf`/`.env`)

**Releasing**

```bash
# after the develop -> main PR is merged
git switch main && git pull
git tag -a v1.0.0 -m "Release 1.0"
git push origin v1.0.0        # GitHub Release is created automatically
```

## 🗓️ Milestones

| Date | Milestone | |
|---|---|:-:|
| 16 Dec 2026 | BRD read, first client questions | ⏳ |
| 17 Dec 2026 | Repo, skeletons and Docker PostgreSQL | ⏳ |
| 19 Dec 2026 | Design document for client approval | ⏳ |
| 22 Dec 2026 | First slice: login, branch, application, verified document | ⏳ |
| 26 Dec 2026 | Prior-year data loaded with row report | ⏳ |
| 31 Dec 2026 | Full workflow on the test server | ⏳ |
| 5 Jan 2027 | User acceptance testing | ⏳ |
| 8–11 Jan 2027 | Client walkthrough | ⏳ |
| **12 Jan 2027** | **🚀 Release v1.0.0** | ⏳ |

## 🔐 Privacy

Applicant names, dates of birth, phone numbers, marks and categories are personal data. They are **never** logged, never shared
across institutions, and never committed. Test and demo data use invented people only.

## 📚 Docs

- [CLAUDE.md](CLAUDE.md): full project rules, domain rules and open decisions
- [docs/setup.md](docs/setup.md): machine setup (tools, versions, first run)
- [docs/design/design-document.md](docs/design/design-document.md): design document (data model, data load, targets, risks)
- [docs/design/api-conventions.md](docs/design/api-conventions.md): API payload conventions (JSON:API)
- [docs/decision-log.md](docs/decision-log.md): client answers and technical decisions

---

<div align="center">
<sub>Built by a two-person team · LogicVeda Java Full Stack internship · Dec 2026 – Jan 2027</sub>
</div>
