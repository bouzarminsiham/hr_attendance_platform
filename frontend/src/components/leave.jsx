export const TYPES = [
  ['CONGE', 'Congé'], ['MISSION', 'Mission'], ['FORMATION', 'Formation'], ['ABSENCE_COURTE', 'Absence courte'],
];
export const typeLabel = (t) => TYPES.find(([k]) => k === t)?.[1] ?? t;

const STATUTS = {
  EN_ATTENTE_MANAGER: ['En attente du manager', 'warn'],
  EN_ATTENTE_RH: ['En attente du RH', 'warn'],
  VALIDEE: ['Validée', 'ok'],
  REFUSEE: ['Refusée', 'bad'],
  ANNULEE: ['Annulée', 'off'],
};
export const STATUT_OPTIONS = Object.entries(STATUTS).map(([k, [label]]) => [k, label]);

export function LeavePill({ statut }) {
  const [label, kind] = STATUTS[statut] ?? [statut, 'off'];
  return <span className={`pill ${kind}`}>{label}</span>;
}

export const fmtDate = (d) => (d ? new Date(`${d}T00:00:00`).toLocaleDateString('fr-FR') : '');
export const nbJours = (debut, fin) => Math.round((new Date(fin) - new Date(debut)) / 86400000) + 1;
export const periode = (d) => `${fmtDate(d.dateDebut)} → ${fmtDate(d.dateFin)} (${nbJours(d.dateDebut, d.dateFin)} j)`;
