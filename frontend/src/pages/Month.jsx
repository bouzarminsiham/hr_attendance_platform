import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { attendanceApi, employesApi } from '../api';
import { JOUR, currentMonth, fmtDuree, motifLabel } from '../components/attendance';
import { fullName, useLoad } from '../components/hooks';
import { Field, Loading } from '../components/ui';

const WEEK = ['Lun', 'Mar', 'Mer', 'Jeu', 'Ven', 'Sam', 'Dim'];

function Grid({ jours }) {
  if (jours.length === 0) return null;
  const offset = (new Date(`${jours[0].date}T00:00:00`).getDay() + 6) % 7; // semaine commençant le lundi
  const cells = [...Array(offset).fill(null), ...jours];
  return (
    <div className="cal" role="grid">
      {WEEK.map((d) => <div key={d} className="cal-head">{d}</div>)}
      {cells.map((j, i) => {
        if (!j) return <div key={`v${i}`} />;
        const [label, cls] = JOUR[j.statut] ?? (j.ferie ? JOUR.FERIE : j.weekend ? JOUR.REPOS : ['À venir', 'st-none']);
        return (
          <div key={j.date} className={`cal-cell ${cls}`}
            title={j.libelleFerie || (j.motifAnomalie ? `${label} : ${motifLabel(j.motifAnomalie)}` : label)}>
            <strong>{Number(j.date.slice(8))}</strong>
            <span>{j.libelleFerie || label}</span>
            {j.motifAnomalie && <small>{motifLabel(j.motifAnomalie)}</small>}
            {j.statut && <small>{fmtDuree(j.dureeTravaillee)}</small>}
          </div>
        );
      })}
    </div>
  );
}

export default function Month() {
  const { id } = useParams(); // présent pour le calendrier d'un employé (manager, RH, administrateur)
  const [mois, setMois] = useState(currentMonth());
  const [annee, numero] = mois.split('-').map(Number);

  const emp = useLoad(() => (id ? employesApi.get(id) : Promise.resolve(null)), [id]);
  const cal = useLoad(() => (id ? attendanceApi.calendarOf(id, mois) : attendanceApi.calendar(mois)), [id, mois]);
  const cumul = useLoad(() => (id ? Promise.resolve(null) : attendanceApi.cumul(annee, numero)), [id, mois]);

  const stat = (label, valeur) => <div className="stat"><dt>{label}</dt><dd>{valeur}</dd></div>;
  const c = cumul.data;

  return (
    <>
      <div className="page-head">
        <h1>{id ? `Calendrier de ${emp.data ? fullName(emp.data) : '…'}` : 'Mon mois'}</h1>
        {id && <Link className="btn ghost" to="/equipe">Retour</Link>}
      </div>
      <div className="card filters">
        <Field label="Mois"><input type="month" value={mois} onChange={(e) => e.target.value && setMois(e.target.value)} /></Field>
      </div>

      {c && (
        <dl className="card stats">
          {stat('Temps travaillé', fmtDuree(c.dureeTravailleeTotal))}
          {stat('Heures sup. validées', fmtDuree(c.dureeHeuresSupTotal))}
          {stat('Heures sup. en attente', fmtDuree(c.dureeHeuresSupEnAttenteTotale))}
          {stat('Retards cumulés', fmtDuree(c.dureeManquanteTotal))}
        </dl>
      )}

      <Loading state={cal} />
      {cal.data && (
        <div className="card">
          <Grid jours={cal.data.jours} />
          <ul className="legend">
            {Object.entries(JOUR).map(([k, [label, cls]]) => <li key={k}><span className={`swatch ${cls}`} />{label}</li>)}
          </ul>
          <p className="muted">
            Une journée n'apparaît qu'après sa clôture (00h30 le lendemain). Le total ne compte que les jours clôturés.
          </p>
        </div>
      )}
    </>
  );
}
