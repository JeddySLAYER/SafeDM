import { checkLink } from "../links/check.js";
import { extractLinks } from "../links/extract.js";
import { Verdict } from "../links/verdict.js";
import { showBanner } from "./banner.js";

const MENU_LINK = "safedm-check-link";
const MENU_SELECTION = "safedm-check-selection";
const WORST = [Verdict.DANGEROUS, Verdict.SUSPICIOUS, Verdict.UNKNOWN, Verdict.NO_SIGNAL];

function createMenus() {
  chrome.contextMenus.removeAll(() => {
    chrome.contextMenus.create({ id: MENU_LINK, title: "Vérifier ce lien avec SafeDM", contexts: ["link"] });
    chrome.contextMenus.create({ id: MENU_SELECTION, title: "Vérifier les liens du texte avec SafeDM", contexts: ["selection"] });
  });
}

chrome.runtime.onInstalled.addListener(createMenus);
chrome.runtime.onStartup.addListener(createMenus);

async function show(tabId, payload) {
  if (!tabId) return;
  try {
    await chrome.scripting.executeScript({ target: { tabId }, func: showBanner, args: [payload] });
  } catch {
    // Pages internes de Chrome, boutique d'extensions… : aucune injection possible, on ne fait rien.
  }
}

function describe(result) {
  return {
    state: result.verdict,
    headline: result.headline,
    reasons: result.reasons.slice(0, 3).map((r) => r.title),
    url: result.url,
  };
}

chrome.contextMenus.onClicked.addListener(async (info, tab) => {
  const tabId = tab?.id;
  const links = info.menuItemId === MENU_LINK ? [info.linkUrl] : extractLinks(info.selectionText);
  if (!links.filter(Boolean).length) {
    await show(tabId, { state: Verdict.UNKNOWN, headline: "Aucun lien dans ce texte.", reasons: ["SafeDM vérifie les liens : sélectionnez-en un ou faites un clic droit dessus."] });
    return;
  }
  await show(tabId, { state: "PENDING", headline: "Vérification en cours…", url: links[0] });
  try {
    // Un lien illisible ne doit pas faire perdre le résultat des autres.
    const settled = await Promise.allSettled(links.map((link) => checkLink(link)));
    const results = settled.filter((r) => r.status === "fulfilled").map((r) => r.value);
    if (!results.length) throw settled[0].reason;
    const worst = results.sort((a, b) => WORST.indexOf(a.verdict) - WORST.indexOf(b.verdict))[0];
    const payload = describe(worst);
    if (results.length > 1) payload.headline = `${results.length} liens vérifiés. Le plus risqué : ${payload.headline.toLowerCase()}`;
    await show(tabId, payload);
  } catch (error) {
    await show(tabId, { state: Verdict.UNKNOWN, headline: error?.message || "La vérification n’a pas abouti." });
  }
});
