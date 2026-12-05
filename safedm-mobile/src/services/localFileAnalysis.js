const EXECUTABLE_EXTENSIONS = new Set(["apk", "exe", "msi", "bat", "cmd", "scr", "js", "vbs"]);
const DOCUMENT_EXTENSIONS = new Set(["pdf", "doc", "docx", "xls", "xlsx", "jpg", "jpeg", "png", "txt"]);
const MAX_HASH_BYTES = 25 * 1024 * 1024;

function extensionOf(name = "") {
  const match = name.toLowerCase().match(/\.([a-z0-9]{1,10})$/);
  return match ? match[1] : "";
}

export function analyzeFileLocally(asset) {
  const name = asset?.name || "Fichier sans nom";
  const extension = extensionOf(name);
  const reasons = [];
  let score = 0;

  if (/\.(pdf|docx?|xlsx?|jpg|png)\.(apk|exe|js|bat|cmd)$/i.test(name)) {
    score += 60;
    reasons.push("Le nom utilise une double extension qui peut masquer un exécutable.");
  }
  if (/[\u202a-\u202e\u2066-\u2069]/.test(name)) {
    score += 45;
    reasons.push("Le nom contient des caractères qui peuvent inverser son affichage.");
  }
  if (EXECUTABLE_EXTENSIONS.has(extension)) {
    score += extension === "apk" ? 30 : 40;
    reasons.push(
      extension === "apk"
        ? "Cet APK doit être vérifié avant toute installation."
        : "Ce fichier peut exécuter du code sur un ordinateur.",
    );
  } else if (!DOCUMENT_EXTENSIONS.has(extension) && extension) {
    score += 10;
    reasons.push("Le format de ce fichier n'est pas reconnu localement.");
  }
  if (asset?.size && asset.size > 100 * 1024 * 1024) {
    score += 10;
    reasons.push("La taille du fichier est importante ; l'inspection est limitée.");
  }

  const status = score >= 65 ? "DANGEROUS" : score > 0 ? "SUSPICIOUS" : "UNKNOWN";
  if (!reasons.length) reasons.push("Aucun signal local évident n'a été détecté.");
  if (extension === "apk") {
    reasons.push("Les permissions et le certificat APK ne sont pas encore lisibles sans module natif.");
  }
  return {
    name,
    extension,
    size: asset?.size || null,
    mimeType: asset?.mimeType || null,
    status,
    score: Math.min(score, 100),
    reasons,
    catalogMatch: null,
  };
}

/**
 * Calcule une empreinte locale sans transmettre les octets du fichier.
 *
 * La limite protège la mémoire des téléphones et rend explicite que cette
 * étape est une empreinte de réputation, pas une analyse antivirus complète.
 */
export async function inspectFileWithFingerprint(asset, catalog = {}) {
  const result = analyzeFileLocally(asset);
  if (!asset?.uri || !Number.isFinite(asset.size) || asset.size > MAX_HASH_BYTES) {
    return {
      ...result,
      sha256: null,
      fingerprintStatus: asset?.size > MAX_HASH_BYTES ? "too_large" : "unavailable",
      catalogMatch: null,
    };
  }

  try {
    const FileSystem = require("expo-file-system");
    const { base64ToBytes } = require("../utils/base64");
    const base64 = await FileSystem.readAsStringAsync(asset.uri, {
      encoding: FileSystem.EncodingType.Base64,
    });
    const bytes = base64ToBytes(base64);
    const digest = await crypto.subtle.digest("SHA-256", bytes);
    const sha256 = Array.from(new Uint8Array(digest))
      .map((value) => value.toString(16).padStart(2, "0"))
      .join("");
    // Only the digest is compared with the signed catalog; file bytes never
    // leave the device and are released after this function returns.
    const known = (catalog.knownFileHashes || []).find(
      (item) => String(item?.sha256 || "").toLowerCase() === sha256,
    );
    const catalogMatch = known
      ? { kind: "known_file_hash", label: known.label || "Empreinte connue", fileType: known.file_type || null }
      : null;
    return {
      ...result,
      sha256,
      fingerprintStatus: "ready",
      catalogMatch,
      status: catalogMatch ? "DANGEROUS" : result.status,
      score: catalogMatch ? 100 : result.score,
      reasons: catalogMatch
        ? ["Cette empreinte correspond à un fichier signalé dans le catalogue SafeDM.", ...result.reasons]
        : result.reasons,
    };
  } catch {
    return { ...result, sha256: null, fingerprintStatus: "unavailable" };
  }
}
