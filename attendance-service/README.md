# attendance-service

Pointage, heures supplémentaires, corrections et clôture quotidienne (port 8083, base `attendance_db`).
Remplace `pointage-service` : les profils, créneaux et affectations ne sont plus ici (propriétaire : **employee-service**),
et les demandes d'absence sont dans **leave-service**.

## Principes
- **Profil horaire** lu dans employee-service (`GET /internal/employes/{id}`) : jours travaillés + créneaux. Un jour est *travaillé*, *repos* (hors jours du profil) ou *férié*.
- **Règle de scan** : s'il existe une arrivée sans départ aujourd'hui, le scan est un départ ; sinon c'est une arrivée sur le créneau libre dont le début est le plus proche.
- **Heures supplémentaires** = temps travaillé hors des créneaux du profil (pause comprise). Un jour de repos ou férié, tout le temps travaillé est en heures supplémentaires. Elles sont **toujours** soumises au manager direct (ou à un ADMINISTRATEUR, jamais pour soi-même). Majorations appliquées à la validation : ×1,25 (jour normal), ×1,50 (repos), ×2,00 (férié).
- **Absences** : copie locale (`absences_validees`) alimentée par leave-service. Le calcul de clôture ne dépend jamais de la disponibilité de leave-service.
- **Corrections** : l'employé demande, son manager direct décide. Aucune correction après le dernier jour du mois : les demandes encore en attente passent en `EXPIREE`.
- **Fuseau horaire** : `APP_TIMEZONE` (défaut `Africa/Casablanca`). Les conteneurs sont en UTC, l'heure locale est donc fixée par l'application.

## Endpoints (via le gateway, `/api/attendance/...`)
| Méthode | Chemin | Accès |
|---|---|---|
| POST | /pointages/arrivee, /pointages/depart | tout compte lié à un employé |
| POST | /pointages/scanner `{jeton}` | idem |
| GET | /pointages/qr-code/genere (PNG, jeton à usage unique valable 10 s) | **public** (écran d'entrée, sans compte) |
| GET | /pointages/moi (pointages du jour) | tout compte lié à un employé |
| GET | /pointages/employe/{employeId}, /pointages/{id} | RH, ADMINISTRATEUR ; manager direct ; l'employé lui-même |
| GET | /pointages, /pointages/retards | RH, ADMINISTRATEUR |
| GET | /presence?du=&au=&statut=&employeId=&page=&size= (journées clôturées, paginées, plus récentes d'abord ; `statut` répétable) | RH, ADMINISTRATEUR |
| DELETE | /pointages/{id} | ADMINISTRATEUR |
| GET | /pointages/heures-sup/en-attente | MANAGER (son équipe directe), ADMINISTRATEUR (toutes) |
| PATCH | /pointages/{id}/valider-heures-sup | manager direct, ADMINISTRATEUR |
| PATCH | /pointages/{id}/refuser-heures-sup `{motif}` | idem (motif obligatoire) |
| POST | /corrections `{dateConcernee, creneauId, heureArriveeProposee?, heureDepartProposee?, motif}` | tout compte lié à un employé |
| GET | /corrections/mine | idem |
| GET | /corrections/pending | MANAGER (son équipe directe), ADMINISTRATEUR |
| PATCH | /corrections/{id}/approve, /corrections/{id}/reject `{motif}` | manager direct, ADMINISTRATEUR |
| GET | /cloture/moi?date=, /cloture/cumul?annee=&mois= | tout compte lié à un employé |
| GET | /calendrier/moi?mois=YYYY-MM | idem |
| GET | /calendrier/employe/{employeId}?mois= | RH, ADMINISTRATEUR ; manager direct |
| GET / POST | /jours-feries | tous (lecture) / ADMINISTRATEUR |

## QR code de pointage
- **L'écran d'entrée** appelle `GET /api/attendance/pointages/qr-code/genere` **sans aucun jeton** et rafraîchit l'image toutes les ~10 s (la réponse est en `Cache-Control: no-store`). Exemple : `<img id="qr">` + `setInterval(() => qr.src = '/api/attendance/pointages/qr-code/genere?t=' + Date.now(), 10000)`.
- **L'employé** scanne avec l'application (connecté) puis envoie `POST /api/attendance/pointages/scanner {jeton}` : seul ce scan identifie la personne, il reste donc protégé par le JWT.
- Chaque jeton est à usage unique ; les jetons expirés sont purgés chaque minute.

## Endpoints internes (clé `X-Internal-Key`, non routés par le gateway)
Appelés par leave-service, idempotents :
- `PUT /internal/absences/{demandeId}` `{employeId, dateDebut, dateFin, type, valorisee}` : enregistre la copie locale et recalcule les jours passés concernés ;
- `DELETE /internal/absences/{demandeId}` : annule l'absence et recalcule (204 même si elle est inconnue).

Une erreur (par exemple employee-service indisponible) annule l'opération : leave-service réessaiera.

## Tâches planifiées (heure locale)
- 00h30 : clôture de la veille pour tous les employés actifs (liste via `GET /internal/employes/actifs`).
- 00h05 : les corrections en attente d'un mois verrouillé passent en `EXPIREE`.

## Variables d'environnement
`DB_HOST`, `DB_PORT` (5432), `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `INTERNAL_API_KEY`, `EMPLOYEE_SERVICE_URL` (http://localhost:8082), `APP_TIMEZONE`.

## Différences avec l'ancien pointage-service
- Plus de `Profil`, `Creneau`, `AffectationProfil`, ni de module d'absence.
- `pointages` garde `creneau_id` + une copie des horaires du créneau (pas de clé étrangère entre bases) et `manager_id` (manager direct au moment du pointage).
- Heures supplémentaires et corrections limitées au manager direct (avant : tout manager voyait et validait tout).
- Heures supplémentaires calculées une seule fois (l'ancien code comptait deux fois l'arrivée avant le premier créneau et le départ après le dernier).
- Jours de repos et fériés : statuts `REPOS` / `FERIE` au lieu d'une anomalie ; pas de retard ces jours-là.
- Routes préfixées `/api/attendance`, corrections en `/corrections/pending|approve|reject`.
- Migrations Flyway : `V1` (schéma initial), `V2` (colonne `motif_anomalie` des journées clôturées).

## Pas encore traité
Approbation des heures supplémentaires par jour (et non par créneau), chaîne N+1 / RH de secours, verrouillage des heures supplémentaires en fin de mois, demi-journées d'absence, majoration de nuit, plafonds, notifications.
Le profil utilisé pour recalculer un jour passé est le profil **actuel** de l'employé (employee-service ne garde pas d'historique des affectations).
