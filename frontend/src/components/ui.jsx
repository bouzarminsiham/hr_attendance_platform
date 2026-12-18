export function Notice({ notice }) {
  if (!notice) return null;
  return <div className={`notice ${notice.kind}`} role={notice.kind === 'error' ? 'alert' : 'status'}>{notice.text}</div>;
}

export function Loading({ state }) {
  if (state.loading) return <p className="muted">Chargement…</p>;
  if (state.error) return <div className="notice error" role="alert">{state.error.message}</div>;
  return null;
}

export const StatusPill = ({ actif }) => (
  <span className={`pill ${actif ? 'ok' : 'off'}`}>{actif ? 'Actif' : 'Désactivé'}</span>
);

export function Field({ label, children }) {
  return <label className="field"><span>{label}</span>{children}</label>;
}

export function Pager({ page, totalPages, onChange }) {
  if (totalPages <= 1) return null;
  return (
    <div className="pager">
      <button className="btn ghost" disabled={page === 0} onClick={() => onChange(page - 1)}>Précédent</button>
      <span>Page {page + 1} / {totalPages}</span>
      <button className="btn ghost" disabled={page + 1 >= totalPages} onClick={() => onChange(page + 1)}>Suivant</button>
    </div>
  );
}
