import { useEffect, useState } from 'react';
import { employesApi } from '../api';

// Charge des données ; reload() les recharge. deps : valeurs qui relancent le chargement.
export function useLoad(fn, deps = []) {
  const [state, setState] = useState({ data: null, error: null, loading: true });
  const [tick, setTick] = useState(0);

  useEffect(() => {
    let alive = true;
    setState((s) => ({ ...s, loading: true, error: null }));
    fn()
      .then((data) => alive && setState({ data, error: null, loading: false }))
      .catch((error) => alive && setState({ data: null, error, loading: false }));
    return () => { alive = false; };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...deps, tick]);

  return { ...state, reload: () => setTick((t) => t + 1) };
}

// Exécute une action et mémorise le message à afficher (succès ou erreur renvoyée par l'API)
export function useNotice() {
  const [notice, setNotice] = useState(null);
  const guard = async (fn, okText) => {
    try {
      const result = await fn();
      setNotice(okText ? { kind: 'ok', text: okText } : null);
      return { ok: true, result };
    } catch (e) {
      setNotice({ kind: 'error', text: e.message });
      return { ok: false };
    }
  };
  return [notice, guard, setNotice];
}

export const pageInfo = (p) => ({
  rows: p?.content ?? [],
  totalPages: p?.totalPages ?? p?.page?.totalPages ?? 1,
  total: p?.totalElements ?? p?.page?.totalElements ?? 0,
});

export const DAYS = [
  ['MONDAY', 'Lundi'], ['TUESDAY', 'Mardi'], ['WEDNESDAY', 'Mercredi'], ['THURSDAY', 'Jeudi'],
  ['FRIDAY', 'Vendredi'], ['SATURDAY', 'Samedi'], ['SUNDAY', 'Dimanche'],
];
export const dayLabel = (d) => DAYS.find(([k]) => k === d)?.[1] ?? d;
export const hhmm = (t) => (t ? String(t).slice(0, 5) : '');
export const fullName = (e) => (e ? `${e.firstName ?? ''} ${e.lastName ?? ''}`.trim() : '');

// Les réponses des services ne contiennent que des identifiants : on retrouve les noms avec la liste des employés
// (ADMINISTRATEUR et RH : tous ; MANAGER : son équipe).
export function useEmployeeNames() {
  const [names, setNames] = useState({});
  useEffect(() => {
    employesApi.list({ size: 200 })
      .then((p) => setNames(Object.fromEntries(pageInfo(p).rows.map((e) => [e.idEmploye, fullName(e)]))))
      .catch(() => {});
  }, []);
  return (id) => names[id] ?? `Employé n° ${id}`;
}
