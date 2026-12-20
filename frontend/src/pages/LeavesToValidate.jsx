import { leavesApi } from '../api';
import { fmtDate, periode, typeLabel } from '../components/leave';
import { useEmployeeNames, useLoad, useNotice } from '../components/hooks';
import { Loading, Notice, ReasonButton } from '../components/ui';

// MANAGER : les demandes de son équipe directe. ADMINISTRATEUR : toutes les demandes en attente du manager.
export default function LeavesToValidate() {
  const list = useLoad(() => leavesApi.pendingManager());
  const nameOf = useEmployeeNames();
  const [notice, guard] = useNotice();

  const approve = async (d) => {
    const { ok } = await guard(() => leavesApi.approveManager(d.idDemande), 'Demande transmise au RH');
    if (ok) list.reload();
  };
  const reject = async (d, motif) => {
    const { ok } = await guard(() => leavesApi.reject(d.idDemande, motif), 'Demande refusée');
    if (ok) list.reload();
    return ok;
  };

  return (
    <>
      <div className="page-head"><h1>Congés à valider</h1></div>
      <Notice notice={notice} />
      <Loading state={list} />
      {list.data && (
        <div className="card">
          <table>
            <thead><tr><th>Employé</th><th>Type</th><th>Période</th><th>Motif</th><th>Reçue le</th><th /></tr></thead>
            <tbody>
              {list.data.map((d) => (
                <tr key={d.idDemande}>
                  <td>{nameOf(d.employeId)}</td>
                  <td>{typeLabel(d.type)}</td>
                  <td>{periode(d)}</td>
                  <td>{d.motif}</td>
                  <td>{fmtDate(d.dateCreation?.slice(0, 10))}</td>
                  <td className="right actions">
                    <button className="btn" onClick={() => approve(d)}>Approuver</button>
                    <ReasonButton label="Refuser" confirmLabel="Confirmer le refus" onConfirm={(motif) => reject(d, motif)} />
                  </td>
                </tr>
              ))}
              {list.data.length === 0 && <tr><td colSpan="6" className="muted">Aucune demande en attente.</td></tr>}
            </tbody>
          </table>
          <p className="muted">Après votre accord, la demande passe au RH pour la validation finale.</p>
        </div>
      )}
    </>
  );
}
