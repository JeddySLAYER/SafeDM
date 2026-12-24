/**
 * Marques souvent imitées : domaines officiels et mots qui les désignent dans une adresse.
 * Miroir de `Brands` (safedm-android/engine/url/UrlDetector.kt) : modifier les deux ensemble.
 * `common: true` : le mot existe dans la langue (« orange », « apple ») ; on ne l'accepte que comme mot entier
 * de l'adresse, sinon « pineapple.com » passerait pour une imitation.
 */
const BRANDS = [
  { name: "Flooz (Moov Africa)", domains: ["moov-africa.tg", "moov-africa.bj", "moov-africa.ci", "moov-africa.bf", "moov-africa.ml", "moov-africa.ne", "moov.tg"], keywords: ["flooz", "moov", "moovafrica", "moovmoney"] },
  { name: "T-Money (Togocom)", domains: ["togocom.tg", "yas.tg", "tmoney.tg"], keywords: ["tmoney", "togocom", "mixx", "mixxbyyas"] },
  { name: "MTN MoMo", domains: ["mtn.com", "mtn.bj", "mtn.ci", "mtn.cm", "mtn.ng", "mtn.com.gh", "mtn.co.ug", "mtn.co.za"], keywords: ["mtn", "momo", "mtnmomo"] },
  { name: "Orange Money", domains: ["orange.com", "orange.ci", "orange.sn", "orange.ml", "orange.bf", "orange.cm", "orange.fr", "orange-money.com", "orangemoney.com"], keywords: ["orange", "orangemoney"], common: true },
  { name: "Wave", domains: ["wave.com"], keywords: ["wave", "wavemoney"], common: true },
  { name: "Ecobank", domains: ["ecobank.com"], keywords: ["ecobank"] },
  { name: "Orabank", domains: ["orabank.net"], keywords: ["orabank"] },
  { name: "UBA", domains: ["ubagroup.com"], keywords: ["uba", "ubagroup"] },
  { name: "Bank of Africa", domains: ["bank-of-africa.net", "boaholding.com"], keywords: ["bankofafrica"] },
  { name: "Western Union", domains: ["westernunion.com", "wu.com"], keywords: ["westernunion"] },
  { name: "MoneyGram", domains: ["moneygram.com"], keywords: ["moneygram"] },
  { name: "WhatsApp", domains: ["whatsapp.com", "whatsapp.net", "wa.me"], keywords: ["whatsapp"] },
  { name: "Facebook", domains: ["facebook.com", "fb.com", "fb.me", "messenger.com", "meta.com"], keywords: ["facebook", "fbook"] },
  { name: "Telegram", domains: ["telegram.org", "t.me", "telegram.me"], keywords: ["telegram"] },
  { name: "Google", domains: ["google.com", "google.tg", "youtube.com", "youtu.be", "android.com", "goo.gl", "forms.gle"], keywords: ["google", "gmail"] },
  { name: "Microsoft", domains: ["microsoft.com", "live.com", "office.com", "outlook.com", "microsoftonline.com"], keywords: ["microsoft"] },
  { name: "PayPal", domains: ["paypal.com", "paypal.me"], keywords: ["paypal"] },
  { name: "Jumia", domains: ["jumia.com", "jumia.ci", "jumia.sn", "jumia.com.ng", "jumia.com.gh", "jumia.co.ke"], keywords: ["jumia"] },
  { name: "DHL", domains: ["dhl.com"], keywords: ["dhl"] },
  { name: "Amazon", domains: ["amazon.com", "amazon.fr"], keywords: ["amazon"], common: true },
  { name: "Netflix", domains: ["netflix.com"], keywords: ["netflix"] },
  { name: "Apple", domains: ["apple.com", "icloud.com"], keywords: ["apple", "icloud", "appleid"], common: true },
];

const SECOND_LEVEL = new Set(["co", "com", "net", "org", "gov", "gouv", "ac", "edu"]);

/** « verif-tg.com » pour « flooz-secure.verif-tg.com » ; « exemple.com.gh » garde ses trois parties. */
export function registrable(host) {
  const labels = host.split(".").filter(Boolean);
  const keep = SECOND_LEVEL.has(labels.at(-2)) && labels.at(-1)?.length === 2 ? 3 : 2;
  return labels.slice(-keep).join(".");
}

export function isOfficial(host) {
  return BRANDS.some((b) => b.domains.some((d) => host === d || host.endsWith(`.${d}`)));
}

const LEET = { 0: "o", 1: "l", 3: "e", 4: "a", 5: "s", 7: "t" };
const deLeet = (s) => s.replace(/[013457]/g, (c) => LEET[c]);

function levenshtein(a, b) {
  let prev = Array.from({ length: b.length + 1 }, (_, i) => i);
  for (let i = 1; i <= a.length; i++) {
    const cur = [i];
    for (let j = 1; j <= b.length; j++) cur[j] = Math.min(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + (a[i - 1] === b[j - 1] ? 0 : 1));
    prev = cur;
  }
  return prev[b.length];
}

/** Mots courants à une lettre d'une marque (« flood » / « flooz », « julia » / « jumia »). */
const ORDINARY = new Set(["flood", "floor", "julia", "goggle"]);

/** Marque imitée par un site qui ne lui appartient pas, sinon null. À n'appeler que si l'hôte n'est pas officiel. */
export function imitatedBrand(host) {
  const tokens = host.split(/[.\-_]/).filter(Boolean);
  // Sans l'extension : « republicoftogo.com » ne contient pas « togocom ».
  const joined = tokens.slice(0, -1).join("");
  const mentioned = BRANDS.find((b) => b.keywords.some((k) =>
    tokens.includes(k) || (!b.common && k.length >= 5 && joined.includes(k)) || tokens.some((t) => t.length >= 5 && deLeet(t) === k)));
  if (mentioned) return mentioned.name;
  // Faute de frappe volontaire (« whatsap.com », « jumla-livraison.com ») dans le nom du site.
  const siteTokens = registrable(host).split(".")[0].split(/[-_]/).map(deLeet).filter((t) => t.length >= 4 && !ORDINARY.has(t));
  return BRANDS.find((b) => !b.common && b.keywords.some((k) =>
    k.length >= 5 && siteTokens.some((t) => levenshtein(t, k) === 1)))?.name ?? null;
}
