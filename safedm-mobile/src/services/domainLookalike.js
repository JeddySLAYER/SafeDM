/**
 * Détection locale de domaines lookalike (typosquatting)
 * Comparaison avec marques connues d'opérateurs/bancaires
 */

const KNOWN_BRANDS = [
  { name: "Orange", domains: ["orange.fr", "orange.com"] },
  { name: "SFR", domains: ["sfr.fr", "sfr.com"] },
  { name: "Free", domains: ["free.fr", "free-mobile.fr"] },
  { name: "Bouygues", domains: ["bouyguestelecom.fr"] },
  { name: "Ameli", domains: ["ameli.fr"] },
  { name: "CAF", domains: ["caf.fr"] },
  { name: "Impots", domains: ["impots.gouv.fr"] },
  { name: "BNP Paribas", domains: ["bnpparibas.fr", "mabanque.bnpparibas"] },
  { name: "Société Générale", domains: ["societegenerale.fr"] },
  { name: "Crédit Agricole", domains: ["credit-agricole.fr"] },
  { name: "LCL", domains: ["lcl.fr"] },
  { name: "La Banque Postale", domains: ["labanquepostale.fr"] },
  { name: "CIC", domains: ["cic.fr"] },
  { name: "PayPal", domains: ["paypal.com"] },
  { name: "Amazon", domains: ["amazon.fr", "amazon.com"] },
  { name: "Colissimo", domains: ["colissimo.fr", "laposte.fr"] },
  { name: "Chronopost", domains: ["chronopost.fr"] },
];

function getDomain(url) {
  try {
    const u = new URL(url.startsWith("http") ? url : `https://${url}`);
    return u.hostname.toLowerCase();
  } catch {
    const match = url.match(/(?:https?:\/\/)?([^/\s]+)/i);
    return match ? match[1].toLowerCase() : url.toLowerCase();
  }
}

function levenshtein(a, b) {
  const matrix = Array(b.length + 1)
    .fill(null)
    .map(() => Array(a.length + 1).fill(null));
  for (let i = 0; i <= a.length; i += 1) matrix[0][i] = i;
  for (let j = 0; j <= b.length; j += 1) matrix[j][0] = j;
  for (let j = 1; j <= b.length; j += 1) {
    for (let i = 1; i <= a.length; i += 1) {
      const indicator = a[i - 1] === b[j - 1] ? 0 : 1;
      matrix[j][i] = Math.min(
        matrix[j][i - 1] + 1,
        matrix[j - 1][i] + 1,
        matrix[j - 1][i - 1] + indicator,
      );
    }
  }
  return matrix[b.length][a.length];
}

function isLookalike(domain, brand) {
  const rawDomain = domain.split(".")[0].split("-")[0];
  const cleanDomain = rawDomain
    .split(".")[0]
    .split("-")[0]
    .replace(/[01345]/g, (char) => ({ 0: "o", 1: "i", 3: "e", 4: "a", 5: "s" })[char]);
  for (const official of brand.domains) {
    const cleanOfficial = official.split(".")[0];
    if (rawDomain === cleanOfficial) return false;
    if (cleanDomain.length >= 4 && cleanOfficial.length >= 4) {
      const dist = levenshtein(cleanDomain, cleanOfficial);
      if (dist === 0 && rawDomain !== cleanDomain) return true;
      if (dist === 1 || dist === 2) return true;
    }
  }
  return false;
}

export function detectLookalike(url) {
  const domain = getDomain(url);
  for (const brand of KNOWN_BRANDS) {
    for (const official of brand.domains) {
      if (domain === official || domain.endsWith(`.${official}`)) {
        return null;
      }
    }
  }
  for (const brand of KNOWN_BRANDS) {
    if (isLookalike(domain, brand)) {
      return {
        isLookalike: true,
        domain,
        impersonating: brand.name,
        official: brand.domains[0],
      };
    }
  }
  return null;
}

export function getDomainWarning(url) {
  const result = detectLookalike(url);
  if (!result) return null;
  return `Ce lien mène vers ${result.domain}, pas vers le site officiel ${result.official} (${result.impersonating}).`;
}
