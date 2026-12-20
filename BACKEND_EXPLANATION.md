# Workout Planner — Backend Complete Explanation

---

## 1. TOOLS YOU INSTALLED — WHAT THEY DO

### Java 21
- Java is the programming language the entire backend is written in.
- Version 21 is the latest LTS (Long Term Support) release.
- Every `.java` file in this project is Java code.
- The backend cannot run without Java installed.

### Maven
- Maven is a build tool for Java projects.
- It does 3 things:
  1. Downloads all libraries (dependencies) the project needs — like Spring Boot, JWT, PostgreSQL driver etc.
  2. Compiles your Java code into runnable bytecode.
  3. Packages everything into a single runnable `.jar` file.
- All dependencies are listed in `backend/pom.xml`.
- Command to build: `mvn clean package`
- Command to run: `mvn spring-boot:run`

### Docker
- Docker runs software in isolated containers — like a lightweight virtual machine.
- In this project, Docker is used ONLY to run PostgreSQL (the database).
- Instead of installing PostgreSQL directly on your computer, Docker pulls the official PostgreSQL image and runs it.
- The file `docker-compose.yml` defines this container.
- Command to start: `docker compose up -d`
- PostgreSQL runs on port 5433 inside Docker (mapped from internal 5432).

### How they connect
```
You run Docker       →  PostgreSQL database starts on port 5433
You run Maven        →  Spring Boot backend starts on port 5000
Backend connects to  →  PostgreSQL on port 5433
Frontend connects to →  Backend on port 5000
```

---

## 2. WHAT IS SPRING BOOT

Spring Boot is a Java framework that makes it easy to build REST APIs.
It handles:
- Starting an embedded web server (no need to install Tomcat separately)
- Routing HTTP requests to the right Java method
- Connecting to the database
- Security (authentication, authorization)
- Validation of incoming data

The main entry point is:
`WorkoutPlannerApplication.java` — just 5 lines, calls `SpringApplication.run()`

---

## 3. PROJECT STRUCTURE — BACKEND ONLY

```
backend/src/main/java/com/workoutplanner/
│
├── WorkoutPlannerApplication.java     ← Starts the app
│
├── config/                            ← App-wide configuration
│   ├── SecurityConfig.java            ← JWT security rules
│   ├── DataInitializer.java           ← Seeds demo data on startup
│   ├── AsyncSchedulerConfig.java      ← Enables background jobs
│   ├── JpaAuditingConfig.java         ← Auto-fills createdAt/updatedAt
│   └── OpenApiConfig.java             ← Swagger UI setup
│
├── security/                          ← JWT authentication
│   ├── JwtService.java                ← Creates and validates JWT tokens
│   ├── JwtAuthenticationFilter.java   ← Checks token on every request
│   ├── UserPrincipal.java             ← Logged-in user object
│   ├── CustomUserDetailsService.java  ← Loads user from DB by email/id
│   └── SecurityUtils.java            ← Helper to get current user ID
│
├── common/                            ← Shared code used everywhere
│   ├── entity/BaseEntity.java         ← createdAt, updatedAt fields
│   ├── dto/MessageResponse.java       ← Simple { message: "..." } response
│   ├── dto/PageResponse.java          ← Paginated list response
│   ├── enums/                         ← UserRole, UserStatus, FitnessLevel, GoalType
│   └── exception/                     ← Error handling
│       ├── GlobalExceptionHandler.java
│       ├── ApiException.java
│       ├── BadRequestException.java
│       ├── ConflictException.java
│       ├── ResourceNotFoundException.java
│       └── UnauthorizedException.java
│
├── auth/                              ← Login, register, password reset
├── user/                              ← Profile, body metrics
├── exercise/                          ← Exercise library, categories
├── plan/                              ← Workout plans (templates + user plans)
├── workout/                           ← Custom workouts
├── tracking/                          ← Live session tracking, personal records
├── schedule/                          ← Workout scheduling (calendar)
├── goal/                              ← Fitness goals
├── nutrition/                         ← Meals, water intake
├── notification/                      ← In-app notifications, reminders
├── dashboard/                         ← Stats aggregation
├── admin/                             ← Admin panel
└── adapter/                           ← Bridge between frontend API and backend
```

