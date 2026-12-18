import { useState } from 'react';
import { creneauxApi, departementsApi, postesApi, profilsApi } from '../api';
import { DAYS, dayLabel, hhmm, useLoad, useNotice } from '../components/hooks';
import { Field, Loading, Notice, StatusPill } from '../components/ui';

const confirmDelete = (nom) => window.confirm(`Supprimer « ${nom} » ? Cette action est définitive.`);

function Departements() {
  const list = useLoad(() => departementsApi.list());
  const [notice, guard] = useNotice();
  const [form, setForm] = useState({ id: null, nom: '' });

  const submit = async (e) => {
    e.preventDefault();
    const body = { departementName: form.nom };
    const { ok } = await guard(
      () => (form.id ? departementsApi.update(form.id, body) : departementsApi.create(body)),
      form.id ? 'Département modifié' : 'Département créé'
    );
    if (ok) { setForm({ id: null, nom: '' }); list.reload(); }
  };
  const act = async (fn, text) => { const { ok } = await guard(fn, text); if (ok) list.reload(); };

  return (
    <section className="card">
      <h2>Départements</h2>
      <Notice notice={notice} />
      <form className="inline-form" onSubmit={submit}>
        <Field label={form.id ? 'Renommer le département' : 'Nouveau département'}>
          <input value={form.nom} onChange={(e) => setForm({ ...form, nom: e.target.value })} maxLength={100} required />
        </Field>
        <button className="btn">{form.id ? 'Enregistrer' : 'Ajouter'}</button>
        {form.id && <button type="button" className="btn ghost" onClick={() => setForm({ id: null, nom: '' })}>Annuler</button>}
      </form>
      <Loading state={list} />
      {list.data && (
        <table>
          <thead><tr><th>Nom</th><th>Employés actifs</th><th>Statut</th><th /></tr></thead>
          <tbody>
            {list.data.map((d) => (
              <tr key={d.idDepartement}>
                <td>{d.departementName}</td><td>{d.nombreEmployesActifs}</td><td><StatusPill actif={d.actif} /></td>
                <td className="right actions">
                  <button className="btn ghost" onClick={() => setForm({ id: d.idDepartement, nom: d.departementName })}>Renommer</button>
                  <button className="btn ghost" onClick={() => act(() => departementsApi.setStatus(d.idDepartement, !d.actif), d.actif ? 'Département désactivé' : 'Département activé')}>
                    {d.actif ? 'Désactiver' : 'Activer'}
                  </button>
                  <button className="btn danger" onClick={() => confirmDelete(d.departementName) && act(() => departementsApi.remove(d.idDepartement), 'Département supprimé')}>Supprimer</button>
                </td>
              </tr>
            ))}
            {list.data.length === 0 && <tr><td colSpan="4" className="muted">Aucun département.</td></tr>}
          </tbody>
        </table>
      )}
      <p className="muted">Suppression impossible si des employés (même désactivés) sont rattachés ; désactivation impossible s'il reste des employés actifs.</p>
    </section>
  );
}

function Postes() {
  const list = useLoad(() => postesApi.list());
  const [notice, guard] = useNotice();
  const EMPTY = { id: null, intitule: '', description: '' };
  const [form, setForm] = useState(EMPTY);

  const submit = async (e) => {
    e.preventDefault();
    const body = { intitule: form.intitule, description: form.description || null };
    const { ok } = await guard(
      () => (form.id ? postesApi.update(form.id, body) : postesApi.create(body)),
      form.id ? 'Poste modifié' : 'Poste créé'
    );
    if (ok) { setForm(EMPTY); list.reload(); }
  };
  const remove = async (p) => {
    if (!confirmDelete(p.intitule)) return;
    const { ok } = await guard(() => postesApi.remove(p.idPoste), 'Poste supprimé');
    if (ok) list.reload();
  };

  return (
    <section className="card">
      <h2>Postes</h2>
      <Notice notice={notice} />
      <form className="inline-form" onSubmit={submit}>
        <Field label="Intitulé"><input value={form.intitule} onChange={(e) => setForm({ ...form, intitule: e.target.value })} maxLength={100} required /></Field>
        <Field label="Description (facultatif)"><input value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} maxLength={255} /></Field>
        <button className="btn">{form.id ? 'Enregistrer' : 'Ajouter'}</button>
        {form.id && <button type="button" className="btn ghost" onClick={() => setForm(EMPTY)}>Annuler</button>}
      </form>
      <Loading state={list} />
      {list.data && (
        <table>
          <thead><tr><th>Intitulé</th><th>Description</th><th /></tr></thead>
          <tbody>
            {list.data.map((p) => (
              <tr key={p.idPoste}>
                <td>{p.intitule}</td><td>{p.description || '—'}</td>
                <td className="right actions">
                  <button className="btn ghost" onClick={() => setForm({ id: p.idPoste, intitule: p.intitule, description: p.description ?? '' })}>Modifier</button>
                  <button className="btn danger" onClick={() => remove(p)}>Supprimer</button>
                </td>
              </tr>
            ))}
            {list.data.length === 0 && <tr><td colSpan="3" className="muted">Aucun poste.</td></tr>}
          </tbody>
        </table>
      )}
    </section>
  );
}

