/**
 * Avec « http(s):// » ou « www. », tout est un lien. Sans, comme souvent dans un SMS (« flooz-secure.verif-tg.com »),
 * seulement si la terminaison est connue : « M.Koffi » ou « fin.Merci » ne sont pas des liens. L'« @ » écarte les e-mails.
 */
const TLDS = "com|net|org|info|biz|io|co|app|dev|site|online|live|shop|store|xyz|top|club|click|link|icu|buzz|vip|win|work|loan|cc|tk|ml|ga|cf|gq|ly|gl|gd|africa|tg|bj|ci|sn|bf|gh|ng|cm|fr";
const URL_RE = new RegExp(
  `\\bhttps?:\\/\\/[^\\s<>"'()]{3,}|\\bwww\\.[^\\s<>"'()]{3,}|(?<![\\w@.-])(?:[a-z0-9](?:[a-z0-9-]*[a-z0-9])?\\.)+(?:${TLDS})(?![\\w@-]|\\.\\w)(?:[/?][^\\s<>"'()]*)?`,
  "gi",
);

/** Liens contenus dans un texte (sélection de page, message copié), sans doublon, 5 au plus. */
export function extractLinks(text) {
  const found = [];
  for (const match of String(text || "").matchAll(URL_RE)) {
    const url = match[0].replace(/[.,;:!?»”)\]]+$/, "");
    if (!found.includes(url)) found.push(url);
    if (found.length === 5) break;
  }
  return found;
}

/** Ajoute https:// si le schéma manque ; renvoie null si ce n'est pas une adresse web exploitable. */
export function normalizeUrl(input) {
  const value = String(input || "").trim();
  if (!value) return null;
  const withScheme = /^[a-z][a-z0-9+.-]*:\/\//i.test(value) ? value : `https://${value}`;
  try {
    const url = new URL(withScheme);
    return url.protocol === "http:" || url.protocol === "https:" ? url.href : null;
  } catch {
    return null;
  }
}
