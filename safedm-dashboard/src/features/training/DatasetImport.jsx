import { useMemo, useRef, useState } from "react";
import { CloudUpload, FileText } from "lucide-react";
import { Alert, BusyButton, Field } from "../../components/ui";
import {
  DATASET_ACCEPT,
  buildCases,
  chunk,
  guessMapping,
  labelValues,
  parseDatasetFile,
  qualityNotes,
} from "../../utils/datasetImport";
import { appendMlDataset, createMlDataset } from "../../services/adminApi";
import "./training.css";

const MAX_FILE_MB = 60;
const CHOICES = [
  ["legitimate", "Légitime"],
  ["malicious", "Arnaque"],
  ["ignore", "Ignorer"],
];

/**
 * Import guidé : fichier (CSV, TSV, JSON, JSONL, texte) → colonnes → étiquettes → contrôle qualité → envoi par lots.
 * Plusieurs fichiers peuvent alimenter le même jeu : on choisit un jeu existant comme destination.
 */
export default function DatasetImport({ datasets, onDone, toast }) {
  const fileInput = useRef(null);
  const [source, setSource] = useState(null); // { name, format, columns, rows }
  const [error, setError] = useState("");
  const [mapping, setMapping] = useState({ message: "", label: "" });
  const [labelMap, setLabelMap] = useState({});
  const [fixedLabel, setFixedLabel] = useState("");
  const [target, setTarget] = useState("new");
  const [name, setName] = useState("");
  const [progress, setProgress] = useState(null); // { done, total }
  const [dragging, setDragging] = useState(false);

  async function readFile(file) {
    if (!file) return;
    setError("");
    if (file.size > MAX_FILE_MB * 1024 * 1024) {
      setError(`Fichier trop lourd (${Math.round(file.size / 1048576)} Mo). Découpez-le en parties de ${MAX_FILE_MB} Mo au plus.`);
      return;
    }
    try {
      const parsed = parseDatasetFile(file.name, await file.text());
      if (!parsed.rows.length) throw new Error("Aucune ligne trouvée dans ce fichier.");
      const guess = guessMapping(parsed.columns, parsed.rows);
      setSource({ name: file.name, ...parsed });
      setMapping(guess);
      setFixedLabel(guess.label ? "" : "legitimate");
      setLabelMap(Object.fromEntries(labelValues(parsed.rows, guess.label).map((v) => [v.value, v.guess])));
      if (!name) setName(file.name.replace(/\.[^.]+$/, ""));
    } catch (err) {
      setSource(null);
      setError(err.message || "Fichier illisible.");
    }
  }

  function pickLabelColumn(column) {
    setMapping((m) => ({ ...m, label: column }));
    if (column) {
      setFixedLabel("");
      setLabelMap(Object.fromEntries(labelValues(source.rows, column).map((v) => [v.value, v.guess])));
    } else setFixedLabel("legitimate");
  }

  const values = useMemo(() => (source && mapping.label ? labelValues(source.rows, mapping.label) : []), [source, mapping.label]);
  const result = useMemo(
    () => (source && mapping.message ? buildCases(source.rows, { ...mapping, labelMap, fixedLabel }) : null),
    [source, mapping, labelMap, fixedLabel],
  );
  const notes = result ? qualityNotes(result.report) : [];
  const unmapped = values.filter((v) => labelMap[v.value] === "ignore").length;

  async function send() {
    const batches = chunk(result.cases);
    setProgress({ done: 0, total: result.cases.length });
    try {
      let datasetId = target === "new" ? null : Number(target);
      let sent = 0;
      let duplicates = 0;
      for (const batch of batches) {
        if (datasetId === null) {
          const created = await createMlDataset({ name: name.trim() || `import-${Date.now()}`, content: batch, source: "upload" });
          datasetId = created.id;
        } else {
          duplicates += (await appendMlDataset(datasetId, batch)).duplicates;
        }
        sent += batch.length;
        setProgress({ done: sent, total: result.cases.length });
      }
      toast(`${result.cases.length - duplicates} exemples ajoutés${duplicates ? ` (${duplicates} déjà présents)` : ""}.`, "success");
      setSource(null);
      setProgress(null);
      onDone(String(datasetId));
    } catch (err) {
      setProgress(null);
      setError(`${err.message} Les lots déjà envoyés restent dans le jeu : vous pouvez relancer sans créer de doublons.`);
    }
  }

  const sending = progress !== null;
  return (
    <div className="import-flow">
      <div
        className={`dropzone${dragging ? " is-over" : ""}`}
        onDragOver={(e) => { e.preventDefault(); setDragging(true); }}
        onDragLeave={() => setDragging(false)}
        onDrop={(e) => { e.preventDefault(); setDragging(false); readFile(e.dataTransfer.files?.[0]); }}
      >
        <FileText size={22} aria-hidden />
        <p><strong>Déposez un fichier</strong> ou <button type="button" className="link-btn" onClick={() => fileInput.current?.click()}>parcourez</button></p>
        <p className="field-hint">CSV, TSV, JSON, JSONL ou texte · {MAX_FILE_MB} Mo au plus · colonnes détectées automatiquement</p>
        <input ref={fileInput} type="file" hidden accept={DATASET_ACCEPT} onChange={(e) => { readFile(e.target.files?.[0]); e.target.value = ""; }} />
      </div>
      <Alert tone="error">{error}</Alert>

      {source ? (
        <>
          <section className="import-step">
            <h3><span className="step-no">1</span> Colonnes <span className="pill soft">{source.format}</span> <span className="muted">{source.name} · {source.rows.length.toLocaleString("fr-FR")} lignes</span></h3>
            <div className="form-grid two">
              <Field label="Le message">
                <select value={mapping.message} onChange={(e) => setMapping({ ...mapping, message: e.target.value })}>
                  {source.columns.map((c) => <option key={c}>{c}</option>)}
                </select>
              </Field>
              <Field label="L’étiquette" hint="Arnaque ou légitime">
                <select value={mapping.label} onChange={(e) => pickLabelColumn(e.target.value)}>
                  <option value="">Pas de colonne : tout le fichier a la même étiquette</option>
                  {source.columns.filter((c) => c !== mapping.message).map((c) => <option key={c}>{c}</option>)}
                </select>
              </Field>
            </div>
            {!mapping.label ? (
              <Field label="Étiquette de tout le fichier">
                <select value={fixedLabel} onChange={(e) => setFixedLabel(e.target.value)}>
                  <option value="legitimate">Légitime</option>
                  <option value="malicious">Arnaque</option>
                </select>
              </Field>
            ) : null}
          </section>

          {mapping.label ? (
            <section className="import-step">
              <h3><span className="step-no">2</span> Étiquettes {unmapped ? <span className="muted">· {unmapped} valeur(s) ignorée(s)</span> : null}</h3>
              <div className="label-map">
                {values.map((v) => (
                  <div className="label-row" key={v.value || "(vide)"}>
                    <code>{v.value || "(vide)"}</code>
                    <span className="muted">{v.count.toLocaleString("fr-FR")}</span>
                    <div className="segmented" role="radiogroup" aria-label={`Étiquette pour ${v.value || "vide"}`}>
                      {CHOICES.map(([id, label]) => (
                        <button key={id} type="button" role="radio" aria-checked={(labelMap[v.value] || "ignore") === id}
                          className={(labelMap[v.value] || "ignore") === id ? `on ${id}` : ""}
                          onClick={() => setLabelMap({ ...labelMap, [v.value]: id })}>{label}</button>
                      ))}
                    </div>
                  </div>
                ))}
              </div>
            </section>
          ) : null}

          {result ? (
            <section className="import-step">
              <h3><span className="step-no">{mapping.label ? 3 : 2}</span> Contrôle avant envoi</h3>
              <div className="stat-grid compact">
                <div className="stat-card"><p className="stat-value">{result.report.kept.toLocaleString("fr-FR")}</p><p className="stat-label">Exemples retenus</p></div>
                <div className="stat-card"><p className="stat-value">{result.report.malicious.toLocaleString("fr-FR")}</p><p className="stat-label">Arnaques</p></div>
                <div className="stat-card"><p className="stat-value">{result.report.legitimate.toLocaleString("fr-FR")}</p><p className="stat-label">Légitimes</p></div>
                <div className="stat-card"><p className="stat-value">{(result.report.duplicates + result.report.empty + result.report.tooShort + result.report.ignored).toLocaleString("fr-FR")}</p>
                  <p className="stat-label">Écartés ({result.report.duplicates} doublons · {result.report.empty} vides · {result.report.tooShort} trop courts · {result.report.ignored} ignorés)</p></div>
              </div>
              {notes.map((n) => <Alert key={n.text} tone={n.tone}>{n.text}</Alert>)}
              <div className="table-wrap"><table><thead><tr><th>Aperçu du message</th><th>Étiquette</th></tr></thead>
                <tbody>{result.cases.slice(0, 6).map((c, i) => (
                  <tr key={i}><td className="clip">{c.message}</td><td><span className={`pill ${c.expected === "malicious" ? "danger" : "ok"}`}>{c.expected === "malicious" ? "Arnaque" : "Légitime"}</span></td></tr>
                ))}</tbody></table></div>

              <div className="form-grid two">
                <Field label="Destination">
                  <select value={target} onChange={(e) => setTarget(e.target.value)} disabled={sending}>
                    <option value="new">Nouveau jeu</option>
                    {datasets.map((d) => <option key={d.id} value={d.id}>Ajouter à #{d.id} {d.name} ({d.sample_count})</option>)}
                  </select>
                </Field>
                {target === "new" ? <Field label="Nom du jeu"><input value={name} onChange={(e) => setName(e.target.value)} placeholder="ex. sms-togo-décembre" disabled={sending} /></Field> : null}
              </div>
              {sending ? (
                <div className="progress" role="progressbar" aria-valuemin={0} aria-valuemax={progress.total} aria-valuenow={progress.done}>
                  <span style={{ width: `${(progress.done / Math.max(progress.total, 1)) * 100}%` }} />
                  <em>{progress.done.toLocaleString("fr-FR")} / {progress.total.toLocaleString("fr-FR")}</em>
                </div>
              ) : null}
              <div className="form-actions">
                <BusyButton busy={sending} busyLabel="Envoi par lots…" disabled={!result.cases.length} onClick={send}>
                  <CloudUpload size={16} aria-hidden /> Envoyer {result.cases.length.toLocaleString("fr-FR")} exemples
                </BusyButton>
              </div>
            </section>
          ) : null}
        </>
      ) : null}
    </div>
  );
}
