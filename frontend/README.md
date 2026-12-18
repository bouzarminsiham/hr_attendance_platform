# frontend

Interface React (Vite) de la plateforme RH, branchée sur **auth-service** et **employee-service** via l'api-gateway. CSS simple, sans bibliothèque de composants.

## Lancer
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
- Pas encore d'écrans pour le pointage, les congés, les documents et les contrats (services non créés).
- Pas de « mot de passe oublié » (aucun endpoint).
