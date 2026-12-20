-- V3: Personalized Workout Plans & Scheduling

CREATE TABLE workout_plans (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NULL REFERENCES users(id) ON DELETE CASCADE,
    source_template_id BIGINT NULL REFERENCES workout_plans(id) ON DELETE SET NULL,
    category_id BIGINT NOT NULL REFERENCES workout_categories(id),
    title VARCHAR(140) NOT NULL,
    description TEXT NULL,
    goal_type VARCHAR(30) NOT NULL,
    difficulty_level VARCHAR(20) NOT NULL,
    duration_weeks INT NOT NULL DEFAULT 4,
    days_per_week INT NOT NULL DEFAULT 3,
    is_template BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    cover_image_url VARCHAR(500) NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_workout_plans_user ON workout_plans(user_id);
CREATE INDEX idx_workout_plans_template ON workout_plans(is_template, goal_type, difficulty_level);

CREATE TABLE workout_plan_days (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    plan_id BIGINT NOT NULL REFERENCES workout_plans(id) ON DELETE CASCADE,
    day_number INT NOT NULL,
    title VARCHAR(100) NOT NULL,
    focus_area VARCHAR(100) NULL,
    is_rest_day BOOLEAN NOT NULL DEFAULT FALSE,
    estimated_minutes INT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_plan_day_number UNIQUE (plan_id, day_number)
);

CREATE TABLE workout_plan_exercises (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    plan_day_id BIGINT NOT NULL REFERENCES workout_plan_days(id) ON DELETE CASCADE,
    exercise_id BIGINT NOT NULL REFERENCES exercises(id),
    order_index INT NOT NULL,
    target_sets INT NOT NULL DEFAULT 3,
    target_reps VARCHAR(20) NULL,
    target_duration_sec INT NULL,
    rest_seconds INT NOT NULL DEFAULT 60,
    notes VARCHAR(300) NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_plan_exercises_day ON workout_plan_exercises(plan_day_id, order_index);

CREATE TABLE scheduled_workouts (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    workout_id BIGINT NULL REFERENCES workouts(id) ON DELETE SET NULL,
    plan_day_id BIGINT NULL REFERENCES workout_plan_days(id) ON DELETE SET NULL,
    title VARCHAR(120) NOT NULL,
    scheduled_date DATE NOT NULL,
    scheduled_time TIME NULL,
    recurrence_type VARCHAR(20) NOT NULL DEFAULT 'NONE',
    recurrence_days VARCHAR(30) NULL,
    recurrence_group_id UUID NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    notes VARCHAR(300) NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_scheduled_user_date ON scheduled_workouts(user_id, scheduled_date);
CREATE INDEX idx_scheduled_recurrence_group ON scheduled_workouts(recurrence_group_id);
