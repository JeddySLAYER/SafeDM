import { useCallback, useEffect, useState } from "react";
import { Plus, Trash2 } from "lucide-react";
import {
  addSecurityFileHash,
  addSecurityOfficialApp,
  getSecurityRules,
  publishSecurityRules,
  removeSecurityFileHash,
  removeSecurityOfficialApp,
} from "../services/adminApi";
import {
  Alert,
  ConfirmDialog,
  DetailSheet,
  EmptyState,
  Field,
  PageHeader,
  Spinner,
} from "../components/ui";

export default function SecurityRulesPage() {
  const [data, setData] = useState(null);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [saving, setSaving] = useState(false);
  const [sheet, setSheet] = useState(null);
  const [removeTarget, setRemoveTarget] = useState(null);
  const [appForm, setAppForm] = useState({ package_name: "", name: "", certificate_sha256: "" });
  const [hashForm, setHashForm] = useState({ sha256: "", label: "", file_type: "" });
  const [publishForm, setPublishForm] = useState({ version: "", rollout_percentage: 0, rollout_stage: "canary" });
  const load = useCallback(async () => {
    setError("");
    try {
      const next = await getSecurityRules();
      setData(next);
      setPublishForm((current) => ({
        ...current,
        version: next.version || current.version,
        rollout_percentage: next.rollout?.percentage ?? current.rollout_percentage,
        rollout_stage: next.rollout?.stage || current.rollout_stage,
      }));
    } catch (err) {
      setError(err.message);
    }
  }, []);

  useEffect(() => { load(); }, [load]);

  async function submit(action, successMessage) {
    setSaving(true);
    setError("");
    setMessage("");
    try {
      await action();
      setMessage(successMessage);
      setSheet(null);
      await load();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  }

  function openSheet(type) {
    setError("");
    setMessage("");
    setSheet(type);
  }

  async function removeEntry() {
    if (!removeTarget) return;
    await submit(
      () => removeTarget.type === "app"
        ? removeSecurityOfficialApp(removeTarget.value)
        : removeSecurityFileHash(removeTarget.value),
      "Entrée retirée du manifeste actif.",
    );
    setRemoveTarget(null);
  }

  return (
    <div>
      <PageHeader
        title="Règles de sécurité"
        subtitle="Catalogue actif distribué aux appareils : règles locales, applications officielles et empreintes connues."
        actions={
          <>
            <button type="button" className="btn ghost" onClick={load}>Actualiser</button>
            <button type="button" className="btn primary" onClick={() => openSheet("publish")}>Publier</button>
          </>
        }
      />
      {error ? <Alert tone="error">{error}</Alert> : null}
      {message ? <Alert tone="ok" onDismiss={() => setMessage("")}>{message}</Alert> : null}
      {!data && !error ? <Spinner label="Chargement du catalogue…" /> : null}
      {data ? (
        <>
          <section className="stats-grid">
            <article className="stat-card"><span>Version</span><strong>{data.version || "—"}</strong></article>
            <article className="stat-card"><span>Applications officielles</span><strong>{data.official_apps.length}</strong></article>
            <article className="stat-card"><span>Empreintes connues</span><strong>{data.known_file_hashes.length}</strong></article>
            <article className="stat-card"><span>Rollout</span><strong>{data.rollout?.percentage ?? 0}%</strong></article>
          </section>
          <section className="panel">
            <div className="panel-heading">
              <div><h2>Applications officielles</h2><p className="muted">Empreintes de certificats Android autorisées.</p></div>
              <button type="button" className="btn ghost" onClick={() => openSheet("app")}><Plus size={16} aria-hidden />Ajouter</button>
            </div>
            {!data.official_apps.length ? (
              <EmptyState title="Catalogue vide" description="Aucune signature APK officielle n'est publiée dans le manifeste actif." />
            ) : (
              <div className="table-wrap"><table><thead><tr><th>Paquet</th><th>Nom</th><th>Certificat</th><th /></tr></thead><tbody>
                {data.official_apps.map((app) => <tr key={`${app.package_name}-${app.certificate_sha256}`}><td>{app.package_name}</td><td>{app.name}</td><td><code>{app.certificate_sha256}</code></td><td><button type="button" className="icon-btn" aria-label={`Retirer ${app.name}`} onClick={() => setRemoveTarget({ type: "app", value: app.package_name })}><Trash2 size={16} aria-hidden /></button></td></tr>)}
              </tbody></table></div>
            )}
          </section>
          <section className="panel">
            <div className="panel-heading">
              <div><h2>Empreintes de fichiers</h2><p className="muted">Seul le SHA-256 est distribué ; le fichier reste local.</p></div>
              <button type="button" className="btn ghost" onClick={() => openSheet("hash")}><Plus size={16} aria-hidden />Ajouter</button>
            </div>
            {!data.known_file_hashes.length ? <EmptyState title="Aucune empreinte publiée" description="Les fichiers ne sont jamais envoyés par le mobile ; seules leurs empreintes pourront être ajoutées." /> : (
              <ul className="catalog-list">{data.known_file_hashes.map((item) => <li key={item.sha256}><div className="catalog-row"><span><code>{item.sha256}</code><small>{item.label || "Sans libellé"}{item.file_type ? ` · ${item.file_type}` : ""}</small></span><button type="button" className="icon-btn" aria-label={`Retirer ${item.label || item.sha256}`} onClick={() => setRemoveTarget({ type: "hash", value: item.sha256 })}><Trash2 size={16} aria-hidden /></button></div></li>)}</ul>
            )}
          </section>
          <section className="panel">
            <h2>Publication</h2>
            <p className="muted">La publication met à jour la version et le rollout du manifeste ; elle ne signe pas automatiquement l’artefact.</p>
            <button type="button" className="btn outline" onClick={() => openSheet("publish")}>Modifier la publication</button>
          </section>
        </>
      ) : null}

      <DetailSheet open={sheet === "app"} title="Ajouter une application officielle" eyebrow="Catalogue signé" onClose={() => !saving && setSheet(null)}>
        <form className="form-grid" onSubmit={(event) => { event.preventDefault(); submit(() => addSecurityOfficialApp(appForm), "Application ajoutée au manifeste actif."); }}>
          <Field label="Nom"><input value={appForm.name} onChange={(event) => setAppForm({ ...appForm, name: event.target.value })} required placeholder="SafeDM" /></Field>
          <Field label="Package Android" hint="Exemple : com.example.safedm"><input value={appForm.package_name} onChange={(event) => setAppForm({ ...appForm, package_name: event.target.value })} required placeholder="com.example.safedm" /></Field>
          <Field label="SHA-256 du certificat" hint="64 caractères hexadécimaux"><input value={appForm.certificate_sha256} onChange={(event) => setAppForm({ ...appForm, certificate_sha256: event.target.value })} required placeholder="a3f1…" /></Field>
          <button className="btn primary" type="submit" disabled={saving}>{saving ? "Enregistrement…" : "Ajouter au catalogue"}</button>
        </form>
      </DetailSheet>

      <DetailSheet open={sheet === "hash"} title="Ajouter une empreinte de fichier" eyebrow="Catalogue de détection" onClose={() => !saving && setSheet(null)}>
        <form className="form-grid" onSubmit={(event) => { event.preventDefault(); submit(() => addSecurityFileHash(hashForm), "Empreinte ajoutée au manifeste actif."); }}>
          <Field label="SHA-256" hint="64 caractères hexadécimaux"><input value={hashForm.sha256} onChange={(event) => setHashForm({ ...hashForm, sha256: event.target.value })} required placeholder="a3f1…" /></Field>
          <Field label="Libellé"><input value={hashForm.label} onChange={(event) => setHashForm({ ...hashForm, label: event.target.value })} required placeholder="APK malveillant identifié" /></Field>
          <Field label="Type de fichier" hint="Optionnel"><input value={hashForm.file_type} onChange={(event) => setHashForm({ ...hashForm, file_type: event.target.value })} placeholder="apk" /></Field>
          <button className="btn primary" type="submit" disabled={saving}>{saving ? "Enregistrement…" : "Ajouter l’empreinte"}</button>
        </form>
      </DetailSheet>

      <DetailSheet open={sheet === "publish"} title="Publier le manifeste" eyebrow="Versionnement" onClose={() => !saving && setSheet(null)}>
        <form className="form-grid" onSubmit={(event) => { event.preventDefault(); submit(() => publishSecurityRules({ ...publishForm, rollout_percentage: Number(publishForm.rollout_percentage) }), "Manifeste publié."); }}>
          <Field label="Version"><input value={publishForm.version} onChange={(event) => setPublishForm({ ...publishForm, version: event.target.value })} required placeholder="rules-1.0.1" /></Field>
          <Field label="Pourcentage canari"><input type="number" min="0" max="100" value={publishForm.rollout_percentage} onChange={(event) => setPublishForm({ ...publishForm, rollout_percentage: event.target.value })} /></Field>
          <Field label="Étape"><select value={publishForm.rollout_stage} onChange={(event) => setPublishForm({ ...publishForm, rollout_stage: event.target.value })}><option value="canary">Canari</option><option value="full">Généralisation</option><option value="paused">En pause</option></select></Field>
          <p className="panel-note">La signature cryptographique doit être produite par le processus de publication prévu ; cette action ne la fabrique pas.</p>
          <button className="btn primary" type="submit" disabled={saving}>{saving ? "Publication…" : "Publier la version"}</button>
        </form>
      </DetailSheet>

      <ConfirmDialog
        open={Boolean(removeTarget)}
        title="Retirer cette entrée ?"
        message="Les prochains appareils ne la recevront plus après publication du manifeste."
        confirmLabel="Retirer"
        danger
        busy={saving}
        onCancel={() => !saving && setRemoveTarget(null)}
        onConfirm={removeEntry}
      />
    </div>
  );
}
