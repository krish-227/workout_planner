# Workout Planner — Complete Architecture, Database & Walkthrough Guide

> **Who this guide is for:**
> - **For Students / Developers:** Understand how a production-style Spring Boot + PostgreSQL + React application is structured, what every Java layer and database table does, and how requests flow end-to-end.
> - **For Presenting to a Project Manager:** Includes system diagrams, feature-to-module traceability, security & data-integrity highlights, a step-by-step runbook, and a ready-to-use 5-minute live demo script.

---

## 1. The Big Picture (How Everything Works Together)

Think of the application like a **restaurant**:
1. **Frontend (`workout-planner/frontend/`) — The Dining Room & Menu:** Built with **React 19 + Vite 6 + Tailwind CSS + Recharts**. It shows the user screens (Home, Library, Plans, Builder, Schedule, Active, Goals, Diet, Reminders, Progress, Profile) and sends requests using `src/api/workoutApi.js`.
2. **Backend (`workout-planner/backend/`) — The Kitchen & Manager:** Built with **Spring Boot 3.4 (Java 21)**. It checks who the user is (Security/JWT), applies business rules (calculating workout volume, personal records, streaks, goal progress), and decides what to read or save.
3. **Database (`workout_planner_postgres` on Docker port `5433`) — The Pantry & Ledger:** Built with **PostgreSQL 16 + Flyway**. It permanently stores users, exercises, workout plans, logged sets, meals, reminders, and audit logs across **25 tables** (plus Flyway's `flyway_schema_history` tracking table).

```mermaid
flowchart LR
    User["User Browser\nhttp://localhost:5173"] -->|"HTTPS / JSON\nAuthorization: Bearer JWT"| Filter["JwtAuthenticationFilter\n(Spring Security 6)"]
    Filter --> Ctrl["Controllers\n(/api/** & /api/v1/**)"]
    Ctrl --> Svc["Services\n(Business Logic & @Transactional)"]
    Svc --> Repo["Repositories\n(Spring Data JPA)"]
    Repo --> DB[("PostgreSQL 16\nPort 5433 · 25 Tables")]
```

### What happens in one click? (Example: Clicking "Mark Done" on a Set)
1. **Browser (`App.jsx`):** Calls `workoutApi.toggleSetComplete(setId, true)` which sends `PATCH http://localhost:5000/api/sessions/active/sets/3` with header `Authorization: Bearer <token>` and JSON `{"done": true}`.
2. **Security Filter (`JwtAuthenticationFilter`):** Reads the JWT token, verifies its signature with `JwtService`, loads the user (`UserPrincipal`), and places them in Spring's security context.
3. **Controller (`FrontendAdapterController`):** Receives the HTTP request, extracts the logged-in user ID via `SecurityUtils.currentUserId()`, and delegates to `FrontendAdapterService`.
4. **Service (`FrontendAdapterService`):** Looks up the `ExerciseSet` in PostgreSQL **only if it belongs to that user** (`findByIdAndSessionExerciseSessionUserId`), sets `completed = true`, and saves it.
5. **Database (`exercise_sets`):** Updates the row in PostgreSQL and returns `200 OK` JSON back to the React UI, which turns the card green and auto-starts the 90-second Rest Timer.

---

## 2. Backend Structure & Layers Explained

Inside `workout-planner/backend/src/main/java/com/workoutplanner/`, code is organized **by business domain** (instead of dumping all 24 entities into one giant folder). Inside each domain package, Spring Boot uses a clean **4-layer pattern**:

| Layer | Role in Plain English | Example |
| :--- | :--- | :--- |
| **`entity/`** | Java classes mapped directly to database tables (`@Entity`, `@Table`). One object = one row. | `User.java`, `Exercise.java`, `WorkoutSession.java` |
| **`repository/`** | Interfaces extending `JpaRepository`. Spring writes the SQL (`findBy...`, `save`, `delete`) automatically at runtime. | `ExerciseRepository.java`, `FitnessGoalRepository.java` |
| **`dto/`** | Java `record` classes defining the exact JSON shapes accepted from or returned to the frontend (protects internal DB columns like `passwordHash`). | `AuthDtos.java`, `FrontendAdapterDtos.java` |
| **`service/`** | Where business logic, calculations, validations, and `@Transactional` database updates live. | `SessionService.java`, `PlanService.java`, `GoalService.java` |
| **`controller/`** | REST API endpoints (`@RestController`) that map URLs (`GET`, `POST`, `PATCH`, `DELETE`) to Service methods. | `AuthController.java`, `FrontendAdapterController.java` |

### Complete Package Map (`com.workoutplanner`)

| Package | Responsibility |
| :--- | :--- |
| `config` | App-wide setup: `SecurityConfig` (JWT + CORS + JSON error handlers), `OpenApiConfig` (Swagger), `JpaAuditingConfig` (auto `createdAt`/`updatedAt`), `AsyncSchedulerConfig` (cron/background tasks), `DataInitializer` (seeds default accounts & demo data). |
| `security` | Stateless authentication: `JwtService`, `JwtAuthenticationFilter`, `CustomUserDetailsService`, `UserPrincipal`, `SecurityUtils`. |
| `common` | Shared building blocks: `BaseEntity` (audit timestamps), `PageResponse`, `MessageResponse`, shared enums (`UserRole`, `UserStatus`, `FitnessLevel`, `GoalType`), and `GlobalExceptionHandler` (returns clean `{ message }` JSON errors). |
| `auth` | Registration, login, refresh token rotation, and single-use password reset tokens. |
| `user` | User profile (age, height, weight, BMI, unit system, default rest timer, timezone) and daily body metric logs. |
| `exercise` | Master Exercise Library & Workout Categories (`Strength Training`, `Cardio`, `Flexibility`, `Weight Loss`). |
| `workout` | User-created custom workout routines and their ordered exercise lists. |
| `plan` | Multi-week curated training plan templates, personalized plan recommendations, and user plan enrollment. |
| `schedule` | Daily and recurring weekly workout calendar entries (`NONE`, `DAILY`, `WEEKLY`). |
| `tracking` | Live workout sessions, performed exercises, individual sets (reps, weight, duration, rest taken), and automatic Personal Records (1RM). |
| `goal` | Measurable fitness goals (weight loss, muscle gain, strength, endurance) with automatic progress evaluation. |
| `nutrition` | Daily calorie/macro/water targets, meal logs, and hydration tracking. |
| `notification` | Workout reminders, in-app notification inbox, and `ReminderSchedulerJob` (`@Scheduled` every 60 seconds). |
| `dashboard` | Aggregated user KPIs, workout streaks, weekly volume, and analytics time-series. |
| `admin` | `ROLE_ADMIN`-protected platform management (users, categories, exercises, curated plans, CMS `AppContent`, `AuditLog`). |
| `adapter` | `FrontendAdapterController` + `FrontendAdapterService` exposing `/api/**` routes tailored to `frontend/src/api/workoutApi.js`. |

---

## 3. Database Architecture & All 25 Tables + 24 Entities

The schema is managed with **Flyway versioned migrations** (`backend/src/main/resources/db/migration/V1` through `V7`). Every table inherits `created_at` and `updated_at` (`TIMESTAMP WITH TIME ZONE`) via `BaseEntity.java`.

> **Note:** When you run `\dt` in PostgreSQL, you will see **26 tables**: **25 application tables** below + `flyway_schema_history` (which Flyway uses internally to remember which `V1`–`V7` scripts already ran).

### Core Entity Relationship Overview

```mermaid
erDiagram
    users ||--|| user_profiles : has
    users ||--o{ workout_plans : enrolls_in
    users ||--o{ workouts : creates
    users ||--o{ scheduled_workouts : schedules
    users ||--o{ workout_sessions : logs
    users ||--o{ fitness_goals : tracks
    users ||--o| nutrition_targets : sets
    users ||--o{ meal_logs : records
    users ||--o{ water_intake_logs : records
    users ||--o{ workout_reminders : configures
    users ||--o{ notifications : receives

    workout_categories ||--o{ exercises : groups
    workout_plans ||--o{ workout_plan_days : contains
    workout_plan_days ||--o{ workout_plan_exercises : prescribes
    workouts ||--o{ workout_exercises : contains
    workout_sessions ||--o{ session_exercises : performs
    session_exercises ||--o{ exercise_sets : records
```

### Detailed Table & Entity Catalog

#### A. Authentication & Security (`V1`)
| DB Table | Java Entity | Purpose & Key Details |
| :--- | :--- | :--- |
| **`users`** | `User` | Core login accounts (`email` unique, `password_hash` via BCrypt, `full_name`, `role`: `USER`/`ADMIN`, `status`: `ACTIVE`/`SUSPENDED`, `last_login_at`). |
| **`refresh_tokens`** | `RefreshToken` | Stores SHA-256 hashed opaque refresh tokens (`user_id`, `token_hash`, `device_info`, `expires_at`, `revoked`) for secure token rotation and logout. |
| **`password_reset_tokens`** | `PasswordResetToken` | Single-use, 30-minute expiring tokens (`user_id`, `token_hash`, `expires_at`, `used_at`) for password recovery. |

#### B. User Profile & Body Metrics (`V1`)
| DB Table | Java Entity | Purpose & Key Details |
| :--- | :--- | :--- |
| **`user_profiles`** | `UserProfile` | 1:1 with `users`. Stores `age`, `gender`, `height_cm`, `current_weight_kg`, `target_weight_kg`, `fitness_level`, `primary_goal`, `preferred_unit` (`METRIC`/`IMPERIAL`), `default_rest_seconds`, `timezone`, `avatar_url`. Service computes BMI dynamically. |
| **`body_metric_logs`** | `BodyMetricLog` | Historical weight, `body_fat_pct`, and `waist_cm` (`UNIQUE (user_id, recorded_date)`). Updating weight emits `BodyWeightUpdatedEvent` to sync active weight goals automatically. |

#### C. Categories, Exercise Library & Custom Workouts (`V2`)
| DB Table | Java Entity | Purpose & Key Details |
| :--- | :--- | :--- |
| **`workout_categories`** | `WorkoutCategory` | Top-level categories (`Strength Training`, `Cardio`, `Flexibility`, `Weight Loss`) with `slug`, `icon_name`, `color_hex`, `display_order`, `is_active`. |
| **`exercises`** | `Exercise` | Master exercise catalog (20 seeded exercises). Stores `name`, `slug`, `description`, `instructions`, `primary_muscle`, `secondary_muscles`, `equipment`, `difficulty_level`, `tracking_type`, `image_url`, `video_url`, `calories_per_min`. |
| **`workouts`** | `Workout` | Reusable custom workout routines built by users (`user_id`, `category_id`, `name`, `estimated_minutes`, `difficulty_level`, `is_archived`). |
| **`workout_exercises`** | `WorkoutExercise` | Ordered exercises inside a custom `Workout` (`order_index`, `target_sets`, `target_reps`, `target_weight_kg`, `target_duration_sec`, `rest_seconds`, `notes`). |

#### D. Personalized Workout Plans & Scheduling (`V3` + `V7`)
| DB Table | Java Entity | Purpose & Key Details |
| :--- | :--- | :--- |
| **`workout_plans`** | `WorkoutPlan` | Multi-week structured programs (`code` like `ppl`/`ul`/`met`, `title`, `goal_type`, `difficulty_level`, `duration_weeks`, `days_per_week`, `is_template`). `user_id = NULL` means global Admin template; enrolling clones a copy with `user_id` set and `source_template_id` pointing to the template. |
| **`workout_plan_days`** | `WorkoutPlanDay` | Training days within a plan (`day_number`, `title`, `focus_area`, `is_rest_day`, `estimated_minutes`). |
| **`workout_plan_exercises`** | `WorkoutPlanExercise` | Prescribed exercises for each plan day (`order_index`, `target_sets`, `target_reps`, `rest_seconds`). |
| **`scheduled_workouts`** | `ScheduledWorkout` | User's calendar slots (`scheduled_date`, `scheduled_time`, `recurrence_type`: `NONE`/`DAILY`/`WEEKLY`, `recurrence_days`, `recurrence_group_id`, `status`: `SCHEDULED`/`COMPLETED`/`SKIPPED`/`MISSED`). |

#### E. Live Workout Tracking, PRs & Goals (`V4`)
| DB Table | Java Entity | Purpose & Key Details |
| :--- | :--- | :--- |
| **`workout_sessions`** | `WorkoutSession` | An actual workout execution (`IN_PROGRESS`, `COMPLETED`, `ABANDONED`), tracking `started_at`, `completed_at`, `duration_seconds`, `total_volume_kg`, `calories_burned`, `feeling_rating` (1–5). |
| **`session_exercises`** | `SessionExercise` | Exercises performed inside a `WorkoutSession` (`session_id`, `exercise_id`, `order_index`). |
| **`exercise_sets`** | `ExerciseSet` | Individual sets logged mid-workout (`set_number`, `reps_completed`, `weight_kg`, `duration_seconds`, `distance_meters`, `rest_seconds_taken`, `is_warmup`, `is_completed`). |
| **`personal_records`** | `PersonalRecord` | Best performance per `(user_id, exercise_id)`: `max_weight_kg`, `estimated_1rm_kg` (Epley formula), `max_reps`, `best_duration_sec`. Automatically updated when completing a session. |
| **`fitness_goals`** | `FitnessGoal` | User targets (`goal_type`, `title`, `start_value`, `current_value`, `target_value`, `unit`: `KG`/`SESSIONS`/`GRAMS`/etc., `status`: `ACTIVE`/`ACHIEVED`/`PAUSED`/`ABANDONED`). |

#### F. Diet, Nutrition, Reminders & Notifications (`V5` + `V7`)
| DB Table | Java Entity | Purpose & Key Details |
| :--- | :--- | :--- |
| **`nutrition_targets`** | `NutritionTarget` | 1:1 with `users`. Daily goals for `daily_calories`, `daily_protein_g`, `daily_carbs_g`, `daily_fats_g`, `daily_water_ml`. |
| **`meal_logs`** | `MealLog` | Individual meals (`log_date`, `meal_type`: `BREAKFAST`/`LUNCH`/`DINNER`/`SNACK`, `food_name`, `calories`, `protein_g`, `carbs_g`, `fats_g`). |
| **`water_intake_logs`** | `WaterIntakeLog` | Hydration entries per day (`log_date`, `amount_ml`, `logged_at`). |
| **`workout_reminders`** | `WorkoutReminder` | User alert toggles (`title`, `reminder_time`, `scheduled_workout_id`, `remind_before_minutes`, `channel`: `IN_APP`/`EMAIL`/`PUSH`/`ALL`, `is_enabled`, `last_triggered_at`). |
| **`notifications`** | `Notification` | User inbox for `WORKOUT_REMINDER`, `GOAL_ACHIEVED`, `PR_BROKEN`, and `SYSTEM_ANNOUNCEMENT` alerts (`is_read`, `read_at`, `action_url`). |

#### G. Admin CMS & Audit Trail (`V5`)
| DB Table | Java Entity | Purpose & Key Details |
| :--- | :--- | :--- |
| **`app_contents`** | `AppContent` | Admin-managed fitness articles, tips, homepage banners, and FAQs (`content_type`, `slug`, `body`, `is_published`). |
| **`audit_logs`** | `AuditLog` | Immutable trail of Admin actions (`actor_user_id`, `action`, `entity_type`, `entity_id`, `details_json`). |

---

## 4. Why We Have Both `/api/**` and `/api/v1/**`

1. **`/api/**` (`FrontendAdapterController`)** — Built specifically to match the frontend developer's REST contract (`client/src/api/workoutApi.js`) without rewriting the UI:
   - `POST /api/auth/login`, `GET /api/progress/summary`, `GET /api/exercises?group=`, `GET /api/plans`, `POST /api/plans/activate`, `POST /api/workouts/custom`, `GET /api/sessions/active`, `PATCH /api/sessions/active/sets/{setId}`, `GET/PATCH /api/goals`, `GET/PATCH /api/reminders`, `GET /api/schedule`, `GET /api/diet/summary`, `GET /api/profile`.
2. **`/api/v1/**` (Full Enterprise Controllers)** — Full CRUD, pagination, password reset, meal/water logging, full session start/complete lifecycle, analytics, and `ROLE_ADMIN` dashboard endpoints (`http://localhost:5000/swagger-ui.html`).

Both API layers share the **exact same Services, Repositories, JWT Security, and PostgreSQL database**.

---

## 5. Step-by-Step Guide to Run & Verify the Application

### Prerequisites
- **Java 21** (`java -version`) and **Apache Maven 3.9+** (`mvn -version`)
- **Docker Desktop** running (`docker --version`)
- **Node.js 20+** and **npm** (`node -v`, `npm -v`)

### Step 1: Start PostgreSQL 16 (Docker) & Spring Boot Backend (Port `5000`)
Open a PowerShell terminal in `workout-planner/`:
```powershell
cd C:\Users\Nachireddy\Downloads\freeloop-source\lms-platform\workout-planner
.\run-backend.ps1
```
**What `run-backend.ps1` does automatically:**
- Starts `workout_planner_postgres` on host port **`5433`** (so it never clashes with other Postgres containers on `5432`).
- Sets `SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/workout_planner` (overriding any global OS env var) and `SERVER_PORT=5000`.
- Runs Flyway migrations `V1`–`V7` and seeds the default accounts via `DataInitializer`.

Wait until you see: `Started WorkoutPlannerApplication in ... seconds` on port `5000`.

### Step 2: Start the React + Vite Frontend (Port `5173`)
Open a **second** PowerShell terminal in `workout-planner/`:
```powershell
cd C:\Users\Nachireddy\Downloads\freeloop-source\lms-platform\workout-planner
.\run-frontend.ps1
```
**What `run-frontend.ps1` does automatically:**
- Sets `NODE_USE_SYSTEM_CA=1` (so npm trusts Windows root certificates during `npm install`).
- Sets `REACT_APP_API_URL=http://localhost:5000/api` and starts Vite on **`http://localhost:5173`**.

### Step 3: Run Automated Backend Tests Anytime
```powershell
cd C:\Users\Nachireddy\Downloads\freeloop-source\lms-platform\workout-planner\backend
mvn test
```
Runs both `FrontendAdapterIntegrationTest` and `WorkoutPlannerIntegrationTest` against an isolated H2 PostgreSQL-mode test database.

### Step 4: Inspect PostgreSQL Tables Directly (Optional)
```powershell
docker exec workout_planner_postgres psql -U workout_user -d workout_planner -c "\dt"
```

---

## 6. Project Manager 5-Minute Live Demo Script

Use these pre-seeded credentials:
- **Member Account (Pre-filled):** `alex@example.com` / `Demo@123`
- **Admin Account:** `admin@workoutplanner.local` / `Admin@123`

**Walkthrough Flow (`http://localhost:5173`):**
1. **Login (`POST /api/auth/login`):** Click **Sign in** with `alex@example.com` / `Demo@123`. Point out the footer banner switching to `Connected to Spring Boot API (PostgreSQL)` and the `Home` Command Center KPIs loaded from real session history.
2. **Library (`GET /api/exercises?group=Legs`):** Click **Library** → click **Legs** to demonstrate server-side muscle-group filtering. Click `+ Add to Builder` on an exercise.
3. **Plans (`POST /api/plans/activate`):** Open **Plans** → click **Activate Plan** on any program; show it persists the active enrollment in `workout_plans`.
4. **Builder (`POST /api/workouts/custom`):** Open **Builder** → click **Save to Backend** to save the custom routine into `workouts` + `workout_exercises`.
5. **Active Session & Rest Timer (`PATCH /api/sessions/active/sets/{id}`):** Open **Active** → click **Mark Done** on a set. Point out that (a) the database updates `exercise_sets.is_completed`, and (b) the Recovery Timer (`90s`) starts counting down automatically in both the console and top header pill.
6. **Reminders (`PATCH /api/reminders/{id}`):** Open **Reminders** → toggle a reminder (`On`/`Off`) and show live database persistence.
7. **Progress & Analytics (`GET /api/progress/summary`):** Open **Progress** → highlight the 4-week volume gain KPI, completed sessions, Avg RPE, and Recharts bar chart.
8. **API & Enterprise Readiness (`http://localhost:5000/swagger-ui.html`):** Open Swagger UI in a browser tab to show full OpenAPI 3 documentation, JWT Bearer authorization, and Admin/Nutrition/Goals/Scheduling endpoints ready for future UI screens.

---

## 7. Quick Q&A for Project Manager Discussions

- **Why PostgreSQL + Flyway instead of Hibernate auto-DDL?**
  `spring.jpa.hibernate.ddl-auto=validate` paired with Flyway (`V1`–`V7`) guarantees every schema change is version-controlled, repeatable across dev/staging/prod, and verified at startup.
- **How is user data isolated and secured?**
  Passwords use **BCrypt**, sessions use stateless **JWT Bearer tokens**, `SecurityUtils.currentUserId()` derives identity from the verified token (never from client-supplied user IDs), and `/api/v1/admin/**` requires `ROLE_ADMIN`.
- **Can we deploy frontend and backend separately?**
  Yes. The frontend is a decoupled SPA configured via `REACT_APP_API_URL`, and the backend supports configurable `CORS_ORIGINS`, `DB_*`, `JWT_SECRET`, and `SERVER_PORT` environment variables.
