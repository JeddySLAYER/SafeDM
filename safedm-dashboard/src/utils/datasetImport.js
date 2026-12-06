// Pipeline d'import de données d'entraînement : lire (plusieurs formats) → repérer les colonnes →
// associer les étiquettes → contrôler la qualité → envoyer par lots. Fonctions pures, sans React.

const MESSAGE_ALIASES = ["message", "text", "texte", "body", "content", "contenu", "sms", "msg", "email", "mail"];
const LABEL_ALIASES = ["expected", "label", "labels", "class", "classe", "target", "category", "categorie", "catégorie", "etiquette", "étiquette", "spam", "type"];

export const BENIGN_WORDS = ["benign", "safe", "ham", "ok", "legit", "legitimate", "legitime", "légitime", "bénin", "benin", "sain", "normal", "clean", "benign_marketing", "0", "false", "non"];
export const MALICIOUS_WORDS = ["malicious", "phishing", "spam", "fraud", "fraude", "scam", "arnaque", "malveillant", "dangereux", "smishing", "social_engineering", "scam_financial", "1", "true", "oui"];
export const MIN_MESSAGE_CHARS = 8;
export const MIN_PER_CLASS = 500;
export const UPLOAD_BATCH = 500;

/** Séparateur le plus fréquent hors guillemets sur les premières lignes. */
function detectDelimiter(text) {
  const head = text.slice(0, 4000);
  const counts = { ",": 0, ";": 0, "\t": 0, "|": 0 };
  let quoted = false;
  let lines = 0;
  for (const char of head) {
    if (char === '"') quoted = !quoted;
    else if (!quoted && char in counts) counts[char] += 1;
    else if (!quoted && char === "\n" && (lines += 1) >= 5) break;
  }
  return Object.entries(counts).sort((a, b) => b[1] - a[1])[0][1] > 0
    ? Object.entries(counts).sort((a, b) => b[1] - a[1])[0][0]
    : ",";
}

/** Lecteur CSV complet : guillemets, guillemets doublés, retours à la ligne dans une cellule. */
export function parseDelimited(text, delimiter = detectDelimiter(text)) {
  const rows = [];
  let row = [];
  let cell = "";
  let quoted = false;
  const src = text.replace(/^﻿/, "");
  const endCell = () => { row.push(cell); cell = ""; };
  const endRow = () => { endCell(); if (row.some((value) => value.trim() !== "")) rows.push(row); row = []; };
  for (let i = 0; i < src.length; i += 1) {
    const char = src[i];
    if (quoted) {
      if (char === '"' && src[i + 1] === '"') { cell += '"'; i += 1; }
      else if (char === '"') quoted = false;
      else cell += char;
    } else if (char === '"' && cell === "") quoted = true;
    else if (char === delimiter) endCell();
    else if (char === "\n") endRow();
    else if (char !== "\r") cell += char;
  }
  if (cell !== "" || row.length) endRow();
  return rows;
}

function fromTable(table) {
  if (!table.length) return { columns: [], rows: [] };
  const columns = table[0].map((value, i) => value.trim() || `colonne_${i + 1}`);
  return { columns, rows: table.slice(1).map((cells) => Object.fromEntries(columns.map((c, i) => [c, cells[i] ?? ""]))) };
}

function fromObjects(list) {
  const rows = list.map((item) => (item && typeof item === "object" ? item : { message: String(item) }));
  const columns = [...new Set(rows.slice(0, 200).flatMap((row) => Object.keys(row)))];
  return { columns, rows };
}

