import { useState } from 'react';
import { attendanceApi, employesApi } from '../api';
import { CorrectionPill, currentMonth, today } from '../components/attendance';
import { fmtDate } from '../components/leave';
import { hhmm, useLoad, useNotice } from '../components/hooks';
import { Field, Loading, Notice } from '../components/ui';

const EMPTY = { dateConcernee: '', creneauId: '', heureArriveeProposee: '', heureDepartProposee: '', motif: '' };

export default function MyCorrections() {
  const profil = useLoad(() => employesApi.myProfil());
  const list = useLoad(() => attendanceApi.myCorrections());
  const [f, setF] = useState(EMPTY);
  const [notice, guard, setNotice] = useNotice();
  const set = (k) => (e) => setF((s) => ({ ...s, [k]: e.target.value }));

  const submit = async (e) => {
    e.preventDefault();
    if (!f.heureArriveeProposee && !f.heureDepartProposee) {
      setNotice({ kind: 'error', text: "Proposez au moins une heure d'arrivée ou de départ" });
      return;
    }
    const body = {
      dateConcernee: f.dateConcernee,
      creneauId: Number(f.creneauId),
      heureArriveeProposee: f.heureArriveeProposee || null,
      heureDepartProposee: f.heureDepartProposee || null,
      motif: f.motif.trim(),
    };
    const { ok } = await guard(() => attendanceApi.createCorrection(body), 'Demande envoyée à votre manager');
    if (ok) { setF(EMPTY); list.reload(); }
  };

  const creneaux = profil.data?.creneaux ?? [];

  return (
    <>
      <div className="page-head"><h1>Mes corrections de pointage</h1></div>
      <form className="card form-grid" onSubmit={submit}>
        <h2 className="span2">Demander une correction</h2>
        <Notice notice={notice} />
        <Loading state={profil} />
        <Field label="Date concernée">
          <input type="date" value={f.dateConcernee} onChange={set('dateConcernee')} min={`${currentMonth()}-01`} max={today()} required />
        </Field>
        <Field label="Créneau">
          <select value={f.creneauId} onChange={set('creneauId')} required>
            <option value="">Choisir…</option>
            {creneaux.map((c) => <option key={c.idCreneau} value={c.idCreneau}>{hhmm(c.heureDebut)} – {hhmm(c.heureFin)}</option>)}
          </select>
        </Field>
        <Field label="Heure d'arrivée proposée"><input type="time" value={f.heureArriveeProposee} onChange={set('heureArriveeProposee')} /></Field>
        <Field label="Heure de départ proposée"><input type="time" value={f.heureDepartProposee} onChange={set('heureDepartProposee')} /></Field>
        <Field label="Motif"><input value={f.motif} onChange={set('motif')} maxLength={500} required /></Field>
        <p className="muted span2">
          Votre manager direct valide la demande. Aucune correction n'est possible après le dernier jour du mois :
          les demandes encore en attente à ce moment expirent.
        </p>
        <div className="span2"><button className="btn">Envoyer la demande</button></div>
      </form>

      <Loading state={list} />
      {list.data && (
        <div className="card">
          <h2>Mes demandes</h2>
          <table>
            <thead><tr><th>Date</th><th>Arrivée</th><th>Départ</th><th>Motif</th><th>Statut</th></tr></thead>
            <tbody>
              {list.data.map((d) => (
                <tr key={d.idCorrection}>
                  <td>{fmtDate(d.dateConcernee)}</td>
                  <td>{hhmm(d.heureArriveeProposee) || '—'}</td>
                  <td>{hhmm(d.heureDepartProposee) || '—'}</td>
                  <td>{d.motif}</td>
                  <td>
                    <CorrectionPill statut={d.statut} />
                    {d.motifRefus && <div className="muted">Motif : {d.motifRefus}</div>}
                  </td>
                </tr>
              ))}
              {list.data.length === 0 && <tr><td colSpan="5" className="muted">Aucune demande.</td></tr>}
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}
