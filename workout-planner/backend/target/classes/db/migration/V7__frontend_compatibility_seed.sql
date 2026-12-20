-- V7: Frontend Compatibility Extensions & Seed Data

ALTER TABLE workout_reminders ADD COLUMN IF NOT EXISTS title VARCHAR(140) NULL;
ALTER TABLE workout_reminders ADD COLUMN IF NOT EXISTS reminder_time VARCHAR(20) NULL;

ALTER TABLE workout_plans
    ADD COLUMN IF NOT EXISTS code VARCHAR(40) NULL;

-- Additional exercises from frontend catalog & active session
INSERT INTO exercises (category_id, name, slug, description, instructions, primary_muscle, secondary_muscles, equipment, difficulty_level, tracking_type, calories_per_min, is_active)
SELECT (SELECT id FROM workout_categories WHERE slug='strength-training'),
       'Incline Dumbbell Press', 'incline-dumbbell-press',
       'Upper chest and anterior deltoid dumbbell press on an inclined bench.',
       '1. Set bench to 30-45 degrees.
2. Lower dumbbells with controlled elbows.
3. Press upward until arms are extended.',
       'CHEST', 'SHOULDERS,ARMS', 'DUMBBELL', 'BEGINNER', 'WEIGHT_REPS', 6.20, TRUE
WHERE NOT EXISTS (SELECT 1 FROM exercises WHERE slug='incline-dumbbell-press');

INSERT INTO exercises (category_id, name, slug, description, instructions, primary_muscle, secondary_muscles, equipment, difficulty_level, tracking_type, calories_per_min, is_active)
SELECT (SELECT id FROM workout_categories WHERE slug='strength-training'),
       'Weighted Pull-Ups', 'weighted-pull-ups',
       'Advanced vertical pull building back width and arm strength.',
       '1. Hang from bar with shoulder-width pronated grip.
2. Pull chest toward bar.
3. Lower under full control.',
       'BACK', 'ARMS,CORE', 'NONE', 'ADVANCED', 'WEIGHT_REPS', 7.50, TRUE
WHERE NOT EXISTS (SELECT 1 FROM exercises WHERE slug='weighted-pull-ups');

INSERT INTO exercises (category_id, name, slug, description, instructions, primary_muscle, secondary_muscles, equipment, difficulty_level, tracking_type, calories_per_min, is_active)
SELECT (SELECT id FROM workout_categories WHERE slug='strength-training'),
       'Romanian Deadlift', 'romanian-deadlift',
       'Hip-hinge posterior chain lift targeting hamstrings and glutes.',
       '1. Hold barbell at hip height with soft knees.
2. Hinge hips back while keeping spine neutral.
3. Drive hips forward to stand tall.',
       'LEGS', 'POSTERIOR,BACK', 'BARBELL', 'INTERMEDIATE', 'WEIGHT_REPS', 7.80, TRUE
WHERE NOT EXISTS (SELECT 1 FROM exercises WHERE slug='romanian-deadlift');

INSERT INTO exercises (category_id, name, slug, description, instructions, primary_muscle, secondary_muscles, equipment, difficulty_level, tracking_type, calories_per_min, is_active)
SELECT (SELECT id FROM workout_categories WHERE slug='strength-training'),
       'Cable Lateral Raise', 'cable-lateral-raise',
       'Constant-tension isolation movement for medial deltoids.',
       '1. Stand sideways to low cable pulley.
2. Raise arm out to shoulder height with slight elbow bend.
3. Lower slowly.',
       'SHOULDERS', 'ARMS', 'CABLE', 'BEGINNER', 'WEIGHT_REPS', 4.50, TRUE
WHERE NOT EXISTS (SELECT 1 FROM exercises WHERE slug='cable-lateral-raise');

INSERT INTO exercises (category_id, name, slug, description, instructions, primary_muscle, secondary_muscles, equipment, difficulty_level, tracking_type, calories_per_min, is_active)
SELECT (SELECT id FROM workout_categories WHERE slug='strength-training'),
       'Hanging Leg Raise', 'hanging-leg-raise',
       'Core flexion movement targeting lower abdominals and hip flexors.',
       '1. Hang from pull-up bar with braced core.