/** .jsonl / .json (liste ou {items|data|examples|cases}) / .csv .tsv .txt (séparateur détecté). */
export function parseDatasetFile(name, text) {
  const lower = name.toLowerCase();
  const body = text.replace(/^﻿/, "");
  if (lower.endsWith(".jsonl") || lower.endsWith(".ndjson")) {
    const items = body.split(/\r?\n/).filter((line) => line.trim()).map((line, i) => {
      try { return JSON.parse(line); } catch { throw new Error(`Ligne ${i + 1} : JSON invalide.`); }
    });
    return { format: "JSONL", ...fromObjects(items) };
  }
  if (lower.endsWith(".json") || /^\s*[{[]/.test(body)) {
    let value;
    try { value = JSON.parse(body); } catch { throw new Error("JSON invalide."); }
    const list = Array.isArray(value) ? value : value.items || value.data || value.examples || value.cases;
    if (!Array.isArray(list)) throw new Error("Le JSON doit contenir une liste d’exemples.");
    return { format: "JSON", ...fromObjects(list) };
  }
  if (lower.endsWith(".txt") && !/[,;\t|]/.test(body.split("\n")[0] || "")) {
    // Un message par ligne, sans étiquette : l'étiquette sera donnée pour tout le fichier.
    return { format: "Texte", columns: ["message"], rows: body.split(/\r?\n/).filter((l) => l.trim()).map((message) => ({ message })) };
  }
  const delimiter = detectDelimiter(body);
  return { format: delimiter === "\t" ? "TSV" : "CSV", ...fromTable(parseDelimited(body, delimiter)) };
}

export function suggestColumn(columns, aliases) {
  const clean = (value) => value.toLowerCase().trim();
  return columns.find((c) => aliases.includes(clean(c))) || "";
}

/** Repère la colonne du message et celle de l'étiquette ; au besoin d'après le contenu (texte long / peu de valeurs). */
export function guessMapping(columns, rows) {
  let message = suggestColumn(columns, MESSAGE_ALIASES);
  let label = suggestColumn(columns, LABEL_ALIASES);
  const sample = rows.slice(0, 200);
  const stats = (column) => {
    const values = sample.map((row) => String(row[column] ?? "").trim()).filter(Boolean);
    const avg = values.reduce((sum, v) => sum + v.length, 0) / Math.max(values.length, 1);
    return { avg, distinct: new Set(values.map((v) => v.toLowerCase())).size, count: values.length };
  };
  if (!message) message = [...columns].sort((a, b) => stats(b).avg - stats(a).avg)[0] || "";
  if (!label) label = columns.find((c) => c !== message && stats(c).count > 0 && stats(c).distinct <= 12 && stats(c).avg <= 24) || "";
  return { message, label };
}

/** Valeurs distinctes de la colonne d'étiquette, avec leur effectif et un classement proposé. */
export function labelValues(rows, column) {
  const counts = new Map();
  for (const row of rows) {
    const raw = String(row[column] ?? "").trim();
    counts.set(raw, (counts.get(raw) || 0) + 1);
  }
  return [...counts.entries()].sort((a, b) => b[1] - a[1]).slice(0, 40).map(([value, count]) => {
    const key = value.toLowerCase();
    const guess = BENIGN_WORDS.includes(key) ? "legitimate" : MALICIOUS_WORDS.includes(key) ? "malicious" : "ignore";
    return { value, count, guess };
  });
}

const normalizeKey = (message) => message.toLowerCase().replace(/\s+/g, " ").trim();

/**
 * Applique les choix de l'administrateur et mesure la qualité.
 * `labelMap` : valeur brute → "legitimate" | "malicious" | "ignore". `fixedLabel` : pour un fichier sans colonne d'étiquette.
 */
export function buildCases(rows, { message, label, labelMap = {}, fixedLabel = "" }) {
  const seen = new Set();
  const cases = [];
  const report = { total: rows.length, empty: 0, ignored: 0, tooShort: 0, duplicates: 0, legitimate: 0, malicious: 0 };
  for (const row of rows) {
    const text = String(row[message] ?? "").replace(/\s+/g, " ").trim();
    if (!text) { report.empty += 1; continue; }
    const expected = fixedLabel || labelMap[String(row[label] ?? "").trim()] || "ignore";
    if (expected === "ignore") { report.ignored += 1; continue; }
    if (text.length < MIN_MESSAGE_CHARS) { report.tooShort += 1; continue; }
    const key = normalizeKey(text);
    if (seen.has(key)) { report.duplicates += 1; continue; }
    seen.add(key);
    cases.push({ message: text, expected });
    report[expected] += 1;
  }
  report.kept = cases.length;
  return { cases, report };
}

/** Verdict honnête sur le jeu avant tout entraînement. */
export function qualityNotes(report) {
  const notes = [];
  const small = Math.min(report.legitimate, report.malicious);
  if (!report.kept) notes.push({ tone: "error", text: "Aucune ligne exploitable : vérifiez les colonnes et les étiquettes." });
  else if (small < MIN_PER_CLASS) notes.push({ tone: "warn", text: `Seulement ${small} exemples dans la plus petite classe : il en faut au moins ${MIN_PER_CLASS} pour un modèle LiteRT fiable (le jeu reste utilisable pour les tests).` });
  const big = Math.max(report.legitimate, report.malicious);
  if (small > 0 && big / small > 4) notes.push({ tone: "warn", text: "Classes très déséquilibrées : l’entraînement compense avec des poids, mais ajoutez des exemples de la classe rare." });
  if (report.duplicates > report.total * 0.2) notes.push({ tone: "info", text: `${report.duplicates} doublons retirés : la source se répète beaucoup.` });
  return notes;
}

export function chunk(list, size = UPLOAD_BATCH) {
  const out = [];
  for (let i = 0; i < list.length; i += size) out.push(list.slice(i, i + size));
  return out;
}

export const DATASET_ACCEPT = ".csv,.tsv,.txt,.json,.jsonl,.ndjson";
