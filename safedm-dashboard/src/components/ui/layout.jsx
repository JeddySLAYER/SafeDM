export function PageHeader({ title, subtitle, actions }) {
  return (
    <header className="page-header">
      <div>
        <h1>{title}</h1>
        {subtitle ? <p className="muted page-subtitle">{subtitle}</p> : null}
      </div>
      {actions ? <div className="page-header-actions">{actions}</div> : null}
    </header>
  );
}

/** Pagination « Précédent / Page n · total / Suivant », commune à toutes les listes. */
export function Pager({ data, busy = false, onPage }) {
  const pageSize = data.page_size || 20;
  return (
    <div className="pager">
      <button type="button" className="btn ghost" disabled={data.page <= 1 || busy} onClick={() => onPage(data.page - 1)}>
        Précédent
      </button>
      <span>
        Page {data.page} · {data.total} au total
      </span>
      <button type="button" className="btn ghost" disabled={data.page * pageSize >= data.total || busy} onClick={() => onPage(data.page + 1)}>
        Suivant
      </button>
    </div>
  );
}
