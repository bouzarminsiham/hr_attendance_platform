import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { authApi } from '../api';
import { refreshSession, setAuthLostHandler, tokens } from '../api/client';

const AuthContext = createContext(null);

// Le token JWT contient : sub (email), userId, role, employeId (si le compte est lié à une fiche)
function userFromToken(accessToken) {
  const base64 = accessToken.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
  const c = JSON.parse(atob(base64));
  return { userId: c.userId, email: c.sub, role: c.role, employeId: c.employeId ?? null };
}

const LOGGED_OUT = { loading: false, user: null, doitChanger: false };

export function AuthProvider({ children }) {
  const [state, setState] = useState({ loading: true, user: null, doitChanger: false });

  const apply = useCallback((data) => {
    tokens.set(data.accessToken, data.refreshToken);
    setState({ loading: false, user: userFromToken(data.accessToken), doitChanger: data.doitChangerMotDePasse });
  }, []);

  // Au chargement de la page : on tente de rouvrir la session avec le refresh token
  useEffect(() => {
    setAuthLostHandler(() => setState(LOGGED_OUT));
    if (!tokens.refresh) {
      setState(LOGGED_OUT);
      return;
    }
    refreshSession().then(apply).catch(() => setState(LOGGED_OUT));
  }, [apply]);

  const login = useCallback(async (email, password) => {
    apply(await authApi.login(email, password));
  }, [apply]);

  const logout = useCallback(async () => {
    const rt = tokens.refresh;
    if (rt) await authApi.logout(rt).catch(() => {});
    tokens.clear();
    setState(LOGGED_OUT);
  }, []);

  const passwordChanged = useCallback(() => setState((s) => ({ ...s, doitChanger: false })), []);

  const value = useMemo(() => ({
    ...state,
    login,
    logout,
    passwordChanged,
    hasRole: (...roles) => !!state.user && roles.includes(state.user.role),
  }), [state, login, logout, passwordChanged]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export const useAuth = () => useContext(AuthContext);
