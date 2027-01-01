import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';

const ROLE_LABELS = { ADMINISTRATEUR: 'Administrateur', RH: 'Ressources humaines', MANAGER: 'Manager', EMPLOYE: 'Employé' };

export default function Layout() {
  const { user, hasRole, logout } = useAuth();
  const navigate = useNavigate();

  const links = [];
  if (user.employeId) links.push(['/documents', 'Mes documents']);
  if (hasRole('RH')) links.push(['/documents/gestion', 'Gestion documentaire']);
  if (hasRole('ADMINISTRATEUR', 'RH')) links.push(['/employes', 'Employés']);
  if (hasRole('MANAGER')) links.push(['/equipe', 'Mon équipe']);
  if (user.employeId) links.push(['/profil', 'Mon profil'], ['/conges', 'Mes congés'],
    ['/pointage', 'Pointage'], ['/mon-mois', 'Mon mois'], ['/corrections', 'Mes corrections']);
  if (hasRole('MANAGER', 'ADMINISTRATEUR')) links.push(['/conges/a-valider', 'Congés à valider']);
  if (hasRole('MANAGER', 'ADMINISTRATEUR')) links.push(['/a-valider', 'Pointage à valider']);
  if (hasRole('RH', 'ADMINISTRATEUR')) links.push(['/conges/gestion', 'Gestion des congés'], ['/presence', 'Présence'], ['/qr', 'QR code']);
  if (hasRole('ADMINISTRATEUR')) links.push(['/configuration', 'Configuration'], ['/jours-feries', 'Jours fériés'], ['/comptes', 'Comptes']);

  return (
    <div className="shell">
      <aside className="sidebar">
        <div className="brand">Plateforme RH</div>
        <nav>
          {links.map(([to, label]) => (to === '/qr'
            ? <a key={to} href={to} target="_blank" rel="noopener noreferrer">{label} ↗</a>
            : <NavLink key={to} to={to} end={to === '/conges' || to === '/documents'} className={({ isActive }) => (isActive ? 'active' : '')}>{label}</NavLink>
          ))}
        </nav>
      </aside>
      <div className="main">
        <header className="topbar">
          <span>{user.email} · <strong>{ROLE_LABELS[user.role] ?? user.role}</strong></span>
          <span className="topbar-actions">
            <button className="btn ghost" onClick={() => navigate('/changer-mot-de-passe')}>Mot de passe</button>
            <button className="btn ghost" onClick={logout}>Se déconnecter</button>
          </span>
        </header>
        <main className="content"><Outlet /></main>
      </div>
    </div>
  );
}
