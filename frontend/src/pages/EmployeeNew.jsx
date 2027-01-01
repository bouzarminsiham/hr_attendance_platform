import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { departementsApi, employesApi, postesApi, profilsApi,ocrApi } from '../api';
import { useLoad, useNotice, fullName, pageInfo } from '../components/hooks';
import { Field, Loading, Notice } from '../components/ui';

const EMPTY = {
  matricule: '', lastName: '', firstName: '', birthDate: '', cin: '', dateEmbauche: '',
  departementId: '', posteId: '', profilId: '', managerId: '', email: '', role: 'EMPLOYE',
};

export default function EmployeeNew() {
  const navigate = useNavigate();
  const [f, setF] = useState(EMPTY);
  const [notice, guard] = useNotice();
  const set = (k) => (e) => setF((s) => ({ ...s, [k]: e.target.value }));

  const refs = useLoad(async () => {
    const [departements, postes, profils, managers] = await Promise.all([
      departementsApi.list({ actif: true }), postesApi.list(), profilsApi.list(),
      employesApi.list({ actif: true, size: 200, sort: 'lastName,asc' }),
    ]);
    return { departements, postes, profils, managers: pageInfo(managers).rows };
  });
const lireCin = async (e) => {
  const fichier = e.target.files[0];
  if (!fichier) return;
  const { ok, result } = await guard(() => ocrApi.cin(fichier), 'CIN lue : vérifiez les champs');
  if (ok) {
    setF((s) => ({
      ...s,
      lastName: result.nom ?? s.lastName,
      firstName: result.prenom ?? s.firstName,
      cin: result.numero ?? s.cin,
      birthDate: result.dateNaissance ?? s.birthDate,
    }));
  }
};
  const submit = async (e) => {
    e.preventDefault();
    const body = {
      ...f,
      cin: f.cin.trim().toUpperCase(),
      email: f.email.trim(),
      birthDate: f.birthDate || null,
      departementId: Number(f.departementId), posteId: Number(f.posteId), profilId: Number(f.profilId),
      managerId: f.managerId ? Number(f.managerId) : null,
    };
    const { ok, result } = await guard(() => employesApi.create(body));
    if (ok) navigate(`/employes/${result.idEmploye}`, { state: { created: f.email.trim() } });
  };

  const r = refs.data;
  const missing = r && (r.departements.length === 0 || r.postes.length === 0 || r.profils.length === 0);

  return (
    <>
      <div className="page-head"><h1>Nouvel employé</h1><Link className="btn ghost" to="/employes">Retour</Link></div>
      <Loading state={refs} />
      {missing && (
        <div className="notice error">
          Il manque des données de référence (département, poste ou profil horaire) : demandez à un administrateur de les créer dans « Configuration ».
        </div>
      )}
      {r && !missing && (
        <form className="card form-grid" onSubmit={submit}>
          <Notice notice={notice} />
          <Field label="Pré-remplir avec une CIN (RH, JPEG ou PNG)">
            <input type="file" accept="image/jpeg,image/png" onChange={lireCin} />
          </Field>
          <Field label="Matricule"><input value={f.matricule} onChange={set('matricule')} maxLength={50} required /></Field>
          <Field label="CIN (ex. AB123456)"><input value={f.cin} onChange={set('cin')} pattern="[A-Za-z]{1,2}[0-9]{5,6}" required /></Field>
          <Field label="Nom"><input value={f.lastName} onChange={set('lastName')} required /></Field>
          <Field label="Prénom"><input value={f.firstName} onChange={set('firstName')} required /></Field>
          <Field label="Date de naissance"><input type="date" value={f.birthDate} onChange={set('birthDate')} /></Field>
          <Field label="Date d'embauche"><input type="date" value={f.dateEmbauche} onChange={set('dateEmbauche')} required /></Field>
          <Field label="Département">
            <select value={f.departementId} onChange={set('departementId')} required>
              <option value="">Choisir…</option>
              {r.departements.map((d) => <option key={d.idDepartement} value={d.idDepartement}>{d.departementName}</option>)}
            </select>
          </Field>
          <Field label="Poste">
            <select value={f.posteId} onChange={set('posteId')} required>
              <option value="">Choisir…</option>
              {r.postes.map((p) => <option key={p.idPoste} value={p.idPoste}>{p.intitule}</option>)}
            </select>
          </Field>
          <Field label="Profil horaire">
            <select value={f.profilId} onChange={set('profilId')} required>
              <option value="">Choisir…</option>
              {r.profils.map((p) => <option key={p.idProfil} value={p.idProfil}>{p.nom}</option>)}
            </select>
          </Field>
          <Field label="Manager (facultatif)">
            <select value={f.managerId} onChange={set('managerId')}>
              <option value="">Aucun</option>
              {r.managers.map((m) => <option key={m.idEmploye} value={m.idEmploye}>{fullName(m)} ({m.matricule})</option>)}
            </select>
          </Field>
          <Field label="Email (identifiant de connexion)"><input type="email" value={f.email} onChange={set('email')} required /></Field>
          <Field label="Rôle">
            <select value={f.role} onChange={set('role')}>
              <option value="EMPLOYE">Employé</option><option value="MANAGER">Manager</option><option value="RH">RH</option>
            </select>
          </Field>
          <p className="muted span2">À la création, un compte est généré et un email contenant un mot de passe temporaire est envoyé à l'employé.</p>
          <div className="span2"><button className="btn">Créer l'employé</button></div>
        </form>
      )}
    </>
  );
}
