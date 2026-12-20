# leave-service

Demandes d'absence et circuit de validation (port 8084, base `leave_db`).

## Circuit
Employé → **manager direct** → **RH**. Sans manager, la demande va directement au RH. Nul ne décide de sa propre demande. L'ADMINISTRATEUR peut agir à chaque étape.
Statuts : `EN_ATTENTE_MANAGER` → `EN_ATTENTE_RH` → `VALIDEE`, ou `REFUSEE` (motif obligatoire), ou `ANNULEE`.
Types : `CONGE`, `MISSION`, `FORMATION` (valorisés : comptent comme temps travaillé) et `ABSENCE_COURTE` (non valorisée).

## Endpoints (via le gateway, `/api/leaves`)
| Méthode | Chemin | Accès |
|---|---|---|
| POST | /api/leaves `{type, dateDebut, dateFin, motif}` | tout compte lié à un employé |
| GET | /api/leaves/mine | tout compte lié à un employé |
| GET | /api/leaves/pending-manager | MANAGER (son équipe directe), ADMINISTRATEUR (toutes) |
| GET | /api/leaves?statut=&employeId=&page=&size= | RH, ADMINISTRATEUR (ex. `?statut=EN_ATTENTE_RH`) |
| PATCH | /api/leaves/{id}/approve-manager | MANAGER direct, ADMINISTRATEUR |
| PATCH | /api/leaves/{id}/approve-rh | RH, ADMINISTRATEUR |
| PATCH | /api/leaves/{id}/reject `{motif}` | manager direct (étape manager), RH / ADMINISTRATEUR (étape RH) |
| PATCH | /api/leaves/{id}/cancel `{motif?}` | le demandeur tant que la demande est en attente ; RH / ADMINISTRATEUR même si elle est validée |

## Règles
- Une période déjà couverte par une demande en attente ou validée ne peut pas être redemandée.
- Le manager est mémorisé à la création de la demande (lu dans employee-service, `GET /internal/employes/{id}`) : un manager ne voit que les demandes de son équipe directe.
- Une demande validée annulée par le RH est annulée côté pointage.

## Lien avec attendance-service (à implémenter côté attendance-service)
Après une validation RH, leave-service appelle (clé `X-Internal-Key`, idempotent) :
- `PUT /internal/absences/{demandeId}` avec `{employeId, dateDebut, dateFin, type, valorisee}` → attendance-service enregistre une copie locale et recalcule la période ;
- `DELETE /internal/absences/{demandeId}` pour une annulation (204 même si l'absence est inconnue).

L'appel part juste après la validation, en arrière-plan. Si attendance-service est indisponible, la demande garde `pointageAJour = false`, et une tâche planifiée (toutes les 60 s, 50 essais maximum) réessaie. Les échecs sont visibles dans les logs et dans les colonnes `tentatives_sync` / `derniere_erreur_sync`.

## Variables d'environnement
`DB_HOST`, `DB_PORT` (5432), `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `INTERNAL_API_KEY`, `EMPLOYEE_SERVICE_URL` (http://localhost:8082), `ATTENDANCE_SERVICE_URL` (http://localhost:8083).

## Hors périmètre pour l'instant
Soldes de congés, demi-journées, jours fériés exclus du décompte, notifications. Les réponses ne contiennent pas le nom de l'employé : le front le déduit de la liste des employés.
