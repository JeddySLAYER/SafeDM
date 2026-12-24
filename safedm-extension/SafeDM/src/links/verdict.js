/**
 * Règles de conclusion, identiques à l'app : on ne dit jamais « sûr ».
 * « Aucun signal » exige que le serveur ait conclu ainsi ET que l'adresse elle-même n'ait rien de piégé ;
 * sans réponse du serveur on dit « je ne peux pas confirmer », jamais « tout va bien ».
 */
export const Verdict = Object.freeze({
  DANGEROUS: "DANGEROUS",
  SUSPICIOUS: "SUSPICIOUS",
  NO_SIGNAL: "NO_SIGNAL",
  UNKNOWN: "UNKNOWN",
});

const RANK = { UNKNOWN: 0, NO_SIGNAL: 1, SUSPICIOUS: 2, DANGEROUS: 3 };

export const HEADLINES = {
  DANGEROUS: "Ce lien est dangereux. Ne l’ouvrez pas.",
  SUSPICIOUS: "Ce lien a des signes d’arnaque. Ne donnez aucune information.",
  NO_SIGNAL: "Aucun signal d’arnaque trouvé. Ce n’est pas une garantie.",
  UNKNOWN: "Je ne peux pas confirmer ce lien.",
};

/** Verdict de l'analyse locale : seulement les cas où l'adresse elle-même est piégée. */
export function localVerdict(score) {
  if (score >= 70) return Verdict.DANGEROUS;
  if (score >= 35) return Verdict.SUSPICIOUS;
  return null;
}

/**
 * Fusionne l'analyse locale et la réponse du serveur. Le serveur peut aggraver un verdict local,
 * jamais l'effacer : une adresse piégée reste piégée même si aucune base de réputation ne la connaît.
 */
export function mergeVerdicts({ local, online, onlineError }) {
  const fromLocal = localVerdict(local.score);
  const fromOnline = online?.verdict ?? null;
  const candidates = [fromLocal, fromOnline].filter(Boolean);
  const verdict = candidates.length
    ? candidates.reduce((a, b) => (RANK[a] >= RANK[b] ? a : b))
    : Verdict.UNKNOWN;

  const reasons = [...local.reasons];
  for (const r of online?.reasons ?? []) {
    if (!reasons.some((x) => x.code === r.code)) reasons.push(r);
  }
  reasons.sort((a, b) => (b.weight ?? 0) - (a.weight ?? 0));

  const sources = [
    { name: "Analyse de l’adresse", status: local.reasons.length ? "SUSPICIOUS" : "CLEAN", detail: local.reasons.length ? `${local.reasons.length} signe(s)` : "Rien de piégé dans l’adresse" },
    ...(online?.sources ?? []),
  ];

  let headline = HEADLINES[verdict];
  if (verdict === Verdict.UNKNOWN && onlineError) headline = "Je ne peux pas confirmer ce lien : le serveur est injoignable.";
  else if (verdict === Verdict.UNKNOWN && online) headline = online.headline || headline;
  else if (verdict === Verdict.SUSPICIOUS && fromOnline === Verdict.NO_SIGNAL) headline = "Les bases ne le connaissent pas, mais l’adresse est piégée.";
  else if (verdict === Verdict.NO_SIGNAL && online?.headline) headline = online.headline;

  return { verdict, headline, reasons, sources, online: Boolean(online), onlineError: onlineError ?? null, confidence: online?.confidence ?? null, pageInspected: Boolean(online?.page_inspected), finalUrl: online?.final_url ?? null };
}
