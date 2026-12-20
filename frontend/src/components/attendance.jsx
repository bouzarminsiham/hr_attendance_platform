// Les durées renvoyées par le backend sont en ISO-8601 ("PT4H30M") ou en secondes : on affiche "4 h 30".
export function fmtDuree(v) {
  if (v === null || v === undefined || v === '') return '—';
  let sec;
  if (typeof v === 'number') sec = v;
  else if (/^-?\d+(\.\d+)?$/.test(v)) sec = parseFloat(v);
  else {
    const m = /^P(?:(\d+)D)?T?(?:(\d+)H)?(?:(\d+)M)?(?:(\d+(?:\.\d+)?)S)?$/.exec(v);
    if (!m) return String(v);
    sec = (+m[1] || 0) * 86400 + (+m[2] || 0) * 3600 + (+m[3] || 0) * 60 + (+m[4] || 0);
  }
  const minutes = Math.round(sec / 60);
  return `${Math.floor(minutes / 60)} h ${String(minutes % 60).padStart(2, '0')}`;
}

// Cause d'une anomalie
export const MOTIF = {
  AUCUN_POINTAGE: 'Aucun pointage',
  SORTIE_MANQUANTE: 'Sortie manquante',
  CRENEAU_MANQUANT: 'Créneau manquant (journée à moitié pointée)',
  RETARD_EXCESSIF: 'Retard excessif',
  DEPART_ANTICIPE: 'Départ anticipé',
};
export const motifLabel = (m) => MOTIF[m] ?? m;

// Statut d'un jour clôturé : libellé + classe de couleur du calendrier
export const JOUR = {
  PRESENT: ['Présent', 'st-present'],
  RETARD: ['Retard', 'st-retard'],
  ANOMALIE: ['Anomalie', 'st-anomalie'],
  IRREGULIER: ['Pointage incomplet', 'st-anomalie'],
  ABSENCE_VALORISEE: ['Absence (comptée)', 'st-absence'],
  ABSENCE_NON_VALORISEE: ['Absence', 'st-neutre'],
  REPOS: ['Repos', 'st-repos'],
  FERIE: ['Férié', 'st-ferie'],
};

const POINTAGE = {
  PRESENT: ['Présent', 'ok'], RETARD: ['Retard', 'warn'], ANOMALIE: ['Anomalie', 'bad'], ABSENT: ['Absent', 'off'],
};
export function PointagePill({ status }) {
  const [label, kind] = POINTAGE[status] ?? [status, 'off'];
  return <span className={`pill ${kind}`}>{label}</span>;
}

const HEURES_SUP = {
  NON_APPLICABLE: ['—', null], EN_ATTENTE: ['En attente du manager', 'warn'], VALIDEE: ['Validées', 'ok'], REFUSEE: ['Refusées', 'bad'],
};
export function HeuresSupPill({ statut }) {
  const [label, kind] = HEURES_SUP[statut] ?? [statut, 'off'];
  return kind ? <span className={`pill ${kind}`}>{label}</span> : <span className="muted">{label}</span>;
}

const CORRECTION = {
  EN_ATTENTE: ['En attente du manager', 'warn'], VALIDEE: ['Validée', 'ok'], REFUSEE: ['Refusée', 'bad'], EXPIREE: ['Expirée', 'off'],
};
export function CorrectionPill({ statut }) {
  const [label, kind] = CORRECTION[statut] ?? [statut, 'off'];
  return <span className={`pill ${kind}`}>{label}</span>;
}

export const currentMonth = () => {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
};
export const today = () => {
  const d = new Date();
  return `${currentMonth()}-${String(d.getDate()).padStart(2, '0')}`;
};

export const yesterday = () => {
  const d = new Date();
  d.setDate(d.getDate() - 1);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
};
