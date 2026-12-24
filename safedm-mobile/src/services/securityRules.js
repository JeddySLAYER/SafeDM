import AsyncStorage from "@react-native-async-storage/async-storage";
import { apiRequest } from "../api/client";

const RULES_KEY = "safedm_security_rules";

export const DEFAULT_SECURITY_FLAGS = Object.freeze({
  security_center: true,
  url_analysis: true,
  qr_scanner: true,
  file_analysis: true,
  apk_analysis: false,
  leak_checks: false,
  dns_protection: false,
});

function normalizeFlags(value) {
  if (!value || typeof value !== "object") return { ...DEFAULT_SECURITY_FLAGS };
  return Object.keys(DEFAULT_SECURITY_FLAGS).reduce((flags, key) => {
    flags[key] = value[key] === undefined
      ? DEFAULT_SECURITY_FLAGS[key]
      : value[key] === true;
    return flags;
  }, {});
}

export async function getStoredSecurityRules() {
  try {
    const raw = await AsyncStorage.getItem(RULES_KEY);
    if (!raw) {
      return {
        version: null,
        flags: { ...DEFAULT_SECURITY_FLAGS },
        officialApps: [],
        knownFileHashes: [],
      };
    }
    const parsed = JSON.parse(raw);
    return {
      version: parsed?.version || null,
      flags: normalizeFlags(parsed?.feature_flags),
      officialApps: Array.isArray(parsed?.official_apps) ? parsed.official_apps : [],
      knownFileHashes: Array.isArray(parsed?.known_file_hashes) ? parsed.known_file_hashes : [],
    };
  } catch {
    return {
      version: null,
      flags: { ...DEFAULT_SECURITY_FLAGS },
      officialApps: [],
      knownFileHashes: [],
    };
  }
}

export async function refreshSecurityRules() {
  const manifest = await apiRequest("/rules/latest");
  const rules = {
    version: manifest?.version || null,
    feature_flags: normalizeFlags(manifest?.feature_flags),
    official_apps: Array.isArray(manifest?.official_apps) ? manifest.official_apps : [],
    known_file_hashes: Array.isArray(manifest?.known_file_hashes) ? manifest.known_file_hashes : [],
    blocklists: manifest?.blocklists || {},
    rollout: manifest?.rollout || { stage: "canary", percentage: 0 },
    updated_at: manifest?.updated_at || null,
  };
  await AsyncStorage.setItem(RULES_KEY, JSON.stringify(rules));
  return {
    version: rules.version,
    flags: rules.feature_flags,
    officialApps: rules.official_apps,
    knownFileHashes: rules.known_file_hashes,
    blocklists: rules.blocklists,
    rollout: rules.rollout,
    updatedAt: rules.updated_at,
  };
}

export async function loadSecurityRules() {
  const stored = await getStoredSecurityRules();
  try {
    return await refreshSecurityRules();
  } catch {
    return stored;
  }
}

export function isSecurityFlagEnabled(flags, key) {
  return flags?.[key] === true;
}
