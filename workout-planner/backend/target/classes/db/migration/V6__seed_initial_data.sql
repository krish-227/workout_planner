-- V6: Seed Initial Categories, Exercises, Curated Plans, Content, and Default Admin

-- 1. Workout Categories (Feature 6)
INSERT INTO workout_categories (name, slug, description, icon_name, color_hex, display_order, is_active) VALUES
('Strength Training', 'strength-training', 'Build muscular strength, power, and lean muscle mass with resistance exercises.', 'Dumbbell', '#EF4444', 1, TRUE),
('Cardio', 'cardio', 'Improve cardiovascular endurance, stamina, and heart health.', 'HeartPulse', '#3B82F6', 2, TRUE),
('Flexibility', 'flexibility', 'Increase joint range of motion, mobility, and post-workout recovery.', 'Sparkles', '#10B981', 3, TRUE),
('Weight Loss', 'weight-loss', 'High-energy metabolic conditioning and full-body fat-burning routines.', 'Flame', '#F59E0B', 4, TRUE);

-- 2. Exercise Library (Feature 4)
INSERT INTO exercises (category_id, name, slug, description, instructions, primary_muscle, secondary_muscles, equipment, difficulty_level, tracking_type, image_url, video_url, calories_per_min, is_active) VALUES
((SELECT id FROM workout_categories WHERE slug='strength-training'), 'Barbell Back Squat', 'barbell-back-squat', 'Compound lower-body lift targeting quads, glutes, and core stability.', '1. Rack the barbell at upper-chest height and step under it.
2. Brace your core and unrack with feet shoulder-width apart.
3. Descend until thighs are parallel to the floor.
4. Drive through mid-foot to return to standing.', 'LEGS', 'CORE,BACK', 'BARBELL', 'INTERMEDIATE', 'WEIGHT_REPS', 'https://cdn.workoutplanner.local/exercises/squat.jpg', 'https://cdn.workoutplanner.local/videos/squat.mp4', 8.50, TRUE),
((SELECT id FROM workout_categories WHERE slug='strength-training'), 'Push-Up', 'push-up', 'Classic bodyweight upper-body push exercise for chest, shoulders, and triceps.', '1. Start in a high plank with hands slightly wider than shoulders.
2. Keep body in a straight line from head to heels.
3. Lower chest toward the floor with elbows at 45 degrees.
4. Press back up to full arm extension.', 'CHEST', 'SHOULDERS,ARMS,CORE', 'NONE', 'BEGINNER', 'BODYWEIGHT_REPS', 'https://cdn.workoutplanner.local/exercises/pushup.jpg', 'https://cdn.workoutplanner.local/videos/pushup.mp4', 6.50, TRUE),
((SELECT id FROM workout_categories WHERE slug='strength-training'), 'Dumbbell Bench Press', 'dumbbell-bench-press', 'Upper-body horizontal pressing movement for balanced chest and triceps development.', '1. Lie flat on a bench holding dumbbells above chest.
2. Lower weights slowly until elbows reach 90 degrees.
3. Press dumbbells up and slightly inward without locking elbows.', 'CHEST', 'SHOULDERS,ARMS', 'DUMBBELL', 'BEGINNER', 'WEIGHT_REPS', 'https://cdn.workoutplanner.local/exercises/db-bench.jpg', 'https://cdn.workoutplanner.local/videos/db-bench.mp4', 6.00, TRUE),
((SELECT id FROM workout_categories WHERE slug='strength-training'), 'Lat Pulldown', 'lat-pulldown', 'Cable pulling movement targeting the latissimus dorsi and upper back.', '1. Grip the bar slightly wider than shoulder width.
2. Pull shoulder blades down and drive elbows toward hips.
3. Bring bar to upper chest, pause, and control the return.', 'BACK', 'ARMS', 'CABLE', 'BEGINNER', 'WEIGHT_REPS', 'https://cdn.workoutplanner.local/exercises/lat-pulldown.jpg', 'https://cdn.workoutplanner.local/videos/lat-pulldown.mp4', 5.50, TRUE),
((SELECT id FROM workout_categories WHERE slug='strength-training'), 'Overhead Dumbbell Press', 'overhead-dumbbell-press', 'Vertical pressing exercise for anterior and lateral deltoids.', '1. Sit or stand tall with dumbbells at shoulder level.
2. Brace core and press weights overhead.
3. Lower slowly back to shoulder height.', 'SHOULDERS', 'ARMS,CORE', 'DUMBBELL', 'INTERMEDIATE', 'WEIGHT_REPS', 'https://cdn.workoutplanner.local/exercises/ohp.jpg', 'https://cdn.workoutplanner.local/videos/ohp.mp4', 6.00, TRUE),
((SELECT id FROM workout_categories WHERE slug='strength-training'), 'Forearm Plank', 'forearm-plank', 'Isometric core stabilizer strengthening abs, obliques, and lower back.', '1. Rest forearms on the floor with elbows under shoulders.
2. Extend legs back and squeeze glutes and abs.
3. Hold a neutral spine without sagging hips.', 'CORE', 'SHOULDERS', 'NONE', 'BEGINNER', 'DURATION', 'https://cdn.workoutplanner.local/exercises/plank.jpg', 'https://cdn.workoutplanner.local/videos/plank.mp4', 4.50, TRUE),
((SELECT id FROM workout_categories WHERE slug='cardio'), 'Treadmill Interval Run', 'treadmill-interval-run', 'Alternating moderate and high-pace running intervals for aerobic capacity.', '1. Warm up at brisk walk for 3 minutes.
2. Alternate 1 minute fast run with 1 minute recovery jog.
3. Cool down for 3 minutes.', 'CARDIO', 'LEGS', 'CARDIO_MACHINE', 'INTERMEDIATE', 'DISTANCE_DURATION', 'https://cdn.workoutplanner.local/exercises/treadmill.jpg', 'https://cdn.workoutplanner.local/videos/treadmill.mp4', 11.50, TRUE),
((SELECT id FROM workout_categories WHERE slug='cardio'), 'Jump Rope', 'jump-rope', 'High-cadence conditioning drill improving coordination and stamina.', '1. Hold handles lightly at hip level.
2. Turn rope using wrists and jump just high enough to clear the rope.
3. Land softly on the balls of your feet.', 'CARDIO', 'LEGS,CORE', 'NONE', 'BEGINNER', 'DURATION', 'https://cdn.workoutplanner.local/exercises/jumprope.jpg', 'https://cdn.workoutplanner.local/videos/jumprope.mp4', 12.00, TRUE),
((SELECT id FROM workout_categories WHERE slug='weight-loss'), 'Burpees', 'burpees', 'Full-body explosive conditioning movement maximizing caloric expenditure.', '1. Squat down and place hands on the floor.
2. Kick feet back into a plank, perform a push-up if able.
3. Jump feet forward and explode upward with a vertical hop.', 'FULL_BODY', 'CHEST,LEGS,CORE', 'NONE', 'INTERMEDIATE', 'BODYWEIGHT_REPS', 'https://cdn.workoutplanner.local/exercises/burpees.jpg', 'https://cdn.workoutplanner.local/videos/burpees.mp4', 11.00, TRUE),
((SELECT id FROM workout_categories WHERE slug='weight-loss'), 'Kettlebell Swing', 'kettlebell-swing', 'Dynamic posterior-chain hip hinge powering fat loss and glute strength.', '1. Stand with feet wider than hips and hinge back.
2. Snap hips forward powerfully to swing kettlebell to chest height.
3. Let bell fall back into the hip hinge with braced core.', 'FULL_BODY', 'LEGS,BACK,CORE', 'KETTLEBELL', 'INTERMEDIATE', 'WEIGHT_REPS', 'https://cdn.workoutplanner.local/exercises/kb-swing.jpg', 'https://cdn.workoutplanner.local/videos/kb-swing.mp4', 10.50, TRUE),
((SELECT id FROM workout_categories WHERE slug='flexibility'), 'Cat-Cow Mobility Flow', 'cat-cow-mobility', 'Gentle spinal flexion and extension flow to relieve back stiffness.', '1. Start on hands and knees in tabletop.
2. Inhale, drop belly and lift chest (Cow).
3. Exhale, round spine and tuck chin (Cat).', 'CORE', 'BACK', 'NONE', 'BEGINNER', 'DURATION', 'https://cdn.workoutplanner.local/exercises/cat-cow.jpg', 'https://cdn.workoutplanner.local/videos/cat-cow.mp4', 2.50, TRUE),
((SELECT id FROM workout_categories WHERE slug='flexibility'), 'World''s Greatest Stretch', 'worlds-greatest-stretch', 'Full-body dynamic mobility sequence opening hips, hamstrings, and thoracic spine.', '1. Step into a deep lunge with back knee lifted.
2. Place inside hand on floor and rotate opposite arm toward ceiling.
3. Hold briefly, then rock back to stretch front hamstring.', 'FULL_BODY', 'LEGS,BACK', 'NONE', 'BEGINNER', 'DURATION', 'https://cdn.workoutplanner.local/exercises/wgs.jpg', 'https://cdn.workoutplanner.local/videos/wgs.mp4', 3.50, TRUE);

-- 3. Curated Workout Plan Templates (Feature 3)
INSERT INTO workout_plans (user_id, category_id, title, description, goal_type, difficulty_level, duration_weeks, days_per_week, is_template, is_active) VALUES
(NULL, (SELECT id FROM workout_categories WHERE slug='strength-training'), 'Beginner Full-Body Foundation', '3-day-per-week balanced strength program designed for beginners building consistency.', 'MUSCLE_GAIN', 'BEGINNER', 4, 3, TRUE, TRUE),
(NULL, (SELECT id FROM workout_categories WHERE slug='weight-loss'), 'Fat Burn & Conditioning 4-Day', 'High-output metabolic circuit and cardio blend to maximize calorie burn.', 'WEIGHT_LOSS', 'INTERMEDIATE', 6, 4, TRUE, TRUE),
(NULL, (SELECT id FROM workout_categories WHERE slug='cardio'), 'Endurance & Mobility Boost', 'Aerobic conditioning combined with daily mobility recovery flows.', 'ENDURANCE', 'BEGINNER', 4, 3, TRUE, TRUE);

-- Plan Days for Beginner Full-Body Foundation
INSERT INTO workout_plan_days (plan_id, day_number, title, focus_area, is_rest_day, estimated_minutes) VALUES
((SELECT id FROM workout_plans WHERE title='Beginner Full-Body Foundation' AND is_template=TRUE), 1, 'Full Body A', 'Chest, Back, Core', FALSE, 40),
((SELECT id FROM workout_plans WHERE title='Beginner Full-Body Foundation' AND is_template=TRUE), 2, 'Active Recovery', 'Mobility & Walking', TRUE, 20),
((SELECT id FROM workout_plans WHERE title='Beginner Full-Body Foundation' AND is_template=TRUE), 3, 'Full Body B', 'Legs, Shoulders, Core', FALSE, 45);

INSERT INTO workout_plan_exercises (plan_day_id, exercise_id, order_index, target_sets, target_reps, target_duration_sec, rest_seconds, notes) VALUES
((SELECT pd.id FROM workout_plan_days pd JOIN workout_plans wp ON wp.id=pd.plan_id WHERE wp.title='Beginner Full-Body Foundation' AND pd.day_number=1), (SELECT id FROM exercises WHERE slug='dumbbell-bench-press'), 1, 3, '10-12', NULL, 60, 'Controlled tempo'),
((SELECT pd.id FROM workout_plan_days pd JOIN workout_plans wp ON wp.id=pd.plan_id WHERE wp.title='Beginner Full-Body Foundation' AND pd.day_number=1), (SELECT id FROM exercises WHERE slug='lat-pulldown'), 2, 3, '10-12', NULL, 60, 'Squeeze lats at bottom'),
((SELECT pd.id FROM workout_plan_days pd JOIN workout_plans wp ON wp.id=pd.plan_id WHERE wp.title='Beginner Full-Body Foundation' AND pd.day_number=1), (SELECT id FROM exercises WHERE slug='forearm-plank'), 3, 3, NULL, 45, 45, 'Keep hips level'),
((SELECT pd.id FROM workout_plan_days pd JOIN workout_plans wp ON wp.id=pd.plan_id WHERE wp.title='Beginner Full-Body Foundation' AND pd.day_number=3), (SELECT id FROM exercises WHERE slug='barbell-back-squat'), 1, 3, '8-10', NULL, 90, 'Focus on depth'),
((SELECT pd.id FROM workout_plan_days pd JOIN workout_plans wp ON wp.id=pd.plan_id WHERE wp.title='Beginner Full-Body Foundation' AND pd.day_number=3), (SELECT id FROM exercises WHERE slug='overhead-dumbbell-press'), 2, 3, '10', NULL, 60, 'Brace core'),
((SELECT pd.id FROM workout_plan_days pd JOIN workout_plans wp ON wp.id=pd.plan_id WHERE wp.title='Beginner Full-Body Foundation' AND pd.day_number=3), (SELECT id FROM exercises WHERE slug='worlds-greatest-stretch'), 3, 2, NULL, 60, 30, '30s each side');

-- Plan Days for Fat Burn & Conditioning 4-Day
INSERT INTO workout_plan_days (plan_id, day_number, title, focus_area, is_rest_day, estimated_minutes) VALUES
((SELECT id FROM workout_plans WHERE title='Fat Burn & Conditioning 4-Day' AND is_template=TRUE), 1, 'Metabolic Circuit', 'Full Body Fat Burn', FALSE, 35),
((SELECT pd_plan.id FROM workout_plans pd_plan WHERE pd_plan.title='Fat Burn & Conditioning 4-Day' AND pd_plan.is_template=TRUE), 2, 'Cardio Intervals', 'Cardiovascular Endurance', FALSE, 30);

INSERT INTO workout_plan_exercises (plan_day_id, exercise_id, order_index, target_sets, target_reps, target_duration_sec, rest_seconds, notes) VALUES
((SELECT pd.id FROM workout_plan_days pd JOIN workout_plans wp ON wp.id=pd.plan_id WHERE wp.title='Fat Burn & Conditioning 4-Day' AND pd.day_number=1), (SELECT id FROM exercises WHERE slug='kettlebell-swing'), 1, 4, '15', NULL, 45, 'Explosive hip drive'),
((SELECT pd.id FROM workout_plan_days pd JOIN workout_plans wp ON wp.id=pd.plan_id WHERE wp.title='Fat Burn & Conditioning 4-Day' AND pd.day_number=1), (SELECT id FROM exercises WHERE slug='burpees'), 2, 4, '12', NULL, 45, 'Steady pace'),
((SELECT pd.id FROM workout_plan_days pd JOIN workout_plans wp ON wp.id=pd.plan_id WHERE wp.title='Fat Burn & Conditioning 4-Day' AND pd.day_number=2), (SELECT id FROM exercises WHERE slug='treadmill-interval-run'), 1, 1, NULL, 1200, 60, '20 min intervals');

-- Plan Days for Endurance & Mobility Boost
INSERT INTO workout_plan_days (plan_id, day_number, title, focus_area, is_rest_day, estimated_minutes) VALUES
((SELECT id FROM workout_plans WHERE title='Endurance & Mobility Boost' AND is_template=TRUE), 1, 'Jump Rope & Core', 'Stamina & Mobility', FALSE, 30);

INSERT INTO workout_plan_exercises (plan_day_id, exercise_id, order_index, target_sets, target_reps, target_duration_sec, rest_seconds, notes) VALUES
((SELECT pd.id FROM workout_plan_days pd JOIN workout_plans wp ON wp.id=pd.plan_id WHERE wp.title='Endurance & Mobility Boost' AND pd.day_number=1), (SELECT id FROM exercises WHERE slug='jump-rope'), 1, 4, NULL, 120, 45, '2-minute rounds'),
((SELECT pd.id FROM workout_plan_days pd JOIN workout_plans wp ON wp.id=pd.plan_id WHERE wp.title='Endurance & Mobility Boost' AND pd.day_number=1), (SELECT id FROM exercises WHERE slug='cat-cow-mobility'), 2, 2, NULL, 60, 30, 'Cool-down flow');

-- 4. Seed Published App Content (Feature 15)
INSERT INTO app_contents (title, slug, content_type, body, is_published, published_at) VALUES
('Hydration & Recovery Guide', 'hydration-recovery-guide', 'ARTICLE', 'Drink at least 2.5L of water daily and aim for 7-9 hours of sleep to maximize muscle recovery.', TRUE, NOW()),
('Welcome to Workout Planner', 'welcome-banner', 'BANNER', 'Set your weekly fitness goals, schedule your sessions, and track every rep!', TRUE, NOW());
