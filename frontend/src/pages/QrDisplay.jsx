import { useEffect, useState } from 'react';
import { attendanceApi } from '../api';

// Écran d'entrée, PUBLIC (route /qr, sans connexion) : à ouvrir en plein écran sur un écran ou une tablette.
// Le backend produit un code à usage unique valable 10 s : on le renouvelle toutes les 8 s.
export default function QrDisplay() {
  const [src, setSrc] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    let alive = true;
    let current = null;
    const load = async () => {
      try {
        const blob = await attendanceApi.qr();
        if (!alive) return;
        const url = URL.createObjectURL(blob);
        if (current) URL.revokeObjectURL(current);
        current = url;
        setSrc(url);
        setError(null);
      } catch (e) {
        if (alive) setError(e.message); // l'image précédente reste affichée, nouvel essai au prochain tour
      }
    };
    load();
    const timer = setInterval(load, 8000);
    return () => {
      alive = false;
      clearInterval(timer);
      if (current) URL.revokeObjectURL(current);
    };
  }, []);

  return (
    <div className="qr-screen">
      <h1>Pointage</h1>
      <p>Scannez ce code avec l'application pour enregistrer votre arrivée, puis votre départ.</p>
      {src && <img src={src} alt="QR code de pointage" width="320" height="320" />}
      {!src && !error && <p className="muted">Chargement…</p>}
      {error && <div className="notice error" role="alert">{error}</div>}
      <p className="muted">Le code se renouvelle toutes les 8 secondes.</p>
    </div>
  );
}
