import { Alert, Spinner } from "./feedback";
import { useRef } from "react";
import { X } from "lucide-react";
import useDialogFocus from "../../hooks/useDialogFocus";

export function DetailSheet({ open, title, eyebrow = "Fiche détaillée", loading = false, error = "", onClose, children }) {
  const sheetRef = useRef(null);
  useDialogFocus(open, sheetRef, onClose);

  if (!open) return null;
  return (
    <div className="sheet-backdrop" role="presentation" onMouseDown={onClose}>
      <aside
        ref={sheetRef}
        className="detail-sheet"
        role="dialog"
        aria-modal="true"
        aria-labelledby="detail-sheet-title"
        tabIndex={-1}
        onMouseDown={(event) => event.stopPropagation()}
      >
        <header className="detail-sheet-header">
          <div>
            <p className="eyebrow">{eyebrow}</p>
            <h2 id="detail-sheet-title">{title}</h2>
          </div>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Fermer la fiche">
            <X size={18} aria-hidden />
          </button>
        </header>
        <div className="detail-sheet-body">
          {loading ? <Spinner label="Chargement de la fiche…" /> : null}
          {error ? <Alert tone="error">{error}</Alert> : null}
          {!loading && !error ? children : null}
        </div>
      </aside>
    </div>
  );
}

export function ConfirmDialog({ open, title, message, confirmLabel = "Confirmer", danger = false, busy = false, onCancel, onConfirm, children }) {
  const dialogRef = useRef(null);
  useDialogFocus(open, dialogRef, () => {
    if (!busy) onCancel();
  });

  if (!open) return null;
  return (
    <div className="dialog-backdrop" role="presentation" onMouseDown={() => !busy && onCancel()}>
      <div ref={dialogRef} className="confirm-dialog" role="alertdialog" aria-modal="true" aria-labelledby="confirm-dialog-title" tabIndex={-1} onMouseDown={(event) => event.stopPropagation()}>
        <p className="eyebrow">Confirmation</p>
        <h2 id="confirm-dialog-title">{title}</h2>
        <p className="confirm-dialog-message">{message}</p>
        {children}
        <div className="dialog-actions">
          <button type="button" className="btn ghost" disabled={busy} onClick={onCancel}>Annuler</button>
          <button type="button" className={`btn ${danger ? "danger" : "primary"}`} disabled={busy} onClick={onConfirm}>
            {busy ? <span className="btn-spinner" /> : null}
            {busy ? "Traitement…" : confirmLabel}
          </button>
        </div>
      </div>
    </div>
  );
}

export function HelpSheet({ open, title, sections, onClose }) {
  if (!open) return null;
  return (
    <div className="sheet-backdrop" role="presentation" onMouseDown={onClose}>
      <aside
        className="help-sheet"
        role="dialog"
        aria-modal="true"
        aria-labelledby="help-sheet-title"
        onMouseDown={(event) => event.stopPropagation()}
      >
        <header className="help-sheet-header">
          <div>
            <p className="eyebrow">Aide contextuelle</p>
            <h2 id="help-sheet-title">{title}</h2>
          </div>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Fermer l’aide">
            <X size={18} aria-hidden />
          </button>
        </header>
        <div className="help-sheet-body">
          {sections.map((section) => (
            <section className="help-section" key={section.title}>
              <h3>{section.title}</h3>
              <p>{section.body}</p>
            </section>
          ))}
        </div>
      </aside>
    </div>
  );
}
