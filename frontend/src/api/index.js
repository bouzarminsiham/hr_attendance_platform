import { request } from './client';

const qs = (params = {}) => {
  const p = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== '' && v !== null && v !== undefined) p.set(k, v);
  });
  const s = p.toString();
  return s ? `?${s}` : '';
};

const crud = (base) => ({
  list: (params) => request(base + qs(params)),
  create: (body) => request(base, { method: 'POST', body }),
  update: (id, body) => request(`${base}/${id}`, { method: 'PATCH', body }),
  remove: (id) => request(`${base}/${id}`, { method: 'DELETE' }),
});

// ---------- auth-service ----------
export const authApi = {
  login: (email, password) => request('/api/auth/login', { method: 'POST', body: { email, password }, auth: false }),
  logout: (refreshToken) => request('/api/auth/logout', { method: 'POST', body: { refreshToken }, auth: false }),
  changePassword: (ancienMotDePasse, nouveauMotDePasse) =>
    request('/api/auth/changer-mot-de-passe', { method: 'POST', body: { ancienMotDePasse, nouveauMotDePasse } }),
  users: () => request('/api/users'),
  createAdmin: (email, password) => request('/api/users', { method: 'POST', body: { email, password } }),
  setRole: (id, role) => request(`/api/users/${id}/role`, { method: 'PATCH', body: { role } }),
  setStatus: (id, actif) => request(`/api/users/${id}/status`, { method: 'PATCH', body: { actif } }),
};

// ---------- employee-service ----------
export const departementsApi = {
  ...crud('/api/departements'),
  setStatus: (id, actif) => request(`/api/departements/${id}/status`, { method: 'PATCH', body: { actif } }),
};
export const postesApi = crud('/api/postes');
export const creneauxApi = crud('/api/creneaux');
export const profilsApi = crud('/api/profils');

export const employesApi = {
  list: (params) => request('/api/employes' + qs(params)),
  me: () => request('/api/employes/me'),
  get: (id) => request(`/api/employes/${id}`),
  create: (body) => request('/api/employes', { method: 'POST', body }),
  update: (id, body) => request(`/api/employes/${id}`, { method: 'PATCH', body }),
  assign: (id, body) => request(`/api/employes/${id}/assignment`, { method: 'PATCH', body }),
  setStatus: (id, actif) => request(`/api/employes/${id}/status`, { method: 'PATCH', body: { actif } }),
};
