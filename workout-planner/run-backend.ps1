$ErrorActionPreference = "Stop"

# Ensure Postgres container is running
Set-Location $PSScriptRoot
docker compose up -d postgres

# Override any global SPRING_DATASOURCE_URL from other projects
$env:SPRING_DATASOURCE_URL = "jdbc:postgresql://localhost:5433/workout_planner"
$env:DB_HOST = "localhost"
$env:DB_PORT = "5433"
$env:DB_NAME = "workout_planner"
$env:DB_USER = "workout_user"
$env:DB_PASS = "workout_password"
$env:SERVER_PORT = "5000"

Set-Location "$PSScriptRoot\backend"
mvn spring-boot:run
