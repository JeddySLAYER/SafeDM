function normalizeUrl(value) {
  const text = (value || "").trim();
  if (/^https?:\/\//i.test(text)) return text;
  if (/^www\./i.test(text)) return `https://${text}`;
  return "";
}

export function classifyQrPayload(raw) {
  const value = (raw || "").trim();
  if (!value) return { type: "unknown", value: "", url: "" };

  const url = normalizeUrl(value);
  if (url) return { type: "url", value, url };
  if (/^WIFI:/i.test(value)) return { type: "wifi", value, url: "" };
  if (/^(SMSTO|SMS):/i.test(value)) return { type: "sms", value, url: "" };
  if (/^TEL:/i.test(value)) return { type: "phone", value, url: "" };
  if (/^BEGIN:VCARD/i.test(value)) return { type: "contact", value, url: "" };
  if (/^bitcoin:|^ethereum:/i.test(value)) return { type: "payment", value, url: "" };
  return { type: "text", value, url: "" };
}

export function qrPayloadLabel(type) {
  return {
    url: "Lien",
    wifi: "Réseau Wi-Fi",
    sms: "SMS",
    phone: "Numéro de téléphone",
    contact: "Contact",
    payment: "Paiement",
    text: "Texte",
    unknown: "Contenu inconnu",
  }[type] || "Contenu inconnu";
}
