import { employesApi } from '../api';
import { useLoad, fullName } from '../components/hooks';
import { Loading, StatusPill } from '../components/ui';

export default function Profile() {
  const me = useLoad(() => employesApi.me());
  const e = me.data;
  const rows = e && [
    ['Matricule', e.matricule], ['Nom', fullName(e)], ['CIN', e.cin], ['Date de naissance', e.birthDate],
    ["Date d'embauche", e.dateEmbauche], ['Département', e.departementNom], ['Poste', e.posteIntitule],
    ['Profil horaire', e.profilNom],
  ];
  return (
    <>
      <div className="page-head"><h1>Mon profil</h1></div>
      <Loading state={me} />
      {e && (
        <div className="card">
          <dl className="details">
            {rows.map(([k, v]) => <div key={k}><dt>{k}</dt><dd>{v || '—'}</dd></div>)}
            <div><dt>Statut</dt><dd><StatusPill actif={e.actif} /></dd></div>
          </dl>
        </div>
      )}
    </>
  );
}
