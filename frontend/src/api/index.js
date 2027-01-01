import { request, requestBlob } from './client';

const qs = (params = {}) => {
  const p = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (Array.isArray(v)) v.forEach((x) => p.append(k, x)); // ex. statut=RETARD&statut=ANOMALIE
    else if (v !== '' && v !== null && v !== undefined) p.set(k, v);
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
  myProfil: () => request('/api/employes/me/profil'),
  get: (id) => request(`/api/employes/${id}`),
  create: (body) => request('/api/employes', { method: 'POST', body }),
  update: (id, body) => request(`/api/employes/${id}`, { method: 'PATCH', body }),
  assign: (id, body) => request(`/api/employes/${id}/assignment`, { method: 'PATCH', body }),
  setStatus: (id, actif) => request(`/api/employes/${id}/status`, { method: 'PATCH', body: { actif } }),
};

// ---------- leave-service ----------
export const leavesApi = {
  create: (body) => request('/api/leaves', { method: 'POST', body }),
  mine: () => request('/api/leaves/mine'),
  pendingManager: () => request('/api/leaves/pending-manager'),
  list: (params) => request('/api/leaves' + qs(params)),
  approveManager: (id) => request(`/api/leaves/${id}/approve-manager`, { method: 'PATCH' }),
  approveRh: (id) => request(`/api/leaves/${id}/approve-rh`, { method: 'PATCH' }),
  reject: (id, motif) => request(`/api/leaves/${id}/reject`, { method: 'PATCH', body: { motif } }),
  cancel: (id, motif) => request(`/api/leaves/${id}/cancel`, { method: 'PATCH', body: { motif: motif || null } }),
};

// ---------- attendance-service ----------
const A = '/api/attendance';
export const attendanceApi = {
  arrive: () => request(`${A}/pointages/arrivee`, { method: 'POST' }),
  leave: () => request(`${A}/pointages/depart`, { method: 'POST' }),
  scan: (jeton) => request(`${A}/pointages/scanner`, { method: 'POST', body: { jeton } }),
  today: () => request(`${A}/pointages/moi`),
  // route publique (écran d'entrée, sans compte) : pas de token envoyé
  qr: () => requestBlob(`${A}/pointages/qr-code/genere`, { auth: false }),
  calendar: (mois) => request(`${A}/calendrier/moi?mois=${mois}`),
  calendarOf: (id, mois) => request(`${A}/calendrier/employe/${id}?mois=${mois}`),
  cumul: (annee, mois) => request(`${A}/cloture/cumul?annee=${annee}&mois=${mois}`),
  myCorrections: () => request(`${A}/corrections/mine`),
  createCorrection: (body) => request(`${A}/corrections`, { method: 'POST', body }),
  pendingCorrections: () => request(`${A}/corrections/pending`),
  approveCorrection: (id) => request(`${A}/corrections/${id}/approve`, { method: 'PATCH' }),
  rejectCorrection: (id, motif) => request(`${A}/corrections/${id}/reject`, { method: 'PATCH', body: { motif } }),
  pendingOvertime: () => request(`${A}/pointages/heures-sup/en-attente`),
  approveOvertime: (id) => request(`${A}/pointages/${id}/valider-heures-sup`, { method: 'PATCH' }),
  rejectOvertime: (id, motif) => request(`${A}/pointages/${id}/refuser-heures-sup`, { method: 'PATCH', body: { motif } }),
  presence: (params) => request(`${A}/presence` + qs(params)),
  pointagesOf: (id) => request(`${A}/pointages/employe/${id}`),
  holidays: () => request(`${A}/jours-feries`),
  addHoliday: (body) => request(`${A}/jours-feries`, { method: 'POST', body }),
};
// ---------- document-service ----------
export const documentsApi = {
  list: (employeId) => request('/api/documents' + qs({ employeId })),
  upload: (fichier, typeDocument, employeId) => {
    const form = new FormData();
    form.append('fichier', fichier);
    form.append('typeDocument', typeDocument);
    if (employeId) form.append('employeId', employeId);
    return request('/api/documents', { method: 'POST', body: form });
  },
  download: (id) => requestBlob(`/api/documents/${id}`),
  remove: (id) => request(`/api/documents/${id}`, { method: 'DELETE' }),
};
export const ocrApi = {
  cin: (fichier) => {
    const form = new FormData();
    form.append('fichier', fichier);
    return request('/api/ocr/cin', { method: 'POST', body: form });
  },
};