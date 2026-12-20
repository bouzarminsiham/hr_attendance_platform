import { useState } from 'react';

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

// Bouton qui demande un motif avant d'agir (refus, annulation). onConfirm(motif) renvoie false en cas d'échec.
export function ReasonButton({ label, confirmLabel, required = true, onConfirm }) {
  const [open, setOpen] = useState(false);
  const [motif, setMotif] = useState('');
  const [busy, setBusy] = useState(false);

  if (!open) {
    return <button type="button" className="btn danger" onClick={() => setOpen(true)}>{label}</button>;
  }
  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    const ok = await onConfirm(motif.trim());
    setBusy(false);
    if (ok !== false) { setOpen(false); setMotif(''); }
  };
  return (
    <form className="reason" onSubmit={submit}>
      <input aria-label="Motif" placeholder={required ? 'Motif (obligatoire)' : 'Motif (facultatif)'}
        value={motif} onChange={(e) => setMotif(e.target.value)} required={required} maxLength={255} autoFocus />
      <button className="btn danger" disabled={busy}>{confirmLabel}</button>
      <button type="button" className="btn ghost" onClick={() => setOpen(false)}>Retour</button>
    </form>
  );
}