2. Raise legs toward parallel or bar without swinging.
3. Lower smoothly.',
       'CORE', 'FULL_BODY', 'NONE', 'INTERMEDIATE', 'BODYWEIGHT_REPS', 5.50, TRUE
WHERE NOT EXISTS (SELECT 1 FROM exercises WHERE slug='hanging-leg-raise');

INSERT INTO exercises (category_id, name, slug, description, instructions, primary_muscle, secondary_muscles, equipment, difficulty_level, tracking_type, calories_per_min, is_active)
SELECT (SELECT id FROM workout_categories WHERE slug='strength-training'),
       'Barbell Bench Press', 'barbell-bench-press',
       'Primary horizontal barbell press for chest, shoulders, and triceps strength.',
       '1. Lie flat on bench and unrack barbell over mid-chest.
2. Lower bar to chest with tucked elbows.
3. Press bar up powerfully.',
       'CHEST', 'SHOULDERS,ARMS', 'BARBELL', 'INTERMEDIATE', 'WEIGHT_REPS', 6.80, TRUE
WHERE NOT EXISTS (SELECT 1 FROM exercises WHERE slug='barbell-bench-press');

INSERT INTO exercises (category_id, name, slug, description, instructions, primary_muscle, secondary_muscles, equipment, difficulty_level, tracking_type, calories_per_min, is_active)
SELECT (SELECT id FROM workout_categories WHERE slug='strength-training'),
       'Chest-Supported Row', 'chest-supported-row',
       'Machine horizontal row isolating upper back without lower-back fatigue.',
       '1. Brace chest against pad.
2. Pull handles toward ribs squeezing shoulder blades.
3. Extend arms slowly.',
       'BACK', 'ARMS', 'MACHINE', 'BEGINNER', 'WEIGHT_REPS', 5.80, TRUE
WHERE NOT EXISTS (SELECT 1 FROM exercises WHERE slug='chest-supported-row');

INSERT INTO exercises (category_id, name, slug, description, instructions, primary_muscle, secondary_muscles, equipment, difficulty_level, tracking_type, calories_per_min, is_active)
SELECT (SELECT id FROM workout_categories WHERE slug='strength-training'),
       'Tricep Rope Pushdown', 'tricep-rope-pushdown',
       'Cable triceps isolation movement emphasizing lateral head lockout.',
       '1. Grip rope attachment with elbows pinned at sides.
2. Extend elbows downward and spread rope at bottom.
3. Return with control.',
       'ARMS', 'SHOULDERS', 'CABLE', 'BEGINNER', 'WEIGHT_REPS', 4.20, TRUE
WHERE NOT EXISTS (SELECT 1 FROM exercises WHERE slug='tricep-rope-pushdown');

-- Curated plans matching frontend Plans view
INSERT INTO workout_plans (user_id, category_id, code, title, description, goal_type, difficulty_level, duration_weeks, days_per_week, is_template, is_active)
SELECT NULL, (SELECT id FROM workout_categories WHERE slug='strength-training'),
       'ppl', 'Push / Pull / Legs Hypertrophy', 'Muscle Growth · Load profile: High', 'MUSCLE_GAIN', 'ADVANCED', 8, 6, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM workout_plans WHERE code='ppl');

INSERT INTO workout_plans (user_id, category_id, code, title, description, goal_type, difficulty_level, duration_weeks, days_per_week, is_template, is_active)
SELECT NULL, (SELECT id FROM workout_categories WHERE slug='strength-training'),
       'ul', 'Upper / Lower Strength Block', 'Compound Power · Load profile: Moderate-High', 'STRENGTH', 'INTERMEDIATE', 6, 4, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM workout_plans WHERE code='ul');

INSERT INTO workout_plans (user_id, category_id, code, title, description, goal_type, difficulty_level, duration_weeks, days_per_week, is_template, is_active)
SELECT NULL, (SELECT id FROM workout_categories WHERE slug='cardio'),
       'met', 'Athletic Conditioning & Core', 'Work Capacity · Load profile: Moderate', 'ENDURANCE', 'BEGINNER', 4, 3, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM workout_plans WHERE code='met');
