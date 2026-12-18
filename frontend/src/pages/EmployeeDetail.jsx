import { useEffect, useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import { departementsApi, employesApi, postesApi, profilsApi } from '../api';
import { useLoad, useNotice, fullName, pageInfo } from '../components/hooks';
import { Field, Loading, Notice, StatusPill } from '../components/ui';

export default function EmployeeDetail() {
  const { id } = useParams();
  const { state } = useLocation();
  const emp = useLoad(() => employesApi.get(id), [id]);
  const refs = useLoad(async () => {
    const [departements, postes, profils, managers] = await Promise.all([
      departementsApi.list({ actif: true }), postesApi.list(), profilsApi.list(),
      employesApi.list({ actif: true, size: 200, sort: 'lastName,asc' }),
    ]);
    return { departements, postes, profils, managers: pageInfo(managers).rows };
  });
  const [info, setInfo] = useState(null);
  const [aff, setAff] = useState(null);
  const [infoNotice, guardInfo] = useNotice();
  const [affNotice, guardAff] = useNotice();
  const [statusNotice, guardStatus] = useNotice();

  const e = emp.data;
  useEffect(() => {
    if (!e) return;
    setInfo({ lastName: e.lastName ?? '', firstName: e.firstName ?? '', birthDate: e.birthDate ?? '', cin: e.cin ?? '', dateEmbauche: e.dateEmbauche ?? '' });
    setAff({ departementId: e.departementId ?? '', posteId: e.posteId ?? '', profilId: e.profilId ?? '', managerId: e.managerId ?? '' });
  }, [e]);

  const saveInfo = async (ev) => {
    ev.preventDefault();
    const body = { ...info, cin: info.cin.trim().toUpperCase(), birthDate: info.birthDate || undefined };
    const { ok } = await guardInfo(() => employesApi.update(id, body), 'Informations enregistrées');
    if (ok) emp.reload();
  };

  // On n'envoie que ce qui a changé
  const saveAff = async (ev) => {
    ev.preventDefault();
    const body = {};
    if (Number(aff.departementId) !== e.departementId) body.departementId = Number(aff.departementId);
    if (Number(aff.posteId) !== e.posteId) body.posteId = Number(aff.posteId);
    if (Number(aff.profilId) !== e.profilId) body.profilId = Number(aff.profilId);
    if (aff.managerId === '' && e.managerId) body.retirerManager = true;
    else if (aff.managerId !== '' && Number(aff.managerId) !== e.managerId) body.managerId = Number(aff.managerId);
    if (Object.keys(body).length === 0) return;
    const { ok } = await guardAff(() => employesApi.assign(id, body), 'Affectation enregistrée');
    if (ok) emp.reload();
  };

  const toggle = async () => {
    if (!window.confirm(`Voulez-vous ${e.actif ? 'désactiver' : 'réactiver'} ${fullName(e)} ? Son compte de connexion sera aussi mis à jour.`)) return;
    const { ok } = await guardStatus(() => employesApi.setStatus(id, !e.actif), e.actif ? 'Employé désactivé' : 'Employé réactivé');
    if (ok) emp.reload();
  };

  const r = refs.data;
  const setI = (k) => (ev) => setInfo((s) => ({ ...s, [k]: ev.target.value }));
  const setA = (k) => (ev) => setAff((s) => ({ ...s, [k]: ev.target.value }));

  return (
    <>
      <div className="page-head"><h1>{e ? fullName(e) : 'Employé'}</h1><Link className="btn ghost" to="/employes">Retour</Link></div>
      {state?.created && <div className="notice ok">Employé créé. Un email avec un mot de passe temporaire a été envoyé à {state.created}.</div>}
      <Loading state={emp} />
      {e && info && aff && (
        <>
          <div className="card row-between">
            <div><strong>Matricule {e.matricule}</strong> · <StatusPill actif={e.actif} /></div>
            <button className="btn ghost" onClick={toggle}>{e.actif ? 'Désactiver' : 'Réactiver'}</button>
          </div>
          <Notice notice={statusNotice} />

          <form className="card form-grid" onSubmit={saveInfo}>
            <h2 className="span2">Informations personnelles</h2>
            <Notice notice={infoNotice} />
            <Field label="Nom"><input value={info.lastName} onChange={setI('lastName')} required /></Field>
            <Field label="Prénom"><input value={info.firstName} onChange={setI('firstName')} required /></Field>
            <Field label="Date de naissance"><input type="date" value={info.birthDate} onChange={setI('birthDate')} /></Field>
            <Field label="CIN"><input value={info.cin} onChange={setI('cin')} pattern="[A-Za-z]{1,2}[0-9]{5,6}" required /></Field>
            <Field label="Date d'embauche"><input type="date" value={info.dateEmbauche} onChange={setI('dateEmbauche')} /></Field>
            <div className="span2"><button className="btn">Enregistrer</button></div>
          </form>

          <form className="card form-grid" onSubmit={saveAff}>
            <h2 className="span2">Affectation</h2>
            <Notice notice={affNotice} />
            <Loading state={refs} />
            {r && (
              <>
                <Field label="Département">
                  <select value={aff.departementId} onChange={setA('departementId')}>
                    {!r.departements.some((d) => d.idDepartement === e.departementId) && <option value={e.departementId}>{e.departementNom} (désactivé)</option>}
                    {r.departements.map((d) => <option key={d.idDepartement} value={d.idDepartement}>{d.departementName}</option>)}
                  </select>
                </Field>
                <Field label="Poste">
                  <select value={aff.posteId} onChange={setA('posteId')}>
                    {r.postes.map((p) => <option key={p.idPoste} value={p.idPoste}>{p.intitule}</option>)}
                  </select>
                </Field>
                <Field label="Profil horaire">
                  <select value={aff.profilId} onChange={setA('profilId')}>
                    {r.profils.map((p) => <option key={p.idProfil} value={p.idProfil}>{p.nom}</option>)}
                  </select>
                </Field>
                <Field label="Manager">
                  <select value={aff.managerId} onChange={setA('managerId')}>
                    <option value="">Aucun</option>
                    {r.managers.filter((m) => String(m.idEmploye) !== String(id)).map((m) => (
                      <option key={m.idEmploye} value={m.idEmploye}>{fullName(m)} ({m.matricule})</option>
                    ))}
                  </select>
                </Field>
                <div className="span2"><button className="btn">Enregistrer l'affectation</button></div>
              </>
            )}
          </form>
        </>
      )}
    </>
  );
}
