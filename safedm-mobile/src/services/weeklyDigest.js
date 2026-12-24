import AsyncStorage from "@react-native-async-storage/async-storage";

const WEEKLY_KEY = "safedm_weekly_stats";
const WEEKLY_SEEN_KEY = "safedm_weekly_seen";

function getWeekStart() {
  const now = new Date();
  const day = now.getDay();
  const diff = (day === 0 ? -6 : 1) - day;
  const monday = new Date(now);
  monday.setHours(0, 0, 0, 0);
  monday.setDate(now.getDate() + diff);
  return monday.getTime();
}

export async function recordAlertEvent(alert) {
  try {
    const weekStart = getWeekStart();
    const raw = await AsyncStorage.getItem(WEEKLY_KEY);
    let data = raw ? JSON.parse(raw) : {};
    if (data.weekStart !== weekStart) {
      data = { weekStart, total: 0, high: 0, scenarios: {} };
    }
    data.total += 1;
    if (alert?.level === "high") data.high += 1;
    const scenario = alert?.scenarioId || alert?.source || "unknown";
    data.scenarios[scenario] = (data.scenarios[scenario] || 0) + 1;
    await AsyncStorage.setItem(WEEKLY_KEY, JSON.stringify(data));
  } catch {
    // ignore
  }
}

export async function getWeeklyDigest() {
  try {
    const weekStart = getWeekStart();
    const raw = await AsyncStorage.getItem(WEEKLY_KEY);
    if (!raw) return null;
    const data = JSON.parse(raw);
    if (data.weekStart !== weekStart) return null;
    const entries = Object.entries(data.scenarios || {}).sort((a, b) => b[1] - a[1]);
    const topScenario = entries[0];
    return {
      total: data.total || 0,
      high: data.high || 0,
      topScenario: topScenario ? topScenario[0] : null,
      topCount: topScenario ? topScenario[1] : 0,
    };
  } catch {
    return null;
  }
}

export async function shouldShowWeeklyDigest() {
  try {
    const lastSeen = Number(await AsyncStorage.getItem(WEEKLY_SEEN_KEY)) || 0;
    const weekStart = getWeekStart();
    return lastSeen < weekStart;
  } catch {
    return false;
  }
}

export async function markWeeklyDigestSeen() {
  try {
    await AsyncStorage.setItem(WEEKLY_SEEN_KEY, String(getWeekStart()));
  } catch {
    // ignore
  }
}
