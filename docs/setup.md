# Setting up your machine

Everything you need to build, run and test AdmitFlow locally. It takes about 30 minutes, most of it downloads.

## What to install

| Tool | Version | Why |
|---|---|---|
| **Git** | any recent | Clone the repo and commit from **your own** GitHub account |
| **JDK** | **21** (Eclipse Temurin recommended) | Backend (Spring Boot 3.5). CI builds with 21 |
| **Node.js** | **22** (22.12 or newer) | Frontend (React 18 + Vite 8). The repo's `.nvmrc` pins 22, and CI uses 22 |
| **Docker** | Docker Desktop (Windows/macOS) or Docker Engine (Linux) | Runs PostgreSQL for local dev, and the throwaway PostgreSQL that tests use |
| An editor | IntelliJ IDEA (Community is fine) or VS Code + *Extension Pack for Java* | Writing code |

**Don't install** Maven (the repo includes the Maven wrapper `mvnw`) or PostgreSQL (Docker runs it).

## Install

<details open>
<summary><b>Windows</b> (PowerShell)</summary>

```powershell
winget install Git.Git
winget install EclipseAdoptium.Temurin.21.JDK
winget install CoreyButler.NVMforWindows      # then open a NEW terminal:
nvm install 22
nvm use 22
winget install Docker.DockerDesktop           # needs WSL 2; restart when asked, then start Docker Desktop once
```
</details>

<details>
<summary><b>macOS</b> (Homebrew)</summary>

```bash
brew install git
brew install --cask temurin@21
brew install --cask docker                    # Docker Desktop; start it once from Applications
```
Node: install **nvm** with the command at https://github.com/nvm-sh/nvm#installing-and-updating, open a new terminal, then
`nvm install 22`. (If you already manage Node with Herd, Volta or fnm, just make sure Node 22 is active.)
</details>

<details>
<summary><b>Linux</b> (Ubuntu/Debian)</summary>

```bash
sudo apt update && sudo apt install -y git openjdk-21-jdk
```
- Node: install **nvm** (https://github.com/nvm-sh/nvm#installing-and-updating), open a new terminal, then run `nvm install 22`.
- Docker Engine: follow https://docs.docker.com/engine/install/. Then run `sudo usermod -aG docker $USER`, then log out and back in.
</details>

## Check the versions

```bash
git --version
java -version          # must say 21
node -v                # must say v22.x
docker version         # must show both Client and Server (Docker is running)
docker compose version
```

Tell Git who you are. Use the email on your GitHub account, so your commits count as yours (BRD A.5):

```bash
git config --global user.name  "Your Name"
git config --global user.email "you@example.com"
```

## Run it

```bash
git clone https://github.com/ayesigapaul/AdmitFlow.git
cd AdmitFlow
```

| | macOS / Linux | Windows (PowerShell) |
|---|---|---|
| Backend: also starts PostgreSQL in Docker on port 5433, then the API on :8080 | `cd backend && ./mvnw spring-boot:run` | `cd backend; .\mvnw.cmd spring-boot:run` |
| Frontend: http://localhost:5173 (calls to `/api` go to :8080) | `cd frontend && npm install && npm run dev` | same |
| Backend tests (Docker must be running) | `cd backend && ./mvnw verify` | `cd backend; .\mvnw.cmd verify` |
| Frontend lint and build | `cd frontend && npm run lint && npm run build` | same |

**It works when:**
- http://localhost:8080/api/v1/health shows `{"status":"UP"}`
- http://localhost:8080/swagger-ui.html lists the API
- the frontend page shows the backend as UP
- `mvnw verify` ends with **BUILD SUCCESS**

The first backend run is slow while Maven downloads its dependencies.

## If something goes wrong

| Problem | Fix |
|---|---|
| `java -version` shows another version | Point `JAVA_HOME` at JDK 21, or pick JDK 21 in your IDE (Project SDK). A newer JDK also builds, but 21 matches CI. |
| "Port 5433 already in use" | Run with another port: `DB_PORT=5440 ./mvnw spring-boot:run` (PowerShell: `$env:DB_PORT=5440; .\mvnw.cmd spring-boot:run`) |
| Tests say "Could not find a valid Docker environment" | Start Docker Desktop and wait until it says it's running. On Linux, check you are in the `docker` group. |
| `./mvnw: Permission denied` (macOS/Linux) | `chmod +x backend/mvnw` |
| `npm install` complains about the engine | Node is too old. Run `nvm use 22`. |

## Before your first change

- Read [CLAUDE.md](../CLAUDE.md) (project rules) and the Git workflow in the [README](../README.md#-git-workflow). Work on a
  `task/<name>` branch cut from `develop`, and open a PR into `develop`. Never commit straight to `main` or `develop`.
- The client documents (BRD, document formats) and our design PDFs are **confidential** and are not in the repo. Get them from
  the team lead, and keep them out of Git.
- **Never** copy the client's Excel file, or any real applicant's data, into code, tests or screenshots. Test data uses invented
  people only.
- Never commit `.env` files, passwords or keys. CI blocks some of these, but not all.
