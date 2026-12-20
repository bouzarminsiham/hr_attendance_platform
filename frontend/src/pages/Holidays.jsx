import { useState } from 'react';
import { attendanceApi } from '../api';
import { fmtDate } from '../components/leave';
import { useLoad, useNotice } from '../components/hooks';
import { Field, Loading, Notice } from '../components/ui';

export default function Holidays() {
  const list = useLoad(() => attendanceApi.holidays());
  const [f, setF] = useState({ date: '', libelle: '' });
  const [notice, guard] = useNotice();

  const submit = async (e) => {
    e.preventDefault();
    const { ok } = await guard(() => attendanceApi.addHoliday({ date: f.date, libelle: f.libelle.trim() }), 'Jour férié ajouté');
    if (ok) { setF({ date: '', libelle: '' }); list.reload(); }
  };
  const rows = [...(list.data ?? [])].sort((a, b) => a.date.localeCompare(b.date));

  return (
    <>
      <div className="page-head"><h1>Jours fériés</h1></div>
      <Notice notice={notice} />
      <form className="card inline-form" onSubmit={submit}>
        <Field label="Date"><input type="date" value={f.date} onChange={(e) => setF({ ...f, date: e.target.value })} required /></Field>
        <Field label="Libellé"><input value={f.libelle} onChange={(e) => setF({ ...f, libelle: e.target.value })} maxLength={255} required /></Field>
        <button className="btn">Ajouter</button>
      </form>
      <Loading state={list} />
      {list.data && (
        <div className="card">
          <table>
            <thead><tr><th>Date</th><th>Libellé</th></tr></thead>
            <tbody>
              {rows.map((j) => <tr key={j.idJourFerie}><td>{fmtDate(j.date)}</td><td>{j.libelle}</td></tr>)}
              {rows.length === 0 && <tr><td colSpan="2" className="muted">Aucun jour férié.</td></tr>}
            </tbody>
          </table>
          <p className="muted">Un jour férié travaillé est entièrement compté en heures supplémentaires (+100 % après validation). Un jour férié ajouté après coup n'est pas appliqué aux jours déjà clôturés.</p>
        </div>
      )}
    </>
  );
}
