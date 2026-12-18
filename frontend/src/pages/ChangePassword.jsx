import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { authApi } from '../api';
import { useAuth } from '../auth/AuthContext';
import { Field, Notice } from '../components/ui';
import { useNotice } from '../components/hooks';

export default function ChangePassword({ forced = false }) {
  const { passwordChanged, logout } = useAuth();
  const navigate = useNavigate();
  const [ancien, setAncien] = useState('');
  const [nouveau, setNouveau] = useState('');
  const [confirm, setConfirm] = useState('');
  const [notice, guard, setNotice] = useNotice();

  const submit = async (e) => {
    e.preventDefault();
    if (nouveau !== confirm) {
      setNotice({ kind: 'error', text: 'La confirmation ne correspond pas au nouveau mot de passe' });
      return;
    }
    const { ok } = await guard(() => authApi.changePassword(ancien, nouveau), 'Mot de passe modifié');
    if (ok) {
      passwordChanged();
      navigate('/', { replace: true });
    }
  };

  const form = (
    <form className="card auth-card" onSubmit={submit}>
      <h1>Changer le mot de passe</h1>
      {forced && <p className="muted">Votre compte utilise un mot de passe temporaire : choisissez-en un nouveau pour continuer.</p>}
      <Notice notice={notice} />
      <Field label={forced ? 'Mot de passe temporaire (reçu par email)' : 'Mot de passe actuel'}>
        <input type="password" value={ancien} onChange={(e) => setAncien(e.target.value)} required />
      </Field>
      <Field label="Nouveau mot de passe (8 caractères minimum)">
        <input type="password" minLength={8} value={nouveau} onChange={(e) => setNouveau(e.target.value)} required />
      </Field>
      <Field label="Confirmer le nouveau mot de passe">
        <input type="password" minLength={8} value={confirm} onChange={(e) => setConfirm(e.target.value)} required />
      </Field>
      <button className="btn">Enregistrer</button>
      {forced && <button type="button" className="btn ghost" onClick={logout}>Se déconnecter</button>}
    </form>
  );
  return forced ? <div className="center">{form}</div> : form;
}