function Creneaux({ onChange }) {
  const list = useLoad(() => creneauxApi.list());
  const [notice, guard] = useNotice();
  const [form, setForm] = useState({ heureDebut: '', heureFin: '' });

  const submit = async (e) => {
    e.preventDefault();
    const { ok } = await guard(() => creneauxApi.create(form), 'Créneau créé');
    if (ok) { setForm({ heureDebut: '', heureFin: '' }); list.reload(); onChange(); }
  };
  const remove = async (c) => {
    if (!confirmDelete(`${hhmm(c.heureDebut)} – ${hhmm(c.heureFin)}`)) return;
    const { ok } = await guard(() => creneauxApi.remove(c.idCreneau), 'Créneau supprimé');
    if (ok) { list.reload(); onChange(); }
  };

  return (
    <section className="card">
      <h2>Créneaux</h2>
      <p className="muted">Une plage horaire réutilisable (ex. 08:00 – 12:00). Un profil combine plusieurs créneaux.</p>
      <Notice notice={notice} />
      <form className="inline-form" onSubmit={submit}>
        <Field label="Début"><input type="time" value={form.heureDebut} onChange={(e) => setForm({ ...form, heureDebut: e.target.value })} required /></Field>
        <Field label="Fin"><input type="time" value={form.heureFin} onChange={(e) => setForm({ ...form, heureFin: e.target.value })} required /></Field>
        <button className="btn">Ajouter</button>
      </form>
      <Loading state={list} />
      {list.data && (
        <table>
          <thead><tr><th>Créneau</th><th /></tr></thead>
          <tbody>
            {list.data.map((c) => (
              <tr key={c.idCreneau}>
                <td>{hhmm(c.heureDebut)} – {hhmm(c.heureFin)}</td>
                <td className="right"><button className="btn danger" onClick={() => remove(c)}>Supprimer</button></td>
              </tr>
            ))}
            {list.data.length === 0 && <tr><td colSpan="2" className="muted">Aucun créneau.</td></tr>}
          </tbody>
        </table>
      )}
    </section>
  );
}

