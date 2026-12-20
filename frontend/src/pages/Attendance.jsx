import { useState } from 'react';
import { attendanceApi } from '../api';
import { HeuresSupPill, PointagePill, fmtDuree, motifLabel } from '../components/attendance';
import QrScanner from '../components/QrScanner';
import { hhmm, useLoad, useNotice } from '../components/hooks';
import { Field, Loading, Notice } from '../components/ui';

export default function Attendance() {
  const list = useLoad(() => attendanceApi.today());
  const [notice, guard, setNotice] = useNotice();
  const [scanning, setScanning] = useState(false);
  const [code, setCode] = useState('');

  const rows = list.data ?? [];
  const ouvert = rows.some((p) => p.heureArrivee && !p.heureDepart); // arrivée sans départ : le prochain pointage est un départ

  const run = async (fn, text) => {
    const { ok } = await guard(fn, text);
    if (ok) list.reload();
    return ok;
  };

  const onScan = async (jeton) => {
    setScanning(false);
    await run(() => attendanceApi.scan(jeton), ouvert ? 'Départ enregistré' : 'Arrivée enregistrée');
  };

  const submitCode = async (e) => {
    e.preventDefault();
    const ok = await run(() => attendanceApi.scan(code.trim()), ouvert ? 'Départ enregistré' : 'Arrivée enregistrée');
    if (ok) setCode('');
  };

  return (
    <>
      <div className="page-head"><h1>Pointage</h1></div>
      <Notice notice={notice} />

      <div className="card">
        <h2>{ouvert ? 'Vous êtes en cours de présence' : 'Pointer'}</h2>
        <p className="muted">
          Scannez le QR code affiché à l'entrée : le premier scan enregistre votre arrivée, le suivant votre départ.
        </p>
        {scanning ? (
          <>
            <QrScanner onResult={onScan} onError={(text) => { setScanning(false); setNotice({ kind: 'error', text }); }} />
            <button className="btn ghost" onClick={() => setScanning(false)}>Arrêter la caméra</button>
          </>
        ) : (
          <button className="btn" onClick={() => setScanning(true)}>Scanner le QR code</button>
        )}
        <form className="inline-form" onSubmit={submitCode}>
          <Field label="Ou saisir le code du QR à la main">
            <input value={code} onChange={(e) => setCode(e.target.value)} required />
          </Field>
          <button className="btn ghost">Valider le code</button>
        </form>
        <div className="actions left">
          <button className="btn ghost" disabled={ouvert} onClick={() => run(() => attendanceApi.arrive(), 'Arrivée enregistrée')}>
            Arrivée sans QR
          </button>
          <button className="btn ghost" disabled={!ouvert} onClick={() => run(() => attendanceApi.leave(), 'Départ enregistré')}>
            Départ sans QR
          </button>
        </div>
        <p className="muted">Les boutons sans QR contournent la preuve de présence sur site : à réserver aux tests.</p>
      </div>

      <Loading state={list} />
      {list.data && (
        <div className="card">
          <h2>Mes pointages du jour</h2>
          <table>
            <thead><tr><th>Créneau</th><th>Arrivée</th><th>Départ</th><th>Statut</th><th>Travaillé</th><th>Heures sup.</th></tr></thead>
            <tbody>
              {rows.map((p) => (
                <tr key={p.idPointage}>
                  <td>{hhmm(p.creneauDebut)} – {hhmm(p.creneauFin)}</td>
                  <td>{hhmm(p.heureArrivee) || '—'}</td>
                  <td>{hhmm(p.heureDepart) || '—'}</td>
                  <td>
                    <PointagePill status={p.status} />
                    {p.motifAnomalie && <div className="muted">{motifLabel(p.motifAnomalie)}</div>}
                  </td>
                  <td>{fmtDuree(p.dureeTravaillee)}</td>
                  <td>
                    {p.statutHeuresSup !== 'NON_APPLICABLE' && <>{fmtDuree(p.dureeHeuresSup)} </>}
                    <HeuresSupPill statut={p.statutHeuresSup} />
                    {p.motifRefusHeuresSup && <div className="muted">Motif : {p.motifRefusHeuresSup}</div>}
                  </td>
                </tr>
              ))}
              {rows.length === 0 && <tr><td colSpan="6" className="muted">Aucun pointage aujourd'hui.</td></tr>}
            </tbody>
          </table>
          <p className="muted">Les heures hors créneaux (pause comprise) sont des heures supplémentaires, à valider par votre manager.</p>
        </div>
      )}
    </>
  );
}
