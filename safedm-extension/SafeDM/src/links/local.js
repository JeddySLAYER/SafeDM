import { imitatedBrand, isOfficial, registrable } from "./brands.js";

/**
 * Couche 1 : ce qu'on peut voir dans l'adresse elle-même, sans réseau. Miroir de UrlDetector de l'app Android.
 * Renvoie des raisons pondérées ; un score élevé ne dit pas « c'est une arnaque », il dit « l'adresse est piégée ».
 */
const SHORTENERS = new Set(["bit.ly", "bitly.com", "tinyurl.com", "t.co", "ow.ly", "is.gd", "v.gd", "buff.ly", "rebrand.ly", "cutt.ly", "shorturl.at", "rb.gy", "tiny.cc", "goo.gl", "t.ly", "s.id", "shorturl.gg", "bit.do", "tr.im", "qrco.de", "u.to", "short.gy", "clck.ru"]);
const FREE_HOSTS = ["weebly.com", "wixsite.com", "blogspot.com", "github.io", "netlify.app", "vercel.app", "pages.dev", "workers.dev", "web.app", "firebaseapp.com", "000webhostapp.com", "glitch.me", "herokuapp.com", "repl.co", "ngrok-free.app", "trycloudflare.com", "godaddysites.com", "square.site", "carrd.co", "webflow.io", "framer.website"];
const RISKY_TLDS = new Set(["xyz", "top", "click", "link", "work", "loan", "monster", "bond", "cyou", "win", "vip", "club", "zip", "mov", "icu", "buzz", "rest", "cfd", "sbs", "gq", "tk", "ml", "cf", "ga"]);
const BAIT = ["verif", "secure", "securite", "login", "signin", "update", "confirm", "compte", "account", "bonus", "gagn", "claim", "reward", "wallet", "recover", "debloq", "unlock"];
const EXECUTABLE = /\.(apk|exe|msi|scr|bat|cmd|jar|vbs|ps1|dmg|pkg)(?:$|[?#])/i;

function reason(code, title, detail, weight) {
  return { code, title, detail, weight };
}

const IPV4 = /^\d{1,3}(?:\.\d{1,3}){3}$/;

export function inspectLocally(rawUrl) {
  let url;
  try {
    url = new URL(rawUrl);
  } catch {
    return { score: 0, reasons: [] };
  }
  const reasons = [];
  const host = url.hostname.toLowerCase();
  const labels = host.split(".");
  const site = registrable(host);
  const official = isOfficial(host);

  if (url.username || url.password) {
    reasons.push(reason("DECEPTIVE_URL", "Adresse déguisée", `Ce qui précède le « @ » (${url.username || "…"}) n’est pas le vrai site : le lien mène à ${host}.`, 45));
  }
  if (IPV4.test(host) || host.startsWith("[")) {
    reasons.push(reason("IP_HOST", "Adresse numérique", "Le lien pointe vers un numéro au lieu d’un nom de site. Les vrais services utilisent un nom.", 35));
  }
  if (labels.some((l) => l.startsWith("xn--"))) {
    reasons.push(reason("PUNYCODE", "Lettres imitées", "Le nom du site mélange des caractères qui ressemblent à d’autres lettres.", 40));
  }
  if (SHORTENERS.has(host)) {
    reasons.push(reason("SHORTENER", "Lien raccourci", "On ne voit pas où il mène avant de l’ouvrir.", 20));
  }
  if (url.protocol === "http:") {
    reasons.push(reason("INSECURE", "Connexion non chiffrée", "Une vraie banque ou un vrai service mobile n’utilise plus http.", 15));
  }
  if (!official && !IPV4.test(host) && labels.length - site.split(".").length >= 3) {
    reasons.push(reason("DEEP_SUBDOMAIN", "Beaucoup de sous-domaines", `Le vrai site est « ${site} » ; le reste de l’adresse n’est qu’un décor.`, 25));
  }
  if (RISKY_TLDS.has(labels.at(-1))) {
    reasons.push(reason("RISKY_TLD", "Terminaison peu fiable", `Les adresses en « .${labels.at(-1)} » sont très utilisées pour les arnaques.`, 15));
  }
  if (FREE_HOSTS.some((h) => host === h || host.endsWith(`.${h}`))) {
    reasons.push(reason("FREE_HOST", "Site gratuit", "Ce site est hébergé sur un service gratuit, n’importe qui peut y mettre une fausse page.", 20));
  }
  const hostAndPath = `${host}${url.pathname}`.toLowerCase();
  const brand = official ? null : imitatedBrand(host);
  if (brand) {
    reasons.push(reason("BRAND_LOOKALIKE", "Imite une marque", `Le vrai site est « ${site} », qui n’appartient pas à ${brand}.`, 35));
  }
  // Un vrai site officiel a aussi une page « login » : ce n’est un appât que sur un site inconnu.
  const bait = official ? null : BAIT.find((w) => hostAndPath.includes(w));
  if (bait) {
    reasons.push(reason("CREDENTIAL_BAIT", "Mots d’appât", `Le lien contient « ${bait} », typique des faux sites qui réclament un code ou un mot de passe.`, 15));
  }
  if (EXECUTABLE.test(url.pathname + url.search)) {
    reasons.push(reason("EXECUTABLE", "Téléchargement d’un programme", "Ce lien télécharge un fichier exécutable : n’en ouvrez jamais un reçu par message.", 35));
  }
  const score = Math.min(100, reasons.reduce((sum, r) => sum + r.weight, 0));
  return { score, reasons };
}