function Profils({ refreshKey }) {
  const list = useLoad(() => profilsApi.list(), [refreshKey]);
  const creneaux = useLoad(() => creneauxApi.list(), [refreshKey]);
  const [notice, guard, setNotice] = useNotice();
  const EMPTY = { id: null, nom: '', jours: [], creneauIds: [] };
  const [form, setForm] = useState(EMPTY);

  const toggle = (key, value) => setForm((s) => ({
    ...s,
    [key]: s[key].includes(value) ? s[key].filter((v) => v !== value) : [...s[key], value],
  }));

  const submit = async (e) => {
    e.preventDefault();
    if (form.jours.length === 0 || form.creneauIds.length === 0) {
      setNotice({ kind: 'error', text: 'Choisissez au moins un jour et un créneau' });
      return;
    }
    const body = { nom: form.nom, joursTravailles: form.jours, creneauIds: form.creneauIds };
    const { ok } = await guard(
      () => (form.id ? profilsApi.update(form.id, body) : profilsApi.create(body)),
      form.id ? 'Profil modifié' : 'Profil créé'
    );
    if (ok) { setForm(EMPTY); list.reload(); }
  };
  const remove = async (p) => {
    if (!confirmDelete(p.nom)) return;
    const { ok } = await guard(() => profilsApi.remove(p.idProfil), 'Profil supprimé');
    if (ok) list.reload();
  };
  const edit = (p) => setForm({
    id: p.idProfil, nom: p.nom, jours: p.joursTravailles, creneauIds: p.creneaux.map((c) => c.idCreneau),
  });

  return (
    <section className="card">
      <h2>Profils horaires</h2>
      <p className="muted">Un profil = des jours travaillés + des créneaux qui ne se chevauchent pas. Chaque employé en a un.</p>
      <Notice notice={notice} />
      <form className="stack" onSubmit={submit}>
        <Field label="Nom du profil"><input value={form.nom} onChange={(e) => setForm({ ...form, nom: e.target.value })} maxLength={100} required /></Field>
        <fieldset>
          <legend>Jours travaillés</legend>
          {DAYS.map(([k, label]) => (
            <label key={k} className="check"><input type="checkbox" checked={form.jours.includes(k)} onChange={() => toggle('jours', k)} />{label}</label>
          ))}
        </fieldset>
        <fieldset>
          <legend>Créneaux</legend>
          {(creneaux.data ?? []).map((c) => (
            <label key={c.idCreneau} className="check">
              <input type="checkbox" checked={form.creneauIds.includes(c.idCreneau)} onChange={() => toggle('creneauIds', c.idCreneau)} />
              {hhmm(c.heureDebut)} – {hhmm(c.heureFin)}
            </label>
          ))}
          {creneaux.data?.length === 0 && <span className="muted">Créez d'abord des créneaux.</span>}
        </fieldset>
        <div className="actions">
          <button className="btn">{form.id ? 'Enregistrer le profil' : 'Créer le profil'}</button>
          {form.id && <button type="button" className="btn ghost" onClick={() => setForm(EMPTY)}>Annuler</button>}
        </div>
      </form>
      <Loading state={list} />
      {list.data && (
        <table>
          <thead><tr><th>Profil</th><th>Jours</th><th>Créneaux</th><th /></tr></thead>
          <tbody>
            {list.data.map((p) => (
              <tr key={p.idProfil}>
                <td>{p.nom}</td>
                <td>{p.joursTravailles.map(dayLabel).join(', ')}</td>
                <td>{p.creneaux.map((c) => `${hhmm(c.heureDebut)}–${hhmm(c.heureFin)}`).join(' · ')}</td>
                <td className="right actions">
                  <button className="btn ghost" onClick={() => edit(p)}>Modifier</button>
                  <button className="btn danger" onClick={() => remove(p)}>Supprimer</button>
                </td>
              </tr>
            ))}
            {list.data.length === 0 && <tr><td colSpan="4" className="muted">Aucun profil.</td></tr>}
          </tbody>
        </table>
      )}
    </section>
  );
}

const TABS = [['departements', 'Départements'], ['postes', 'Postes'], ['creneaux', 'Créneaux'], ['profils', 'Profils horaires']];

export default function Config() {
  const [tab, setTab] = useState('departements');
  const [refreshKey, setRefreshKey] = useState(0);
  return (
    <>
      <div className="page-head"><h1>Configuration</h1></div>
      <p className="muted">À renseigner avant la mise en service : sans département, poste et profil, aucun employé ne peut être créé.</p>
      <div className="tabs" role="tablist">
        {TABS.map(([k, label]) => (
          <button key={k} role="tab" aria-selected={tab === k} className={tab === k ? 'active' : ''} onClick={() => setTab(k)}>{label}</button>
        ))}
      </div>
      {tab === 'departements' && <Departements />}
      {tab === 'postes' && <Postes />}
      {tab === 'creneaux' && <Creneaux onChange={() => setRefreshKey((k) => k + 1)} />}
      {tab === 'profils' && <Profils refreshKey={refreshKey} />}
    </>
  );
}
