<div align="center">

# Workout Planner

**Plan workouts, log every set and track your progress in one place.**

[Features](#features) · [Architecture](#architecture) · [Getting started](#run-locally-windows) · [Configuration](#configuration) · [Deployment](#test-deployment-on-aws-s3--ec2) · [Security](#before-going-public)

</div>

---

## Overview

Workout Planner is a full-stack fitness application. A React single-page app talks to a Spring Boot REST API secured with JWT, backed by PostgreSQL with version-controlled migrations.

## Tech stack

| Part | Technology |
| :--- | :--- |
| Frontend | React 19, Vite 6, Tailwind CSS, Recharts |
| Backend | Spring Boot 3.4, Java 21, Spring Security (JWT) |
| Database | PostgreSQL 16, Flyway migrations |

## Features

- Exercise library with muscle group filters
- Training plans, custom workout builder and scheduling
- Live sessions with a rest timer and personal records
- Goals, meals, water intake, reminders and progress charts
- Admin APIs for users, content and audit logs

## Architecture

```
Browser → Security filter → Controllers → Services → Repositories → PostgreSQL
         (JSON + JWT)
```

## Project structure

```
backend/             Spring Boot API, Flyway migrations (V1–V7), tests
frontend/            React app (API calls in src/api/workoutApi.js)
docker-compose.yml   PostgreSQL 16 on port 5433
run-backend.ps1      Starts the database and backend
run-frontend.ps1     Starts the frontend
```

Backend code is grouped by domain (`auth`, `user`, `exercise`, `workout`, `plan`, `schedule`, `tracking`, `goal`, `nutrition`, `notification`, `dashboard`, `admin`), with entity, repository, DTO, service and controller layers.

- `/api/**`: routes used by the React app
- `/api/v1/**`: full platform APIs, including admin

## Database

Flyway manages 25 application tables, plus its own history table.

| Area | Tables |
| :--- | :--- |
| Auth | `users`, `refresh_tokens`, `password_reset_tokens` |
| Profile | `user_profiles`, `body_metric_logs` |
| Exercises and workouts | `workout_categories`, `exercises`, `workouts`, `workout_exercises` |
| Plans and schedule | `workout_plans`, `workout_plan_days`, `workout_plan_exercises`, `scheduled_workouts` |
| Tracking and goals | `workout_sessions`, `session_exercises`, `exercise_sets`, `personal_records`, `fitness_goals` |
| Nutrition and alerts | `nutrition_targets`, `meal_logs`, `water_intake_logs`, `workout_reminders`, `notifications` |
| Admin | `app_contents`, `audit_logs` |

## Run locally (Windows)

You need Java 21, Maven 3.9+, Node.js 20+ and Docker Desktop.

```powershell
.\run-backend.ps1     # terminal 1: database + API on port 5000
.\run-frontend.ps1    # terminal 2: UI on port 5173
```

- App: http://localhost:5173
- Swagger UI: http://localhost:5000/swagger-ui.html

Run the backend tests with `mvn test` inside `backend/`.

## Configuration

| Variable | Purpose | Local default |
| :--- | :--- | :--- |
| `DB_HOST`, `DB_PORT`, `DB_NAME` | Database location | `localhost`, `5433`, `workout_planner` |
| `DB_USER`, `DB_PASS` | Database credentials | Match `docker-compose.yml` |
| `JWT_SECRET` | Token signing key | Built-in development key (replace it) |
| `CORS_ORIGINS` | Allowed frontend addresses | `localhost` ports 3000, 5173, 4173 |
| `VITE_API_URL` | API address, set when building the frontend | `http://localhost:5000/api` |

## API overview

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/auth/login` | Sign in |
| `GET` | `/api/exercises?group=` | Browse exercises |
| `POST` | `/api/workouts/custom` | Save a custom workout |
| `GET` | `/api/sessions/active` | Current workout session |
| `PATCH` | `/api/sessions/active/sets/{setId}` | Mark a set done |
| `GET` | `/api/progress/summary` | Progress statistics |

The full list is in Swagger UI.

## Demo accounts (local testing only)

| Role | Email | Password |
| :--- | :--- | :--- |
| Member | `alex@example.com` | `Demo@123` |
| Demo user | `demo@workoutplanner.local` | `Demo@123` |
| Admin | `admin@workoutplanner.local` | `Admin@123` |

## Test deployment on AWS (S3 + EC2)

This is for **private testing only**: it uses HTTP and the demo accounts.

### 1. EC2 (Amazon Linux 2023)

In the security group, allow port 5000 from **your IP only**, plus SSH access.

```bash
sudo dnf install -y java-21-amazon-corretto-devel maven git docker
sudo systemctl enable --now docker
sudo mkdir -p /usr/local/lib/docker/cli-plugins
sudo curl -SL https://github.com/docker/compose/releases/download/v2.29.7/docker-compose-linux-$(uname -m) -o /usr/local/lib/docker/cli-plugins/docker-compose
sudo chmod +x /usr/local/lib/docker/cli-plugins/docker-compose
```

Clone the repo, go to the folder with `docker-compose.yml`, then:

```bash
sudo docker compose up -d postgres
cd backend
export JAVA_HOME=/usr/lib/jvm/java-21-amazon-corretto
mvn clean package -DskipTests
CORS_ORIGINS=http://<s3-website-address> nohup $JAVA_HOME/bin/java -jar target/workout-planner-backend-1.0.0.jar > app.log 2>&1 &
```

### 2. Frontend

The API address must come from `VITE_API_URL`. In `src/api/workoutApi.js`:

```js
export const API_BASE =
  import.meta.env.VITE_API_URL || "http://localhost:5000/api";
```

In `src/App.jsx`, import `API_BASE` from `./api/workoutApi`, remove any other `API_BASE` declaration, and replace hardcoded `http://localhost:5000/api` URLs with `${API_BASE}` (inside backticks).

Then build (PowerShell, inside `frontend/`):

```powershell
npm ci
$env:VITE_API_URL="http://<ec2-public-ip>:5000/api"
npm run build
```

### 3. S3

1. Enable static website hosting with `index.html` as the index document.
2. Turn off Block Public Access for this bucket and add a public `s3:GetObject` policy.
3. Upload the contents of `dist/` (`index.html` and `assets/`).

Check `http://<ec2-public-ip>:5000/actuator/health` shows `UP`, then open the S3 website address.

## Before going public

- Disable the demo account seeding and change any seeded passwords.
- Set a strong `JWT_SECRET` and new database credentials.
- Fix password reset so the token is only sent by email, never returned by the API.
- Add HTTPS.
