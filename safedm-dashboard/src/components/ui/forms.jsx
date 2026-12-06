export function Field({ label, hint, children }) {
  return (
    <label className="field">
      <span>{label}</span>
      {children}
      {hint ? <span className="field-hint">{hint}</span> : null}
    </label>
  );
}

export function CheckboxField({ label, ...props }) {
  return (
    <label className="checkbox">
      <input type="checkbox" {...props} />
      <span>{label}</span>
    </label>
  );
}

export function BusyButton({
  busy = false,
  busyLabel,
  children,
  className = "btn primary",
  type = "button",
  disabled = false,
  ...props
}) {
  return (
    <button
      type={type}
      className={`${className}${busy ? " is-busy" : ""}`}
      disabled={disabled || busy}
      aria-busy={busy || undefined}
      {...props}
    >
      {busy ? <span className="btn-spinner" aria-hidden /> : null}
      {busy && busyLabel ? busyLabel : children}
    </button>
  );
}
