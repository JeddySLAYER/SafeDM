import { detectLookalike } from "./domainLookalike";

const SHORTENERS = new Set([
  "bit.ly",
  "tinyurl.com",
  "t.co",
  "goo.gl",
  "ow.ly",
  "is.gd",
  "cutt.ly",
  "buff.ly",
]);

const RISKY_TLDS = new Set([".zip", ".mov", ".click", ".top", ".xyz", ".work"]);

function normalizeUrl(raw) {
  const value = (raw || "").trim();
  if (!value) return "";
  if (/^https?:\/\//i.test(value)) return value;
  if (/^www\./i.test(value)) return `https://${value}`;
  return `https://${value}`;
}

export function analyzeUrlLocally(raw) {
  const normalized = normalizeUrl(raw);
  if (!normalized) {
    return {
      status: "UNKNOWN",
      score: 0,
      domain: "",
      reasons: ["Aucun lien n'a été fourni."],
      normalizedUrl: "",
    };
  }

  let parsed;
  try {
    parsed = new URL(normalized);
  } catch {
    return {
      status: "SUSPICIOUS",
      score: 55,
      domain: "",
      reasons: ["Le format de ce lien est inhabituel ou incomplet."],
      normalizedUrl: normalized,
    };
  }

  const domain = parsed.hostname.toLowerCase();
  const reasons = [];
  let score = 0;

  if (parsed.protocol !== "https:") {
    score += 15;
    reasons.push("Ce lien n'utilise pas HTTPS.");
  }
  if (parsed.username || parsed.password) {
    score += 30;
    reasons.push("L'adresse contient une partie avant le domaine qui peut tromper.");
  }
  if (/^\d{1,3}(?:\.\d{1,3}){3}$/.test(domain)) {
    score += 35;
    reasons.push("Le lien utilise une adresse IP au lieu d'un nom de site.");
  }
  if (domain.startsWith("xn--") || domain.includes(".xn--")) {
    score += 25;
    reasons.push("Le domaine utilise des caractères internationaux encodés.");
  }
  if (domain.split(".").length > 3) {
    score += 10;
    reasons.push("Le domaine comporte plusieurs sous-domaines.");
  }
  if (SHORTENERS.has(domain)) {
    score += 20;
    reasons.push("C'est un lien raccourci : sa destination réelle n'est pas visible.");
  }
  if (RISKY_TLDS.has(`.${domain.split(".").pop()}`)) {
    score += 12;
    reasons.push("L'extension du domaine est fréquemment utilisée dans des liens jetables.");
  }
  if (parsed.pathname.length > 100 || parsed.search.length > 80) {
    score += 8;
    reasons.push("Le lien contient un chemin ou des paramètres inhabituellement longs.");
  }

  const lookalike = detectLookalike(normalized);
  if (lookalike) {
    score += 40;
    reasons.unshift(
      `Ce lien ressemble à ${lookalike.impersonating}, mais le domaine réel est ${lookalike.domain}.`,
    );
  }

  score = Math.min(score, 100);
  const status = score >= 65 ? "DANGEROUS" : score > 0 ? "SUSPICIOUS" : "SAFE";
  if (reasons.length === 0) {
    reasons.push("Aucun signal local évident n'a été détecté.");
  }

  return {
    status,
    score,
    domain,
    reasons,
    normalizedUrl: normalized,
  };
}

