import { useState } from 'react';
import { leavesApi } from '../api';
import { LeavePill, TYPES, periode, typeLabel } from '../components/leave';
import { useLoad, useNotice } from '../components/hooks';
import { Field, Loading, Notice, ReasonButton } from '../components/ui';

const EMPTY = { type: 'CONGE', dateDebut: '', dateFin: '', motif: '' };

export default function MyLeaves() {
  const list = useLoad(() => leavesApi.mine());
  const [f, setF] = useState(EMPTY);
  const [notice, guard, setNotice] = useNotice();
  const set = (k) => (e) => setF((s) => ({ ...s, [k]: e.target.value }));

  const submit = async (e) => {
    e.preventDefault();
    if (f.dateFin < f.dateDebut) {
      setNotice({ kind: 'error', text: 'La date de fin doit être égale ou postérieure à la date de début' });
      return;
    }
    const { ok } = await guard(() => leavesApi.create({ ...f, motif: f.motif.trim() }), 'Demande envoyée');
    if (ok) { setF(EMPTY); list.reload(); }
  };

  const cancel = async (d, motif) => {
    const { ok } = await guard(() => leavesApi.cancel(d.idDemande, motif), 'Demande annulée');
    if (ok) list.reload();
    return ok;
  };

  return (
    <>
      <div className="page-head"><h1>Mes congés</h1></div>
      <form className="card form-grid" onSubmit={submit}>
        <h2 className="span2">Nouvelle demande</h2>
        <Notice notice={notice} />
        <Field label="Type">
          <select value={f.type} onChange={set('type')}>
            {TYPES.map(([k, label]) => <option key={k} value={k}>{label}</option>)}
          </select>
        </Field>
        <Field label="Motif"><input value={f.motif} onChange={set('motif')} maxLength={255} required /></Field>
        <Field label="Du"><input type="date" value={f.dateDebut} onChange={set('dateDebut')} required /></Field>
        <Field label="Au (inclus)"><input type="date" value={f.dateFin} onChange={set('dateFin')} required /></Field>
        <p className="muted span2">
          Circuit : votre manager direct, puis le RH. Sans manager, la demande va directement au RH.
          Une période déjà demandée ne peut pas l'être à nouveau.
        </p>
        <div className="span2"><button className="btn">Envoyer la demande</button></div>
      </form>

      <Loading state={list} />
      {list.data && (
        <div className="card">
          <h2>Mes demandes</h2>
          <table>
            <thead><tr><th>Période</th><th>Type</th><th>Motif</th><th>Statut</th><th /></tr></thead>
            <tbody>
              {list.data.map((d) => (
                <tr key={d.idDemande}>
                  <td>{periode(d)}</td>
                  <td>{typeLabel(d.type)}</td>
                  <td>{d.motif}</td>
                  <td>
                    <LeavePill statut={d.statut} />
                    {d.motifDecision && <div className="muted">Motif : {d.motifDecision}</div>}
                  </td>
                  <td className="right">
                    {(d.statut === 'EN_ATTENTE_MANAGER' || d.statut === 'EN_ATTENTE_RH') && (
                      <ReasonButton label="Annuler" confirmLabel="Confirmer l'annulation" required={false}
                        onConfirm={(motif) => cancel(d, motif)} />
                    )}
                  </td>
                </tr>
              ))}
              {list.data.length === 0 && <tr><td colSpan="5" className="muted">Aucune demande.</td></tr>}
            </tbody>
          </table>
          <p className="muted">Pour annuler une demande déjà validée, contactez le RH.</p>
        </div>
      )}
    </>
  );
}
