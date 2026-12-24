import { useCallback, useEffect, useState } from "react";
import { Plus } from "lucide-react";
import {
  createBulletin,
  deleteBulletin,
  getBulletins,
  publishBulletin,
  unpublishBulletin,
  updateBulletin,
} from "../../services/adminApi";
import { Alert, CheckboxField, ConfirmDialog, DetailSheet, EmptyState, Field, PageHeader, Spinner } from "../../components/ui";
import "./news.css";

const LEVELS = {
  info: "À savoir",
  warning: "Arnaque en cours",
  urgent: "Agir maintenant",
};

const CATEGORIES = {
  GENERAL: "Général",
  MOBILE_MONEY: "Mobile Money",
  FAKE_CONTEST: "Faux concours",
  JOB_OFFER: "Fausse offre d’emploi",
  INVESTMENT: "Faux investissement",
  IMPERSONATION: "Usurpation",
  PHISHING_LINK: "Faux lien",
  SOFTWARE_UPDATE: "Mise à jour",
};

const PUSH_MESSAGES = {
  none: "Publié. Les téléphones le recevront à leur prochain relevé (toutes les 6 h).",
  sent: "Publié et notification envoyée : les téléphones le récupèrent maintenant.",
  not_configured: "Publié, mais les notifications push ne sont pas configurées sur le serveur. Les téléphones le recevront à leur prochain relevé (toutes les 6 h).",
  failed: "Publié, mais l’envoi de la notification a échoué. Les téléphones le recevront à leur prochain relevé (toutes les 6 h).",
};
const STATUS = { draft: "Brouillon", published: "Publié", archived: "Retiré" };

const EMPTY = { title: "", body: "", level: "warning", category: "MOBILE_MONEY", action: "", source_name: "", source_url: "" };

function toPayload(form) {
  const payload = { ...form };
  for (const key of ["action", "source_name", "source_url", "category"]) {
    if (!payload[key]) payload[key] = null;
  }
  return payload;
}

