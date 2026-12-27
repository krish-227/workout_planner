import { useEffect, useMemo, useState } from "react";
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { workoutApi, API_BASE } from "./api/workoutApi";

const NAV_TABS = [
  "Home",
  "Library",
  "Plans",
  "Builder",
  "Schedule",
  "Active",
  "Goals",
  "Diet",
  "Reminders",
  "Progress",
  "Profile",
];

const EXERCISES = [
  { id: 1, name: "Barbell Back Squat", group: "Legs", equipment: "Barbell", level: "Intermediate", sets: "4x6", restSec: 150 },
  { id: 2, name: "Incline Dumbbell Press", group: "Chest", equipment: "Dumbbells", level: "Beginner", sets: "3x10", restSec: 90 },
  { id: 3, name: "Weighted Pull-Ups", group: "Back", equipment: "Bodyweight", level: "Advanced", sets: "4x8", restSec: 120 },
  { id: 4, name: "Romanian Deadlift", group: "Posterior", equipment: "Barbell", level: "Intermediate", sets: "3x8", restSec: 150 },
  { id: 5, name: "Cable Lateral Raise", group: "Shoulders", equipment: "Cable", level: "Beginner", sets: "4x15", restSec: 60 },
  { id: 6, name: "Hanging Leg Raise", group: "Core", equipment: "Pull-up Bar", level: "Intermediate", sets: "3x12", restSec: 60 },
];

const PLANS = [
  { id: "ppl", title: "Push / Pull / Legs Hypertrophy", days: "6 days/wk", focus: "Muscle Growth", load: "High" },
  { id: "ul", title: "Upper / Lower Strength Block", days: "4 days/wk", focus: "Compound Power", load: "Moderate-High" },
  { id: "met", title: "Athletic Conditioning & Core", days: "3 days/wk", focus: "Work Capacity", load: "Moderate" },
];

const SCHEDULE_DAYS = [
  { id: 1, day: "Mon", session: "Upper Power", time: "07:00 AM", status: "Completed" },
  { id: 2, day: "Tue", session: "Lower Strength", time: "07:00 AM", status: "Completed" },
  { id: 3, day: "Wed", session: "Active Recovery & Mobility", time: "06:00 PM", status: "Completed" },
  { id: 4, day: "Thu", session: "Push Hypertrophy", time: "07:00 AM", status: "Today" },
  { id: 5, day: "Fri", session: "Pull Hypertrophy", time: "07:00 AM", status: "Scheduled" },
  { id: 6, day: "Sat", session: "Legs & Conditioning", time: "09:30 AM", status: "Scheduled" },
];

const VOLUME_DATA = [
  { week: "W1", volume: 4800 },
  { week: "W2", volume: 5300 },
  { week: "W3", volume: 5850 },
  { week: "W4", volume: 6420 },
];

function formatClock(totalSeconds) {
  const mins = Math.floor(totalSeconds / 60);
  const secs = totalSeconds % 60;
  return `${String(mins).padStart(2, "0")}:${String(secs).padStart(2, "0")}`;
}

function SectionHeader({ eyebrow, title, subtitle, right }) {
  return (
    <div className="flex flex-col gap-3 lg:flex-row lg:items-end lg:justify-between">
      <div>
        <span className="inline-flex items-center gap-2 rounded-full border border-indigo-400/35 bg-indigo-500/15 px-3 py-1 text-[11px] font-semibold uppercase tracking-[0.18em] text-indigo-300">
          {eyebrow}
        </span>
        <h1 className="mt-3 text-3xl font-bold tracking-tight text-white sm:text-4xl">
          {title}
        </h1>
        <p className="mt-1.5 text-sm text-slate-300/90">{subtitle}</p>
      </div>
      {right ? <div className="flex flex-wrap items-center gap-2">{right}</div> : null}
    </div>
  );
}

function KpiCard({ label, value, badge, accent = "text-white" }) {
  return (
    <div className="glass-card rounded-2xl p-5 transition duration-200 hover:-translate-y-0.5 hover:border-indigo-400/50">
      <div className="flex items-center justify-between gap-2">
        <p className="text-xs font-semibold uppercase tracking-wider text-slate-400">
          {label}
        </p>
        {badge ? (
          <span className="rounded-md border border-emerald-400/25 bg-emerald-500/15 px-2 py-0.5 text-xs font-semibold text-emerald-300">
            {badge}
          </span>
        ) : null}
      </div>
      <p className={`mt-3 text-3xl font-bold tabular-nums tracking-tight ${accent}`}>
        {value}
      </p>
    </div>
  );
}

