import { useState } from 'react';
import { authApi } from '../api';
import { useAuth } from '../auth/AuthContext';
import { useLoad, useNotice } from '../components/hooks';
import { Field, Loading, Notice, StatusPill } from '../components/ui';

const EMPLOYEE_ROLES = ['EMPLOYE', 'MANAGER', 'RH'];

// Comptes liés à un employé : créés et (dés)activés depuis la fiche employé ; ici seul le rôle se change.
// Comptes administrateur (sans employé) : créés et (dés)activés ici.
export default function Accounts() {
  const { user } = useAuth();
  const list = useLoad(() => authApi.users());
  const [notice, guard] = useNotice();
  const [form, setForm] = useState({ email: '', password: '' });

  const create = async (e) => {
    e.preventDefault();
    const { ok } = await guard(() => authApi.createAdmin(form.email.trim(), form.password), 'Compte administrateur créé');
    if (ok) { setForm({ email: '', password: '' }); list.reload(); }
  };
  const changeRole = async (u, role) => {
    const { ok } = await guard(() => authApi.setRole(u.idUser, role), 'Rôle modifié');
    list.reload();
    return ok;
  };
  const toggle = async (u) => {
    const { ok } = await guard(() => authApi.setStatus(u.idUser, !u.actif), u.actif ? 'Compte désactivé' : 'Compte activé');
    if (ok) list.reload();
  };

  return (
    <>
      <div className="page-head"><h1>Comptes</h1></div>
      <Notice notice={notice} />
      <form className="card inline-form" onSubmit={create}>
        <Field label="Nouvel administrateur (email)"><input type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required /></Field>
        <Field label="Mot de passe (8 caractères minimum)"><input type="password" minLength={8} value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} required /></Field>
        <button className="btn">Créer l'administrateur</button>
      </form>
      <Loading state={list} />
      {list.data && (
        <div className="card">
          <table>
            <thead><tr><th>Email</th><th>Rôle</th><th>Employé lié</th><th>Statut</th><th /></tr></thead>
            <tbody>
              {list.data.map((u) => (
                <tr key={u.idUser}>
                  <td>{u.email}</td>
                  <td>
                    {u.employeId ? (
                      <select aria-label={`Rôle de ${u.email}`} value={u.roleUser} onChange={(e) => changeRole(u, e.target.value)}>
                        {EMPLOYEE_ROLES.map((r) => <option key={r} value={r}>{r}</option>)}
                      </select>
                    ) : u.roleUser}
                  </td>
                  <td>{u.employeId ? `n° ${u.employeId}` : '—'}</td>
                  <td><StatusPill actif={u.actif} /></td>
                  <td className="right">
                    {!u.employeId && u.idUser !== user.userId && (
                      <button className="btn ghost" onClick={() => toggle(u)}>{u.actif ? 'Désactiver' : 'Activer'}</button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          <p className="muted">Le statut d'un compte lié à un employé se modifie depuis la fiche de l'employé.</p>
        </div>
      )}
    </>
  );
}
