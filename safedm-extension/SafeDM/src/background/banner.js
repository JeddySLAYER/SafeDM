/**
 * Bannière affichée dans la page. Injectée avec chrome.scripting.executeScript : la fonction est sérialisée,
 * elle doit donc rester autonome (aucune variable ni import extérieurs). Le style vit dans un Shadow DOM :
 * ni la page ne peut le casser, ni lui casser la page.
 */
export function showBanner(payload) {
  const HOST_ID = "safedm-banner-host";
  const THEMES = {
    PENDING: { bg: "#dcebfd", fg: "#0b2545", mark: "…" },
    DANGEROUS: { bg: "#fef3f2", fg: "#7a271a", mark: "!" },
    SUSPICIOUS: { bg: "#fffaeb", fg: "#7a2e0e", mark: "!" },
    NO_SIGNAL: { bg: "#eff5fc", fg: "#0b2545", mark: "✓" },
    UNKNOWN: { bg: "#eff5fc", fg: "#0b2545", mark: "?" },
  };
  document.getElementById(HOST_ID)?.remove();

  const theme = THEMES[payload.state] || THEMES.UNKNOWN;
  const host = document.createElement("div");
  host.id = HOST_ID;
  host.style.cssText = "all:initial;position:fixed;top:14px;left:50%;transform:translateX(-50%);z-index:2147483647;";
  const root = host.attachShadow({ mode: "closed" });

  const style = document.createElement("style");
  style.textContent = `
    .card{box-sizing:border-box;width:min(460px,calc(100vw - 24px));display:flex;gap:12px;align-items:flex-start;padding:16px 18px;border-radius:24px;
      background:${theme.bg};color:${theme.fg};font:14px/1.4 Inter,system-ui,"Segoe UI",sans-serif;box-shadow:0 6px 20px rgba(11,37,69,.18)}
    .mark{flex:none;width:32px;height:32px;border-radius:50%;background:#fff;display:grid;place-items:center;font-weight:800}
    .body{flex:1;min-width:0}
    .brand{margin:0 0 2px;font-size:12px;font-weight:600;opacity:.75}
    .title{margin:0;font-size:16px;font-weight:700;line-height:1.25}
    ul{margin:8px 0 0;padding-left:18px}li{margin:2px 0}
    .url{margin:8px 0 0;font-size:12px;opacity:.75;word-break:break-all}
    button{flex:none;border:0;background:#fff;color:inherit;border-radius:999px;width:28px;height:28px;font-size:16px;cursor:pointer}
    button:focus-visible{outline:2px solid #1d6fd1;outline-offset:2px}
  `;
  const card = document.createElement("div");
  card.className = "card";
  card.setAttribute("role", "status");

  const mark = document.createElement("div");
  mark.className = "mark";
  mark.textContent = theme.mark;
  const body = document.createElement("div");
  body.className = "body";
  const brand = document.createElement("p");
  brand.className = "brand";
  brand.textContent = "SafeDM";
  const title = document.createElement("p");
  title.className = "title";
  title.textContent = payload.headline || "";
  body.append(brand, title);
  if (payload.reasons?.length) {
    const list = document.createElement("ul");
    for (const text of payload.reasons) {
      const item = document.createElement("li");
      item.textContent = text;
      list.append(item);
    }
    body.append(list);
  }
  if (payload.url) {
    const url = document.createElement("p");
    url.className = "url";
    url.textContent = payload.url;
    body.append(url);
  }
  const close = document.createElement("button");
  close.type = "button";
  close.setAttribute("aria-label", "Fermer");
  close.textContent = "×";
  close.addEventListener("click", () => host.remove());

  card.append(mark, body, close);
  root.append(style, card);
  (document.body || document.documentElement).append(host);
  if (payload.state !== "PENDING") setTimeout(() => host.isConnected && host.remove(), payload.state === "DANGEROUS" ? 20000 : 12000);
}