export default function BulletinsPage() {
  const [items, setItems] = useState(null);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [saving, setSaving] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState(EMPTY);
  const [confirm, setConfirm] = useState(null);
  const [pushNow, setPushNow] = useState(false);

  const load = useCallback(async () => {
    setError("");
    try {
      setItems(await getBulletins());
    } catch (err) {
      setError(err.message);
    }
  }, []);

  useEffect(() => { load(); }, [load]);

  async function run(action, successMessage) {
    setSaving(true);
    setError("");
    setMessage("");
    try {
      await action();
      setMessage(successMessage);
      setEditing(null);
      setConfirm(null);
      await load();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  }

  function open(item) {
    setError("");
    setMessage("");
    setForm(item ? {
      title: item.title,
      body: item.body,
      level: item.level,
      category: item.category || "",
      action: item.action || "",
      source_name: item.source_name || "",
      source_url: item.source_url || "",
    } : EMPTY);
    setEditing(item ? item.id : "new");
  }

  function save(event) {
    event.preventDefault();
    const payload = toPayload(form);
    run(
      () => (editing === "new" ? createBulletin(payload) : updateBulletin(editing, payload)),
      "Brouillon enregistré. Il n’est pas encore visible dans l’app.",
    );
  }

  async function publishNow(item) {
    setSaving(true);
    setError("");
    setMessage("");
    try {
      const result = await publishBulletin(item.id, { push: pushNow });
      setMessage(PUSH_MESSAGES[result.push_status || "none"]);
      setConfirm(null);
      await load();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  }

  function confirmAction() {
    const { type, item } = confirm;
    if (type === "publish") return publishNow(item);
    if (type === "unpublish") return run(() => unpublishBulletin(item.id), "Retiré de l’app.");
    return run(() => deleteBulletin(item.id), "Brouillon supprimé.");
  }

  const drafts = items?.filter((b) => b.status === "draft").length ?? 0;
  const published = items?.filter((b) => b.status === "published").length ?? 0;

  return (
    <div>
      <PageHeader
        title="Actualités"
        subtitle="Bulletins de sécurité envoyés aux utilisateurs. Rien n’est visible dans l’app avant publication."
        actions={
          <>
            <button type="button" className="btn ghost" onClick={load}>Actualiser</button>
            <button type="button" className="btn primary" onClick={() => open(null)}><Plus size={16} aria-hidden />Nouveau bulletin</button>
          </>
        }
      />
      {error ? <Alert tone="error">{error}</Alert> : null}
      {message ? <Alert tone="ok" onDismiss={() => setMessage("")}>{message}</Alert> : null}
      {!items && !error ? <Spinner label="Chargement des bulletins…" /> : null}
      {items ? (
        <>
          <section className="stats-grid">
            <article className="stat-card"><span>À relire</span><strong>{drafts}</strong></article>
            <article className="stat-card"><span>Publiés</span><strong>{published}</strong></article>
          </section>
          <section className="panel">
            {!items.length ? (
              <EmptyState
                title="Aucun bulletin"
                description="Rédigez-en un, ou lancez scripts/draft_bulletins.py pour proposer des brouillons à partir des failles déjà exploitées (CISA KEV)."
              />
            ) : (
              <div className="table-wrap"><table>
                <thead><tr><th>Titre</th><th>Niveau</th><th>Catégorie</th><th>État</th><th>Source</th><th /></tr></thead>
                <tbody>
                  {items.map((item) => (
                    <tr key={item.id}>
                      <td><button type="button" className="link-btn" onClick={() => open(item)}>{item.title}</button></td>
                      <td>{LEVELS[item.level] || item.level}</td>
                      <td>{CATEGORIES[item.category] || "—"}</td>
                      <td>{STATUS[item.status] || item.status}{item.published_at ? <small className="muted"> · {new Date(item.published_at).toLocaleString("fr-FR")}</small> : null}</td>
                      <td>{item.source_name || "—"}</td>
                      <td className="row-actions">
                        {item.status !== "published" ? (
                          <button type="button" className="btn outline" onClick={() => { setPushNow(item.level === "urgent"); setConfirm({ type: "publish", item }); }}>Publier</button>
                        ) : (
                          <button type="button" className="btn ghost" onClick={() => setConfirm({ type: "unpublish", item })}>Retirer</button>
                        )}
                        {item.status !== "published" ? (
                          <button type="button" className="btn ghost" onClick={() => setConfirm({ type: "delete", item })}>Supprimer</button>
                        ) : null}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table></div>
            )}
          </section>
        </>
      ) : null}

      <DetailSheet open={editing !== null} title={editing === "new" ? "Nouveau bulletin" : "Modifier le bulletin"} eyebrow="Lu sur téléphone : court et concret" onClose={() => !saving && setEditing(null)}>
        <form className="form-grid" onSubmit={save}>
          <Field label="Titre" hint="120 caractères maximum"><input value={form.title} maxLength={120} minLength={5} required onChange={(e) => setForm({ ...form, title: e.target.value })} placeholder="Faux agents Flooz : ils demandent votre code" /></Field>
          <Field label="Texte" hint={`${form.body.length}/1500 — ce qui se passe, comment le reconnaître`}><textarea rows={6} value={form.body} maxLength={1500} minLength={20} required onChange={(e) => setForm({ ...form, body: e.target.value })} /></Field>
          <Field label="Le geste à faire" hint="Une phrase. Exemple : Raccrochez et appelez le service client officiel."><input value={form.action} maxLength={160} onChange={(e) => setForm({ ...form, action: e.target.value })} /></Field>
          <Field label="Niveau" hint="« Agir maintenant » envoie une notification qui sonne."><select value={form.level} onChange={(e) => setForm({ ...form, level: e.target.value })}>{Object.entries(LEVELS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></Field>
          <Field label="Catégorie"><select value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })}>{Object.entries(CATEGORIES).map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></Field>
          <Field label="Source" hint="Optionnel : qui l’a constaté"><input value={form.source_name} maxLength={80} onChange={(e) => setForm({ ...form, source_name: e.target.value })} placeholder="Signalements SafeDM" /></Field>
          <Field label="Lien de la source" hint="Optionnel, https://"><input type="url" value={form.source_url} onChange={(e) => setForm({ ...form, source_url: e.target.value })} /></Field>
          <button className="btn primary" type="submit" disabled={saving}>{saving ? "Enregistrement…" : "Enregistrer le brouillon"}</button>
        </form>
      </DetailSheet>

      <ConfirmDialog
        open={Boolean(confirm)}
        title={confirm?.type === "publish" ? "Publier ce bulletin ?" : confirm?.type === "unpublish" ? "Retirer ce bulletin de l’app ?" : "Supprimer ce brouillon ?"}
        message={confirm?.type === "publish" ? "Tous les utilisateurs le recevront. Relisez-le : une notification déjà affichée ne peut pas être rappelée." : confirm?.type === "unpublish" ? "Il disparaîtra des téléphones à leur prochaine synchronisation." : "Cette action est définitive."}
        confirmLabel={confirm?.type === "publish" ? "Publier" : confirm?.type === "unpublish" ? "Retirer" : "Supprimer"}
        danger={confirm?.type !== "publish"}
        busy={saving}
        onCancel={() => !saving && setConfirm(null)}
        onConfirm={confirmAction}
      >
        {confirm?.type === "publish" ? (
          <CheckboxField
            label="Prévenir les téléphones tout de suite (notification push)"
            checked={pushNow}
            onChange={(e) => setPushNow(e.target.checked)}
          />
        ) : null}
      </ConfirmDialog>
    </div>
  );
}
