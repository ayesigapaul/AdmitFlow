# AdmitFlow

Admissions and seat-allotment system for Vidyanidhi Institute of Engineering (LogicVeda internship project, Release 1.0 due 12 Jan 2027).

Stack: Java 21 · Spring Boot 3 · PostgreSQL + Flyway · React 18 + TypeScript · JUnit 5 + Testcontainers · Docker · GitHub Actions · Render.

## Workflow
- `main`: releases only (tagged `vX.Y.Z`). `develop`: integration. Work on `task/<name>` from `develop`.
- PR into `develop`, one teammate review, green CI, then merge. Never commit to `main`/`develop` directly.
- Release: PR `develop -> main`, then `git tag -a v1.0.0 -m "Release 1.0" && git push origin v1.0.0`, and a GitHub Release is created automatically.

See [CLAUDE.md](CLAUDE.md) for full project rules and [docs/decision-log.md](docs/decision-log.md) for decisions.
