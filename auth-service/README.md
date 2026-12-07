# auth-service

Authentification et gestion des comptes (port 8081, base `auth_db`).

## Endpoints
| Méthode | Chemin | Accès |
|---|---|---|
| POST | /api/auth/login | public |
| POST | /api/auth/refresh | public (refresh token dans le body, avec rotation) |
| POST | /api/auth/logout | public (refresh token dans le body) |
| POST | /api/auth/changer-mot-de-passe | utilisateur connecté |
| GET | /api/users/me | utilisateur connecté |
| GET | /api/users | ADMINISTRATEUR, RH |
| POST | /api/users | ADMINISTRATEUR, RH (un RH ne peut pas créer un ADMINISTRATEUR) |
| PATCH | /api/users/{id}/role | ADMINISTRATEUR |
| PATCH | /api/users/{id}/status | ADMINISTRATEUR, RH (un RH ne peut pas toucher un ADMINISTRATEUR) |
| PATCH | /api/users/by-employe/{employeId}/status | ADMINISTRATEUR, RH (appelé par employee-service) |

`status` attend `{"actif": true|false}`.

## Contrat JWT (lu par api-gateway)
HS256, clé = `JWT_SECRET` en texte brut (32 caractères minimum).
Access token : `sub` = email, `userId`, `role` (ADMINISTRATEUR | RH | MANAGER | EMPLOYE), `employeId` (si lié).
Refresh token : claim `type=refresh` (refusé par le gateway comme access token).

## Variables d'environnement
`DB_HOST`, `DB_PORT` (5432), `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`.
Le compte ADMINISTRATEUR initial est créé au démarrage si `ADMIN_EMAIL` et `ADMIN_PASSWORD` sont renseignés.

## Appel depuis employee-service
`POST /api/users` et `PATCH /api/users/by-employe/...` valident le JWT dans ce service : employee-service doit
retransmettre l'en-tête `Authorization: Bearer ...` de la requête d'origine.
