# frontend

Interface React (Vite) de la plateforme RH, branchée sur **auth-service**, **employee-service**, **attendance-service** et **leave-service** via l'api-gateway. CSS simple, sans bibliothèque de composants.

## Lancer
Avec toute la plateforme : `docker compose up --build` à la racine du monorepo, puis http://localhost:3000. En développement :
```bash
npm install
npm run dev          # http://localhost:5173
```
Les appels `/api/...` sont redirigés vers le gateway (`http://localhost:8080`, modifiable avec `VITE_PROXY_TARGET`). Il n'y a donc pas de CORS à configurer. Le backend doit tourner : `docker compose up` à la racine du monorepo.

En production (Docker), nginx sert l'application et redirige `/api/` vers `api-gateway:8080` (voir `nginx.conf`).

## Écrans par rôle
| Écran | Route | Rôles | API |
|---|---|---|---|
| Connexion | /login | tous | POST /api/auth/login |
| Changement de mot de passe (forcé à la 1re connexion) | /changer-mot-de-passe | tous | POST /api/auth/changer-mot-de-passe |
| Employés (liste, recherche, activation) | /employes | ADMINISTRATEUR, RH | GET /api/employes, PATCH /{id}/status |
| Nouvel employé | /employes/nouveau | ADMINISTRATEUR, RH | POST /api/employes |
| Fiche employé (infos, affectation) | /employes/:id | ADMINISTRATEUR, RH | GET/PATCH /api/employes/{id}, /assignment |
| Mon équipe (vue réduite) | /equipe | MANAGER | GET /api/employes |
| Mon profil | /profil | tout compte lié à un employé | GET /api/employes/me |
| Mes congés (demande, suivi, annulation) | /conges | tout compte lié à un employé | POST/GET /api/leaves, /mine, PATCH /{id}/cancel |
| Congés à valider (équipe) | /conges/a-valider | MANAGER, ADMINISTRATEUR | GET /api/leaves/pending-manager, PATCH approve-manager, reject |
| Gestion des congés (toutes les demandes) | /conges/gestion | RH, ADMINISTRATEUR | GET /api/leaves?statut=, PATCH approve-rh, reject, cancel |
| Configuration (départements, postes, créneaux, profils) | /configuration | ADMINISTRATEUR | CRUD /api/departements, /postes, /creneaux, /profils |
| Comptes (administrateurs, rôles) | /comptes | ADMINISTRATEUR | /api/users |

Le menu et les routes dépendent du rôle lu dans le token ; les droits réels restent contrôlés par le serveur.

## Session
- Token d'accès en mémoire, refresh token dans `localStorage`.
- Sur un 401, le client appelle une seule fois `/api/auth/refresh` (appels partagés, car le refresh token change à chaque renouvellement) puis rejoue la requête ; en cas d'échec, retour à la connexion.
- `doitChangerMotDePasse = true` : toute l'application est bloquée sur l'écran de changement de mot de passe.

## Structure
`src/api` (client HTTP et appels par service) · `src/auth` (session) · `src/components` (layout, composants communs, hooks) · `src/pages` (un fichier par écran).

## Limites connues
- L'email d'un employé n'est pas affiché dans la liste : il est dans auth-service, pas dans employee-service.
- Pas encore d'écrans pour les documents et contrats.
- Les congés affichent les noms des employés en croisant avec `GET /api/employes` (le manager n'obtient que son équipe) ; sinon « Employé n° X ».
- Pas de « mot de passe oublié » (aucun endpoint).

## Écrans de pointage (attendance-service)
| Écran | Route | Rôles | API |
|---|---|---|---|
| Pointage (scan caméra du QR, saisie du code, arrivée / départ sans QR) | /pointage | compte lié à un employé | POST /api/attendance/pointages/scanner, arrivee, depart, GET /moi |
| Mon mois (calendrier coloré + cumul) | /mon-mois | idem | GET /calendrier/moi, /cloture/cumul |
| Mes corrections | /corrections | idem | POST/GET /corrections, GET /api/employes/me/profil |
| Présence (journées clôturées, retards et anomalies avec motif, détail des pointages) | /presence | RH, ADMINISTRATEUR | GET /api/attendance/presence, /pointages/employe/{id} |
| Pointage à valider (heures sup., corrections) | /a-valider | MANAGER, ADMINISTRATEUR | GET /heures-sup/en-attente, /corrections/pending, PATCH valider / refuser |
| Calendrier d'un employé | /employes/:id/mois | MANAGER (équipe), RH, ADMINISTRATEUR | GET /calendrier/employe/{id} |
| QR code à afficher (**public**, plein écran, sans connexion) | /qr | aucun | GET /pointages/qr-code/genere (renouvelé toutes les 8 s) |
| Jours fériés | /jours-feries | ADMINISTRATEUR | GET/POST /jours-feries |

L'écran `/qr` s'ouvre sans compte : il appelle une route publique du backend, sans envoyer de token. Les utilisateurs RH/ADMIN le retrouvent dans le menu (nouvel onglet). Le scan, lui, exige un employé connecté.
Le scan par caméra utilise la bibliothèque `jsqr` ; il demande `localhost` ou HTTPS. Sans caméra, saisir le code du QR à la main.
Endpoints backend ajoutés pour ces écrans : `GET /api/employes/me/profil` (employee-service) et `GET /api/attendance/presence` (attendance-service). Statuts de journée affichés : présent, retard, anomalie, pointage incomplet (arrivée sans départ), absence, repos, férié.
