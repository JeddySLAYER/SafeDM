import { Alert } from "../../components/ui";
import { binaryLabel } from "../../copy/glossary";
import { formatRate } from "../../utils/format";

export function TfliteDiagnostic({ result }) {
  const summary = result.tflite || {};
  const patch = result.patch;
  const errors = (result.rows || []).filter((row) =>
    (row.expected_binary === "BENIN" && row.tflite_decision === "DANGEREUX") ||
    (row.expected_binary === "MALVEILLANT" && row.tflite_decision === "BENIN") ||
    row.tflite_decision === "INCERTAIN" ||
    (row.feature_differences?.length || 0) > 0 ||
    row.tflite_mobile_decision_match === false ||
    (row.tflite_mobile_score_delta != null && row.tflite_mobile_score_delta > 0.00001) ||
    (row.patch_decision && (row.patch_decision === "MALVEILLANT") !== row.tflite_binary_dangerous)
  );
  const parityBlocked = (result.parity?.feature_value_mismatches || 0) > 0 ||
    (result.parity?.patch_comparable_samples > 0 && result.parity.tflite_patch_same_binary_decision < result.parity.patch_comparable_samples) ||
    (result.parity?.mobile_score_rows_compared > 0 && result.parity.mobile_score_exact_decisions < result.parity.mobile_score_rows_compared);
  const blocked = Boolean(result.data_quality?.warning) || errors.length > 0 || parityBlocked;
  return (
    <section className="form-grid">
      <div className={`diagnostic-decision ${blocked ? "is-blocked" : "is-pass"}`} role="status">
        <strong>{blocked ? "DÉCISION : BLOQUÉ" : "DÉCISION : PASSÉ"}</strong>
        <span>{blocked ? "Corrigez les divergences ou les exemples signalés avant toute promotion." : "Aucune divergence bloquante détectée sur le jeu évalué."}</span>
      </div>
      <div className="panel-note">
        <strong>Modèle réellement exécuté :</strong> {result.model?.filename || result.model?.path || "fichier transmis"} · source {result.model?.source || "bundled"} · {result.model?.bytes} octets · entrée {result.model?.input_shape?.join("×")} {result.model?.input_dtype} · {result.sample_count} exemples.
        {result.model?.sha256 ? <div>SHA-256 : <code>{result.model.sha256}</code></div> : null}
      </div>
      {result.data_quality?.warning ? <Alert tone="warn">{result.data_quality.warning}</Alert> : null}
      <div className="metrics-grid">
        <DiagnosticMetric label="Caractéristiques Android = Python" value={result.parity?.feature_rows_compared ? `${result.parity.feature_rows_exact}/${result.parity.feature_rows_compared}` : "À mesurer"} detail={`${result.parity?.feature_value_mismatches ?? 0} valeurs différentes`} />
        <DiagnosticMetric label="Patch/TFLite identiques" value={result.parity?.patch_comparable_samples ? `${result.parity.tflite_patch_same_binary_decision}/${result.parity.patch_comparable_samples}` : "—"} detail="Comparaison de la décision binaire" />
        <DiagnosticMetric label="Score mobile/Python cohérent" value={result.parity?.mobile_score_rows_compared ? `${result.parity.mobile_score_exact_decisions}/${result.parity.mobile_score_rows_compared}` : "À mesurer"} detail={`Écart max : ${result.parity?.mobile_score_max_delta == null ? "—" : Number(result.parity.mobile_score_max_delta).toFixed(6)}`} />
        <DiagnosticMetric label="Bénins classés dangereux" value={summary.benign_dangerous} detail={`sur ${summary.benign} bénins`} />
        <DiagnosticMetric label="Menaces classées sûres" value={summary.malicious_safe} detail={`sur ${summary.malicious} menaces`} />
        <DiagnosticMetric label="Menaces incertaines" value={summary.malicious_uncertain} detail="Alerte non définitive" />
        <DiagnosticMetric label="Bénins incertains" value={summary.benign_uncertain} detail="À examiner, pas dangereux" />
        <DiagnosticMetric label="Exactitude TFLite" value={formatRate(result.metrics?.per_class?.BENIN?.accuracy != null && result.metrics?.per_class?.MALVEILLANT?.accuracy != null ? ((result.metrics.per_class.BENIN.correct + result.metrics.per_class.MALVEILLANT.correct) / result.sample_count) : null)} detail="Sur le jeu sélectionné" />
      </div>
      {result.metrics?.confusion_matrix ? (
        <p className="muted">
          Matrice TFLite — TN {result.metrics.confusion_matrix.tn} · FP {result.metrics.confusion_matrix.fp} · FN {result.metrics.confusion_matrix.fn} · TP {result.metrics.confusion_matrix.tp}
        </p>
      ) : null}
      {result.metrics?.production_comparison?.available ? (
        <p className="muted">
          Comparaison production — {result.metrics.production_comparison.same_decision}/{result.metrics.production_comparison.rows_compared} décisions identiques au modèle bundlé.
        </p>
      ) : null}
      <p className="muted">
        Décisions TFLite : sûr &lt; {result.model?.thresholds?.safe_below} · incertain de {result.model?.thresholds?.safe_below} à {result.model?.thresholds?.dangerous_from} · dangereux ≥ {result.model?.thresholds?.dangerous_from}.
        {patch ? ` Comparaison patch : ${result.parity?.tflite_patch_same_binary_decision}/${result.parity?.patch_comparable_samples} décisions identiques (${patch.source}).` : " Aucun patch JSON scorable pour comparaison."}
      </p>
      <div className="table-wrap">
        <table>
          <thead><tr><th>Étiquette</th><th>Verdict TFLite</th><th>Verdict app</th><th>Score brut</th><th>Patch</th><th>Catégorie</th><th>Message</th></tr></thead>
          <tbody>
            {errors.map((row) => {
              const categories = [];
              if (row.expected_binary === "BENIN" && row.tflite_decision === "DANGEREUX") categories.push("Faux positif");
              if (row.expected_binary === "MALVEILLANT" && row.tflite_decision === "BENIN") categories.push("Menace manquée");
              if (row.tflite_decision === "INCERTAIN") categories.push("Incertitude");
              if (row.feature_differences?.length) categories.push(`${row.feature_differences.length} caractéristiques différentes`);
              if (row.tflite_mobile_decision_match === false) categories.push("Décision app/TFLite différente");
              if (row.tflite_mobile_score_delta != null && row.tflite_mobile_score_delta > 0.00001) categories.push(`Score mobile écart ${Number(row.tflite_mobile_score_delta).toFixed(5)}`);
              if (row.patch_decision && (row.patch_decision === "MALVEILLANT") !== row.tflite_binary_dangerous) categories.push("Divergence patch/TFLite");
              const category = categories.join(" · ");
              return (
                <tr key={row.index}>
                  <td>{binaryLabel(row.expected_binary)}</td>
                  <td>{binaryLabel(row.tflite_decision)}</td>
                  <td>{binaryLabel(row.mobile_decision)}</td>
                  <td>{Number(row.tflite_probability).toFixed(4)}{row.mobile_probability != null ? ` · score app ${Number(row.mobile_probability).toFixed(4)}` : ""}</td>
                  <td>{binaryLabel(row.patch_decision)}</td>
                  <td>{category}</td>
                  <td>
                    {row.message}
                    {row.feature_differences?.length ? (
                      <details className="stack-top">
                        <summary>Voir les caractéristiques divergentes</summary>
                        <ul className="sample-list">
                          {row.feature_differences.map((feature) => (
                            <li key={feature.index} className="sample-row">
                              <span className="pill soft">{feature.name}</span>
                              <p>Python {feature.python} · Android {feature.android}</p>
                            </li>
                          ))}
                        </ul>
                      </details>
                    ) : null}
                  </td>
                </tr>
              );
            })}
            {!errors.length ? <tr><td colSpan="7">Aucune erreur ni incertitude sur ces exemples.</td></tr> : null}
          </tbody>
        </table>
      </div>
    </section>
  );
}

function DiagnosticMetric({ label, value, detail }) {
  return (
    <article className="metric-card">
      <span className="muted">{label}</span>
      <strong>{value ?? 0}</strong>
      <small>{detail}</small>
    </article>
  );
}
