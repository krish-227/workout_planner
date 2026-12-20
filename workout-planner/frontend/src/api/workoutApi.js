const API_BASE =
  (typeof process !== "undefined" && process.env && process.env.REACT_APP_API_URL) ||
  "http://localhost:5000/api";

function getToken() {
  return localStorage.getItem("wp_token") || "";
}

function getRefreshToken() {
  return localStorage.getItem("wp_refresh_token") || "";
}

async function tryRefreshToken() {
  const refreshToken = getRefreshToken();
  if (!refreshToken) return false;
  try {
    const res = await fetch(`${API_BASE}/auth/refresh`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ refreshToken }),
    });
    if (!res.ok) return false;
    const data = await res.json();
    if (data?.token) {
      localStorage.setItem("wp_token", data.token);
      if (data.refreshToken) {
        localStorage.setItem("wp_refresh_token", data.refreshToken);
      }
      return true;
    }
    return false;
  } catch {
    return false;
  }
}

async function request(path, options = {}, retried = false) {
  const token = getToken();
  const res = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...(options.headers || {}),
    },
  });

  if (res.status === 401 && !retried && !path.startsWith("/auth/")) {
    const refreshed = await tryRefreshToken();
    if (refreshed) {
      return request(path, options, true);
    }
  }

  if (!res.ok) {
    const body = await res.json().catch(() => ({}));
    const err = new Error(body.message || `API ${res.status}`);
    err.status = res.status;
    throw err;
  }
  return res.json();
}

export const workoutApi = {
  // Auth
  login: (credentials) =>
    request("/auth/login", { method: "POST", body: JSON.stringify(credentials) }),
  register: (payload) =>
    request("/auth/register", { method: "POST", body: JSON.stringify(payload) }),

  // Dashboard & Progress
  getProgressSummary: () => request("/progress/summary"),

  // Exercises
  getExercises: (group = "All") =>
    request(`/exercises${group && group !== "All" ? `?group=${encodeURIComponent(group)}` : ""}`),

  // Plans
  getPlans: () => request("/plans"),
  activatePlan: (planId) =>
    request("/plans/activate", { method: "POST", body: JSON.stringify({ planId }) }),

  // Builder (Custom Workouts)
  getCustomWorkouts: () => request("/workouts/custom"),
  saveCustomWorkout: (payload) =>
    request("/workouts/custom", { method: "POST", body: JSON.stringify(payload) }),
  deleteCustomWorkout: (workoutId) =>
    request(`/workouts/custom/${workoutId}`, { method: "DELETE" }),

  // Active Session
  getActiveSets: () => request("/sessions/active"),
  getActiveSessionDetail: () => request("/sessions/active/detail"),
  startActiveSession: (payload) =>
    request("/sessions/active/start", { method: "POST", body: JSON.stringify(payload || {}) }),
  addActiveSet: (payload) =>
    request("/sessions/active/sets", { method: "POST", body: JSON.stringify(payload) }),
  removeActiveSet: (setId) =>
    request(`/sessions/active/sets/${setId}`, { method: "DELETE" }),
  toggleSetComplete: (setId, done) =>
    request(`/sessions/active/sets/${setId}`, {
      method: "PATCH",
      body: JSON.stringify({ done }),
    }),
  completeActiveSession: (payload) =>
    request("/sessions/active/complete", { method: "POST", body: JSON.stringify(payload || {}) }),

  // Goals
  getGoals: () => request("/goals"),
  createGoal: (payload) =>
    request("/goals", { method: "POST", body: JSON.stringify(payload) }),
  updateGoal: (goalId, payload) =>
    request(`/goals/${goalId}`, { method: "PATCH", body: JSON.stringify(payload) }),
  deleteGoal: (goalId) =>
    request(`/goals/${goalId}`, { method: "DELETE" }),

  // Reminders
  getReminders: () => request("/reminders"),
  createReminder: (payload) =>
    request("/reminders", { method: "POST", body: JSON.stringify(payload) }),
  toggleReminder: (reminderId, enabled) =>
    request(`/reminders/${reminderId}`, {
      method: "PATCH",
      body: JSON.stringify({ enabled }),
    }),
  deleteReminder: (reminderId) =>
    request(`/reminders/${reminderId}`, { method: "DELETE" }),

  // Schedule
  getSchedule: () => request("/schedule"),
  createSchedule: (payload) =>
    request("/schedule", { method: "POST", body: JSON.stringify(payload) }),
  updateScheduleStatus: (scheduleId, status) =>
    request(`/schedule/${scheduleId}/status`, {
      method: "PATCH",
      body: JSON.stringify({ status }),
    }),
  deleteSchedule: (scheduleId) =>
    request(`/schedule/${scheduleId}`, { method: "DELETE" }),

  // Diet & Water
  getDietSummary: () => request("/diet/summary"),
  logMeal: (payload) =>
    request("/diet/meals", { method: "POST", body: JSON.stringify(payload) }),
  deleteMeal: (mealId) =>
    request(`/diet/meals/${mealId}`, { method: "DELETE" }),
  logWater: (amountMl) =>
    request("/diet/water", { method: "POST", body: JSON.stringify({ amountMl }) }),

  // Profile
  getProfile: () => request("/profile"),
  updateProfile: (payload) =>
    request("/profile", { method: "PUT", body: JSON.stringify(payload) }),
};
