import { DEFAULT_API_BASE } from "./config.js";
import { isOriginAllowed } from "./permissions.js";
import { getApiBase } from "./storage.js";

export class ApiError extends Error {
  constructor(message, status = 0) {
    super(message);
    this.name = "ApiError";
    this.status = status;
  }
}

/** Valide une adresse d'API : HTTPS, ou HTTP seulement en local. */
export function parseApiBase(value) {
  const clean = String(value || "").trim().replace(/\/+$/, "");
  let parsed;
  try {
    parsed = new URL(clean);
  } catch {
    return null;
  }
  const local = ["localhost", "127.0.0.1", "[::1]"].includes(parsed.hostname);
  return parsed.protocol === "https:" || local ? clean : null;
}

async function baseUrl() {
  const base = parseApiBase((await getApiBase()) || DEFAULT_API_BASE);
  if (!base) throw new ApiError("L’adresse du serveur est invalide : corrigez-la dans les paramètres.");
  return base;
}

function detailText(detail) {
  if (typeof detail === "string") return detail;
  if (Array.isArray(detail)) return detail.map((d) => d.msg || JSON.stringify(d)).join(" · ");
  return "Le serveur a refusé la demande.";
}

/** Appel JSON au serveur SafeDM. Aucun compte : l'extension n'envoie ni jeton ni identifiant. */
export async function post(path, body, timeoutMs = 20000) {
  const base = await baseUrl();
  // Sans autorisation d'hôte Chrome bloque le fetch en silence : on le dit clairement.
  if (!(await isOriginAllowed(base))) {
    throw new ApiError("Chrome n’a pas autorisé ce serveur : ouvrez les paramètres de SafeDM pour l’accorder.");
  }
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    const response = await fetch(`${base}/${path.replace(/^\/+/, "")}`, {
      method: "POST",
      headers: { Accept: "application/json", "Content-Type": "application/json" },
      body: JSON.stringify(body),
      signal: controller.signal,
    });
    const data = await response.json().catch(() => null);
    if (!response.ok) {
      const message = response.status === 429
        ? "Trop de vérifications à la suite : patientez une minute."
        : detailText(data?.detail);
      throw new ApiError(message, response.status);
    }
    return data;
  } catch (error) {
    if (error instanceof ApiError) throw error;
    if (error?.name === "AbortError") throw new ApiError("Le serveur met trop de temps à répondre.", 408);
    throw new ApiError("Impossible de joindre le serveur. Vérifiez la connexion.");
  } finally {
    clearTimeout(timer);
  }
}
