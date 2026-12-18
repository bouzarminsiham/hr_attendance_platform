import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuth } from './auth/AuthContext';
import Layout from './components/Layout';
import Accounts from './pages/Accounts';
import ChangePassword from './pages/ChangePassword';
import Config from './pages/Config';
import EmployeeDetail from './pages/EmployeeDetail';
import EmployeeNew from './pages/EmployeeNew';
import Employees from './pages/Employees';
import Login from './pages/Login';
import Profile from './pages/Profile';
import Team from './pages/Team';

// Page d'accueil selon le rôle
function homePath(user) {
  if (user.role === 'ADMINISTRATEUR' || user.role === 'RH') return '/employes';
  if (user.role === 'MANAGER') return '/equipe';
  return '/profil';
}

// Les droits réels sont contrôlés par le serveur ; ceci évite seulement d'afficher des pages interdites
function Guard({ roles, children }) {
  const { user } = useAuth();
  return roles.includes(user.role) ? children : <Navigate to={homePath(user)} replace />;
}

export default function App() {
  const { loading, user, doitChanger } = useAuth();

  if (loading) return <p className="center muted">Chargement…</p>;
  if (!user) {
    return (
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    );
  }
  // Compte créé par un RH : le mot de passe temporaire doit être changé avant tout
  if (doitChanger) {
    return (
      <Routes>
        <Route path="/changer-mot-de-passe" element={<ChangePassword forced />} />
        <Route path="*" element={<Navigate to="/changer-mot-de-passe" replace />} />
      </Routes>
    );
  }

  const staff = ['ADMINISTRATEUR', 'RH'];
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route path="/" element={<Navigate to={homePath(user)} replace />} />
        <Route path="/login" element={<Navigate to={homePath(user)} replace />} />
        <Route path="/changer-mot-de-passe" element={<ChangePassword />} />
        <Route path="/profil" element={user.employeId ? <Profile /> : <Navigate to={homePath(user)} replace />} />
        <Route path="/equipe" element={<Guard roles={['MANAGER']}><Team /></Guard>} />
        <Route path="/employes" element={<Guard roles={staff}><Employees /></Guard>} />
        <Route path="/employes/nouveau" element={<Guard roles={staff}><EmployeeNew /></Guard>} />
        <Route path="/employes/:id" element={<Guard roles={staff}><EmployeeDetail /></Guard>} />
        <Route path="/configuration" element={<Guard roles={['ADMINISTRATEUR']}><Config /></Guard>} />
        <Route path="/comptes" element={<Guard roles={['ADMINISTRATEUR']}><Accounts /></Guard>} />
        <Route path="*" element={<Navigate to={homePath(user)} replace />} />
      </Route>
    </Routes>
  );
}
