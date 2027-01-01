// Client HTTP : ajoute le token, renouvelle la session sur 401 (une seule fois, sans appels en parallèle).
// Le token d'accès reste en mémoire ; le refresh token est dans localStorage.
const BASE = import.meta.env.VITE_API_URL ?? ''; // '' = même origine (proxy Vite ou nginx)
const RT_KEY = 'hr.refreshToken';

let accessToken = null;
let refreshPromise = null;
let onAuthLost = () => {};

export const tokens = {
  get access() { return accessToken; },
  get refresh() { return localStorage.getItem(RT_KEY); },
  set(access, refresh) {
    accessToken = access;
    if (refresh) localStorage.setItem(RT_KEY, refresh);
  },
  clear() {
    accessToken = null;
    localStorage.removeItem(RT_KEY);
  },
};

export function setAuthLostHandler(fn) { onAuthLost = fn; }

export class ApiError extends Error {
  constructor(status, code, message) {
    super(message);
    this.status = status;
    this.code = code;
  }
}

const DEFAULT_MESSAGES = {
  400: 'Données invalides',
  401: 'Session expirée ou identifiants invalides',
  403: "Accès refusé : vous n'avez pas les droits nécessaires",
  404: 'Ressource introuvable',
  409: 'Conflit avec l\'état actuel des données',
};

function toError(res, data) {
  const message = (data && typeof data.message === 'string' && data.message.trim())
    || DEFAULT_MESSAGES[res.status]
    || (res.status >= 500 ? 'Erreur du serveur, réessayez plus tard' : 'Erreur inattendue');
  return new ApiError(res.status, data?.code ?? null, message);
}

async function parse(res) {
  const text = await res.text();
  try { return text ? JSON.parse(text) : null; } catch { return null; }
}

async function send(path, { method = 'GET', body, auth = true } = {}) {
  const headers = {};
  const isForm = body instanceof FormData;
  if (body !== undefined && !isForm) headers['Content-Type'] = 'application/json';
  if (auth && accessToken) headers.Authorization = `Bearer ${accessToken}`;
  try {
    return await fetch(BASE + path, {
      method,
      headers,
      body: isForm ? body : body !== undefined ? JSON.stringify(body) : undefined,    });
  } catch {
    throw new ApiError(0, 'RESEAU', 'Serveur injoignable : vérifiez que la plateforme est démarrée');
  }
}

// Le refresh token change à chaque renouvellement : on partage un seul appel entre toutes les requêtes en attente.
export function refreshSession() {
  if (!refreshPromise) {
    refreshPromise = (async () => {
      const refreshToken = tokens.refresh;
      if (!refreshToken) throw new ApiError(401, 'NO_REFRESH', 'Session expirée');
      const res = await send('/api/auth/refresh', { method: 'POST', body: { refreshToken }, auth: false });
      const data = await parse(res);
      if (!res.ok) {
        tokens.clear();
        throw toError(res, data);
      }
      tokens.set(data.accessToken, data.refreshToken);
      return data;
    })().finally(() => { refreshPromise = null; });
  }
  return refreshPromise;
}

export async function request(path, options = {}) {
  let res = await send(path, options);
  if (res.status === 401 && options.auth !== false) {
    try {
      await refreshSession();
    } catch (e) {
      onAuthLost();
      throw e;
    }
    res = await send(path, options);
  }
  const data = await parse(res);
  if (!res.ok) throw toError(res, data);
  return data;
}

// Réponse binaire (image du QR code) : même gestion du token et du renouvellement que request().
// auth: false pour une route publique : aucun en-tête Authorization n'est envoyé (un token périmé ferait refuser la requête).
export async function requestBlob(path, { auth = true } = {}) {
  let res = await send(path, { auth });
  if (res.status === 401 && auth) {
    try {
      await refreshSession();
    } catch (e) {
      onAuthLost();
      throw e;
    }
    res = await send(path, { auth });
  }
  if (!res.ok) throw toError(res, await parse(res));
  return res.blob();
}
