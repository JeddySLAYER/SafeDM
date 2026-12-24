import { useEffect, useState } from "react";
import { parseApiBase } from "../shared/api.js";
import { DEFAULT_API_BASE } from "../shared/config.js";
import { ensureOriginAllowed } from "../shared/permissions.js";
import { clearAll, getApiBase, setApiBase } from "../shared/storage.js";

export default function Options() {
  const [apiBase, setValue] = useState(DEFAULT_API_BASE);
  const [notice, setNotice] = useState(null); // { tone: "success" | "failure", text }
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    getApiBase().then((base) => setValue(base || DEFAULT_API_BASE));
  }, []);

  async function save(event) {
    event.preventDefault();
    const base = parseApiBase(apiBase);
    if (!base) return setNotice({ tone: "failure", text: "Utilisez une adresse HTTPS, ou localhost pour le développement." });
    setBusy(true);
    try {
      // Chrome bloque les requêtes vers un hôte non déclaré : la permission se demande ici, sur un clic.
      if (base !== DEFAULT_API_BASE && !(await ensureOriginAllowed(base))) {
        return setNotice({ tone: "failure", text: "Chrome n’a pas autorisé ce serveur. Acceptez la demande de permission, puis réessayez." });
      }
      await setApiBase(base === DEFAULT_API_BASE ? "" : base);
      setNotice({ tone: "success", text: "Paramètres enregistrés." });
    } finally {
      setBusy(false);
    }
  }

  async function test() {
    const base = parseApiBase(apiBase);
    if (!base) return setNotice({ tone: "failure", text: "Adresse invalide." });
    setBusy(true);
    try {
      if (!(await ensureOriginAllowed(base))) return setNotice({ tone: "failure", text: "Chrome n’a pas autorisé ce serveur : test impossible." });
      const response = await fetch(`${base}/health`, { signal: AbortSignal.timeout(8000) });
      setNotice(response.ok ? { tone: "success", text: "Serveur joignable." } : { tone: "failure", text: "Le serveur répond mais signale un problème." });
    } catch {
      setNotice({ tone: "failure", text: "Serveur inaccessible ou délai dépassé." });
    } finally {
      setBusy(false);
    }
  }

  async function reset() {
    setValue(DEFAULT_API_BASE);
    await setApiBase("");
    setNotice({ tone: "success", text: "Serveur officiel restauré." });
  }

  async function wipe() {
    await clearAll();
    setValue(DEFAULT_API_BASE);
    setNotice({ tone: "success", text: "Données de l’extension effacées." });
  }

  return (
    <main>
      <header className="options-hero">
        <h1>Paramètres de SafeDM</h1>
        <p>L’extension vérifie les liens, sans compte et sans rien enregistrer.</p>
      </header>

      <section className="options-card">
        <h2>Serveur de vérification</h2>
        <p className="muted">Quand vous vérifiez un lien, son adresse est envoyée à ce serveur pour être comparée à plusieurs sources. Votre navigation n’est jamais transmise.</p>
        <form onSubmit={save} className="field">
          <label htmlFor="api">Adresse du serveur</label>
          <input id="api" value={apiBase} onChange={(e) => setValue(e.target.value)} spellCheck="false" required />
          <span className="hint">HTTPS obligatoire à distance ; HTTP seulement pour localhost.</span>
          <div className="actions">
            <button className="btn primary" type="submit" disabled={busy}>Enregistrer</button>
            <button className="btn" type="button" onClick={test} disabled={busy}>Tester</button>
            <button className="btn" type="button" onClick={reset} disabled={busy}>Serveur officiel</button>
          </div>
        </form>
      </section>

      <section className="options-card">
        <h2>Données locales</h2>
        <p className="muted">L’extension ne garde que l’adresse du serveur choisie ci-dessus.</p>
        <div className="actions"><button className="btn danger" type="button" onClick={wipe}>Tout effacer</button></div>
      </section>

      {notice ? <p className={`status ${notice.tone}`} role={notice.tone === "failure" ? "alert" : "status"}>{notice.text}</p> : null}
    </main>
  );
}
