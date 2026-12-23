# acme-orders

Malaysian-flavoured order and payment management system built with Spring Boot 4, React + TypeScript (Vite), and PostgreSQL 17. Currency is **MYR** with sen precision (`numeric(12,2)`), timestamps are stored in UTC (`timestamptz`), and business dates use **Asia/Kuala_Lumpur (MYT)**.

## Prerequisites

- **JDK 21** (Temurin recommended). Keep your system default `java` unchanged if other tools rely on it.
- **Node.js 22.13+** and npm
- **Docker Desktop** (for PostgreSQL 17, Testcontainers, and the optional full-stack Compose profile)
- **Windows PowerShell 5.1+** (run scripts via `powershell -ExecutionPolicy Bypass -File scripts\<name>.ps1`)

## Port Map

| Service | Host Port | URL / Connection |
|---|---|---|
| PostgreSQL 17 | `5433` | `jdbc:postgresql://localhost:5433/acme` |
| Backend API | `8080` | `http://localhost:8080/api` (Swagger UI: `/swagger-ui.html`, Health: `/actuator/health`) |
| Frontend UI | `5173` | `http://localhost:5173` |

## Local Setup

### 1. Configure JDK 21 (per-session only)

Copy the example file and set `$env:ACME_JDK21_HOME` to your JDK 21 directory:

```powershell
Copy-Item scripts\local.ps1.example scripts\local.ps1
```

Edit `scripts\local.ps1` (gitignored), for example:

```powershell
$env:ACME_JDK21_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21"
```

Activate JDK 21 in the current PowerShell session:

```powershell
. .\scripts\env.ps1
```

### 2. Start PostgreSQL

```powershell
powershell -ExecutionPolicy Bypass -File scripts\dev-up.ps1
```

This starts `acme-db` (`postgres:17`) on `localhost:5433` (`acme` / `acme_dev_password`) and waits until the healthcheck reports `healthy`.

To stop the database (add `-Wipe` to remove the named volume):

```powershell
powershell -ExecutionPolicy Bypass -File scripts\dev-down.ps1
powershell -ExecutionPolicy Bypass -File scripts\dev-down.ps1 -Wipe
```

### 3. Run the Backend (`dev` profile)

```powershell
. .\scripts\env.ps1
Set-Location backend
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev
```

The `dev` profile runs Flyway migrations from both `db/migration` and `db/dev`, seeding 20 customers, 30 products, and 60 orders across all statuses.

### 4. Run the Frontend

```powershell
Set-Location frontend
Copy-Item .env.example .env
npm ci
npm run dev
```

Open `http://localhost:5173`. `VITE_API_BASE_URL` defaults to `http://localhost:8080/api`.

## Running the Full Stack in Docker

To build and run PostgreSQL, backend, and frontend together:

```powershell
docker compose --profile full up --build
```

Stop everything with:

```powershell
docker compose --profile full down
```

## Verification and Tests

Run all checks (backend `verify` including Testcontainers + Spotless, frontend `npm ci`, `lint`, `test`, and `build`):

```powershell
powershell -ExecutionPolicy Bypass -File scripts\verify.ps1
```

Individual commands:

```powershell
# Backend (after dot-sourcing scripts\env.ps1)
Set-Location backend
.\mvnw.cmd spotless:apply
.\mvnw.cmd -B verify

# Frontend
Set-Location frontend
npm run format:check
npm run lint
npm test
npm run build
```

## Troubleshooting

- **JDK version mismatch:** Make sure you dot-sourced `. .\scripts\env.ps1` (with the leading dot and space) in the same PowerShell session before running `mvnw.cmd`.
- **Port 5433 already in use:** Stop the conflicting container or process; `acme-db` maps `5433:5432` specifically to avoid local PostgreSQL on `5432`.
- **Testcontainers fails to start:** Verify Docker Desktop is running (`docker ps`).
- **CORS errors from the frontend:** Confirm the frontend runs on `http://localhost:5173` (configured in `acme.cors.allowed-origins`).
- **Backend exits on startup with schema validation error:** Wipe the dev volume with `scripts\dev-down.ps1 -Wipe` and restart via `scripts\dev-up.ps1`.
- **PowerShell blocks scripts:** Run with `powershell -ExecutionPolicy Bypass -File scripts\<name>.ps1` instead of changing global execution policy.
