import { useState } from 'react';
import { documentsApi, employesApi } from '../api';
import { fullName, pageInfo, useLoad, useNotice } from '../components/hooks';
import { Field, Loading, Notice } from '../components/ui';

const TYPES = {
  CONTRAT: 'Contrat', CIN: 'CIN', DIPLOME: 'Diplôme', ATTESTATION: 'Attestation',
  CERTIFICAT_MEDICAL: 'Certificat médical', FICHE_DE_PAIE: 'Fiche de paie',
};
const taille = (o) => (o < 1024 * 1024 ? `${Math.ceil(o / 1024)} Ko` : `${(o / 1024 / 1024).toFixed(1)} Mo`);
const jour = (d) => d.slice(0, 10).split('-').reverse().join('/');

// gestion = false : "Mes documents" ; gestion = true : le RH choisit un employé
export default function Documents({ gestion = false }) {
  const [employeId, setEmployeId] = useState('');
  const [filtre, setFiltre] = useState('');
  const [type, setType] = useState('CIN');
  const [fichier, setFichier] = useState(null);
  const [busy, setBusy] = useState(false);
  const [notice, guard] = useNotice();

  const pret = !gestion || employeId !== '';
  const employes = useLoad(() => (gestion ? employesApi.list({ size: 200 }) : Promise.resolve(null)), [gestion]);
  const list = useLoad(() => (pret ? documentsApi.list(employeId) : Promise.resolve([])), [employeId, gestion]);
  const rows = (list.data ?? []).filter((d) => !filtre || d.typeDocument === filtre);

  const deposer = async (e) => {
    e.preventDefault();
    const form = e.currentTarget;
    setBusy(true);
    const { ok } = await guard(() => documentsApi.upload(fichier, type, employeId), 'Document déposé');
    setBusy(false);
    if (ok) { form.reset(); setFichier(null); list.reload(); }
  };

  const telecharger = (d) => guard(async () => {
    const url = URL.createObjectURL(await documentsApi.download(d.idDocument));
    const a = document.createElement('a');
    a.href = url;
    a.download = d.nomFichier;
    a.click();
    URL.revokeObjectURL(url);
  });

  const supprimer = async (d) => {
    if (!window.confirm(`Supprimer « ${d.nomFichier} » ?`)) return;
    const { ok } = await guard(() => documentsApi.remove(d.idDocument), 'Document supprimé');
    if (ok) list.reload();
  };

  return (
    <>
      <div className="page-head"><h1>{gestion ? 'Gestion documentaire' : 'Mes documents'}</h1></div>
      <Notice notice={notice} />

      {gestion && (
        <div className="card">
          <Field label="Employé">
            <select value={employeId} onChange={(e) => setEmployeId(e.target.value)}>
              <option value="">Choisir…</option>
              {pageInfo(employes.data).rows.map((emp) => (
                <option key={emp.idEmploye} value={emp.idEmploye}>{fullName(emp)}</option>
              ))}
            </select>
          </Field>
          <Loading state={employes} />
        </div>
      )}

      {pret && (
        <>
          <form className="card form-grid" onSubmit={deposer}>
            <h2 className="span2">Déposer un document</h2>
            <Field label="Catégorie">
              <select value={type} onChange={(e) => setType(e.target.value)}>
                {Object.entries(TYPES).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
              </select>
            </Field>
            <Field label="Fichier (PDF, JPEG ou PNG, 10 Mo maximum)">
              <input type="file" accept=".pdf,.jpg,.jpeg,.png" required onChange={(e) => setFichier(e.target.files[0])} />
            </Field>
            <div className="span2"><button className="btn" disabled={busy}>Déposer</button></div>
          </form>

          <div className="card">
            <Field label="Filtrer par catégorie">
              <select value={filtre} onChange={(e) => setFiltre(e.target.value)}>
                <option value="">Toutes</option>
                {Object.entries(TYPES).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
              </select>
            </Field>
            <Loading state={list} />
            {!list.loading && !list.error && (
              <table>
                <thead><tr><th>Document</th><th>Catégorie</th><th>Ajouté le</th><th>Taille</th><th>Actions</th></tr></thead>
                <tbody>
                  {rows.map((d) => (
                    <tr key={d.idDocument}>
                      <td>{d.nomFichier}</td><td>{TYPES[d.typeDocument]}</td><td>{jour(d.dateDepot)}</td><td>{taille(d.tailleOctets)}</td>
                      <td>
                        <button className="btn ghost" onClick={() => telecharger(d)}>Télécharger</button>
                        <button className="btn danger" onClick={() => supprimer(d)}>Supprimer</button>
                      </td>
                    </tr>
                  ))}
                  {rows.length === 0 && <tr><td colSpan="5" className="muted">Aucun document.</td></tr>}
                </tbody>
              </table>
            )}
          </div>
        </>
      )}
    </>
  );
}