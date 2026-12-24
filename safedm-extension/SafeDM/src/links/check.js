import { post } from "../shared/api.js";
import { normalizeUrl } from "./extract.js";
import { inspectLocally } from "./local.js";
import { mergeVerdicts } from "./verdict.js";

/**
 * Vérifie un lien en deux couches : analyse locale immédiate (toujours), puis serveur (réputation de plusieurs
 * sources et lecture de la page). Seule l'adresse est envoyée. Si le serveur ne répond pas, le résultat local reste utile.
 */
export async function checkLink(input) {
  const url = normalizeUrl(input);
  if (!url) throw new Error("Ce n’est pas une adresse web (http ou https).");
  const local = inspectLocally(url);
  let online = null;
  let onlineError = null;
  try {
    // Ce qui suit « # » reste dans le navigateur (parfois un jeton de connexion) : jamais envoyé.
    online = await post("links/check", { url: url.split("#")[0] });
  } catch (error) {
    onlineError = error?.message || "Le serveur n’a pas répondu.";
  }
  return { url, ...mergeVerdicts({ local, online, onlineError }) };
}
