# Workout Planner — Full-Stack Application

Unified project combining the **Spring Boot 3.4 + PostgreSQL 16 + Flyway** backend (`backend/`) and the **React + Vite + Tailwind CSS** frontend (`frontend/`).

## Project Structure
- `backend/` — Spring Boot REST APIs (`/api/**` frontend endpoints & `/api/v1/**` full platform endpoints), JPA entities, Flyway SQL migrations (`V1`–`V7`), and integration tests.
- `frontend/` — React 19 + Vite 6 + Tailwind CSS + Recharts client wired to `src/api/workoutApi.js`.
- `docker-compose.yml` — PostgreSQL 16 container on port `5433`.
- `run-backend.ps1` / `run-frontend.ps1` — One-command local launchers.

## Quick Start

1. **Start PostgreSQL 16 (port 5433) & Spring Boot Backend (port 5000):**
   ```powershell
   .\run-backend.ps1
   ```
2. **Start Frontend Dev Server (port 5173):**
   ```powershell
   .\run-frontend.ps1
   ```
3. **Open App & Docs:**
   - **Frontend UI:** `http://localhost:5173`
   - **Swagger UI:** `http://localhost:5000/swagger-ui.html`

## Default Seeded Accounts
- **Member (Pre-filled in UI):** `alex@example.com` / `Demo@123`
- **Demo User:** `demo@workoutplanner.local` / `Demo@123`
- **Admin:** `admin@workoutplanner.local` / `Admin@123`
