import { useState } from 'react';
import { Link } from 'react-router-dom';
import { departementsApi, employesApi } from '../api';
import { useLoad, useNotice, pageInfo, fullName } from '../components/hooks';
import { Field, Loading, Notice, Pager, StatusPill } from '../components/ui';

export default function Employees() {
  const [q, setQ] = useState('');
  const [search, setSearch] = useState('');
  const [departementId, setDepartementId] = useState('');
  const [actif, setActif] = useState('');
  const [page, setPage] = useState(0);
  const [notice, guard] = useNotice();

  const deps = useLoad(() => departementsApi.list());
  const list = useLoad(
    () => employesApi.list({ q: search, departementId, actif, page, size: 10, sort: 'lastName,asc' }),
    [search, departementId, actif, page]
  );
  const { rows, totalPages, total } = pageInfo(list.data);

  const toggle = async (e) => {
    const verbe = e.actif ? 'désactiver' : 'réactiver';
    if (!window.confirm(`Voulez-vous ${verbe} ${fullName(e)} ? Son compte de connexion sera aussi mis à jour.`)) return;
    const { ok } = await guard(() => employesApi.setStatus(e.idEmploye, !e.actif), `Employé ${e.actif ? 'désactivé' : 'réactivé'}`);
    if (ok) list.reload();
  };

  const submitSearch = (ev) => { ev.preventDefault(); setPage(0); setSearch(q); };

  return (
    <>
      <div className="page-head">
        <h1>Employés</h1>
        <Link className="btn" to="/employes/nouveau">Nouvel employé</Link>
      </div>
      <form className="filters card" onSubmit={submitSearch}>
        <Field label="Recherche (nom, prénom, matricule)"><input value={q} onChange={(e) => setQ(e.target.value)} /></Field>
        <Field label="Département">
          <select value={departementId} onChange={(e) => { setPage(0); setDepartementId(e.target.value); }}>
            <option value="">Tous</option>
            {(deps.data ?? []).map((d) => <option key={d.idDepartement} value={d.idDepartement}>{d.departementName}</option>)}
          </select>
        </Field>
        <Field label="Statut">
          <select value={actif} onChange={(e) => { setPage(0); setActif(e.target.value); }}>
            <option value="">Tous</option><option value="true">Actifs</option><option value="false">Désactivés</option>
          </select>
        </Field>
        <button className="btn ghost">Rechercher</button>
      </form>
      <Notice notice={notice} />
      <Loading state={list} />
      {!list.loading && !list.error && (
        <div className="card">
          <table>
            <thead><tr><th>Matricule</th><th>Nom</th><th>Département</th><th>Poste</th><th>Profil</th><th>Statut</th><th /></tr></thead>
            <tbody>
              {rows.map((e) => (
                <tr key={e.idEmploye}>
                  <td>{e.matricule}</td>
                  <td><Link to={`/employes/${e.idEmploye}`}>{fullName(e)}</Link></td>
                  <td>{e.departementNom}</td><td>{e.posteIntitule}</td><td>{e.profilNom}</td>
                  <td><StatusPill actif={e.actif} /></td>
                  <td className="right actions">
                    <Link className="btn ghost" to={`/employes/${e.idEmploye}/mois`}>Calendrier</Link>
                    <button className="btn ghost" onClick={() => toggle(e)}>{e.actif ? 'Désactiver' : 'Réactiver'}</button></td>
                </tr>
              ))}
              {rows.length === 0 && <tr><td colSpan="7" className="muted">Aucun employé.</td></tr>}
            </tbody>
          </table>
          <p className="muted">{total} employé(s)</p>
          <Pager page={page} totalPages={totalPages} onChange={setPage} />
        </div>
      )}
    </>
  );
}
