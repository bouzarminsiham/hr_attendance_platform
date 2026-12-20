import { Fragment, useState } from 'react';
import { Link } from 'react-router-dom';
import { attendanceApi, employesApi } from '../api';
import { JOUR, fmtDuree, motifLabel, yesterday } from '../components/attendance';
import { fmtDate } from '../components/leave';
import { fullName, hhmm, pageInfo, useEmployeeNames, useLoad } from '../components/hooks';
import { Field, Loading, Pager } from '../components/ui';

const STATUTS = [
  ['PROBLEMES', 'À traiter (retards, anomalies, incomplets)'],
  ['ANOMALIE', 'Anomalies'],
  ['IRREGULIER', 'Pointages incomplets'],
  ['RETARD', 'Retards'],
  ['', 'Tous les statuts'],
  ['PRESENT', 'Présents'],
  ['ABSENCE_VALORISEE', 'Absences (comptées)'],
  ['ABSENCE_NON_VALORISEE', 'Absences'],
  ['REPOS', 'Repos'],
  ['FERIE', 'Fériés'],
];

const premierDuMois = (iso) => `${iso.slice(0, 8)}01`;

// Détail d'une journée : les pointages bruts de l'employé ce jour-là (pour comprendre l'anomalie)
function Detail({ employeId, date }) {
  const list = useLoad(() => attendanceApi.pointagesOf(employeId), [employeId]);
  const rows = (list.data ?? []).filter((p) => p.datePointage === date);
  return (
    <div className="detail">
      <Loading state={list} />
      {list.data && (
        rows.length === 0
          ? <p className="muted">Aucun pointage ce jour-là.</p>
          : (
            <table>
              <thead><tr><th>Créneau</th><th>Arrivée</th><th>Départ</th><th>Travaillé</th></tr></thead>
              <tbody>
                {rows.map((p) => (
                  <tr key={p.idPointage}>
                    <td>{hhmm(p.creneauDebut)} – {hhmm(p.creneauFin)}</td>
                    <td>{hhmm(p.heureArrivee) || '—'}</td>
                    <td>{hhmm(p.heureDepart) || '—'}</td>
                    <td>{fmtDuree(p.dureeTravaillee)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )
      )}
      <Link to={`/employes/${employeId}/mois`}>Voir le calendrier du mois</Link>
    </div>
  );
}

export default function Presence() {
  const hier = yesterday();
  const [du, setDu] = useState(premierDuMois(hier));
  const [au, setAu] = useState(hier);
  const [statut, setStatut] = useState('PROBLEMES');
  const [employeId, setEmployeId] = useState('');
  const [page, setPage] = useState(0);
  const [ouvert, setOuvert] = useState(null);
  const nameOf = useEmployeeNames();

  const employes = useLoad(() => employesApi.list({ size: 200, sort: 'lastName,asc' }));
  const statuts = statut === 'PROBLEMES' ? ['RETARD', 'ANOMALIE', 'IRREGULIER'] : statut ? [statut] : [];
  const list = useLoad(
    () => attendanceApi.presence({ du, au, statut: statuts, employeId, page, size: 15 }),
    [du, au, statut, employeId, page]
  );
  const { rows, totalPages, total } = pageInfo(list.data);
  const change = (setter) => (e) => { setPage(0); setOuvert(null); setter(e.target.value); };

  return (
    <>
      <div className="page-head"><h1>Présence</h1></div>
      <div className="card filters">
        <Field label="Du"><input type="date" value={du} max={au} onChange={change(setDu)} /></Field>
        <Field label="Au"><input type="date" value={au} min={du} onChange={change(setAu)} /></Field>
        <Field label="Statut">
          <select value={statut} onChange={change(setStatut)}>
            {STATUTS.map(([k, label]) => <option key={k} value={k}>{label}</option>)}
          </select>
        </Field>
        <Field label="Employé">
          <select value={employeId} onChange={change(setEmployeId)}>
            <option value="">Tous</option>
            {pageInfo(employes.data).rows.map((e) => <option key={e.idEmploye} value={e.idEmploye}>{fullName(e)}</option>)}
          </select>
        </Field>
      </div>

      <Loading state={list} />
      {!list.loading && !list.error && (
        <div className="card">
          <table>
            <thead><tr><th>Date</th><th>Employé</th><th>Statut</th><th>Travaillé</th><th>Retard</th><th>Heures sup.</th><th /></tr></thead>
            <tbody>
              {rows.map((j) => {
                const [label, cls] = JOUR[j.statut] ?? [j.statut, 'st-neutre'];
                const ouverte = ouvert === j.idJourCloture;
                return (
                  <Fragment key={j.idJourCloture}>
                    <tr>
                      <td>{fmtDate(j.dateJour)}</td>
                      <td>{nameOf(j.employeId)}</td>
                      <td>
                        <span className={`swatch ${cls}`} /> {label}
                        {j.motifAnomalie && <div className="muted">{motifLabel(j.motifAnomalie)}</div>}
                      </td>
                      <td>{fmtDuree(j.dureeTravaillee)}</td>
                      <td>{fmtDuree(j.dureeManquante)}</td>
                      <td>
                        {fmtDuree(j.dureeHeuresSup)}
                        {j.dureeHeuresSupEnAttente && fmtDuree(j.dureeHeuresSupEnAttente) !== '0 h 00'
                          && <div className="muted">+ {fmtDuree(j.dureeHeuresSupEnAttente)} en attente</div>}
                      </td>
                      <td className="right">
                        <button className="btn ghost" aria-expanded={ouverte} onClick={() => setOuvert(ouverte ? null : j.idJourCloture)}>
                          {ouverte ? 'Masquer' : 'Détail'}
                        </button>
                      </td>
                    </tr>
                    {ouverte && <tr><td colSpan="7"><Detail employeId={j.employeId} date={j.dateJour} /></td></tr>}
                  </Fragment>
                );
              })}
              {rows.length === 0 && <tr><td colSpan="7" className="muted">Aucune journée pour ces critères.</td></tr>}
            </tbody>
          </table>
          <p className="muted">{total} journée(s). Seules les journées clôturées (jusqu'à hier) apparaissent.</p>
          <Pager page={page} totalPages={totalPages} onChange={(p) => { setOuvert(null); setPage(p); }} />
        </div>
      )}
    </>
  );
}
