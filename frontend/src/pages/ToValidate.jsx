import { useState } from 'react';
import { attendanceApi } from '../api';
import { fmtDuree } from '../components/attendance';
import { fmtDate } from '../components/leave';
import { hhmm, useEmployeeNames, useLoad, useNotice } from '../components/hooks';
import { Loading, Notice, ReasonButton } from '../components/ui';

// MANAGER : son équipe directe. ADMINISTRATEUR : tout.
export default function ToValidate() {
  const [tab, setTab] = useState('overtime');
  const overtime = useLoad(() => attendanceApi.pendingOvertime());
  const corrections = useLoad(() => attendanceApi.pendingCorrections());
  const nameOf = useEmployeeNames();
  const [notice, guard] = useNotice();

  const act = async (fn, text, state) => {
    const { ok } = await guard(fn, text);
    if (ok) state.reload();
    return ok;
  };

  return (
    <>
      <div className="page-head"><h1>Pointage à valider</h1></div>
      <div className="tabs" role="tablist">
        <button role="tab" aria-selected={tab === 'overtime'} className={tab === 'overtime' ? 'active' : ''} onClick={() => setTab('overtime')}>
          Heures supplémentaires{overtime.data ? ` (${overtime.data.length})` : ''}
        </button>
        <button role="tab" aria-selected={tab === 'corrections'} className={tab === 'corrections' ? 'active' : ''} onClick={() => setTab('corrections')}>
          Corrections{corrections.data ? ` (${corrections.data.length})` : ''}
        </button>
      </div>
      <Notice notice={notice} />

      {tab === 'overtime' && (
        <>
          <Loading state={overtime} />
          {overtime.data && (
            <div className="card">
              <table>
                <thead><tr><th>Employé</th><th>Date</th><th>Créneau</th><th>Présence</th><th>Heures sup.</th><th /></tr></thead>
                <tbody>
                  {overtime.data.map((p) => (
                    <tr key={p.idPointage}>
                      <td>{nameOf(p.employeId)}</td>
                      <td>{fmtDate(p.datePointage)}</td>
                      <td>{hhmm(p.creneauDebut)} – {hhmm(p.creneauFin)}</td>
                      <td>{hhmm(p.heureArrivee)} → {hhmm(p.heureDepart)}</td>
                      <td><strong>{fmtDuree(p.dureeHeuresSup)}</strong></td>
                      <td className="right actions">
                        <button className="btn" onClick={() => act(() => attendanceApi.approveOvertime(p.idPointage), 'Heures supplémentaires validées', overtime)}>Valider</button>
                        <ReasonButton label="Refuser" confirmLabel="Confirmer le refus"
                          onConfirm={(motif) => act(() => attendanceApi.rejectOvertime(p.idPointage, motif), 'Heures supplémentaires refusées', overtime)} />
                      </td>
                    </tr>
                  ))}
                  {overtime.data.length === 0 && <tr><td colSpan="6" className="muted">Aucune heure supplémentaire en attente.</td></tr>}
                </tbody>
              </table>
              <p className="muted">
                Hors des créneaux du profil (pause comprise), un jour de repos ou férié : tout le temps travaillé.
                Une fois validées, elles sont majorées (+25 % jour normal, +50 % repos, +100 % férié). Tout ou rien : pas d'approbation partielle.
              </p>
            </div>
          )}
        </>
      )}

      {tab === 'corrections' && (
        <>
          <Loading state={corrections} />
          {corrections.data && (
            <div className="card">
              <table>
                <thead><tr><th>Employé</th><th>Date</th><th>Arrivée proposée</th><th>Départ proposé</th><th>Motif</th><th /></tr></thead>
                <tbody>
                  {corrections.data.map((d) => (
                    <tr key={d.idCorrection}>
                      <td>{nameOf(d.employeId)}</td>
                      <td>{fmtDate(d.dateConcernee)}</td>
                      <td>{hhmm(d.heureArriveeProposee) || '—'}</td>
                      <td>{hhmm(d.heureDepartProposee) || '—'}</td>
                      <td>{d.motif}</td>
                      <td className="right actions">
                        <button className="btn" onClick={() => act(() => attendanceApi.approveCorrection(d.idCorrection), 'Correction validée', corrections)}>Valider</button>
                        <ReasonButton label="Refuser" confirmLabel="Confirmer le refus"
                          onConfirm={(motif) => act(() => attendanceApi.rejectCorrection(d.idCorrection, motif), 'Correction refusée', corrections)} />
                      </td>
                    </tr>
                  ))}
                  {corrections.data.length === 0 && <tr><td colSpan="6" className="muted">Aucune correction en attente.</td></tr>}
                </tbody>
              </table>
            </div>
          )}
        </>
      )}
    </>
  );
}
