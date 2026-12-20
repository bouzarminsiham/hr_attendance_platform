import { Link } from 'react-router-dom';
import { employesApi } from '../api';
import { useLoad, pageInfo, fullName } from '../components/hooks';
import { Loading, StatusPill } from '../components/ui';

// Le serveur limite la liste à l'équipe du manager connecté (vue réduite : sans CIN ni date de naissance)
export default function Team() {
  const list = useLoad(() => employesApi.list({ size: 100, sort: 'lastName,asc' }));
  const { rows } = pageInfo(list.data);
  return (
    <>
      <div className="page-head"><h1>Mon équipe</h1></div>
      <Loading state={list} />
      {!list.loading && !list.error && (
        <div className="card">
          <table>
            <thead><tr><th>Matricule</th><th>Nom</th><th>Poste</th><th>Département</th><th>Profil horaire</th><th>Statut</th></tr></thead>
            <tbody>
              {rows.map((e) => (
                <tr key={e.idEmploye}>
                  <td>{e.matricule}</td><td><Link to={`/employes/${e.idEmploye}/mois`}>{fullName(e)}</Link></td><td>{e.posteIntitule}</td>
                  <td>{e.departementNom}</td><td>{e.profilNom}</td><td><StatusPill actif={e.actif} /></td>
                </tr>
              ))}
              {rows.length === 0 && <tr><td colSpan="6" className="muted">Aucun employé dans votre équipe.</td></tr>}
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}