---

## 4. HOW EVERY MODULE IS STRUCTURED

Every single module follows the exact same 4-layer pattern:

```
controller/   ← Receives HTTP request, calls service, returns response
service/      ← Business logic lives here
repository/   ← Talks to the database (Spring Data JPA)
entity/       ← Represents a database table
dto/          ← Data Transfer Objects (what goes in/out of the API)
```

Example flow for "Get my profile":
```
HTTP GET /api/v1/profile
  → ProfileController.getProfile()
    → ProfileService.getProfile(userId)
      → UserRepository.findById(userId)        ← hits DB
      → UserProfileRepository.findByUserId()   ← hits DB
      → returns ProfileResponse (DTO)
  → JSON sent back to client
```

---

## 5. DATABASE — POSTGRESQL + FLYWAY

### PostgreSQL
- Relational database (like MySQL but more powerful).
- Stores all data: users, exercises, sessions, goals, meals, etc.
- Runs inside Docker on port 5433.
- Credentials: user=`workout_user`, password=`workout_password`, db=`workout_planner`

### Flyway
- Flyway is a database migration tool.
- Instead of manually creating tables, you write SQL files (V1, V2, V3...).
- On startup, Flyway runs any new migration files automatically.
- Migration files are in: `backend/src/main/resources/db/migration/`
- Files named: V1__init.sql, V2__..., up to V7

### JPA / Hibernate
- JPA (Java Persistence API) is how Java talks to the database.
- You write Java classes (entities), JPA maps them to database tables.
- Hibernate is the JPA implementation used here.
- Example: `User.java` entity → maps to `users` table in PostgreSQL.

### BaseEntity
- Every entity extends `BaseEntity`.
- BaseEntity automatically adds `created_at` and `updated_at` columns.
- These are filled automatically by Spring Data Auditing — you never set them manually.

---

## 6. SECURITY — HOW JWT WORKS IN THIS PROJECT

### What is JWT
JWT = JSON Web Token. It is a string that proves who you are.
Format: `header.payload.signature` (three parts separated by dots)

### Flow
```
1. User sends POST /api/v1/auth/login with email + password
2. AuthService verifies credentials
3. JwtService generates an ACCESS TOKEN (valid 15 minutes)
4. A REFRESH TOKEN (random string, valid 7 days) is also generated
5. Both tokens are returned to the client

6. Client sends every future request with:
   Header: Authorization: Bearer <access_token>

7. JwtAuthenticationFilter intercepts every request:
   - Reads the token from the Authorization header
   - Calls JwtService.isTokenValid() to verify signature + expiry
   - Extracts userId from token
   - Loads user from DB via CustomUserDetailsService
   - Sets authentication in Spring Security context

8. When access token expires (15 min):
   - Client sends POST /api/v1/auth/refresh with refresh token
   - Server issues a new access token
   - Old refresh token is revoked (rotation)
```

### Refresh Token Security
- Refresh tokens are NOT stored as plain text in the database.
- They are hashed with SHA-256 before storing.
- So even if the database is leaked, tokens cannot be used.

### Role-Based Access
- Two roles: `USER` and `ADMIN`
- `@PreAuthorize("hasRole('ADMIN')")` on AdminController — only admins can access it
- `SecurityUtils.currentUserId()` — gets the logged-in user's ID from the security context anywhere in the code

---

## 7. ALL MODULES EXPLAINED

---

### AUTH MODULE
**Files:** `auth/controller/AuthController.java`, `auth/service/AuthService.java`
**Endpoints:**
- `POST /api/v1/auth/register` — Create new account
- `POST /api/v1/auth/login` — Login, get JWT
- `POST /api/v1/auth/refresh` — Get new access token using refresh token
- `POST /api/v1/auth/logout` — Revoke refresh token
- `POST /api/v1/auth/forgot-password` — Generate reset token (emails it if mail enabled)
- `POST /api/v1/auth/reset-password` — Set new password using reset token

