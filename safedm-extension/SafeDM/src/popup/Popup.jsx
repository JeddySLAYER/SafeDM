import { useEffect, useState } from "react";
import { checkLink } from "../links/check.js";
import { Verdict } from "../links/verdict.js";

const PILL = {
  [Verdict.DANGEROUS]: "Dangereux",
  [Verdict.SUSPICIOUS]: "Suspect",
  [Verdict.NO_SIGNAL]: "Aucun signal",
  [Verdict.UNKNOWN]: "Non confirmé",
};
const SOURCE_LABEL = { MALICIOUS: "Signalé", SUSPICIOUS: "Suspect", CLEAN: "Rien trouvé", UNAVAILABLE: "Indisponible" };

function Result({ result }) {
  const tone = result.verdict.toLowerCase();
  return (
    <section className={`card ${tone}`} aria-live="polite">
      <span className={`pill ${tone}`}>{PILL[result.verdict]}</span>
      <p className="headline">{result.headline}</p>
      {result.reasons.length ? (
        <ul className="reasons">
          {result.reasons.slice(0, 4).map((r) => (
            <li key={r.code}><strong>{r.title}</strong>{r.detail}</li>
          ))}
        </ul>
      ) : null}
      <div className="sources" aria-label="Sources consultées">
        {result.sources.map((s) => (
          <div key={s.name}><span>{s.name}</span><span>{SOURCE_LABEL[s.status] || s.status}</span></div>
        ))}
      </div>
      {result.pageInspected ? <p className="note">La page a été lue par le serveur sans que vous l’ouvriez.</p> : null}
      {result.finalUrl && result.finalUrl !== result.url ? <p className="note">Après redirections : {result.finalUrl}</p> : null}
    </section>
  );
}

export default function Popup() {
  const [value, setValue] = useState("");
  const [busy, setBusy] = useState(false);
  const [result, setResult] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    // L'onglet courant sert de point de départ ; l'autorisation « activeTab » est donnée à l'ouverture de la fenêtre.
    chrome.tabs?.query({ active: true, currentWindow: true }).then(([tab]) => {
      if (tab?.url && /^https?:\/\//i.test(tab.url)) setValue((prev) => prev || tab.url);
    }).catch(() => {});
  }, []);

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    setResult(null);
    try {
      setResult(await checkLink(value));
    } catch (err) {
      setError(err.message || "La vérification n’a pas abouti.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <header className="popup-hero">
        <div className="brand"><img src="/icon.png" alt="" /> SafeDM</div>
        <h1>Ce lien est-il un piège&nbsp;?</h1>
        <p className="muted">Collez-le ici ou faites un clic droit dessus sur une page.</p>
      </header>
      <main className="popup-main">
        <form onSubmit={submit} className="field">
          <label htmlFor="link">Adresse du lien</label>
          <input id="link" type="text" value={value} onChange={(e) => setValue(e.target.value)} placeholder="https://…" spellCheck="false" autoComplete="off" />
          <button className="btn primary" type="submit" disabled={busy || !value.trim()}>{busy ? "Vérification…" : "Vérifier ce lien"}</button>
          <span className="hint">Seule l’adresse est envoyée au serveur SafeDM, jamais le contenu de vos pages.</span>
        </form>
        {error ? <p className="error" role="alert">{error}</p> : null}
        {result ? <Result result={result} /> : null}
        <div className="footer">
          <span className="note">Aucun signal ne veut pas dire sûr.</span>
          <button type="button" className="link" onClick={() => chrome.runtime.openOptionsPage()}>Paramètres</button>
        </div>
      </main>
    </>
  );
}
