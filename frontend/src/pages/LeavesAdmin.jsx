import { useState } from 'react';
import { leavesApi } from '../api';
import { useAuth } from '../auth/AuthContext';
import { LeavePill, STATUT_OPTIONS, periode, typeLabel } from '../components/leave';
import { pageInfo, useEmployeeNames, useLoad, useNotice } from '../components/hooks';
import { Field, Loading, Notice, Pager, ReasonButton } from '../components/ui';

export default function LeavesAdmin() {
  const { hasRole } = useAuth();
  const [statut, setStatut] = useState('EN_ATTENTE_RH'); // file de travail du RH par défaut
  const [page, setPage] = useState(0);
  const list = useLoad(() => leavesApi.list({ statut, page, size: 10, sort: 'dateCreation,desc' }), [statut, page]);
  const nameOf = useEmployeeNames();
  const [notice, guard] = useNotice();
  const { rows, totalPages, total } = pageInfo(list.data);

  const act = async (fn, text) => {
    const { ok } = await guard(fn, text);
    if (ok) list.reload();
    return ok;
  };

  return (
    <>
      <div className="page-head"><h1>Gestion des congés</h1></div>
      <div className="card filters">
        <Field label="Statut">
          <select value={statut} onChange={(e) => { setPage(0); setStatut(e.target.value); }}>
            <option value="">Tous</option>
            {STATUT_OPTIONS.map(([k, label]) => <option key={k} value={k}>{label}</option>)}
          </select>
        </Field>
      </div>
      <Notice notice={notice} />
      <Loading state={list} />
      {!list.loading && !list.error && (
        <div className="card">
          <table>
            <thead><tr><th>Employé</th><th>Type</th><th>Période</th><th>Statut</th><th /></tr></thead>
            <tbody>
              {rows.map((d) => (
                <tr key={d.idDemande}>
                  <td>{nameOf(d.employeId)}</td>
                  <td>{typeLabel(d.type)}</td>
                  <td>{periode(d)}<div className="muted">{d.motif}</div></td>
                  <td>
                    <LeavePill statut={d.statut} />
                    {d.motifDecision && <div className="muted">Motif : {d.motifDecision}</div>}
                    {d.statut === 'VALIDEE' && !d.pointageAJour && (
                      <div className="muted">Transmission au pointage en cours…</div>
                    )}
                  </td>
                  <td className="right actions">
                    {d.statut === 'EN_ATTENTE_RH' && (
                      <>
                        <button className="btn" onClick={() => act(() => leavesApi.approveRh(d.idDemande), 'Demande validée')}>Valider</button>
                        <ReasonButton label="Refuser" confirmLabel="Confirmer le refus"
                          onConfirm={(motif) => act(() => leavesApi.reject(d.idDemande, motif), 'Demande refusée')} />
                      </>
                    )}
                    {d.statut === 'EN_ATTENTE_MANAGER' && hasRole('ADMINISTRATEUR') && (
                      <button className="btn ghost" onClick={() => act(() => leavesApi.approveManager(d.idDemande), "Étape manager approuvée")}>
                        Approuver (étape manager)
                      </button>
                    )}
                    {d.statut === 'VALIDEE' && (
                      <ReasonButton label="Annuler" confirmLabel="Confirmer l'annulation" required={false}
                        onConfirm={(motif) => act(() => leavesApi.cancel(d.idDemande, motif), 'Demande annulée')} />
                    )}
                  </td>
                </tr>
              ))}
              {rows.length === 0 && <tr><td colSpan="5" className="muted">Aucune demande.</td></tr>}
            </tbody>
          </table>
          <p className="muted">{total} demande(s)</p>
          <Pager page={page} totalPages={totalPages} onChange={setPage} />
        </div>
      )}
    </>
  );
}