**Key logic:**
- Passwords stored as BCrypt hash (one-way, cannot be reversed)
- Password reset tokens expire in 30 minutes, single-use only
- On reset, all refresh tokens for that user are revoked (forces re-login everywhere)

---

### USER / PROFILE MODULE
**Files:** `user/controller/ProfileController.java`, `user/service/ProfileService.java`
**Endpoints:**
- `GET /api/v1/profile` — Get my profile
- `PUT /api/v1/profile` — Update profile
- `POST /api/v1/profile/metrics` — Log body weight, body fat, waist
- `GET /api/v1/profile/metrics` — Get body metric history

**Key logic:**
- BMI is calculated automatically from height and weight on every profile fetch
- When weight is updated, a `BodyWeightUpdatedEvent` is published
- GoalService listens to this event and auto-updates weight-related goals

---

### EXERCISE MODULE
**Files:** `exercise/controller/ExerciseController.java`, `exercise/service/ExerciseService.java`
**Endpoints:**
- `GET /api/v1/exercises` — Search exercises (filter by category, muscle, equipment, difficulty, keyword)
- `GET /api/v1/exercises/{id}` — Get single exercise detail
- `GET /api/v1/categories` — List all active categories

**Key logic:**
- Uses JPA Specification for dynamic filtering — builds SQL WHERE clause based on which filters are provided
- Each exercise has: name, slug, description, instructions, primaryMuscle, equipment, difficultyLevel, trackingType, imageUrl, videoUrl, caloriesPerMin

---

### PLAN MODULE
**Files:** `plan/controller/PlanController.java`, `plan/service/PlanService.java`
**Endpoints:**
- `GET /api/v1/plans/templates` — Browse curated plans
- `GET /api/v1/plans/recommend` — Get plans recommended for your profile
- `POST /api/v1/plans/templates/{id}/enroll` — Enroll in a plan (creates your personal copy)
- `GET /api/v1/plans/my` — My enrolled plans
- `GET /api/v1/plans/{id}` — Plan detail with all days and exercises

**Key logic:**
- Two types of plans: TEMPLATE (created by admin) and USER PLAN (personal copy)
- When you enroll, the entire plan structure is deep-copied to your account
- Auto-scheduling: when enrolling, can automatically create ScheduledWorkout entries for the next 4 weeks
- Recommendation engine scores plans: +50 if goal matches, +30 if difficulty matches, +20 if days/week matches

---

### WORKOUT MODULE (Custom Workouts)
**Files:** `workout/controller/WorkoutController.java`, `workout/service/WorkoutService.java`
**Endpoints:**
- `GET /api/v1/workouts` — My custom workouts
- `POST /api/v1/workouts` — Create custom workout
- `PUT /api/v1/workouts/{id}` — Update custom workout
- `DELETE /api/v1/workouts/{id}` — Delete (soft delete, sets archived=true)

**Key logic:**
- Soft delete: workouts are never actually deleted from DB, just marked `archived=true`
- Each workout has a list of exercises with sets, reps, rest time, target weight

---

### TRACKING MODULE (Live Sessions)
**Files:** `tracking/controller/SessionController.java`, `tracking/service/SessionService.java`
**Endpoints:**
- `POST /api/v1/sessions` — Start a workout session
- `POST /api/v1/sessions/{id}/exercises` — Add exercise to session
- `POST /api/v1/sessions/{id}/exercises/{exId}/sets` — Log a set
- `PATCH /api/v1/sessions/{id}/exercises/{exId}/sets/{setId}` — Update a set
- `DELETE /api/v1/sessions/{id}/exercises/{exId}/sets/{setId}` — Remove a set
- `POST /api/v1/sessions/{id}/complete` — Complete session
- `GET /api/v1/sessions` — Session history (paginated)
- `GET /api/v1/sessions/{id}` — Session detail
- `GET /api/v1/sessions/personal-records` — All personal records

