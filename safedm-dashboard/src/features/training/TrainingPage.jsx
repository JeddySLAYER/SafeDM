import { useCallback, useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import {
  Activity,
  ArrowRight,
  BrainCircuit,
  CloudUpload,
  FlaskConical,
  MessageSquareText,
  Play,
  RefreshCw,
  Rocket,
} from "lucide-react";
import {
  Alert,
  BusyButton,
  CheckboxField,
  ConfirmDialog,
  DetailSheet,
  Field,
  Freshness,
  PageHeader,
  Spinner,
  Tabs,
} from "../../components/ui";
import { useToast } from "../../context/useToast";
import { mlStatus, reviewStatus } from "../../copy/glossary";
import DatasetImport from "./DatasetImport";
import { MetricsPanel, TryResultCard } from "./RunMetrics";
import { TfliteDiagnostic } from "./TfliteDiagnostic";
import { DatasetList, RunList, SamplePreview } from "./TrainingLists";
import {
  deleteMlDataset,
  deleteMlRun,
  evaluateMlTflite,
  exportMlDataset,
  getMlDataset,
  getMlRun,
  listMlDatasets,
  listMlRuns,
  promoteMlRun,
  reviewMlArtifact,
  reviewMlRun,
  seedBuiltinMlDataset,
  startMlTrain,
  tryMlMessage,
} from "../../services/adminApi";
import "./training.css";

const TABS = [
  { id: "data", icon: CloudUpload, title: "Jeux", hint: "Voir les exemples" },
  { id: "add", icon: FlaskConical, title: "Ajouter", hint: "Importer un fichier" },
  { id: "train", icon: BrainCircuit, title: "Entraîner", hint: "Calculer le modèle" },
  { id: "runs", icon: Play, title: "Résultats", hint: "Métriques et déploiement" },
  { id: "try", icon: MessageSquareText, title: "Tester", hint: "Message → verdict" },
  { id: "tflite", icon: Activity, title: "Diagnostic TFLite", hint: "Vérifier le modèle" },
];
const TAB_IDS = TABS.map((entry) => entry.id);

const TESTED_RUNS_KEY = "safedm.ml.testedRuns";

function readTestedRuns() {
  try {
    const raw = JSON.parse(localStorage.getItem(TESTED_RUNS_KEY) || "[]");
    return Array.isArray(raw) ? raw : [];
  } catch {
    return [];
  }
}

export default function TrainingPage() {
  const { toast } = useToast();
  const [searchParams, setSearchParams] = useSearchParams();
  const [datasets, setDatasets] = useState([]);
  const [runs, setRuns] = useState([]);
  const [selectedRun, setSelectedRun] = useState(null);
  const [datasetId, setDatasetId] = useState("");
  const [preview, setPreview] = useState(null);
  const [tab, setTab] = useState(() => {
    const requested = searchParams.get("tab");
    return TAB_IDS.includes(requested) ? requested : "data";
  });
  const [processOpen, setProcessOpen] = useState(false);
  const [promoteCanary, setPromoteCanary] = useState(false);
  const [tryText, setTryText] = useState(
    "URGENT: votre compte bancaire est suspendu. Cliquez https://bit.ly/verify-now",
  );
  const [tryResult, setTryResult] = useState(null);
  const [tfliteResult, setTfliteResult] = useState(null);
  const [testedRuns, setTestedRuns] = useState(readTestedRuns);
  const [tfliteModelFile, setTfliteModelFile] = useState(null);
  const [mobileFeatures, setMobileFeatures] = useState(null);
  const [mobileResults, setMobileResults] = useState(null);
  const [mobileMessages, setMobileMessages] = useState(null);
  const [mobileFeatureFile, setMobileFeatureFile] = useState("");
  const [mobileReportText, setMobileReportText] = useState("");
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [busyAction, setBusyAction] = useState("");
  const [error, setError] = useState("");
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleteBusy, setDeleteBusy] = useState(false);
  const [updatedAt, setUpdatedAt] = useState("");

  const refresh = useCallback(async () => {
    setError("");
    setBusyAction("refresh");
    try {
      const [d, r] = await Promise.all([listMlDatasets(), listMlRuns()]);
      setDatasets(d.items || []);
      setRuns(r.items || []);
      setDatasetId((current) => current || (d.items?.[0] ? String(d.items[0].id) : ""));
      setUpdatedAt(new Date().toISOString());
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
      setBusyAction("");
    }
  }, []);

  useEffect(() => {
    refresh();
  }, [refresh]);

  useEffect(() => {
    const runParam = searchParams.get("run");
    if (!runParam || selectedRun) return;
    if (runs.some((r) => String(r.id) === runParam)) openRun(Number(runParam));
    // openRun is stable enough for this one-shot restore
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [runs]);

  async function runAction(actionKey, action, successMessage) {
    setBusy(true);
    setBusyAction(actionKey);
    setError("");
    try {
      const result = await action();
      if (successMessage) toast(successMessage);
      return result;
    } catch (err) {
      setError(err.message);
      toast(err.message, "error");
      throw err;
    } finally {
      setBusy(false);
      setBusyAction("");
    }
  }

  async function onSeed() {
    try {
      const created = await runAction("seed", () => seedBuiltinMlDataset(), "Jeu intégré importé");
      setDatasetId(String(created.id));
      selectTab("data");
      await refresh();
    } catch {
      /* toast already shown */
    }
  }

  async function onTrain() {
    if (!datasetId) return;
    try {
      const run = await runAction(
        "train",
        () =>
          startMlTrain({
            dataset_id: Number(datasetId),
            promote_canary: promoteCanary,
          }),
        null,
      );
      if (promoteCanary) {
        toast(run.publishable ? "Entraînement terminé — préparé pour le canary à 0 %." : "Entraînement terminé — seuils non atteints, aucun canary préparé.", run.publishable ? "success" : "error");
      } else {
        toast("Entraînement terminé");
      }
      showRun(run);
      await refresh();
    } catch {
      /* toast already shown */
    }
  }

  function selectTab(id) {
    if (!TAB_IDS.includes(id)) return;
    setTab(id);
    setSearchParams((prev) => {
      const next = new URLSearchParams(prev);
      next.set("tab", id);
      if (id !== "runs") next.delete("run");
      return next;
    }, { replace: true });
  }

  function showRun(run, { activate = true } = {}) {
    setSelectedRun(run);
    if (run) {
      if (activate) setTab("runs");
      setSearchParams((prev) => {
        const next = new URLSearchParams(prev);
        if (activate) next.set("tab", "runs");
        next.set("run", String(run.id));
        return next;
      }, { replace: true });
    }
  }

  async function openRun(id) {
    try {
      showRun(await runAction("open-run", () => getMlRun(id)), { activate: false });
    } catch {
      /* toast already shown */
    }
  }

  function closeRun() {
    setSelectedRun(null);
    setSearchParams((prev) => {
      const next = new URLSearchParams(prev);
      next.delete("run");
      return next;
    }, { replace: true });
  }

  async function openDataset(id) {
    setDatasetId(String(id));
    try {
      setPreview(await runAction("open-dataset", () => getMlDataset(id)));
    } catch {
      /* toast already shown */
    }
  }

  async function onExport(id) {
    try {
      await runAction("export", () => exportMlDataset(id), "Jeu téléchargé");
    } catch {
      /* toast already shown */
    }
  }

  async function confirmDelete() {
    if (!deleteTarget || deleteBusy) return;
    setDeleteBusy(true);
    try {
      if (deleteTarget.type === "dataset") {
        await deleteMlDataset(deleteTarget.id);
        if (String(datasetId) === String(deleteTarget.id)) {
          setPreview(null);
          setDatasetId("");
        }
        if (selectedRun?.dataset_id === deleteTarget.id) closeRun();
      } else {
        await deleteMlRun(deleteTarget.id);
        if (selectedRun?.id === deleteTarget.id) closeRun();
      }
      toast(deleteTarget.type === "dataset" ? "Jeu et entraînements associés supprimés" : "Entraînement et fichiers associés supprimés");
      await refresh();
    } catch (err) {
      setError(err.message);
      toast(err.message, "error");
    } finally {
      setDeleteBusy(false);
      setDeleteTarget(null);
    }
  }

  async function onPromote(id) {
    try {
      await runAction("promote", () => promoteMlRun(id), "Modèle placé en canary à 0 %.");
      setSelectedRun(await getMlRun(id));
      toast("Ouvrez Opérations pour activer un pourcentage.", "success");
    } catch {
      /* toast already shown */
    }
  }

  function markTested(runId) {
    const key = runId ?? "adhoc";
    setTestedRuns((current) => {
      if (current.includes(key)) return current;
      const next = [...current, key];
      try {
        localStorage.setItem(TESTED_RUNS_KEY, JSON.stringify(next));
      } catch {
        /* storage unavailable — keep in memory only */
      }
      return next;
    });
  }

  async function onTry() {
    try {
      const result = await runAction(
        "try",
        () =>
          tryMlMessage({
            message: tryText,
            run_id: selectedRun?.id || null,
          }),
        "Évaluation terminée",
      );
      setTryResult(result);
      markTested(selectedRun?.id);
    } catch {
      setTryResult(null);
    }
  }

  async function onEvaluateTflite() {
    if (!datasetId) return;
    try {
      const result = await runAction(
        "tflite-evaluate",
        () => evaluateMlTflite(datasetId, selectedRun?.id || null, mobileFeatures, mobileResults, mobileMessages, tfliteModelFile),
        "Évaluation du fichier TFLite terminée",
      );
      setTfliteResult(result);
      markTested(selectedRun?.id);
    } catch {
      /* toast already shown */
    }
  }

  async function onReviewArtifact(status) {
    const id = tfliteResult?.artifact?.id;
    if (!id) return;
    try {
      const updated = await runAction("review-artifact", () => reviewMlArtifact(id, status), "Revue de l’artefact enregistrée");
      setTfliteResult((current) => ({ ...current, artifact: updated }));
    } catch {
      /* toast already shown */
    }
  }

  async function onReviewRun(status) {
    if (!selectedRun?.id) return;
    try {
      const updated = await runAction("review-run", () => reviewMlRun(selectedRun.id, status), "Revue de l’entraînement enregistrée");
      setSelectedRun(updated);
      await refresh();
    } catch {
      /* toast already shown */
    }
  }

  function importMobileReport(data, label = "rapport Android") {
    const vectors = Array.isArray(data)
      ? data
      : data.mobile_features || data.features || data.rows?.map((row) => row.features || row.mobile_features);
    if (!Array.isArray(vectors) || vectors.some((vector) => !Array.isArray(vector))) {
      throw new Error("Le JSON doit contenir une liste de vecteurs de caractéristiques.");
    }
    setMobileFeatures(vectors);
    setMobileResults(Array.isArray(data.mobile_results) ? data.mobile_results : null);
    setMobileMessages(Array.isArray(data.mobile_messages) ? data.mobile_messages : null);
    setMobileFeatureFile(label);
    setTfliteResult(null);
  }

  const summary = selectedRun?.metrics_summary;
  const fullMetrics = selectedRun?.metrics;
  const operational = fullMetrics?.at_operational_threshold || summary;
  const testKey = selectedRun?.id ?? "adhoc";
  const hasTestResult = Boolean(tryResult || tfliteResult) || testedRuns.includes(testKey);
  const stages = buildStages({ datasets, runs, hasTestResult });
  const nextStage = stages.find((stage) => !stage.done);
  const tabState = Object.fromEntries(TAB_IDS.map((id) => [id, stageTabState(id, stages, nextStage)]));

  return (
    <div>
      <PageHeader
        title="Entraînement"
        subtitle="Préparez un jeu, entraînez, testez un message, puis activez depuis Opérations."
        actions={
          <>
            <Freshness updatedAt={updatedAt} refreshing={busyAction === "refresh"} />
            <button type="button" className="btn ghost" onClick={() => setProcessOpen(true)}>
              Comment ça marche
            </button>
            <BusyButton
              className="btn ghost"
              busy={busyAction === "refresh"}
              busyLabel="Actualisation…"
              onClick={refresh}
              disabled={busy || loading}
            >
              <RefreshCw size={16} aria-hidden />
              Actualiser
            </BusyButton>
          </>
        }
      />

      {error ? <Alert tone="error">{error}</Alert> : null}
      <Alert tone="warn">
        L’entraînement lancé ici ne sert qu’à l’ancienne app (1.x). Pour l’app Android 2.x : exportez un jeu (onglet Jeux), puis
        lancez <code>scripts/train_text_model.py</code>. Il faut au moins 500 messages de chaque type.
      </Alert>

      <div className="panel">
        <div className="stage-banner">
          <div className="stage-banner-text">
            <p className="eyebrow">Parcours d’entraînement</p>
            {nextStage ? (
              <button
                type="button"
                className="stage-next"
                onClick={() => selectTab(nextStage.tab)}
                title={`Aller à l’onglet ${nextStage.label}`}
              >
                Prochaine étape : <strong>{nextStage.label}</strong>
                <ArrowRight size={15} aria-hidden />
              </button>
            ) : (
              <p className="stage-next is-complete">
                Cycle complet — <strong>prêt pour la production</strong>
              </p>
            )}
          </div>
          {selectedRun ? <span className="pill soft">Entraînement #{selectedRun.id}</span> : null}
        </div>
        <Tabs
          label="Parcours d’entraînement"
          tabs={TABS.map((entry) => ({ ...entry, state: tabState[entry.id] }))}
          current={tab}
          onSelect={selectTab}
        />

        {loading ? <Spinner label="Chargement…" /> : null}

        {!loading && tab === "data" ? (
          <div id="panel-data" role="tabpanel" tabIndex={0} aria-labelledby="tab-data"><DatasetList datasets={datasets} datasetId={datasetId} onOpen={openDataset} onExport={onExport} onDelete={(id, name) => setDeleteTarget({ type: "dataset", id, name })} /></div>
        ) : null}

        {!loading && tab === "add" ? (
          <div id="panel-add" role="tabpanel" tabIndex={0} aria-labelledby="tab-add">
            <DatasetImport datasets={datasets} toast={toast} onDone={async (id) => { setDatasetId(id); selectTab("data"); await refresh(); }} />
            <div className="form-actions">
              <BusyButton className="btn ghost" busy={busyAction === "seed"} busyLabel="Import…" onClick={onSeed}>
                Importer le jeu intégré
              </BusyButton>
            </div>
          </div>
        ) : null}

        {!loading && tab === "train" ? (
          <div id="panel-train" className="form-grid" role="tabpanel" tabIndex={0} aria-labelledby="tab-train">
            <p className="panel-note">
              L’entraînement produit un patch JSON à poids entiers — c’est ce que l’ancienne app (1.x) télécharge.
              La case ci-dessous le copie vers le canary à <strong>0 %</strong> seulement s’il est <strong>publiable</strong> (seuils atteints : rappel ≥ 60 %, faux positifs ≤ 10 %) : aucun appareil ne change tant qu’Opérations n’a pas approuvé un pourcentage.
            </p>
            <Field label="Jeu">
              <select value={datasetId} onChange={(e) => setDatasetId(e.target.value)} disabled={Boolean(preview) || loading}>
                {datasets.map((d) => (
                  <option key={d.id} value={d.id}>
                    #{d.id} {d.name} ({d.sample_count})
                  </option>
                ))}
              </select>
            </Field>
            <CheckboxField
              label="Si publiable, préparer le canary à 0 % à la fin (aucun impact appareil)"
              checked={promoteCanary}
              onChange={(e) => setPromoteCanary(e.target.checked)}
            />
            <div className="form-actions">
              <BusyButton
                busy={busyAction === "train"}
                busyLabel="Entraînement…"
                onClick={onTrain}
                disabled={!datasetId}
              >
                <Play size={16} aria-hidden /> Lancer l’entraînement
              </BusyButton>
            </div>
          </div>
        ) : null}

        {!loading && tab === "runs" ? (
          <div id="panel-runs" role="tabpanel" tabIndex={0} aria-labelledby="tab-runs"><RunList runs={runs} selectedId={selectedRun?.id} onOpen={openRun} onDelete={(id) => setDeleteTarget({ type: "run", id })} /></div>
        ) : null}

        {!loading && tab === "try" ? (
          <div id="panel-try" className="form-grid" role="tabpanel" tabIndex={0} aria-labelledby="tab-try">
            <p className="panel-note">
              Teste le <strong>patch JSON entier</strong> (même math que l’app après mise à jour OTA).
              Ce n’est pas le fichier TFLite bundlé. Sans entraînement sélectionné, le manifeste canary du serveur est utilisé
              (le canary est la version de modèle actuellement déployée sur une partie du trafic).
            </p>
            <Field label="Entraînement à évaluer (optionnel)">
              <select
                value={selectedRun?.id || ""}
                onChange={(e) => {
                  const id = Number(e.target.value);
                  if (id) openRun(id);
                  else closeRun();
                }}
              >
                <option value="">Manifeste canary actuel</option>
                {runs
                  .filter((r) => r.status === "succeeded")
                  .map((r) => (
                    <option key={r.id} value={r.id}>
                      Entraînement #{r.id}
                      {r.publishable ? " · publiable" : ""}
                    </option>
                  ))}
              </select>
            </Field>
            <Field label="Message à classer">
              <textarea rows={5} value={tryText} onChange={(e) => setTryText(e.target.value)} />
            </Field>
            <div className="form-actions">
              <BusyButton busy={busyAction === "try"} busyLabel="Évaluation…" onClick={onTry} disabled={!tryText.trim()}>
                <MessageSquareText size={16} aria-hidden /> Évaluer le message
              </BusyButton>
            </div>
            {tryResult ? <TryResultCard result={tryResult} /> : null}
          </div>
        ) : null}

        {!loading && tab === "tflite" ? (
          <div id="panel-tflite" className="form-grid" role="tabpanel" tabIndex={0} aria-labelledby="tab-tflite">
            <p className="panel-note">
              Évaluez un fichier TFLite sur les messages étiquetés. Choisissez un modèle ci-dessous ou laissez le champ
              vide pour utiliser le modèle bundlé dans l’app. L’analyse s’exécute sur le serveur de l’API configurée,
              en local ou après déploiement. Le fichier envoyé est supprimé après l’évaluation.
            </p>
            <h3 className="substep">1 · Sources</h3>
            <Field label="Modèle TFLite à évaluer (optionnel)" hint="Fichier .tflite, jusqu’à 25 Mio. Il est transmis à l’API configurée et conservé temporairement pendant l’évaluation uniquement.">
              <input key={tfliteModelFile ? "model-selected" : "model-empty"} type="file" accept=".tflite,application/octet-stream" onChange={(event) => { setTfliteModelFile(event.target.files?.[0] || null); setTfliteResult(null); }} />
            </Field>
            {tfliteModelFile ? (
              <div className="form-actions">
                <span className="muted">Modèle choisi : {tfliteModelFile.name} · {(tfliteModelFile.size / (1024 * 1024)).toFixed(2)} Mio</span>
                <button type="button" className="btn ghost" onClick={() => { setTfliteModelFile(null); setTfliteResult(null); }}>Utiliser le modèle bundlé</button>
              </div>
            ) : null}
            <Field label="Jeu d’évaluation">
              <select value={datasetId} onChange={(event) => { setDatasetId(event.target.value); setTfliteResult(null); setMobileFeatures(null); setMobileResults(null); setMobileMessages(null); setMobileFeatureFile(""); }}>
                {datasets.map((dataset) => (
                  <option key={dataset.id} value={dataset.id}>
                    #{dataset.id} {dataset.name} ({dataset.sample_count} exemples)
                  </option>
                ))}
              </select>
            </Field>
            <Field
              label="Coller le rapport Android (optionnel)"
              hint="Sur Android : Paramètres → Diagnostic du modèle local → copier le rapport. Le JSON doit correspondre au jeu choisi."
            >
              <textarea
                rows={4}
                value={mobileReportText}
                onChange={(event) => setMobileReportText(event.target.value)}
                placeholder='Collez ici le JSON copié depuis Paramètres → Diagnostic du modèle local.'
              />
            </Field>
            <div className="form-actions">
              <BusyButton
                className="btn ghost"
                disabled={!mobileReportText.trim()}
                onClick={() => {
                  try {
                    importMobileReport(JSON.parse(mobileReportText), "rapport mobile collé");
                    setError("");
                  } catch (err) {
                    setError(`Rapport Android invalide : ${err.message}`);
                  }
                }}
              >
                Charger le rapport collé
              </BusyButton>
            </div>
            <Field label="Ou importer le rapport JSON">
              <input
                type="file"
                accept=".json,application/json"
                onChange={async (event) => {
                  const file = event.target.files?.[0];
                  setTfliteResult(null);
                  if (!file) {
                    setMobileFeatures(null);
                    setMobileResults(null);
                    setMobileMessages(null);
                    setMobileFeatureFile("");
                    return;
                  }
                  try {
                    const data = JSON.parse(await file.text());
                    importMobileReport(data, file.name);
                  } catch (err) {
                    setMobileFeatures(null);
                    setMobileResults(null);
                    setMobileMessages(null);
                    setMobileFeatureFile("");
                    setError(`Rapport Android invalide : ${err.message}`);
                  }
                }}
              />
            </Field>
            {mobileFeatures ? <p className="muted">Rapport Android chargé : {mobileFeatureFile} · {mobileFeatures.length} vecteurs. Le nombre doit correspondre au jeu.</p> : null}
            <Field label="Patch JSON à comparer" hint="L’entraînement sélectionné est comparé au TFLite. Sans entraînement, le manifeste canary est utilisé s’il existe.">
              <select
                value={selectedRun?.id || ""}
                onChange={(event) => {
                  const id = Number(event.target.value);
                  if (id) openRun(id);
                  else closeRun();
                }}
              >
                <option value="">Manifeste canary actuel</option>
                {runs.filter((run) => run.status === "succeeded").map((run) => (
                  <option key={run.id} value={run.id}>Entraînement #{run.id}{run.publishable ? " · publiable" : ""}</option>
                ))}
              </select>
            </Field>
            <h3 className="substep">2 · Évaluer</h3>
            <div className="form-actions">
              <BusyButton
                busy={busyAction === "tflite-evaluate"}
                busyLabel="Envoi et évaluation…"
                onClick={onEvaluateTflite}
                disabled={!datasetId || busy}
              >
                <Activity size={16} aria-hidden /> Évaluer le modèle
              </BusyButton>
            </div>
            <h3 className="substep">3 · Résultats</h3>
            {tfliteResult ? (
              <>
                <TfliteDiagnostic result={tfliteResult} />
                {tfliteResult.artifact ? (
                  <div className="form-actions">
                    <span className="muted">Revue artefact : {reviewStatus(tfliteResult.artifact.review_status)}</span>
                    <BusyButton className="btn ghost" busy={busyAction === "review-artifact"} onClick={() => onReviewArtifact("approved")}>Approuver l’artefact</BusyButton>
                    <BusyButton className="btn ghost" busy={busyAction === "review-artifact"} onClick={() => onReviewArtifact("rejected")}>Rejeter</BusyButton>
                  </div>
                ) : null}
              </>
            ) : (
              <p className="muted">Lancez une évaluation pour afficher le diagnostic ici.</p>
            )}
          </div>
        ) : null}
      </div>

      <DetailSheet
        open={processOpen}
        title="Du jeu de données au téléphone"
        eyebrow="Processus"
        onClose={() => setProcessOpen(false)}
      >
        <ol className="process-list">
          <li>
            <span className="process-num">1</span>
            <div>
              <strong>Préparer le jeu</strong>
              <p>Des messages déjà classés. L’envoi les enregistre, il n’entraîne pas le modèle.</p>
            </div>
          </li>
          <li>
            <span className="process-num">2</span>
            <div>
              <strong>Lancer l’entraînement</strong>
              <p>Produit des métriques. Un entraînement publiable a passé les seuils (rappel ≥ 60 %, faux positifs ≤ 10 %).</p>
            </div>
          </li>
          <li>
            <span className="process-num">3</span>
            <div>
              <strong>Tester</strong>
              <p>Onglet Tester : un message → verdict du patch entier (comme le téléphone après OTA).</p>
            </div>
          </li>
          <li>
            <span className="process-num">4</span>
            <div>
              <strong>Pousser vers le canary</strong>
              <p>Copie le modèle dans le manifeste à 0 %. Les téléphones ne basculent pas encore.</p>
            </div>
          </li>
          <li>
            <span className="process-num">5</span>
            <div>
              <strong>Activer dans Opérations</strong>
              <p>
                <Link to="/operations">Opérations</Link> choisit le pourcentage d’appareils.
              </p>
            </div>
          </li>
        </ol>
      </DetailSheet>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title={deleteTarget?.type === "dataset" ? "Supprimer ce jeu ?" : "Supprimer cet entraînement ?"}
        message={deleteTarget?.type === "dataset"
          ? `« ${deleteTarget.name} » et son historique de runs seront supprimés, ainsi que leurs fichiers locaux d’entraînement. Un patch déjà copié dans le canary n’est pas retiré.`
          : "L’historique de cet entraînement et ses fichiers locaux seront supprimés. Un patch déjà copié dans le canary n’est pas retiré."}
        confirmLabel="Supprimer"
        danger
        busy={deleteBusy}
        onCancel={() => setDeleteTarget(null)}
        onConfirm={confirmDelete}
      />

      <DetailSheet
        open={Boolean(preview)}
        title={preview ? preview.name : "Jeu"}
        eyebrow="Aperçu du jeu"
        onClose={() => setPreview(null)}
      >
        {preview ? (
          <>
            <p className="muted">
              {preview.sample_count} exemples · {preview.benign_count} bénins · {preview.malicious_count} malveillants
            </p>
            <SamplePreview rows={preview.preview || []} empty="Aucun exemple à afficher." />
            <div className="form-actions">
              <BusyButton
                onClick={() => {
                  setDatasetId(String(preview.id));
                  setPreview(null);
                  selectTab("train");
                }}
              >
                Entraîner avec ce jeu
              </BusyButton>
            </div>
          </>
        ) : null}
      </DetailSheet>

      <DetailSheet
        open={Boolean(selectedRun) && tab !== "try" && tab !== "tflite"}
        title={selectedRun ? `Entraînement #${selectedRun.id}` : "Entraînement"}
        eyebrow="Résultat d’entraînement"
        onClose={closeRun}
      >
        {selectedRun ? (
          <>
            <p>
              Statut : <strong>{mlStatus(selectedRun.status)}</strong>
              {selectedRun.publishable ? " · publiable" : " · non publiable"} · revue{" "}
              <strong>{reviewStatus(selectedRun.review_status)}</strong>
            </p>
            <MetricsPanel operational={operational} metrics={fullMetrics} publishable={selectedRun.publishable} />
            <div className="canary-callout">
              <strong>Impact canary : 0 %</strong>
              <p>La promotion prépare le modèle sans changer le verdict sur les appareils.</p>
              <p className="muted">Prochaine action : approuver un pourcentage dans <Link to="/operations">Opérations</Link>.</p>
            </div>
            {selectedRun.error_message ? <Alert tone="error">{selectedRun.error_message}</Alert> : null}
            {selectedRun.log_text ? (
              <>
                <h3 className="stack-top">Journal</h3>
                <pre className="log-box">{selectedRun.log_text}</pre>
              </>
            ) : null}
            {selectedRun.status === "succeeded" ? (
              <div className="form-actions">
                <BusyButton
                  className="btn ghost"
                  busy={busyAction === "review-run"}
                  onClick={() => onReviewRun("approved")}
                >
                  Approuver la revue
                </BusyButton>
                <BusyButton
                  busy={busyAction === "promote"}
                  busyLabel="Envoi canary…"
                  onClick={() => onPromote(selectedRun.id)}
                  disabled={selectedRun.review_status !== "approved"}
                >
                  <Rocket size={16} aria-hidden /> Pousser vers le canary
                </BusyButton>
                {selectedRun.review_status !== "approved" ? (
                  <small className="muted">Approuvez la revue avant la promotion canary.</small>
                ) : null}
                <BusyButton
                  className="btn ghost"
                  onClick={() => {
                    selectTab("try");
                  }}
                >
                  <MessageSquareText size={16} aria-hidden /> Tester un message
                </BusyButton>
              </div>
            ) : null}
          </>
        ) : null}
      </DetailSheet>
    </div>
  );
}

const LIFECYCLE_TABS = new Set(["data", "train", "runs", "try"]);

function buildStages({ datasets, runs, hasTestResult }) {
  return [
    { id: "data", tab: "data", label: "Données", done: datasets.length > 0 },
    { id: "train", tab: "train", label: "Entraînement", done: runs.some((run) => run.status === "succeeded") },
    { id: "review", tab: "runs", label: "Revue", done: runs.some((run) => run.review_status === "approved") },
    { id: "test", tab: "try", label: "Tests", done: hasTestResult },
    { id: "promote", tab: "runs", label: "Promotion", done: runs.some((run) => run.status === "succeeded" && run.review_status === "approved" && run.promoted_at) },
  ];
}

function stageTabState(tabId, stages, nextStage) {
  if (!LIFECYCLE_TABS.has(tabId)) return "none";
  const owned = stages.filter((stage) => stage.tab === tabId);
  if (owned.length && owned.every((stage) => stage.done)) return "done";
  if (nextStage && nextStage.tab === tabId) return "next";
  return "todo";
}
