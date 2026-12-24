const MOVES = { ArrowRight: 1, ArrowDown: 1, ArrowLeft: -1, ArrowUp: -1 };
const STATE_LABEL = { done: "terminée", next: "prochaine étape", todo: "à faire" };

/**
 * Barre d'onglets accessible (flèches, Début, Fin). `tabs` : [{ id, icon, title, hint, state? }].
 * Chaque panneau associé porte `id="panel-<id>"` et `aria-labelledby="tab-<id>"`.
 */
export function Tabs({ tabs, current, onSelect, label }) {
  function move(event, index) {
    const next = event.key === "Home" ? 0
      : event.key === "End" ? tabs.length - 1
        : event.key in MOVES ? (index + MOVES[event.key] + tabs.length) % tabs.length : -1;
    if (next < 0) return;
    event.preventDefault();
    onSelect(tabs[next].id);
    document.getElementById(`tab-${tabs[next].id}`)?.focus();
  }

  return (
    <div className="tabs" role="tablist" aria-label={label}>
      {tabs.map(({ id, icon: Icon, title, hint, state = "none" }, index) => {
        const active = current === id;
        return (
          <button
            key={id}
            id={`tab-${id}`}
            type="button"
            className={active ? "tab active" : "tab"}
            role="tab"
            aria-selected={active}
            aria-controls={`panel-${id}`}
            tabIndex={active ? 0 : -1}
            onClick={() => onSelect(id)}
            onKeyDown={(event) => move(event, index)}
          >
            <span className="tab-icon" data-state={state}>
              <Icon size={17} aria-hidden />
              {state === "done" ? <span className="tab-check" aria-hidden>✓</span> : null}
            </span>
            <span className="tab-text">
              <strong>{title}</strong>
              <small>{hint}</small>
            </span>
            {STATE_LABEL[state] ? <span className="sr-only">{STATE_LABEL[state]}</span> : null}
          </button>
        );
      })}
    </div>
  );
}