**Key logic:**
- On session complete:
  - Total volume = sum of (weight × reps) for all completed sets
  - Calories = estimated from caloriesPerMin × time, fallback = duration_minutes × 6
  - 1RM estimated using Epley formula: weight × (1 + reps/30)
  - Personal records updated if new best weight/reps/duration achieved
  - PR broken → fires `CreateNotificationEvent` → NotificationService saves in-app notification
  - Session goals (unit=SESSIONS) auto-incremented
  - Exercise-specific strength goals auto-updated

---

### SCHEDULE MODULE
**Files:** `schedule/controller/ScheduleController.java`, `schedule/service/ScheduleService.java`
**Endpoints:**
- `GET /api/v1/schedule` — Get schedule for a date range
- `POST /api/v1/schedule` — Create scheduled workout (one-off, daily, or weekly recurring)
- `PATCH /api/v1/schedule/{id}/status` — Mark as completed/skipped/missed
- `DELETE /api/v1/schedule/{id}` — Delete (can delete entire recurring series)

**Key logic:**
- Recurrence types: NONE, DAILY, WEEKLY
- Weekly recurrence lets you pick specific days (Mon, Wed, Fri etc.)
- Recurring entries share a `recurrenceGroupId` (UUID) so you can delete the whole series at once

---

### GOAL MODULE
**Files:** `goal/controller/GoalController.java`, `goal/service/GoalService.java`
**Endpoints:**
- `GET /api/v1/goals` — My goals
- `POST /api/v1/goals` — Create goal
- `PUT /api/v1/goals/{id}` — Update goal
- `PATCH /api/v1/goals/{id}/progress` — Update current value
- `DELETE /api/v1/goals/{id}` — Delete goal

**Key logic:**
- Goal achievement is auto-detected: if currentValue >= targetValue (or <= for weight loss), status → ACHIEVED
- Supports both increasing goals (muscle gain: current goes up) and decreasing goals (weight loss: current goes down)
- Progress % calculated as: (achievedDelta / totalDelta) × 100
- Listens to `BodyWeightUpdatedEvent` — auto-updates weight-related goals when user logs new weight

---

### NUTRITION MODULE
**Files:** `nutrition/controller/NutritionController.java`, `nutrition/service/NutritionService.java`
**Endpoints:**
- `GET /api/v1/nutrition/targets` — Get daily macro targets
- `PUT /api/v1/nutrition/targets` — Update targets
- `GET /api/v1/nutrition/daily` — Today's meals + water + totals vs targets
- `POST /api/v1/nutrition/meals` — Log a meal
- `PUT /api/v1/nutrition/meals/{id}` — Update meal
- `DELETE /api/v1/nutrition/meals/{id}` — Delete meal
- `POST /api/v1/nutrition/water` — Log water intake
- `DELETE /api/v1/nutrition/water/{id}` — Delete water log

**Key logic:**
- Daily summary calculates: total calories, protein, carbs, fats, water consumed vs targets
- Remaining calories and water are calculated and returned
- NutritionTarget is auto-created with defaults if user has none

---

### NOTIFICATION MODULE
**Files:** `notification/controller/NotificationController.java`, `notification/service/NotificationService.java`, `notification/service/ReminderSchedulerJob.java`
**Endpoints:**
- `GET /api/v1/notifications` — Get notifications (paginated)
- `GET /api/v1/notifications/unread-count` — Unread count badge
- `PATCH /api/v1/notifications/{id}/read` — Mark one as read
- `POST /api/v1/notifications/read-all` — Mark all as read
- `GET /api/v1/reminders` — My reminders
- `POST /api/v1/reminders` — Create reminder
- `PUT /api/v1/reminders/{id}` — Update reminder
- `DELETE /api/v1/reminders/{id}` — Delete reminder

**Key logic:**
- Notifications are created via Spring Events (not direct calls):
  - When a PR is broken → `CreateNotificationEvent` fired in SessionService
  - When a goal is achieved → `CreateNotificationEvent` fired
  - NotificationService has `@EventListener` that catches these and saves to DB
- `ReminderSchedulerJob` runs every 60 seconds:
  - Finds enabled reminders that haven't been triggered yet
  - Checks if current time >= (session start time - remind before minutes)
  - If yes: creates in-app notification, optionally sends email