export default function App() {
  const [activeTab, setActiveTab] = useState("Home");
  const [signedOut, setSignedOut] = useState(() => !localStorage.getItem("wp_token"));
  const [authMode, setAuthMode] = useState("login");
  const [loginName, setLoginName] = useState("");
  const [loginEmail, setLoginEmail] = useState("alex@example.com");
  const [loginPassword, setLoginPassword] = useState("Demo@123");
  const [loginError, setLoginError] = useState("");
  const [loggingIn, setLoggingIn] = useState(false);
  const [forgotMode, setForgotMode] = useState(false);
  const [forgotEmail, setForgotEmail] = useState("");
  const [forgotNewPassword, setForgotNewPassword] = useState("");
  const [forgotMessage, setForgotMessage] = useState("");
  const [forgotLoading, setForgotLoading] = useState(false);

  const [memberUser, setMemberUser] = useState({
    fullName: "Alex Mercer",
    email: "alex@example.com",
    preferredUnit: "METRIC",
    defaultRestSeconds: 90,
    currentWeightKg: 81,
    targetWeightKg: 78,
    fitnessLevel: "INTERMEDIATE",
    primaryGoal: "MUSCLE_GAIN",
  });
  const [apiBanner, setApiBanner] = useState("Connecting to Spring Boot backend...");

  // Library & Plans
  const [exercises, setExercises] = useState(EXERCISES);
  const [groupFilter, setGroupFilter] = useState("All");
  const [plans, setPlans] = useState(PLANS);
  const [selectedPlan, setSelectedPlan] = useState("ppl");

  // Schedule
  const [scheduleDays, setScheduleDays] = useState(SCHEDULE_DAYS);
  const [newSchedTitle, setNewSchedTitle] = useState("");
  const [newSchedDate, setNewSchedDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [newSchedTime, setNewSchedTime] = useState("07:00 AM");

  // Progress
  const [progressSummary, setProgressSummary] = useState({
    volumeGain: "+33.7%",
    sessionsCompleted: 15,
    avgRpe: 7.8,
    streak: 12,
    readiness: 91,
    weeklyVolume: 6420,
    weeklyVolumeChange: "+9.7%",
    volumeData: VOLUME_DATA,
  });

  // Diet
  const [dietSummary, setDietSummary] = useState({
    calories: 2640,
    targetCalories: 2640,
    proteinG: 162,
    carbsG: 295,
    fatsG: 72,
    waterMl: 0,
    targetWaterMl: 3000,
    meals: [],
  });
  const [mealType, setMealType] = useState("LUNCH");
  const [mealName, setMealName] = useState("");
  const [mealCalories, setMealCalories] = useState("");
  const [mealProtein, setMealProtein] = useState("");
  const [mealCarbs, setMealCarbs] = useState("");
  const [mealFats, setMealFats] = useState("");

  // Builder
  const [savedWorkouts, setSavedWorkouts] = useState([]);
  const [activeWorkoutId, setActiveWorkoutId] = useState(null);
  const [builderTitle, setBuilderTitle] = useState("Friday Upper Finisher");
  const [builderExercises, setBuilderExercises] = useState([
    "Incline Dumbbell Press — 4x10 (90s rest)",
    "Weighted Pull-Ups — 3x8 (120s rest)",
    "Cable Lateral Raise — 4x15 (60s rest)",
  ]);
  const [newMove, setNewMove] = useState("");
  const [savingWorkout, setSavingWorkout] = useState(false);

  // Active Session + Rest Timer
  const [activeSessionTitle, setActiveSessionTitle] = useState("Active Session");
  const [activeSets, setActiveSets] = useState([
    { id: 1, name: "Barbell Bench Press", weight: "80 kg", reps: "8", restSec: 120, done: true },
    { id: 2, name: "Chest-Supported Row", weight: "70 kg", reps: "10", restSec: 90, done: true },
    { id: 3, name: "Overhead DB Press", weight: "26 kg", reps: "10", restSec: 90, done: false },
    { id: 4, name: "Tricep Rope Pushdown", weight: "32 kg", reps: "15", restSec: 60, done: false },
  ]);
  const [newSetName, setNewSetName] = useState("");
  const [newSetWeight, setNewSetWeight] = useState("60 kg");
  const [newSetReps, setNewSetReps] = useState("10");
  const [newSetRest, setNewSetRest] = useState("90");
  const [restPreset, setRestPreset] = useState(90);
  const [restRemaining, setRestRemaining] = useState(90);
  const [restRunning, setRestRunning] = useState(false);

  // Goals & Reminders
  const [goals, setGoals] = useState([
    { id: 1, label: "Weekly training volume", current: 6420, target: 7000, unit: "kg" },
    { id: 2, label: "Monthly sessions", current: 15, target: 20, unit: "sessions" },
    { id: 3, label: "Daily protein intake", current: 162, target: 185, unit: "g" },
  ]);
  const [newGoalLabel, setNewGoalLabel] = useState("");
  const [newGoalTarget, setNewGoalTarget] = useState("");
  const [newGoalUnit, setNewGoalUnit] = useState("kg");
  const [goalInputs, setGoalInputs] = useState({});

  const [reminders, setReminders] = useState([
    { id: 1, title: "Pre-workout electrolytes", time: "06:30 AM", enabled: true },
    { id: 2, title: "Evening mobility stretch", time: "08:30 PM", enabled: true },
    { id: 3, title: "Log bodyweight & sleep RPE", time: "10:15 PM", enabled: false },
  ]);
  const [newReminderTitle, setNewReminderTitle] = useState("");
  const [newReminderTime, setNewReminderTime] = useState("08:00 AM");

  useEffect(() => {
    if (!restRunning) return;
    const id = setInterval(() => {
      setRestRemaining((prev) => {
        if (prev <= 1) {
          setRestRunning(false);
          return 0;
        }
        return prev - 1;
      });
    }, 1000);
    return () => clearInterval(id);
  }, [restRunning]);

  const startRestTimer = (seconds) => {
    const safe = Number(seconds) || 90;
    setRestPreset(safe);
    setRestRemaining(safe);
    setRestRunning(true);
  };

  const filteredExercises = useMemo(() => {
    if (groupFilter === "All") return exercises;
    return exercises.filter((e) => e.group === groupFilter);
  }, [exercises, groupFilter]);

  const loadBackendWorkspace = async (group = "All") => {
    const results = await Promise.allSettled([
      workoutApi.getProgressSummary(),
      workoutApi.getExercises(group),
      workoutApi.getPlans(),
      workoutApi.getActiveSessionDetail(),
      workoutApi.getGoals(),
      workoutApi.getReminders(),
      workoutApi.getSchedule(),
      workoutApi.getDietSummary(),
      workoutApi.getProfile(),
      workoutApi.getCustomWorkouts(),
    ]);

    const rejected401 = results.some(
      (r) => r.status === "rejected" && r.reason?.status === 401
    );
    if (rejected401) {
      localStorage.removeItem("wp_token");
      localStorage.removeItem("wp_refresh_token");
      setSignedOut(true);
      setLoginError("Session expired. Please sign in again.");
      return;
    }

    let connected = false;
    if (results[0].status === "fulfilled" && results[0].value) {
      setProgressSummary(results[0].value);
      connected = true;
    }
    if (results[1].status === "fulfilled" && Array.isArray(results[1].value)) {
      setExercises(results[1].value);
      connected = true;
    }
    if (results[2].status === "fulfilled" && Array.isArray(results[2].value)) {
      setPlans(results[2].value);
      const activePlan = results[2].value.find((p) => p.active);
      if (activePlan) setSelectedPlan(activePlan.id);
      connected = true;
    }
    if (results[3].status === "fulfilled" && results[3].value) {
      setActiveSessionTitle(results[3].value.title || "Active Session");
      setActiveSets(results[3].value.sets || []);
      connected = true;
    }
    if (results[4].status === "fulfilled" && Array.isArray(results[4].value)) {
      setGoals(results[4].value);
      connected = true;
    }
    if (results[5].status === "fulfilled" && Array.isArray(results[5].value)) {
      setReminders(results[5].value);
      connected = true;
    }
    if (results[6].status === "fulfilled" && Array.isArray(results[6].value)) {
      setScheduleDays(results[6].value);
      connected = true;
    }
    if (results[7].status === "fulfilled" && results[7].value) {
      setDietSummary(results[7].value);
      connected = true;
    }
    if (results[8].status === "fulfilled" && results[8].value) {
      setMemberUser(results[8].value);
      setRestPreset(results[8].value.defaultRestSeconds || 90);
      connected = true;
    }
    if (results[9].status === "fulfilled" && Array.isArray(results[9].value)) {
      setSavedWorkouts(results[9].value);
      if (results[9].value.length > 0) {
        const latest = results[9].value[0];
        setActiveWorkoutId(latest.id);
        setBuilderTitle(latest.title);
        setBuilderExercises(latest.exercises || []);
      }
      connected = true;
    }

    if (connected) {
      setApiBanner("Connected to Spring Boot API (PostgreSQL)");
    } else {
      setApiBanner("Backend unreachable — check Spring Boot on port 5000");
    }
  };

  useEffect(() => {
    if (!signedOut && localStorage.getItem("wp_token")) {
      loadBackendWorkspace(groupFilter);
    }
  }, [signedOut]);

  const handleAuthSubmit = async () => {
    setLoggingIn(true);
    setLoginError("");
    try {
      const data =
        authMode === "register"
          ? await workoutApi.register({
              fullName: loginName.trim() || "Member",
              email: loginEmail,
              password: loginPassword,
            })
          : await workoutApi.login({
              email: loginEmail,
              password: loginPassword,
            });
      if (data?.token) {
        localStorage.setItem("wp_token", data.token);
      }
      if (data?.refreshToken) {
        localStorage.setItem("wp_refresh_token", data.refreshToken);
      }
      if (data?.user) {
        setMemberUser((prev) => ({ ...prev, ...data.user }));
      }
      setSignedOut(false);
      await loadBackendWorkspace(groupFilter);
    } catch (err) {
      setLoginError(err.message || "Authentication failed");
    } finally {
      setLoggingIn(false);
    }
  };

  const handleSignOut = () => {
    localStorage.removeItem("wp_token");
    localStorage.removeItem("wp_refresh_token");
    setSignedOut(true);
  };

  // Library Handlers
  const handleFilterGroup = async (group) => {
    setGroupFilter(group);
    try {
      const list = await workoutApi.getExercises(group);
      if (Array.isArray(list)) {
        setExercises(list);
        setApiBanner(`Loaded ${list.length} exercises from backend`);
      }
    } catch (err) {
      setApiBanner(err.message || "Failed to filter exercises");
    }
  };

  const handleAddLibraryToBuilder = async (ex) => {
    const line = `${ex.name} — ${ex.sets} (${ex.restSec}s rest)`;
    const nextList = [...builderExercises, line];
    setBuilderExercises(nextList);
    setActiveTab("Builder");
    try {
      const saved = await workoutApi.saveCustomWorkout({
        id: activeWorkoutId,
        title: builderTitle,
        exercises: nextList,
      });
      setActiveWorkoutId(saved.id);
      const list = await workoutApi.getCustomWorkouts();
      setSavedWorkouts(list);
      setApiBanner(`Added "${ex.name}" and saved to PostgreSQL`);
    } catch (err) {
      setApiBanner(err.message || "Added locally — click Save to Backend");
    }
  };

  const handleAddLibraryToActive = async (ex) => {
    try {
      const repsMatch = String(ex.sets || "3x10").match(/x\s*(\d+)/i);
      const reps = repsMatch ? repsMatch[1] : "10";
      const created = await workoutApi.addActiveSet({
        name: ex.name,
        weight: ex.equipment === "Bodyweight" ? "Bodyweight" : "40 kg",
        reps,
        restSec: ex.restSec || 90,
      });
      setActiveSets((prev) => [...prev, created]);
      setActiveTab("Active");
      setApiBanner(`Added "${ex.name}" to Active Session in PostgreSQL`);
    } catch (err) {
      setApiBanner(err.message || "Failed to add exercise to Active Session");
    }
  };

  // Plans Handler
  const handleActivatePlan = async (planId) => {
    setSelectedPlan(planId);
    setPlans((prev) => prev.map((p) => ({ ...p, active: p.id === planId })));
    try {
      const res = await workoutApi.activatePlan(planId);
      setApiBanner(res.message || "Activated training plan on backend");
    } catch (err) {
      setApiBanner(err.message || "Failed to activate plan");
    }
  };

  // Builder Handlers
  const persistBuilderState = async (title, list, workoutId = activeWorkoutId) => {
    setSavingWorkout(true);
    try {
      const saved = await workoutApi.saveCustomWorkout({
        id: workoutId,
        title,
        exercises: list,
      });
      setActiveWorkoutId(saved.id);
      const all = await workoutApi.getCustomWorkouts();
      setSavedWorkouts(all);
      setApiBanner(`Saved "${saved.title}" to PostgreSQL`);
    } catch (err) {
      setApiBanner(err.message || "Failed to save custom workout");
    } finally {
      setSavingWorkout(false);
    }
  };

  const handleAddBuilderExercise = async () => {
    if (!newMove.trim()) return;
    const nextList = [...builderExercises, newMove.trim()];
    setBuilderExercises(nextList);
    setNewMove("");
    await persistBuilderState(builderTitle, nextList, activeWorkoutId);
  };

  const handleRemoveBuilderExercise = async (idx) => {
    const nextList = builderExercises.filter((_, i) => i !== idx);
    setBuilderExercises(nextList);
    if (activeWorkoutId) {
      await persistBuilderState(builderTitle, nextList, activeWorkoutId);
    }
  };

  const handleDeleteCustomWorkout = async (workoutId) => {
    try {
      await workoutApi.deleteCustomWorkout(workoutId);
      const remaining = savedWorkouts.filter((w) => w.id !== workoutId);
      setSavedWorkouts(remaining);
      if (activeWorkoutId === workoutId) {
        if (remaining.length > 0) {
          setActiveWorkoutId(remaining[0].id);
          setBuilderTitle(remaining[0].title);
          setBuilderExercises(remaining[0].exercises || []);
        } else {
          setActiveWorkoutId(null);
          setBuilderTitle("New Custom Workout");
          setBuilderExercises([]);
        }
      }
      setApiBanner("Deleted custom workout from PostgreSQL");
    } catch (err) {
      setApiBanner(err.message || "Failed to delete workout");
    }
  };

  const handleStartSessionFromBuilder = async (workoutObj = null) => {
    try {
      const payload = workoutObj?.id
        ? { workoutId: workoutObj.id, title: workoutObj.title }
        : { workoutId: activeWorkoutId, title: builderTitle, exercises: builderExercises };
      const detail = await workoutApi.startActiveSession(payload);
      setActiveSessionTitle(detail.title || builderTitle);
      setActiveSets(detail.sets || []);
      setActiveTab("Active");
      setApiBanner(`Launched "${detail.title}" in Active Session`);
    } catch (err) {
      setApiBanner(err.message || "Failed to launch active session");
    }
  };

  // Schedule Handlers
  const handleAddSchedule = async () => {
    if (!newSchedTitle.trim()) return;
    try {
      const created = await workoutApi.createSchedule({
        session: newSchedTitle.trim(),
        date: newSchedDate,
        time: newSchedTime,
      });
      setScheduleDays((prev) => [...prev, created]);
      setNewSchedTitle("");
      setApiBanner(`Scheduled "${created.session}" in PostgreSQL`);
    } catch (err) {
      setApiBanner(err.message || "Failed to schedule workout");
    }
  };

  const handleCycleScheduleStatus = async (item) => {
    const nextStatus = item.status === "Completed" ? "SCHEDULED" : "COMPLETED";
    try {
      const updated = await workoutApi.updateScheduleStatus(item.id, nextStatus);
      setScheduleDays((prev) => prev.map((s) => (s.id === item.id ? updated : s)));
      setApiBanner(`Updated "${updated.session}" to ${updated.status}`);
    } catch (err) {
      setApiBanner(err.message || "Failed to update schedule status");
    }
  };

  const handleDeleteSchedule = async (id) => {
    try {
      await workoutApi.deleteSchedule(id);
      setScheduleDays((prev) => prev.filter((s) => s.id !== id));
      setApiBanner("Removed schedule item from PostgreSQL");
    } catch (err) {
      setApiBanner(err.message || "Failed to delete schedule item");
    }
  };

  // Active Session Handlers
  const handleToggleSet = async (setRow) => {
    const nextDone = !setRow.done;
    setActiveSets((prev) =>
      prev.map((row) => (row.id === setRow.id ? { ...row, done: nextDone } : row))
    );
    if (nextDone) {
      startRestTimer(setRow.restSec);
    }
    try {
      await workoutApi.toggleSetComplete(setRow.id, nextDone);
      setApiBanner("Synced set status with backend API");
    } catch (err) {
      setApiBanner(err.message || "Failed to update set");
    }
  };

  const handleAddActiveSet = async () => {
    if (!newSetName.trim()) return;
    try {
      const created = await workoutApi.addActiveSet({
        name: newSetName.trim(),
        weight: newSetWeight,
        reps: newSetReps,
        restSec: Number(newSetRest) || 90,
      });
      setActiveSets((prev) => [...prev, created]);
      setNewSetName("");
      setApiBanner(`Added "${created.name}" to Active Session`);
    } catch (err) {
      setApiBanner(err.message || "Failed to add set");
    }
  };

  const handleRemoveActiveSet = async (setId) => {
    try {
      await workoutApi.removeActiveSet(setId);
      setActiveSets((prev) => prev.filter((s) => s.id !== setId));
      setApiBanner("Removed set from Active Session");
    } catch (err) {
      setApiBanner(err.message || "Failed to remove set");
    }
  };

  const handleCompleteActiveSession = async () => {
    try {
      const updatedProgress = await workoutApi.completeActiveSession({ rpe: 4 });
      setProgressSummary(updatedProgress);
      const refreshedGoals = await workoutApi.getGoals();
      setGoals(refreshedGoals);
      setActiveSets([]);
      setApiBanner("Session completed! Progress & Goals updated in PostgreSQL");
    } catch (err) {
      setApiBanner(err.message || "Failed to complete session");
    }
  };

  // Goals Handlers
  const handleCreateGoal = async () => {
    if (!newGoalLabel.trim() || !newGoalTarget) return;
    try {
      const created = await workoutApi.createGoal({
        label: newGoalLabel.trim(),
        current: 0,
        target: Number(newGoalTarget),
        unit: newGoalUnit,
      });
      setGoals((prev) => [created, ...prev]);
      setNewGoalLabel("");
      setNewGoalTarget("");
      setApiBanner(`Created goal "${created.label}"`);
    } catch (err) {
      setApiBanner(err.message || "Failed to create goal");
    }
  };

  const handleUpdateGoalValue = async (goal) => {
    const raw = goalInputs[goal.id];
    const nextVal = raw !== undefined && raw !== "" ? Number(raw) : Number(goal.current) + 1;
    try {
      const updated = await workoutApi.updateGoal(goal.id, { current: nextVal });
      setGoals((prev) => prev.map((g) => (g.id === goal.id ? updated : g)));
      setGoalInputs((prev) => ({ ...prev, [goal.id]: "" }));
      setApiBanner(`Updated goal "${updated.label}"`);
    } catch (err) {
      setApiBanner(err.message || "Failed to update goal");
    }
  };

  const handleDeleteGoal = async (goalId) => {
    try {
      await workoutApi.deleteGoal(goalId);
      setGoals((prev) => prev.filter((g) => g.id !== goalId));
      setApiBanner("Goal deleted from PostgreSQL");
    } catch (err) {
      setApiBanner(err.message || "Failed to delete goal");
    }
  };

  // Diet Handlers
  const handleLogMeal = async () => {
    if (!mealName.trim() || !mealCalories) return;
    try {
      const updated = await workoutApi.logMeal({
        mealType,
        foodName: mealName.trim(),
        calories: Number(mealCalories),
        proteinG: Number(mealProtein) || 0,
        carbsG: Number(mealCarbs) || 0,
        fatsG: Number(mealFats) || 0,
      });
      setDietSummary(updated);
      setMealName("");
      setMealCalories("");
      setMealProtein("");
      setMealCarbs("");
      setMealFats("");
      setApiBanner("Meal logged to PostgreSQL");
    } catch (err) {
      setApiBanner(err.message || "Failed to log meal");
    }
  };

  const handleDeleteMeal = async (mealId) => {
    try {
      const updated = await workoutApi.deleteMeal(mealId);
      setDietSummary(updated);
      setApiBanner("Meal removed from PostgreSQL");
    } catch (err) {
      setApiBanner(err.message || "Failed to delete meal");
    }
  };

  const handleLogWater = async (amountMl) => {
    try {
      const updated = await workoutApi.logWater(amountMl);
      setDietSummary(updated);
      setApiBanner(`Added ${amountMl} ml water to PostgreSQL`);
    } catch (err) {
      setApiBanner(err.message || "Failed to log water");
    }
  };

  // Reminders Handlers
  const handleCreateReminder = async () => {
    if (!newReminderTitle.trim()) return;
    try {
      const created = await workoutApi.createReminder({
        title: newReminderTitle.trim(),
        time: newReminderTime,
      });
      setReminders((prev) => [created, ...prev]);
      setNewReminderTitle("");
      setApiBanner(`Reminder "${created.title}" saved`);
    } catch (err) {
      setApiBanner(err.message || "Failed to create reminder");
    }
  };

  const handleToggleReminder = async (reminder) => {
    const nextEnabled = !reminder.enabled;
    setReminders((prev) =>
      prev.map((item) =>
        item.id === reminder.id ? { ...item, enabled: nextEnabled } : item
      )
    );
    try {
      await workoutApi.toggleReminder(reminder.id, nextEnabled);
      setApiBanner("Synced reminder preference with backend API");
    } catch (err) {
      setApiBanner(err.message || "Failed to toggle reminder");
    }
  };

  const handleDeleteReminder = async (id) => {
    try {
      await workoutApi.deleteReminder(id);
      setReminders((prev) => prev.filter((r) => r.id !== id));
      setApiBanner("Deleted reminder from PostgreSQL");
    } catch (err) {
      setApiBanner(err.message || "Failed to delete reminder");
    }
  };

  // Profile Handler
  const handleSaveProfile = async () => {
    try {
      const updated = await workoutApi.updateProfile({
        fullName: memberUser.fullName,
        preferredUnit: memberUser.preferredUnit,
        defaultRestSeconds: Number(memberUser.defaultRestSeconds) || 90,
        currentWeightKg: memberUser.currentWeightKg ? Number(memberUser.currentWeightKg) : null,
        targetWeightKg: memberUser.targetWeightKg ? Number(memberUser.targetWeightKg) : null,
        fitnessLevel: memberUser.fitnessLevel,
        primaryGoal: memberUser.primaryGoal,
      });
      setMemberUser(updated);
      setRestPreset(updated.defaultRestSeconds || 90);
      setApiBanner("Profile saved to PostgreSQL");
    } catch (err) {
      setApiBanner(err.message || "Failed to update profile");
    }
  };

  if (signedOut) {
    return (
      <div className="gym-backdrop flex items-center justify-center px-6 py-12">
        <div className="glass-card relative z-10 w-full max-w-md rounded-3xl p-8">
          <span className="rounded-full border border-indigo-400/35 bg-indigo-500/15 px-3 py-1 text-xs font-semibold uppercase tracking-widest text-indigo-300">
            Workout Planner
          </span>
          <h1 className="mt-4 text-2xl font-bold text-white">
            {authMode === "register" ? "Create member account" : "Member sign in"}
          </h1>
          <p className="mt-1 text-sm text-slate-400">
            {authMode === "register"
              ? "Register to save your workouts, schedules, and progress."
              : "Welcome back. Sign in to pick up where you left off."}
          </p>
          <div className="mt-6 space-y-4">
            {authMode === "register" && (
              <div>
                <label className="block text-xs font-medium text-slate-300">Full Name</label>
                <input
                  type="text"
                  value={loginName}
                  onChange={(e) => setLoginName(e.target.value)}
                  placeholder="Alex Mercer"
                  className="mt-1.5 w-full rounded-xl border border-slate-700 bg-slate-900/90 px-3.5 py-2.5 text-sm text-white outline-none focus:border-indigo-400"
                />
              </div>
            )}
            <div>
              <label className="block text-xs font-medium text-slate-300">Email</label>
              <input
                type="email"
                value={loginEmail}
                onChange={(e) => setLoginEmail(e.target.value)}
                className="mt-1.5 w-full rounded-xl border border-slate-700 bg-slate-900/90 px-3.5 py-2.5 text-sm text-white outline-none focus:border-indigo-400"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-300">Password</label>
              <input
                type="password"
                value={loginPassword}
                onChange={(e) => setLoginPassword(e.target.value)}
                className="mt-1.5 w-full rounded-xl border border-slate-700 bg-slate-900/90 px-3.5 py-2.5 text-sm text-white outline-none focus:border-indigo-400"
              />
            </div>
            {loginError ? (
              <p className="text-xs font-medium text-rose-300">{loginError}</p>
            ) : null}
            <button
              type="button"
              disabled={loggingIn}
              onClick={handleAuthSubmit}
              className="glow-pill w-full rounded-xl bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-indigo-500 disabled:opacity-60"
            >
              {loggingIn
                ? "Please wait..."
                : authMode === "register"
                ? "Create account"
                : "Sign in"}
            </button>
            {authMode === "login" && !forgotMode && (
              <button
                type="button"
                onClick={() => { setForgotMode(true); setLoginError(""); setForgotMessage(""); }}
                className="w-full text-center text-xs font-medium text-slate-400 hover:text-indigo-300"
              >
                Forgot password?
              </button>
            )}

            {forgotMode && (
              <div className="space-y-3 rounded-xl border border-slate-700 bg-slate-900/60 p-4">
                <p className="text-xs font-semibold text-slate-300">Reset your password</p>
                <input
                  type="email"
                  value={forgotEmail}
                  onChange={(e) => setForgotEmail(e.target.value)}
                  placeholder="your@email.com"
                  className="w-full rounded-xl border border-slate-700 bg-slate-900/90 px-3.5 py-2.5 text-sm text-white outline-none focus:border-indigo-400"
                />
                <input
                  type="password"
                  value={forgotNewPassword}
                  onChange={(e) => setForgotNewPassword(e.target.value)}
                  placeholder="New password (min 8 characters)"
                  className="w-full rounded-xl border border-slate-700 bg-slate-900/90 px-3.5 py-2.5 text-sm text-white outline-none focus:border-indigo-400"
                />
                {forgotMessage && (
                  <p className={`text-xs font-medium ${forgotMessage.startsWith("✓") ? "text-emerald-300" : "text-rose-300"}`}>
                    {forgotMessage}
                  </p>
                )}
                <div className="flex gap-2">
                  <button
                    type="button"
                    disabled={forgotLoading}
                    onClick={async () => {
                      if (!forgotEmail.trim() || !forgotNewPassword.trim()) return;
                      if (forgotNewPassword.length < 8) {
                        setForgotMessage("Password must be at least 8 characters.");
                        return;
                      }
                      setForgotLoading(true);
                      setForgotMessage("");
                      try {
                        const forgotRes = await fetch(`${API_BASE}/v1/auth/forgot-password`, {
                          method: "POST",
                          headers: { "Content-Type": "application/json" },
                          body: JSON.stringify({ email: forgotEmail.trim() }),
                        });
                        const forgotData = await forgotRes.json();
                        const token = forgotData.devResetToken;
                        if (!token) {
                          setForgotMessage("Could not get reset token. Check backend mail config.");
                          return;
                        }
                        await fetch(`${API_BASE}/v1/auth/reset-password`, {
                          method: "POST",
                          headers: { "Content-Type": "application/json" },
                          body: JSON.stringify({ token, newPassword: forgotNewPassword }),
                        });
                        setForgotMessage("✓ Password reset! You can now sign in.");
                        setForgotNewPassword("");
                      } catch {
                        setForgotMessage("Something went wrong. Try again.");
                      } finally {
                        setForgotLoading(false);
                      }
                    }}
                    className="flex-1 rounded-xl bg-indigo-600 px-4 py-2 text-xs font-semibold text-white hover:bg-indigo-500 disabled:opacity-60"
                  >
                    {forgotLoading ? "Resetting..." : "Reset Password"}
                  </button>
                  <button
                    type="button"
                    onClick={() => { setForgotMode(false); setForgotEmail(""); setForgotNewPassword(""); setForgotMessage(""); }}
                    className="rounded-xl border border-slate-700 px-4 py-2 text-xs font-semibold text-slate-300 hover:border-slate-500"
                  >
                    Cancel
                  </button>
                </div>
              </div>
            )}

            <button
              type="button"
              onClick={() => {
                setAuthMode((m) => (m === "login" ? "register" : "login"));
                setLoginError("");
                setForgotMode(false);
                setForgotMessage("");
              }}
              className="w-full text-center text-xs font-medium text-indigo-300 hover:text-indigo-200"
            >
              {authMode === "login"
                ? "Need an account? Register here"
                : "Already have an account? Sign in"}
            </button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="gym-backdrop flex min-h-screen w-full flex-col text-slate-100">
      <header className="sticky top-0 z-30 w-full border-b border-slate-800/80 bg-slate-950/75 backdrop-blur-xl">
        <div className="flex w-full flex-wrap items-center justify-between gap-4 px-4 py-3.5 sm:px-6 lg:px-8">
          <div className="flex items-center gap-3">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-gradient-to-br from-indigo-500 to-emerald-400 text-sm font-black text-slate-950">
              WP
            </div>
            <span className="text-lg font-bold tracking-tight text-white">
              Workout Planner
            </span>
            <span className="rounded-full border border-emerald-400/30 bg-emerald-500/10 px-2.5 py-0.5 text-xs font-medium text-emerald-300">
              member
            </span>
          </div>

          <nav className="flex max-w-full items-center gap-1 overflow-x-auto rounded-2xl border border-slate-800/90 bg-slate-900/85 p-1">
            {NAV_TABS.map((tab) => (
              <button
                key={tab}
                type="button"
                onClick={() => setActiveTab(tab)}
                className={`whitespace-nowrap rounded-xl px-3 py-1.5 text-xs font-semibold transition sm:text-sm ${
                  activeTab === tab
                    ? "glow-pill bg-indigo-600 text-white"
                    : "text-slate-300 hover:bg-slate-800/80 hover:text-white"
                }`}
              >
                {tab}
              </button>
            ))}
          </nav>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => {
                setActiveTab("Active");
                startRestTimer(restPreset || 90);
              }}
              className="rounded-xl border border-emerald-400/35 bg-emerald-500/15 px-3 py-1.5 text-xs font-semibold text-emerald-200 tabular-nums transition hover:bg-emerald-500/25"
            >
              Rest {formatClock(restRemaining)}
            </button>
            <button
              type="button"
              onClick={handleSignOut}
              className="rounded-xl border border-slate-700/80 bg-slate-900/90 px-3.5 py-1.5 text-sm font-medium text-slate-200 transition hover:border-slate-500 hover:bg-slate-800"
            >
              Sign out
            </button>
          </div>
        </div>
      </header>

      <main className="relative z-10 w-full flex-1 px-4 py-7 sm:px-6 lg:px-8">
        {activeTab === "Home" && (
          <div className="space-y-6">
            <SectionHeader
              eyebrow="Command Center"
              title={`Ready for ${activeSessionTitle}`}
              subtitle={`4-week volume is trending ${progressSummary.volumeGain} with consistent RPE control.`}
              right={
                <button
                  type="button"
                  onClick={() => {
                    setActiveTab("Active");
                    startRestTimer(90);
                  }}
                  className="glow-pill rounded-xl bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-indigo-500"
                >
                  Launch Active Session &amp; Rest Timer
                </button>
              }
            />
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
              <KpiCard label="Streak" value={`${progressSummary.streak} days`} badge="Active" accent="text-emerald-400" />
              <KpiCard label="Weekly Volume" value={`${Number(progressSummary.weeklyVolume || 0).toLocaleString()} kg`} badge={progressSummary.weeklyVolumeChange} accent="text-white" />
              <KpiCard label="Avg Session RPE" value={progressSummary.avgRpe} accent="text-indigo-300" />
              <KpiCard label="Readiness" value={`${progressSummary.readiness}%`} badge="Optimal" accent="text-cyan-300" />
            </div>
            <div className="grid grid-cols-1 gap-6 xl:grid-cols-3">
              <div className="glass-card rounded-2xl p-6 xl:col-span-2">
                <h2 className="text-base font-semibold text-white">Today&apos;s Focus Queue</h2>
                <div className="mt-4 space-y-3">
                  {(activeSets.length > 0 ? activeSets : exercises.slice(0, 4)).map((item) => (
                    <div
                      key={item.id}
                      className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-slate-800 bg-slate-900/65 px-4 py-3"
                    >
                      <div>
                        <p className="text-sm font-semibold text-white">{item.name}</p>
                        <p className="text-xs text-slate-400">
                          {item.weight
                            ? `${item.weight} · ${item.reps} reps · Rest ${item.restSec}s`
                            : `${item.group} · ${item.equipment} · Rest ${item.restSec}s`}
                        </p>
                      </div>
                      <span className="rounded-lg bg-indigo-500/15 px-2.5 py-1 text-xs font-semibold text-indigo-300">
                        {item.sets || (item.done ? "Completed" : `${item.reps} reps`)}
                      </span>
                    </div>
                  ))}
                </div>
              </div>
              <div className="glass-card rounded-2xl p-6">
                <h2 className="text-base font-semibold text-white">Quick Actions</h2>
                <div className="mt-4 flex flex-col gap-2.5">
                  <button type="button" onClick={() => setActiveTab("Builder")} className="rounded-xl border border-slate-700 bg-slate-900/80 px-4 py-2.5 text-left text-sm font-medium hover:border-indigo-400">
                    Open Workout Builder
                  </button>
                  <button type="button" onClick={() => setActiveTab("Diet")} className="rounded-xl border border-slate-700 bg-slate-900/80 px-4 py-2.5 text-left text-sm font-medium hover:border-indigo-400">
                    Review Protein &amp; Macros
                  </button>
                  <button type="button" onClick={() => setActiveTab("Progress")} className="rounded-xl border border-slate-700 bg-slate-900/80 px-4 py-2.5 text-left text-sm font-medium hover:border-indigo-400">
                    Inspect Volume Analytics
                  </button>
                </div>
              </div>
            </div>
          </div>
        )}

        {activeTab === "Library" && (
          <div className="space-y-6">
            <SectionHeader
              eyebrow="Catalog"
              title="Exercise Library"
              subtitle="Filter movements by muscle group, add directly to Builder or Active Session."
            />
            <div className="flex flex-wrap gap-2">
              {["All", "Legs", "Chest", "Back", "Posterior", "Shoulders", "Core"].map((g) => (
                <button
                  key={g}
                  type="button"
                  onClick={() => handleFilterGroup(g)}
                  className={`rounded-xl px-3.5 py-1.5 text-xs font-semibold transition ${
                    groupFilter === g
                      ? "bg-indigo-600 text-white"
                      : "glass-card text-slate-300 hover:text-white"
                  }`}
                >
                  {g}
                </button>
              ))}
            </div>
            <div className="grid grid-cols-1 gap-4 md:grid-cols-2 xl:grid-cols-3">
              {filteredExercises.map((ex) => (
                <div key={ex.id} className="glass-card rounded-2xl p-5">
                  <div className="flex items-center justify-between">
                    <span className="rounded-md bg-indigo-500/15 px-2.5 py-0.5 text-xs font-semibold text-indigo-300">
                      {ex.group}
                    </span>
                    <span className="text-xs text-slate-400">{ex.level}</span>
                  </div>
                  <h3 className="mt-3 text-lg font-bold text-white">{ex.name}</h3>
                  <p className="mt-1 text-xs text-slate-400">
                    {ex.equipment} · Target {ex.sets} · Rest {ex.restSec}s
                  </p>
                  <div className="mt-4 flex gap-2">
                    <button
                      type="button"
                      onClick={() => handleAddLibraryToBuilder(ex)}
                      className="flex-1 rounded-xl border border-slate-700 bg-slate-900/80 py-2 text-xs font-semibold text-slate-200 transition hover:border-indigo-400 hover:text-white"
                    >
                      + Add to Builder
                    </button>
                    <button
                      type="button"
                      onClick={() => handleAddLibraryToActive(ex)}
                      className="rounded-xl bg-indigo-600/85 px-3 py-2 text-xs font-semibold text-white transition hover:bg-indigo-500"
                    >
                      + Active
                    </button>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}

        {activeTab === "Plans" && (
          <div className="space-y-6">
            <SectionHeader
              eyebrow="Programs"
              title="Training Plans"
              subtitle="Select a periodized split to drive your weekly schedule."
            />
            <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
              {plans.map((plan) => {
                const active = selectedPlan === plan.id;
                return (
                  <div
                    key={plan.id}
                    className={`glass-card rounded-2xl p-6 transition ${
                      active ? "border-indigo-400 ring-1 ring-indigo-400/50" : ""
                    }`}
                  >
                    <span className="text-xs font-semibold uppercase tracking-wider text-emerald-300">
                      {plan.days}
                    </span>
                    <h3 className="mt-2 text-xl font-bold text-white">{plan.title}</h3>
                    <p className="mt-2 text-sm text-slate-400">Focus: {plan.focus}</p>
                    <p className="mt-1 text-xs text-slate-400">Load profile: {plan.load}</p>
                    <button
                      type="button"
                      onClick={() => handleActivatePlan(plan.id)}
                      className={`mt-5 w-full rounded-xl py-2.5 text-sm font-semibold transition ${
                        active
                          ? "bg-emerald-500 text-slate-950"
                          : "bg-indigo-600 text-white hover:bg-indigo-500"
                      }`}
                    >
                      {active ? "Active Plan" : "Activate Plan"}
                    </button>
                  </div>
                );
              })}
            </div>
          </div>
        )}

        {activeTab === "Builder" && (
          <div className="space-y-6">
            <SectionHeader
              eyebrow="Studio"
              title="Session Builder"
              subtitle="Assemble custom sets and save directly to PostgreSQL."
              right={
                <div className="flex flex-wrap gap-2">
                  <button
                    type="button"
                    onClick={() => {
                      setActiveWorkoutId(null);
                      setBuilderTitle("New Custom Workout");
                      setBuilderExercises([]);
                    }}
                    className="rounded-xl border border-slate-700 bg-slate-900/80 px-3.5 py-2.5 text-xs font-semibold text-slate-200 hover:border-indigo-400"
                  >
                    + New Routine
                  </button>
                  <button
                    type="button"
                    onClick={() => handleStartSessionFromBuilder()}
                    className="rounded-xl bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-indigo-500"
                  >
                    Start in Active
                  </button>
                  <button
                    type="button"
                    disabled={savingWorkout}
                    onClick={() => persistBuilderState(builderTitle, builderExercises, activeWorkoutId)}
                    className="glow-pill rounded-xl bg-emerald-500 px-4 py-2.5 text-sm font-semibold text-slate-950 transition hover:bg-emerald-400 disabled:opacity-60"
                  >
                    {savingWorkout ? "Saving..." : "Save to Backend"}
                  </button>
                </div>
              }
            />
            <div className="glass-card space-y-4 rounded-2xl p-6">
              <input
                value={builderTitle}
                onChange={(e) => setBuilderTitle(e.target.value)}
                className="w-full rounded-xl border border-slate-700 bg-slate-900/80 px-4 py-2.5 text-base font-semibold text-white outline-none focus:border-indigo-400"
              />
              <div className="flex flex-col gap-2 sm:flex-row">
                <input
                  value={newMove}
                  onChange={(e) => setNewMove(e.target.value)}
                  placeholder="Add exercise (e.g. Bulgarian Split Squat — 3x10, 90s rest)"
                  className="flex-1 rounded-xl border border-slate-700 bg-slate-900/80 px-4 py-2.5 text-sm text-white outline-none focus:border-indigo-400"
                />
                <button
                  type="button"
                  onClick={handleAddBuilderExercise}
                  className="rounded-xl bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-indigo-500"
                >
                  Add
                </button>
              </div>
              <div className="space-y-2">
                {builderExercises.map((item, idx) => (
                  <div
                    key={`${item}-${idx}`}
                    className="flex items-center justify-between rounded-xl border border-slate-800 bg-slate-900/60 px-4 py-3 text-sm"
                  >
                    <span>{item}</span>
                    <button
                      type="button"
                      onClick={() => handleRemoveBuilderExercise(idx)}
                      className="text-xs text-rose-300 hover:text-rose-200"
                    >
                      Remove
                    </button>
                  </div>
                ))}
              </div>
            </div>

            {savedWorkouts.length > 0 && (
              <div className="glass-card space-y-3 rounded-2xl p-6">
                <h2 className="text-base font-semibold text-white">Saved Custom Workouts</h2>
                <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
                  {savedWorkouts.map((w) => (
                    <div
                      key={w.id}
                      className={`rounded-xl border px-4 py-3.5 ${
                        activeWorkoutId === w.id
                          ? "border-indigo-400/70 bg-indigo-500/10"
                          : "border-slate-800 bg-slate-900/65"
                      }`}
                    >
                      <div className="flex items-center justify-between gap-2">
                        <p className="font-semibold text-white">{w.title}</p>
                        <span className="text-xs text-slate-400">{w.exercises?.length || 0} moves</span>
                      </div>
                      <div className="mt-3 flex flex-wrap gap-2">
                        <button
                          type="button"
                          onClick={() => {
                            setActiveWorkoutId(w.id);
                            setBuilderTitle(w.title);
                            setBuilderExercises(w.exercises || []);
                          }}
                          className="rounded-lg border border-slate-700 px-2.5 py-1 text-xs font-semibold text-slate-200 hover:border-indigo-400"
                        >
                          Load
                        </button>
                        <button
                          type="button"
                          onClick={() => handleStartSessionFromBuilder(w)}
                          className="rounded-lg bg-indigo-600 px-2.5 py-1 text-xs font-semibold text-white hover:bg-indigo-500"
                        >
                          Launch Active
                        </button>
                        <button
                          type="button"
                          onClick={() => handleDeleteCustomWorkout(w.id)}
                          className="rounded-lg px-2.5 py-1 text-xs font-semibold text-rose-300 hover:text-rose-200"
                        >
                          Delete
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}
          </div>
        )}

        {activeTab === "Schedule" && (
          <div className="space-y-6">
            <SectionHeader
              eyebrow="Calendar"
              title="Weekly Schedule"
              subtitle="Add, complete, and manage your training sessions."
            />
            <div className="glass-card flex flex-col gap-2 rounded-2xl p-4 sm:flex-row">
              <input
                value={newSchedTitle}
                onChange={(e) => setNewSchedTitle(e.target.value)}
                placeholder="Session name (e.g. Heavy Squats & Core)"
                className="flex-1 rounded-xl border border-slate-700 bg-slate-900/80 px-3.5 py-2 text-sm text-white outline-none focus:border-indigo-400"
              />
              <input
                type="date"
                value={newSchedDate}
                onChange={(e) => setNewSchedDate(e.target.value)}
                className="rounded-xl border border-slate-700 bg-slate-900/80 px-3.5 py-2 text-sm text-white outline-none focus:border-indigo-400"
              />
              <input
                value={newSchedTime}
                onChange={(e) => setNewSchedTime(e.target.value)}
                placeholder="07:00 AM"
                className="w-28 rounded-xl border border-slate-700 bg-slate-900/80 px-3 py-2 text-sm text-white outline-none focus:border-indigo-400"
              />
              <button
                type="button"
                onClick={handleAddSchedule}
                className="rounded-xl bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-500"
              >
                + Schedule
              </button>
            </div>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-3">
              {scheduleDays.map((d) => (
                <div key={d.id || `${d.day}-${d.session}`} className="glass-card rounded-2xl p-5">
                  <div className="flex items-center justify-between">
                    <span className="text-sm font-bold text-indigo-300">
                      {d.day} {d.date ? `· ${d.date}` : ""}
                    </span>
                    <span
                      className={`rounded-md px-2 py-0.5 text-xs font-semibold ${
                        d.status === "Completed"
                          ? "bg-emerald-500/15 text-emerald-300"
                          : d.status === "Today"
                          ? "bg-indigo-500/25 text-indigo-200"
                          : "bg-slate-800 text-slate-300"
                      }`}
                    >
                      {d.status}
                    </span>
                  </div>
                  <h3 className="mt-3 text-lg font-bold text-white">{d.session}</h3>
                  <p className="mt-1 text-xs text-slate-400">{d.time}</p>
                  {d.id ? (
                    <div className="mt-4 flex gap-2">
                      <button
                        type="button"
                        onClick={() => handleCycleScheduleStatus(d)}
                        className="rounded-lg border border-slate-700 px-2.5 py-1 text-xs font-semibold text-emerald-300 hover:border-emerald-400"
                      >
                        {d.status === "Completed" ? "Reopen" : "Mark Completed"}
                      </button>
                      <button
                        type="button"
                        onClick={() => handleDeleteSchedule(d.id)}
                        className="rounded-lg px-2.5 py-1 text-xs font-semibold text-rose-300 hover:text-rose-200"
                      >
                        Remove
                      </button>
                    </div>
                  ) : null}
                </div>
              ))}
            </div>
          </div>
        )}

        {activeTab === "Active" && (
          <div className="space-y-6">
            <SectionHeader
              eyebrow="Live Tracker"
              title={`${activeSessionTitle} & Rest Timer`}
              subtitle="Completing a set saves to PostgreSQL and auto-starts its rest countdown."
              right={
                <button
                  type="button"
                  onClick={handleCompleteActiveSession}
                  className="glow-pill rounded-xl bg-emerald-500 px-4 py-2.5 text-sm font-semibold text-slate-950 transition hover:bg-emerald-400"
                >
                  Complete Session
                </button>
              }
            />

            {/* Rest Timer Console */}
            <div className="glass-card flex flex-col gap-4 rounded-2xl p-6 lg:flex-row lg:items-center lg:justify-between">
              <div>
                <p className="text-xs font-semibold uppercase tracking-widest text-emerald-300">
                  Recovery Timer
                </p>
                <div className="mt-1 flex items-baseline gap-3">
                  <span className="text-5xl font-black tabular-nums tracking-tight text-white">
                    {formatClock(restRemaining)}
                  </span>
                  <span className="text-xs text-slate-400">
                    Target: {restPreset}s · {restRunning ? "Counting down" : "Paused"}
                  </span>
                </div>
              </div>

              <div className="flex flex-wrap items-center gap-2">
                {[60, 90, 120, 180].map((sec) => (
                  <button
                    key={sec}
                    type="button"
                    onClick={() => startRestTimer(sec)}
                    className={`rounded-xl px-3.5 py-2 text-xs font-semibold tabular-nums transition ${
                      restPreset === sec
                        ? "bg-indigo-600 text-white"
                        : "border border-slate-700 bg-slate-900/80 text-slate-200 hover:border-indigo-400"
                    }`}
                  >
                    {sec}s
                  </button>
                ))}
                <button
                  type="button"
                  onClick={() => setRestRunning((r) => !r)}
                  className="rounded-xl bg-emerald-500 px-4 py-2 text-xs font-bold text-slate-950 hover:bg-emerald-400"
                >
                  {restRunning ? "Pause" : "Start"}
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setRestRunning(false);
                    setRestRemaining(restPreset);
                  }}
                  className="rounded-xl border border-slate-700 bg-slate-900/80 px-3.5 py-2 text-xs font-semibold text-slate-200 hover:border-slate-500"
                >
                  Reset
                </button>
              </div>
            </div>

            <div className="glass-card flex flex-col gap-2 rounded-2xl p-4 sm:flex-row">
              <input
                value={newSetName}
                onChange={(e) => setNewSetName(e.target.value)}
                placeholder="Add exercise to active session (e.g. Barbell Back Squat)"
                className="flex-1 rounded-xl border border-slate-700 bg-slate-900/80 px-3.5 py-2 text-sm text-white outline-none focus:border-indigo-400"
              />
              <input
                value={newSetWeight}
                onChange={(e) => setNewSetWeight(e.target.value)}
                placeholder="60 kg"
                className="w-24 rounded-xl border border-slate-700 bg-slate-900/80 px-3 py-2 text-sm text-white outline-none focus:border-indigo-400"
              />
              <input
                value={newSetReps}
                onChange={(e) => setNewSetReps(e.target.value)}
                placeholder="10"
                className="w-20 rounded-xl border border-slate-700 bg-slate-900/80 px-3 py-2 text-sm text-white outline-none focus:border-indigo-400"
              />
              <input
                value={newSetRest}
                onChange={(e) => setNewSetRest(e.target.value)}
                placeholder="90s"
                className="w-20 rounded-xl border border-slate-700 bg-slate-900/80 px-3 py-2 text-sm text-white outline-none focus:border-indigo-400"
              />
              <button
                type="button"
                onClick={handleAddActiveSet}
                className="rounded-xl bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-500"
              >
                + Add Set
              </button>
            </div>

            <div className="glass-card space-y-3 rounded-2xl p-6">
              {activeSets.length === 0 ? (
                <p className="text-sm text-slate-400">
                  No active sets right now. Add a set above or launch a workout from Builder / Library.
                </p>
              ) : (
                activeSets.map((s) => (
                  <div
                    key={s.id}
                    className={`flex flex-wrap items-center justify-between gap-3 rounded-xl border px-4 py-3.5 transition ${
                      s.done
                        ? "border-emerald-500/40 bg-emerald-500/10"
                        : "border-slate-800 bg-slate-900/70"
                    }`}
                  >
                    <div>
                      <p className="font-semibold text-white">{s.name}</p>
                      <p className="text-xs text-slate-400">
                        {s.weight} · {s.reps} reps · Rest {s.restSec}s
                      </p>
                    </div>
                    <div className="flex items-center gap-2">
                      <button
                        type="button"
                        onClick={() => startRestTimer(s.restSec)}
                        className="rounded-lg border border-slate-700 bg-slate-900 px-3 py-1.5 text-xs font-semibold text-indigo-300 hover:border-indigo-400"
                      >
                        Rest {s.restSec}s
                      </button>
                      <button
                        type="button"
                        onClick={() => handleToggleSet(s)}
                        className={`rounded-lg px-3.5 py-1.5 text-xs font-semibold ${
                          s.done
                            ? "bg-emerald-500 text-slate-950"
                            : "bg-indigo-600 text-white hover:bg-indigo-500"
                        }`}
                      >
                        {s.done ? "Completed" : "Mark Done"}
                      </button>
                      <button
                        type="button"
                        onClick={() => handleRemoveActiveSet(s.id)}
                        className="rounded-lg px-2 py-1.5 text-xs text-rose-300 hover:text-rose-200"
                      >
                        Remove
                      </button>
                    </div>
                  </div>
                ))
              )}
            </div>
          </div>
        )}

        {activeTab === "Goals" && (
          <div className="space-y-6">
            <SectionHeader
              eyebrow="Targets"
              title="Performance Goals"
              subtitle="Track and update progress toward volume, adherence, and nutrition targets."
            />
            <div className="glass-card flex flex-col gap-2 rounded-2xl p-4 sm:flex-row">
              <input
                value={newGoalLabel}
                onChange={(e) => setNewGoalLabel(e.target.value)}
                placeholder="New goal (e.g. Bench Press 100 kg)"
                className="flex-1 rounded-xl border border-slate-700 bg-slate-900/80 px-3.5 py-2 text-sm text-white outline-none focus:border-indigo-400"
              />
              <input
                type="number"
                value={newGoalTarget}
                onChange={(e) => setNewGoalTarget(e.target.value)}
                placeholder="Target"
                className="w-28 rounded-xl border border-slate-700 bg-slate-900/80 px-3 py-2 text-sm text-white outline-none focus:border-indigo-400"
              />
              <select
                value={newGoalUnit}
                onChange={(e) => setNewGoalUnit(e.target.value)}
                className="rounded-xl border border-slate-700 bg-slate-900/80 px-3 py-2 text-sm text-white outline-none focus:border-indigo-400"
              >
                <option value="kg">kg</option>
                <option value="sessions">sessions</option>
                <option value="g">g</option>
                <option value="reps">reps</option>
              </select>
              <button
                type="button"
                onClick={handleCreateGoal}
                className="rounded-xl bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-500"
              >
                + Add Goal
              </button>
            </div>
            <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
              {goals.map((g) => {
                const pct = Math.min(100, Math.round((Number(g.current) / Math.max(1, Number(g.target))) * 100));
                return (
                  <div key={g.id} className="glass-card rounded-2xl p-5">
                    <div className="flex items-start justify-between gap-2">
                      <p className="text-sm font-semibold text-white">{g.label}</p>
                      <button
                        type="button"
                        onClick={() => handleDeleteGoal(g.id)}
                        className="text-xs text-rose-300 hover:text-rose-200"
                      >
                        Remove
                      </button>
                    </div>
                    <p className="mt-2 text-2xl font-bold tabular-nums text-indigo-300">
                      {g.current} / {g.target} {g.unit}
                    </p>
                    <div className="mt-4 h-2.5 w-full overflow-hidden rounded-full bg-slate-800">
                      <div
                        className="h-full rounded-full bg-gradient-to-r from-indigo-500 to-emerald-400"
                        style={{ width: `${pct}%` }}
                      />
                    </div>
                    <p className="mt-2 text-xs text-slate-400">{pct}% complete</p>
                    <div className="mt-3 flex gap-2">
                      <input
                        type="number"
                        value={goalInputs[g.id] ?? ""}
                        onChange={(e) => setGoalInputs((prev) => ({ ...prev, [g.id]: e.target.value }))}
                        placeholder="New value"
                        className="w-full rounded-lg border border-slate-700 bg-slate-900/80 px-2.5 py-1.5 text-xs text-white outline-none focus:border-indigo-400"
                      />
                      <button
                        type="button"
                        onClick={() => handleUpdateGoalValue(g)}
                        className="rounded-lg bg-indigo-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-indigo-500"
                      >
                        Update
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        )}

        {activeTab === "Diet" && (
          <div className="space-y-6">
            <SectionHeader
              eyebrow="Nutrition"
              title="Diet & Macros"
              subtitle="Log daily meals and hydration; persisted in PostgreSQL."
              right={
                <div className="flex gap-2">
                  <button
                    type="button"
                    onClick={() => handleLogWater(250)}
                    className="rounded-xl border border-cyan-400/35 bg-cyan-500/15 px-3.5 py-2 text-xs font-semibold text-cyan-200 hover:bg-cyan-500/25"
                  >
                    +250 ml Water ({dietSummary.waterMl || 0} ml)
                  </button>
                  <button
                    type="button"
                    onClick={() => handleLogWater(500)}
                    className="rounded-xl border border-cyan-400/35 bg-cyan-500/15 px-3.5 py-2 text-xs font-semibold text-cyan-200 hover:bg-cyan-500/25"
                  >
                    +500 ml
                  </button>
                </div>
              }
            />
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
              <KpiCard label="Calories" value={`${Number(dietSummary.calories || 0).toLocaleString()} kcal`} badge="On target" accent="text-white" />
              <KpiCard label="Protein" value={`${dietSummary.proteinG} g`} accent="text-emerald-400" />
              <KpiCard label="Carbs" value={`${dietSummary.carbsG} g`} accent="text-indigo-300" />
              <KpiCard label="Fats" value={`${dietSummary.fatsG} g`} accent="text-amber-300" />
            </div>
            <div className="glass-card flex flex-wrap gap-2 rounded-2xl p-4">
              <select
                value={mealType}
                onChange={(e) => setMealType(e.target.value)}
                className="rounded-xl border border-slate-700 bg-slate-900/80 px-3 py-2 text-sm text-white outline-none focus:border-indigo-400"
              >
                <option value="BREAKFAST">Breakfast</option>
                <option value="LUNCH">Lunch</option>
                <option value="DINNER">Dinner</option>
                <option value="SNACK">Snack</option>
              </select>
              <input
                value={mealName}
                onChange={(e) => setMealName(e.target.value)}
                placeholder="Food / Meal name"
                className="min-w-[180px] flex-1 rounded-xl border border-slate-700 bg-slate-900/80 px-3.5 py-2 text-sm text-white outline-none focus:border-indigo-400"
              />
              <input type="number" value={mealCalories} onChange={(e) => setMealCalories(e.target.value)} placeholder="kcal" className="w-24 rounded-xl border border-slate-700 bg-slate-900/80 px-3 py-2 text-sm text-white outline-none focus:border-indigo-400" />
              <input type="number" value={mealProtein} onChange={(e) => setMealProtein(e.target.value)} placeholder="P (g)" className="w-20 rounded-xl border border-slate-700 bg-slate-900/80 px-3 py-2 text-sm text-white outline-none focus:border-indigo-400" />
              <input type="number" value={mealCarbs} onChange={(e) => setMealCarbs(e.target.value)} placeholder="C (g)" className="w-20 rounded-xl border border-slate-700 bg-slate-900/80 px-3 py-2 text-sm text-white outline-none focus:border-indigo-400" />
              <input type="number" value={mealFats} onChange={(e) => setMealFats(e.target.value)} placeholder="F (g)" className="w-20 rounded-xl border border-slate-700 bg-slate-900/80 px-3 py-2 text-sm text-white outline-none focus:border-indigo-400" />
              <button
                type="button"
                onClick={handleLogMeal}
                className="rounded-xl bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-500"
              >
                + Log Meal
              </button>
            </div>
            {Array.isArray(dietSummary.meals) && dietSummary.meals.length > 0 && (
              <div className="glass-card space-y-2.5 rounded-2xl p-6">
                <h2 className="text-base font-semibold text-white">Today&apos;s Meals</h2>
                {dietSummary.meals.map((m) => (
                  <div key={m.id} className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-slate-800 bg-slate-900/65 px-4 py-3 text-sm">
                    <div>
                      <p className="font-semibold text-white">{m.foodName}</p>
                      <p className="text-xs text-slate-400">
                        {m.mealType} · {m.calories} kcal · P {m.proteinG}g / C {m.carbsG}g / F {m.fatsG}g
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => handleDeleteMeal(m.id)}
                      className="text-xs text-rose-300 hover:text-rose-200"
                    >
                      Remove
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}

        {activeTab === "Reminders" && (
          <div className="space-y-6">
            <SectionHeader
              eyebrow="Alerts"
              title="Reminders"
              subtitle="Create and toggle hydration, mobility, and check-in prompts."
            />
            <div className="glass-card flex flex-col gap-2 rounded-2xl p-4 sm:flex-row">
              <input
                value={newReminderTitle}
                onChange={(e) => setNewReminderTitle(e.target.value)}
                placeholder="New reminder (e.g. Creatine 5g post-workout)"
                className="flex-1 rounded-xl border border-slate-700 bg-slate-900/80 px-3.5 py-2 text-sm text-white outline-none focus:border-indigo-400"
              />
              <input
                value={newReminderTime}
                onChange={(e) => setNewReminderTime(e.target.value)}
                placeholder="08:00 AM"
                className="w-28 rounded-xl border border-slate-700 bg-slate-900/80 px-3 py-2 text-sm text-white outline-none focus:border-indigo-400"
              />
              <button
                type="button"
                onClick={handleCreateReminder}
                className="rounded-xl bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-500"
              >
                + Add Reminder
              </button>
            </div>
            <div className="glass-card space-y-3 rounded-2xl p-6">
              {reminders.map((r) => (
                <div
                  key={r.id}
                  className="flex items-center justify-between rounded-xl border border-slate-800 bg-slate-900/70 px-4 py-3.5"
                >
                  <div>
                    <p className="font-semibold text-white">{r.title}</p>
                    <p className="text-xs text-slate-400">{r.time}</p>
                  </div>
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => handleToggleReminder(r)}
                      className={`rounded-lg px-3 py-1.5 text-xs font-semibold ${
                        r.enabled
                          ? "bg-emerald-500/20 text-emerald-300"
                          : "bg-slate-800 text-slate-400"
                      }`}
                    >
                      {r.enabled ? "Enabled" : "Off"}
                    </button>
                    <button
                      type="button"
                      onClick={() => handleDeleteReminder(r.id)}
                      className="text-xs text-rose-300 hover:text-rose-200"
                    >
                      Remove
                    </button>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}

        {activeTab === "Progress" && (
          <div className="space-y-6">
            <SectionHeader
              eyebrow="Analytics"
              title="Progress"
              subtitle="Weekly training volume and strength trends."
            />
            <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
              <KpiCard label="4-week volume gain" value={progressSummary.volumeGain} badge="Trend" accent="text-emerald-400" />
              <KpiCard label="Sessions completed" value={progressSummary.sessionsCompleted} accent="text-white" />
              <KpiCard label="Avg. session RPE" value={progressSummary.avgRpe} accent="text-indigo-300" />
            </div>
            <div className="glass-card rounded-2xl p-6">
              <div className="mb-5 flex items-center justify-between">
                <h2 className="text-base font-semibold text-white">Weekly volume (kg)</h2>
                <span className="text-xs text-slate-400">Last 4 weeks</span>
              </div>
              <div className="h-80 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={progressSummary.volumeData || VOLUME_DATA} margin={{ top: 10, right: 16, left: 0, bottom: 4 }}>
                    <defs>
                      <linearGradient id="weeklyVolumeGrad" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="0%" stopColor="#818cf8" stopOpacity={0.98} />
                        <stop offset="100%" stopColor="#4f46e5" stopOpacity={0.85} />
                      </linearGradient>
                    </defs>
                    <CartesianGrid vertical={false} strokeDasharray="4 4" stroke="rgba(148, 163, 184, 0.14)" />
                    <XAxis dataKey="week" axisLine={{ stroke: "rgba(148, 163, 184, 0.2)" }} tickLine={false} tick={{ fill: "#94a3b8", fontSize: 12 }} />
                    <YAxis axisLine={{ stroke: "rgba(148, 163, 184, 0.2)" }} tickLine={false} tick={{ fill: "#94a3b8", fontSize: 12 }} />
                    <Tooltip
                      cursor={{ fill: "rgba(99, 102, 241, 0.08)" }}
                      contentStyle={{
                        backgroundColor: "#0f172a",
                        border: "1px solid rgba(148, 163, 184, 0.25)",
                        borderRadius: "12px",
                        color: "#f8fafc",
                        fontSize: "12px",
                      }}
                      formatter={(value) => [`${value} kg`, "Volume"]}
                    />
                    <Bar dataKey="volume" fill="url(#weeklyVolumeGrad)" radius={[8, 8, 0, 0]} maxBarSize={120} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>
          </div>
        )}

        {activeTab === "Profile" && (
          <div className="space-y-6">
            <SectionHeader
              eyebrow="Account"
              title="Member Profile"
              subtitle="Training units, preferences, and connected workspace."
              right={
                <button
                  type="button"
                  onClick={handleSaveProfile}
                  className="glow-pill rounded-xl bg-emerald-500 px-4 py-2.5 text-sm font-semibold text-slate-950 transition hover:bg-emerald-400"
                >
                  Save Profile
                </button>
              }
            />
            <div className="glass-card grid grid-cols-1 gap-4 rounded-2xl p-6 sm:grid-cols-2 xl:grid-cols-4">
              <div>
                <p className="text-xs uppercase tracking-wider text-slate-400">Member</p>
                <input
                  value={memberUser.fullName || ""}
                  onChange={(e) => setMemberUser((u) => ({ ...u, fullName: e.target.value }))}
                  className="mt-1.5 w-full rounded-xl border border-slate-700 bg-slate-900/80 px-3 py-2 text-sm font-semibold text-white outline-none focus:border-indigo-400"
                />
              </div>
              <div>
                <p className="text-xs uppercase tracking-wider text-slate-400">Email</p>
                <p className="mt-2.5 text-base font-semibold text-white">{memberUser.email || "alex@example.com"}</p>
              </div>
              <div>
                <p className="text-xs uppercase tracking-wider text-slate-400">Units</p>
                <select
                  value={memberUser.preferredUnit || "METRIC"}
                  onChange={(e) => setMemberUser((u) => ({ ...u, preferredUnit: e.target.value }))}
                  className="mt-1.5 w-full rounded-xl border border-slate-700 bg-slate-900/80 px-3 py-2 text-sm font-semibold text-emerald-300 outline-none focus:border-indigo-400"
                >
                  <option value="METRIC">Metric (kg / kcal)</option>
                  <option value="IMPERIAL">Imperial (lbs / kcal)</option>
                </select>
              </div>
              <div>
                <p className="text-xs uppercase tracking-wider text-slate-400">Default Rest (sec)</p>
                <input
                  type="number"
                  value={memberUser.defaultRestSeconds ?? 90}
                  onChange={(e) => setMemberUser((u) => ({ ...u, defaultRestSeconds: e.target.value }))}
                  className="mt-1.5 w-full rounded-xl border border-slate-700 bg-slate-900/80 px-3 py-2 text-sm font-semibold text-indigo-300 outline-none focus:border-indigo-400"
                />
              </div>
            </div>
          </div>
        )}
      </main>

      <footer className="relative z-10 w-full border-t border-slate-800/70 bg-slate-950/60 px-4 py-2.5 text-xs text-slate-400 backdrop-blur-md sm:px-6 lg:px-8">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span>API Contract: `src/api/workoutApi.js`</span>
          <span className="text-indigo-300">{apiBanner}</span>
        </div>
      </footer>
    </div>
  );
}
