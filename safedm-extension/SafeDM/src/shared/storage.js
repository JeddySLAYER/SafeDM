import { STORAGE_KEYS } from "./config.js";

export async function getApiBase() {
  const data = await chrome.storage.local.get(STORAGE_KEYS.apiBase);
  return data[STORAGE_KEYS.apiBase] || null;
}

export async function setApiBase(url) {
  if (!url) {
    await chrome.storage.local.remove(STORAGE_KEYS.apiBase);
    return;
  }
  await chrome.storage.local.set({ [STORAGE_KEYS.apiBase]: url.replace(/\/+$/, "") });
}

/** Efface tout ce que l'extension a mémorisé (l'ancienne version gardait aussi un compte et un jeton). */
export async function clearAll() {
  await chrome.storage.local.clear();
}