---

### DASHBOARD MODULE
**Files:** `dashboard/controller/DashboardController.java`, `dashboard/service/DashboardService.java`
**Endpoints:**
- `GET /api/v1/dashboard/summary` — Full dashboard data
- `GET /api/v1/dashboard/analytics?days=30` — Analytics for N days

**Key logic:**
- Summary includes: total sessions, this week's sessions, streak, weekly minutes/calories/volume, active goals count, unread notifications, today's schedule, today's nutrition, active goals list
- Streak calculation: counts consecutive days backwards from today that have at least one completed session
- Analytics: builds a daily activity series (sessions, minutes, calories, volume per day) + weight history + top 10 personal records
- Timezone-aware: uses user's timezone from profile for all date calculations

---

### ADMIN MODULE
**Files:** `admin/controller/AdminController.java`, `admin/service/AdminService.java`
**Endpoints (all require ADMIN role):**
- `GET /api/v1/admin/stats` — Platform-wide stats
- `GET /api/v1/admin/users` — Search/paginate users
- `PATCH /api/v1/admin/users/{id}/status` — Activate or suspend user
- `PATCH /api/v1/admin/users/{id}/role` — Change user role
- `POST/PUT/DELETE /api/v1/admin/categories` — Manage categories
- `POST/PUT/DELETE /api/v1/admin/exercises` — Manage exercises
- `POST/PUT/DELETE /api/v1/admin/plans` — Manage plan templates
- `GET/POST/PUT/DELETE /api/v1/admin/contents` — Manage app content
- `GET /api/v1/admin/audit-logs` — View audit trail

**Key logic:**
- Every admin action is recorded in `audit_logs` table: who did it, what action, on which entity, with details JSON
- Slug auto-generation: converts name to lowercase-hyphenated slug (e.g. "Bench Press" → "bench-press")

---

### ADAPTER MODULE (Frontend Bridge)
**Files:** `adapter/controller/FrontendAdapterController.java`, `adapter/service/FrontendAdapterService.java`

This is a special module. The frontend uses simplified API paths like `/api/goals` but the real backend uses `/api/v1/goals`. The adapter bridges this gap.

- Maps `/api/auth/login` → calls `AuthService.login()`
- Maps `/api/exercises` → calls `ExerciseRepository` with group filter
- Maps `/api/sessions/active/sets` → manages live session sets
- Maps `/api/diet/summary` → calls `NutritionService.getDailyNutrition()`
- Maps `/api/progress/summary` → calculates 4-week volume trend
- Also handles data shape differences (frontend expects `{ token, label, current }` format, backend uses different field names)

---

## 8. CROSS-CUTTING CONCERNS

### BaseEntity
Every entity (User, Exercise, WorkoutSession etc.) extends BaseEntity which adds:
- `created_at` — automatically set when record is first saved
- `updated_at` — automatically updated every time record is saved
You never set these manually. Spring Data Auditing handles it.

### GlobalExceptionHandler
One central place that handles all errors:
- `ResourceNotFoundException` → HTTP 404
- `BadRequestException` → HTTP 400
- `ConflictException` → HTTP 409
- `UnauthorizedException` → HTTP 401
- `MethodArgumentNotValidException` → HTTP 400 with field-level errors
- Any other exception → HTTP 500
Returns RFC 7807 ProblemDetail format (standard error JSON).

### Validation
Every request DTO uses Jakarta Validation annotations:
- `@NotBlank` — field cannot be empty
- `@Email` — must be valid email format
- `@Size(min=8, max=100)` — length constraints
- `@NotNull` — field must be present
If validation fails, GlobalExceptionHandler returns 400 with a map of field → error message.

### PageResponse
Paginated endpoints return a standard wrapper:
```json
{
  "content": [...],
  "page": 0,
  "size": 20,
  "totalElements": 150,
  "totalPages": 8,
  "last": false
}
```

---

## 9. APPLICATION CONFIGURATION (application.yml)

