-- V4: Workout Tracking, Personal Records, and Fitness Goals

CREATE TABLE workout_sessions (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    workout_id BIGINT NULL REFERENCES workouts(id) ON DELETE SET NULL,
    plan_day_id BIGINT NULL REFERENCES workout_plan_days(id) ON DELETE SET NULL,
    scheduled_workout_id BIGINT NULL UNIQUE REFERENCES scheduled_workouts(id) ON DELETE SET NULL,
    title VARCHAR(120) NOT NULL,
    started_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    completed_at TIMESTAMP WITH TIME ZONE NULL,
    duration_seconds INT NULL,
    total_volume_kg NUMERIC(10,2) NOT NULL DEFAULT 0,
    calories_burned INT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    feeling_rating INT NULL,
    notes TEXT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_sessions_user_started ON workout_sessions(user_id, started_at DESC);

CREATE TABLE session_exercises (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    session_id BIGINT NOT NULL REFERENCES workout_sessions(id) ON DELETE CASCADE,
    exercise_id BIGINT NOT NULL REFERENCES exercises(id),
    order_index INT NOT NULL,
    notes VARCHAR(300) NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_session_exercises_session ON session_exercises(session_id, order_index);

CREATE TABLE exercise_sets (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    session_exercise_id BIGINT NOT NULL REFERENCES session_exercises(id) ON DELETE CASCADE,
    set_number INT NOT NULL,
    reps_completed INT NULL,
    weight_kg NUMERIC(6,2) NULL,
    duration_seconds INT NULL,
    distance_meters NUMERIC(8,2) NULL,
    rest_seconds_taken INT NULL,
    is_warmup BOOLEAN NOT NULL DEFAULT FALSE,
    is_completed BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_exercise_sets_se ON exercise_sets(session_exercise_id, set_number);

CREATE TABLE personal_records (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    exercise_id BIGINT NOT NULL REFERENCES exercises(id),
    max_weight_kg NUMERIC(6,2) NULL,
    estimated_1rm_kg NUMERIC(6,2) NULL,
    max_reps INT NULL,
    best_duration_sec INT NULL,
    achieved_session_id BIGINT NULL REFERENCES workout_sessions(id) ON DELETE SET NULL,
    achieved_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_personal_record_user_exercise UNIQUE (user_id, exercise_id)
);

CREATE TABLE fitness_goals (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    goal_type VARCHAR(30) NOT NULL,
    title VARCHAR(140) NOT NULL,
    target_exercise_id BIGINT NULL REFERENCES exercises(id) ON DELETE SET NULL,
    start_value NUMERIC(8,2) NOT NULL,
    current_value NUMERIC(8,2) NOT NULL,
    target_value NUMERIC(8,2) NOT NULL,
    unit VARCHAR(20) NOT NULL,
    start_date DATE NOT NULL,
    target_date DATE NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    achieved_at TIMESTAMP WITH TIME ZONE NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_goals_user_status ON fitness_goals(user_id, status);
