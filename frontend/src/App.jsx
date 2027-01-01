import { Navigate, Route, Routes, useLocation } from 'react-router-dom';
import { useAuth } from './auth/AuthContext';
import Layout from './components/Layout';
import Accounts from './pages/Accounts';
import Attendance from './pages/Attendance';
import ChangePassword from './pages/ChangePassword';
import Config from './pages/Config';
import EmployeeDetail from './pages/EmployeeDetail';
import Holidays from './pages/Holidays';
import EmployeeNew from './pages/EmployeeNew';
import Employees from './pages/Employees';
import LeavesAdmin from './pages/LeavesAdmin';
import LeavesToValidate from './pages/LeavesToValidate';
import Login from './pages/Login';
import Month from './pages/Month';
import MyLeaves from './pages/MyLeaves';
import MyCorrections from './pages/MyCorrections';
import Presence from './pages/Presence';
import Profile from './pages/Profile';
import QrDisplay from './pages/QrDisplay';
import Team from './pages/Team';
import ToValidate from './pages/ToValidate';
import Documents from './pages/Documents';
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
  const { pathname } = useLocation();

  // Écran d'entrée : public, aucun compte à ouvrir (le QR est produit par une route publique du backend)
  if (pathname === '/qr') return <QrDisplay />;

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
        <Route path="/documents" element={user.employeId ? <Documents key="moi" /> : <Navigate to={homePath(user)} replace />} />
        <Route path="/documents/gestion" element={<Guard roles={['RH']}><Documents key="gestion" gestion /></Guard>} />
        <Route path="/conges" element={user.employeId ? <MyLeaves /> : <Navigate to={homePath(user)} replace />} />
        <Route path="/conges/a-valider" element={<Guard roles={['MANAGER', 'ADMINISTRATEUR']}><LeavesToValidate /></Guard>} />
        <Route path="/conges/gestion" element={<Guard roles={staff}><LeavesAdmin /></Guard>} />
        <Route path="/pointage" element={user.employeId ? <Attendance /> : <Navigate to={homePath(user)} replace />} />
        <Route path="/mon-mois" element={user.employeId ? <Month /> : <Navigate to={homePath(user)} replace />} />
        <Route path="/corrections" element={user.employeId ? <MyCorrections /> : <Navigate to={homePath(user)} replace />} />
        <Route path="/a-valider" element={<Guard roles={['MANAGER', 'ADMINISTRATEUR']}><ToValidate /></Guard>} />
        <Route path="/presence" element={<Guard roles={staff}><Presence /></Guard>} />
        <Route path="/jours-feries" element={<Guard roles={['ADMINISTRATEUR']}><Holidays /></Guard>} />
        <Route path="/employes/:id/mois" element={<Guard roles={['ADMINISTRATEUR', 'RH', 'MANAGER']}><Month /></Guard>} />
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