```
Server port:        5000
Database:           PostgreSQL on localhost:5433
DB name:            workout_planner
DB user:            workout_user
DB password:        workout_password
JWT access expiry:  15 minutes (900000 ms)
JWT refresh expiry: 7 days (604800000 ms)
JWT secret:         Base64-encoded key (change in production!)
CORS origins:       localhost:3000, localhost:5173, localhost:4173
Mail:               Disabled by default (dev mode returns token in response)
Flyway:             Enabled, runs migrations from classpath:db/migration
Swagger UI:         http://localhost:5000/swagger-ui.html
```

All values can be overridden with environment variables:
- `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASS`
- `JWT_SECRET`, `JWT_ACCESS_EXP_MS`, `JWT_REFRESH_EXP_MS`
- `CORS_ORIGINS`
- `APP_MAIL_ENABLED`, `MAIL_HOST`, `MAIL_PORT`

---

## 10. SEEDED DEMO DATA (DataInitializer.java)

On every startup, if these accounts don't exist, they are created automatically:

| Account       | Email                          | Password   | Role  |
|---------------|-------------------------------|------------|-------|
| Platform Admin| admin@workoutplanner.local     | Admin@123  | ADMIN |
| Demo Athlete  | demo@workoutplanner.local      | Demo@123   | USER  |
| Alex Mercer   | alex@example.com               | Demo@123   | USER  |

For demo and alex users, the following is also seeded:
- 3 fitness goals (volume, sessions, protein)
- 3 workout reminders
- Nutrition target + today's meal log
- 6 scheduled workouts (3 past completed, 1 today, 2 upcoming)
- 16 completed workout sessions across 4 weeks (for progress chart)
- 1 active IN_PROGRESS session with 4 exercises (for live tracker demo)

---

## 11. HOW TO RUN THE BACKEND

Step 1 — Start the database:
```
cd workout-planner
docker compose up -d
```
This starts PostgreSQL on port 5433.

Step 2 — Start the backend:
```
cd backend
mvn spring-boot:run
```
OR use the provided script:
```
.\run-backend.ps1
```

Step 3 — Verify it's running:
- API: http://localhost:5000/actuator/health → should return {"status":"UP"}
- Swagger: http://localhost:5000/swagger-ui.html → interactive API docs

---

## 12. LIBRARIES USED (pom.xml)

| Library | Purpose |
|---|---|
| spring-boot-starter-web | REST API, embedded Tomcat server |
| spring-boot-starter-data-jpa | Database access via JPA/Hibernate |
| spring-boot-starter-security | Authentication and authorization |
| spring-boot-starter-validation | Request validation (@NotBlank etc.) |
| spring-boot-starter-mail | Email sending for password reset |
| spring-boot-starter-actuator | Health check endpoint |
| postgresql | PostgreSQL JDBC driver |
| flyway-core | Database migration |
| jjwt-api/impl/jackson | JWT token creation and parsing |
| springdoc-openapi | Swagger UI auto-generation |
| lombok | Reduces boilerplate (@Getter, @Builder etc.) |
| h2 | In-memory DB used only for tests |

---

## 13. SUMMARY — ONE PARAGRAPH

The Workout Planner backend is a Spring Boot 3.4 REST API written in Java 21. It uses PostgreSQL (running in Docker) as its database, with Flyway managing the schema through versioned SQL migration files. The project is organized into 13 domain modules — auth, user, exercise, plan, workout, tracking, schedule, goal, nutrition, notification, dashboard, admin, and adapter — each following a strict controller → service → repository → entity layered architecture. Security is handled with stateless JWT authentication: access tokens last 15 minutes, refresh tokens last 7 days and are stored as SHA-256 hashes. Every entity automatically gets createdAt and updatedAt timestamps via Spring Data Auditing. Errors are handled centrally by GlobalExceptionHandler which returns standardized JSON error responses. The adapter module acts as a translation layer between the simplified API paths the frontend uses and the full versioned backend API. Background jobs run every 60 seconds to dispatch workout reminders. The entire app is configured through application.yml with environment variable overrides for production deployment.

