import { Download, Trash2 } from "lucide-react";
import { EmptyState } from "../../components/ui";
import { mlStatus } from "../../copy/glossary";
import { formatRate } from "../../utils/format";

export function DatasetList({ datasets, datasetId, onOpen, onExport, onDelete }) {
  if (!datasets.length) {
    return (
      <EmptyState
        title="Aucun jeu"
        description="Ouvrez Ajouter pour importer un fichier, ou chargez le jeu intégré."
      />
    );
  }
  return (
    <ul className="catalog-list">
      {datasets.map((d) => (
        <li className="training-list-row" key={d.id}>
          <button
            type="button"
            className={String(d.id) === String(datasetId) ? "catalog-row is-selected" : "catalog-row"}
            onClick={() => onOpen(d.id)}
          >
            <span>
              #{d.id} {d.name}
              <small>
                {d.sample_count} exemples · {d.benign_count} bénins · {d.malicious_count} malveillants
              </small>
            </span>
            <span className="pill soft">Aperçu</span>
          </button>
          <div className="training-row-actions">
            <button type="button" className="btn small ghost" aria-label={`Exporter le jeu ${d.name}`} title="Télécharger en JSONL pour scripts/train_text_model.py" onClick={() => onExport(d.id)}><Download size={15} aria-hidden /> Exporter</button>
            <button type="button" className="btn small danger" aria-label={`Supprimer le jeu ${d.name}`} title="Supprimer ce jeu" onClick={() => onDelete(d.id, d.name)}><Trash2 size={15} aria-hidden /> Supprimer</button>
          </div>
        </li>
      ))}
    </ul>
  );
}

export function RunList({ runs, selectedId, onOpen, onDelete }) {
  if (!runs.length) {
    return <EmptyState title="Aucun entraînement" description="Lancez un entraînement pour voir les métriques ici." />;
  }
  return (
    <ul className="catalog-list">
      {runs.map((r) => (
        <li className="training-list-row" key={r.id}>
          <button
            type="button"
            className={selectedId === r.id ? "catalog-row is-selected" : "catalog-row"}
            onClick={() => onOpen(r.id)}
          >
            <span>
              Entraînement #{r.id} · {mlStatus(r.status)}
              {r.publishable ? " · publiable" : ""}
              {r.metrics_summary ? (
                <small>
                  Faux positifs {formatRate(r.metrics_summary.false_positive_rate)} · rappel{" "}
                  {formatRate(r.metrics_summary.recall)}
                </small>
              ) : null}
            </span>
            <span className="pill soft">Détail</span>
          </button>
          <div className="training-row-actions">
            <button type="button" className="btn small danger" aria-label={`Supprimer l’entraînement ${r.id}`} title="Supprimer cet entraînement" onClick={() => onDelete(r.id)}><Trash2 size={15} aria-hidden /> Supprimer</button>
          </div>
        </li>
      ))}
    </ul>
  );
}

export function SamplePreview({ rows, empty }) {
  if (!rows.length) return <p className="muted">{empty}</p>;
  return (
    <div className="sample-list">
      {rows.map((row, index) => (
        <article className="sample-row" key={`${index}-${row.expected}`}>
          <span className={`pill ${isBenign(row.expected) ? "soft" : "draft"}`}>{row.expected || "sans étiquette"}</span>
          <p>{row.message}</p>
        </article>
      ))}
    </div>
  );
}

function isBenign(label) {
  const value = String(label || "").toLowerCase();
  return ["benign", "safe", "ham", "ok", "legit", "legitimate", "benign_marketing"].includes(value);
}
