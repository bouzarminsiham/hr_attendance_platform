# employee-service

Employés, départements, postes, créneaux et profils horaires (port 8082, base `employee_db`).

## Rôles
| Rôle | Droits |
|---|---|
| ADMINISTRATEUR | tous les droits ; **seul** à gérer départements, postes, créneaux et profils |
| RH | gère les employés ; consulte départements, postes, créneaux et profils |
| MANAGER | son équipe uniquement, vue réduite (sans CIN ni date de naissance) |
| EMPLOYE | sa propre fiche |

## Endpoints (via le gateway)
| Méthode | Chemin | Accès |
|---|---|---|
| GET | /api/departements?actif= | tout utilisateur connecté |
| POST / PATCH /{id} / PATCH /{id}/status / DELETE /{id} | /api/departements | ADMINISTRATEUR |
| GET | /api/postes | tout utilisateur connecté |
| POST / PATCH /{id} / DELETE /{id} | /api/postes | ADMINISTRATEUR |
| GET | /api/creneaux | ADMINISTRATEUR, RH |
| POST / DELETE /{id} | /api/creneaux | ADMINISTRATEUR |
| GET | /api/profils | ADMINISTRATEUR, RH |
| POST / PATCH /{id} / DELETE /{id} | /api/profils | ADMINISTRATEUR |
| POST | /api/employes | ADMINISTRATEUR, RH (crée la fiche **et** le compte) |
| GET | /api/employes?departementId=&posteId=&managerId=&actif=&q=&page=&size= | ADMINISTRATEUR, RH (tous) ; MANAGER (son équipe) |
| GET | /api/employes/me | tout utilisateur connecté ayant une fiche |
| GET | /api/employes/me/profil | idem : son profil horaire (jours travaillés + créneaux), pour les corrections de pointage |
| GET | /api/employes/{id} | ADMIN/RH : toute fiche ; MANAGER : son équipe ; EMPLOYE : la sienne |
| PATCH | /api/employes/{id} | ADMINISTRATEUR, RH |
| PATCH | /api/employes/{id}/assignment | ADMINISTRATEUR, RH (département, poste, profil, manager) |
| PATCH | /api/employes/{id}/status | ADMINISTRATEUR, RH |

`status` attend `{"actif": true|false}`. Interne (non routé par le gateway, clé `X-Internal-Key`) :
`GET /internal/employes/{id}` → `{idEmploye, actif, managerId, departementId, profil{jours, creneaux}}`.

## Règles de gestion
- Un **créneau** est une plage horaire (08:00–12:00) partagée ; un **profil** combine des créneaux (qui ne se chevauchent pas) et des jours travaillés ; chaque employé a un profil.
- Suppression d'un département, poste, créneau ou profil refusée (409) s'il est utilisé. Un département ne se désactive que sans employé actif.
- Un employé n'est jamais supprimé : il est **désactivé** (fiche et compte). Un RH ne peut pas se désactiver lui-même ; un manager ayant des subordonnés actifs ne peut pas être désactivé.
- Matricule et CIN uniques ; matricule non modifiable.
- Pas de cycle dans la hiérarchie des managers.
- Création : le rôle ADMINISTRATEUR est refusé (ces comptes se créent dans auth-service, sans fiche).
- **Un seul propriétaire du cycle de vie d'un compte employé : ce service.**

## Contrat avec auth-service (implémenté)
Appels protégés par l'en-tête `X-Internal-Key` = `INTERNAL_API_KEY` (aucun JWT relayé) :

| Appel | Corps | Réponse |
|---|---|---|
| `POST /internal/users` | `{"email","roleUser","employeId"}` | 201 ; **409** si l'email ou l'employeId existe |
| `PATCH /internal/users/by-employe/{employeId}/status` | `{"actif": true\|false}` | 204 ; 404 si aucun compte |

auth-service génère le mot de passe temporaire et l'envoie par email. Le JWT doit être signé en **HS256**.

## Variables d'environnement
`DB_HOST`, `DB_PORT` (5432), `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `INTERNAL_API_KEY`, `AUTH_SERVICE_URL` (http://localhost:8081).

## Démarrage de la plateforme (ordre de configuration)
1. L'administrateur initial est créé par auth-service.
2. L'ADMINISTRATEUR crée départements, postes, créneaux, puis un profil.
3. Il crée le premier employé de rôle RH ; le RH prend ensuite le relais.
