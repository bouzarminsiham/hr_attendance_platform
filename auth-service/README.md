# auth-service

Authentification et comptes (port 8081, base `auth_db`).

## Deux types de comptes, un seul propriétaire chacun
- **Compte employé** (lié à un `employeId`) : créé, activé et désactivé **uniquement par employee-service** via les endpoints internes. Le mot de passe temporaire est généré ici et envoyé par email.
- **Compte ADMINISTRATEUR** (sans employé) : géré ici par un ADMINISTRATEUR. Le premier est créé au démarrage (`ADMIN_EMAIL` / `ADMIN_PASSWORD`).

## Endpoints publics (via le gateway)
| Méthode | Chemin | Accès |
|---|---|---|
| POST | /api/auth/login | public |
| POST | /api/auth/refresh | public (refresh token dans le body, avec rotation) |
| POST | /api/auth/logout | public (refresh token dans le body) |
| POST | /api/auth/changer-mot-de-passe | utilisateur connecté |
| GET | /api/users/me | utilisateur connecté |
| GET | /api/users | ADMINISTRATEUR, RH |
| POST | /api/users | ADMINISTRATEUR : crée un compte ADMINISTRATEUR `{email, password}` |
| PATCH | /api/users/{id}/role | ADMINISTRATEUR (comptes employés ; jamais vers ADMINISTRATEUR) |
| PATCH | /api/users/{id}/status | ADMINISTRATEUR (comptes administrateur seulement, pas soi-même) |

## Endpoints internes (employee-service, en-tête `X-Internal-Key`, non routés par le gateway)
| Méthode | Chemin | Corps | Réponse |
|---|---|---|---|
| POST | /internal/users | `{email, roleUser, employeId}` | 201 ; 409 si email ou employeId existe ; 400 si rôle ADMINISTRATEUR |
| PATCH | /internal/users/by-employe/{employeId}/status | `{actif}` | 204 ; 404 si aucun compte |

## Contrat JWT (lu par api-gateway et employee-service)
HS256 imposé, clé = `JWT_SECRET` en texte brut (32 caractères minimum).
Access token : `sub` = email, `userId`, `role` (ADMINISTRATEUR | RH | MANAGER | EMPLOYE), `employeId` (si lié).
Refresh token : claim `type=refresh` (refusé comme access token).

## Variables d'environnement
`DB_HOST`, `DB_PORT` (5432), `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `INTERNAL_API_KEY`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`,
et pour l'email : `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_SMTP_AUTH`, `MAIL_STARTTLS`, `MAIL_FROM`, `MAIL_ENABLED`.

## Email
L'envoi se fait **après validation** de la création du compte, en arrière-plan : un SMTP en panne n'annule pas la création (l'erreur est loguée).
- **Développement (défaut)** : conteneur Mailpit, emails lisibles sur http://localhost:8025.
- **Gmail (démonstration)** : activer la validation en 2 étapes du compte Google, créer un *mot de passe d'application* (16 caractères), puis dans `.env` :
  `MAIL_HOST=smtp.gmail.com`, `MAIL_PORT=587`, `MAIL_SMTP_AUTH=true`, `MAIL_STARTTLS=true`, `MAIL_USERNAME=<adresse gmail>`, `MAIL_PASSWORD=<mot de passe d'application>`, `MAIL_FROM=<adresse gmail>`.
- `MAIL_ENABLED=false` : aucun email ; le mot de passe temporaire est écrit dans les logs (développement uniquement).
