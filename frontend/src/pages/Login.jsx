import { useState } from 'react';
import { useAuth } from '../auth/AuthContext';
import { Field, Notice } from '../components/ui';
import { useNotice } from '../components/hooks';

export default function Login() {
  const { login } = useAuth();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [notice, guard] = useNotice();

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    await guard(() => login(email.trim(), password));
    setBusy(false);
  };

  return (
    <div className="center">
      <form className="card auth-card" onSubmit={submit}>
        <h1>Plateforme RH</h1>
        <p className="muted">Connectez-vous avec votre email professionnel.</p>
        <Notice notice={notice} />
        <Field label="Email">
          <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required autoFocus />
        </Field>
        <Field label="Mot de passe">
          <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} required />
        </Field>
        <button className="btn" disabled={busy}>{busy ? 'Connexion…' : 'Se connecter'}</button>
      </form>
    </div>
  );
}
