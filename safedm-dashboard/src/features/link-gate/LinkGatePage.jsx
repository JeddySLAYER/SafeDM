import { useCallback, useEffect, useState } from "react";
import { checkLink, getLinkGateEvents } from "../../services/adminApi";
import {
  Alert,
  BusyButton,
  EmptyState,
  Field,
  Freshness,
  LoadingOverlay,
  PageHeader,
  Pager,
  Skeleton,
  Spinner,
} from "../../components/ui";
import { LINK_DECISION_LABELS } from "../../copy/glossary";

const DECISIONS = ["ALLOW", "WARN", "BLOCK"];
const VERDICT = {
  DANGEROUS: ["Dangereux", "danger"],
  SUSPICIOUS: ["Suspect", "warn"],
  NO_SIGNAL: ["Aucun signal", "ok"],
  UNKNOWN: ["Impossible de confirmer", "soft"],
};
const SOURCE_STATUS = { MALICIOUS: "Dangereux", SUSPICIOUS: "Suspect", CLEAN: "Rien trouvé", UNAVAILABLE: "N’a pas répondu" };

/** Teste un lien comme le fait l’app : plusieurs sources de réputation, puis lecture de la page. */
function LinkTester() {
  const [url, setUrl] = useState("");
  const [busy, setBusy] = useState(false);
  const [result, setResult] = useState(null);
  const [error, setError] = useState("");

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      setResult(await checkLink(url.trim()));
    } catch (err) {
      setResult(null);
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  const [label, tone] = result ? VERDICT[result.verdict] || VERDICT.UNKNOWN : [];
  return (
    <section className="panel link-tester">
      <h2>Tester un lien</h2>
      <p className="muted">Même vérification que dans l’app : réputation auprès de plusieurs sources, puis lecture de la page sans l’ouvrir sur un téléphone.</p>
      <form className="inline-form" onSubmit={submit}>
        <Field label="Adresse à vérifier">
          <input value={url} onChange={(e) => setUrl(e.target.value)} placeholder="https://…" required minLength={4} />
        </Field>
        <BusyButton type="submit" busy={busy} disabled={!url.trim()}>Vérifier</BusyButton>
      </form>
      <Alert tone="error" onDismiss={() => setError("")}>{error}</Alert>
      {result ? (
        <div className="link-result" aria-live="polite">
          <p><span className={`pill ${tone}`}>{label}</span> <strong>{result.headline}</strong> <small className="muted">Confiance {result.confidence} / 100</small></p>
          {result.final_url && result.final_url !== result.url ? <p className="muted">Mène finalement vers : <code>{result.final_url}</code></p> : null}
          <ul className="plain-list">
            {result.sources.map((s) => (
              <li key={s.name}><strong>{s.name}</strong> — {SOURCE_STATUS[s.status] || s.status}{s.detail ? <span className="muted"> · {s.detail}</span> : null}</li>
            ))}
          </ul>
          {result.reasons.length ? (
            <ul className="plain-list">
              {result.reasons.map((r, i) => <li key={`${r.code}-${i}`}><strong>{r.title}</strong>{r.detail ? <span className="muted"> — {r.detail}</span> : null}</li>)}
            </ul>
          ) : null}
          <p className="muted">{result.page_inspected ? "La page a été lue par le serveur." : "La page n’a pas pu être lue."}</p>
        </div>
      ) : null}
    </section>
  );
}

export default function LinkGatePage() {
  const [decision, setDecision] = useState("");
  const [data, setData] = useState({ items: [], total: 0, page: 1, page_size: 20 });
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [updatedAt, setUpdatedAt] = useState("");

  const load = useCallback(
    async (page = 1, { soft = false } = {}) => {
      setError("");
      if (soft) setRefreshing(true);
      else setLoading(true);
      try {
        setData(
          await getLinkGateEvents({
            page,
            pageSize: 20,
            decision: decision || undefined,
          }),
        );
        setUpdatedAt(new Date().toISOString());
      } catch (err) {
        setError(err.message);
      } finally {
        setLoading(false);
        setRefreshing(false);
      }
    },
    [decision],
  );

  useEffect(() => {
    load(1);
  }, [load]);

  return (
    <div>
      <PageHeader
        title="Vérification de liens"
        subtitle="Testez un lien et consultez le journal des décisions (adresse et score, jamais le contenu des pages)."
        actions={
          <>
            <Freshness updatedAt={updatedAt} refreshing={refreshing} />
            <button type="button" className="btn ghost" disabled={refreshing} onClick={() => load(data.page || 1, { soft: true })}>Actualiser</button>
          </>
        }
      />
      <LinkTester />
      <div className="toolbar">
        <label>
          Décision
          <select value={decision} onChange={(e) => setDecision(e.target.value)}>
            <option value="">Toutes</option>
            {DECISIONS.map((d) => (
              <option key={d} value={d}>
                {LINK_DECISION_LABELS[d] || d}
              </option>
            ))}
          </select>
        </label>
      </div>
      <Alert tone="error" onDismiss={() => setError("")}>
        {error}
      </Alert>

      {loading ? (
        <div className="panel">
          <Spinner label="Chargement…" />
          <Skeleton rows={5} />
        </div>
      ) : (
        <>
          <div className="table-wrap">
            <LoadingOverlay show={refreshing} />
            {data.items.length === 0 ? (
              <EmptyState
                title="Aucun événement"
                description="Les vérifications de liens depuis l’app apparaîtront ici."
              />
            ) : (
              <table>
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Décision</th>
                    <th>Score</th>
                    <th>User</th>
                    <th>Domaine</th>
                    <th>URL</th>
                    <th>Date</th>
                  </tr>
                </thead>
                <tbody>
                  {data.items.map((e) => (
                    <tr key={e.id}>
                      <td>{e.id}</td>
                      <td>
                        <span className="pill soft">{LINK_DECISION_LABELS[e.decision] || e.decision}</span>
                      </td>
                      <td>{e.risk_score}</td>
                      <td>{e.username || e.user_id || "—"}</td>
                      <td>{e.domain || "—"}</td>
                      <td className="clip" title={e.url}>
                        {e.url}
                      </td>
                      <td>
                        {e.created_at
                          ? new Date(e.created_at).toLocaleString("fr-FR")
                          : "—"}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
          <Pager data={data} busy={refreshing} onPage={(page) => load(page, { soft: true })} />
        </>
      )}
    </div>
  );
}
