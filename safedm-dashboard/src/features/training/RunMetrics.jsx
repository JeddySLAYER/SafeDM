import { formatRate } from "../../utils/format";

export function MetricsPanel({ operational, metrics, publishable }) {
  if (!operational && !metrics) {
    return <p className="muted">Pas encore de métriques pour ce run.</p>;
  }
  const cards = [
    {
      label: "Rappel",
      value: formatRate(operational?.recall),
      hint: "Part des vrais messages malveillants correctement détectés. Objectif ≥ 60 % pour publier.",
    },
    {
      label: "Faux positifs",
      value: formatRate(operational?.false_positive_rate),
      hint: "Part des messages bénins classés à tort comme menaces. Objectif ≤ 10 % pour publier.",
    },
    {
      label: "Précision",
      value: formatRate(operational?.precision),
      hint: "Parmi les alertes, part qui sont vraiment malveillantes.",
    },
    {
      label: "Faux négatifs",
      value: formatRate(operational?.false_negative_rate),
      hint: "Menaces manquées. Plus bas = mieux.",
    },
    {
      label: "Publiable",
      value: publishable ? "Oui" : "Non",
      hint: "Seuils opérationnels atteints (rappel + faux positifs).",
    },
    {
      label: "Validation croisée",
      value: metrics?.cv_folds != null ? `${metrics.cv_folds} plis` : "—",
      hint: "Nombre de plis de validation croisée utilisés pour estimer les métriques.",
    },
  ];
  return (
    <>
      <div className="metrics-grid">
        {cards.map((card) => (
          <article className="metric-card" key={card.label}>
            <span className="muted">{card.label}</span>
            <strong>{card.value}</strong>
            <small>{card.hint}</small>
          </article>
        ))}
      </div>
      {operational?.confusion ? (
        <p className="muted">
          Matrice (seuil opérationnel) — TN {operational.confusion.tn} · FP {operational.confusion.fp} · FN{" "}
          {operational.confusion.fn} · TP {operational.confusion.tp}
        </p>
      ) : null}
    </>
  );
}

export function TryResultCard({ result }) {
  return (
    <div className={`try-result ${result.malicious ? "is-bad" : "is-ok"}`}>
      <p>
        Verdict : <strong>{result.malicious ? "Malveillant" : "Bénin"}</strong>
      </p>
      <p className="muted">
        Score {result.score} (seuil {result.threshold_score}) · source {result.source}
      </p>
      <p className="muted">{result.note}</p>
      {result.top_features?.length ? (
        <>
          <h3 className="stack-top">Caractéristiques les plus influentes</h3>
          <ul className="sample-list">
            {result.top_features.map((f) => (
              <li key={f.name} className="sample-row">
                <span className="pill soft">{f.name}</span>
                <p>
                  valeur {f.value} · poids {f.weight} · contribution {f.contribution}
                </p>
              </li>
            ))}
          </ul>
        </>
      ) : null}
    </div>
  );
}
