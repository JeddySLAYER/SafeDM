/**
 * DNS prototype: evaluates a hostname locally against the signed catalog.
 *
 * This is intentionally a decision helper, not a system DNS interceptor.
 * Full-device blocking requires an Android VPN/DNS module and is therefore
 * kept behind a feature flag until that native path is reviewed.
 */
function normalizeHostname(value = "") {
  return String(value)
    .trim()
    .toLowerCase()
    .replace(/^[a-z]+:\/\//i, "")
    .split("/")[0]
    .replace(/\.$/, "");
}

export function evaluateDnsHostname(value, blocklists = {}) {
  const hostname = normalizeHostname(value);
  if (!hostname) {
    return { status: "UNKNOWN", hostname: "", reasons: ["Aucun domaine fourni."] };
  }

  const blocked = new Set(
    Array.isArray(blocklists.dns) ? blocklists.dns.map(normalizeHostname) : [],
  );
  const matches = [...blocked].filter(
    (domain) => hostname === domain || hostname.endsWith(`.${domain}`),
  );
  if (matches.length) {
    return {
      status: "BLOCK",
      hostname,
      matchedDomain: matches[0],
      reasons: ["Ce domaine correspond à une entrée de la liste locale SafeDM."],
    };
  }
  return {
    status: "ALLOW",
    hostname,
    matchedDomain: null,
    reasons: ["Aucune correspondance dans la liste locale distribuée."],
  };
}
