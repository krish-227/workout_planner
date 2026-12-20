-- V2: Workout Categories, Exercise Library, Custom Workouts

CREATE TABLE workout_categories (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(80) NOT NULL UNIQUE,
    slug VARCHAR(80) NOT NULL UNIQUE,
    description TEXT NULL,
    icon_name VARCHAR(60) NULL,
    color_hex VARCHAR(7) NULL,
    display_order INT NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE exercises (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    category_id BIGINT NOT NULL REFERENCES workout_categories(id),
    name VARCHAR(120) NOT NULL UNIQUE,
    slug VARCHAR(120) NOT NULL UNIQUE,
    description TEXT NOT NULL,
    instructions TEXT NOT NULL,
    primary_muscle VARCHAR(40) NOT NULL,
    secondary_muscles VARCHAR(255) NULL,
    equipment VARCHAR(40) NOT NULL,
    difficulty_level VARCHAR(20) NOT NULL,
    tracking_type VARCHAR(25) NOT NULL DEFAULT 'WEIGHT_REPS',
    image_url VARCHAR(500) NULL,
    video_url VARCHAR(500) NULL,
    calories_per_min NUMERIC(4,2) NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by BIGINT NULL REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_exercises_category ON exercises(category_id);
CREATE INDEX idx_exercises_muscle ON exercises(primary_muscle);
CREATE INDEX idx_exercises_difficulty ON exercises(difficulty_level);

CREATE TABLE workouts (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category_id BIGINT NOT NULL REFERENCES workout_categories(id),
    name VARCHAR(120) NOT NULL,
    description TEXT NULL,
    estimated_minutes INT NULL,
    difficulty_level VARCHAR(20) NOT NULL DEFAULT 'INTERMEDIATE',
    is_archived BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_workouts_user ON workouts(user_id);

CREATE TABLE workout_exercises (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    workout_id BIGINT NOT NULL REFERENCES workouts(id) ON DELETE CASCADE,
    exercise_id BIGINT NOT NULL REFERENCES exercises(id),
    order_index INT NOT NULL,
    target_sets INT NOT NULL DEFAULT 3,
    target_reps INT NULL,
    target_weight_kg NUMERIC(6,2) NULL,
    target_duration_sec INT NULL,
    rest_seconds INT NOT NULL DEFAULT 60,
    notes VARCHAR(300) NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_workout_exercises_workout ON workout_exercises(workout_id, order_index);
