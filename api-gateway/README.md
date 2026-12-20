# api-gateway

Point d'entrée unique de la plateforme RH (Spring Cloud Gateway).

## Responsabilités (et rien d'autre)
- Routage `/api/**` vers les microservices
- Validation du JWT (signature + expiration)
- Injection de `X-User-Id`, `X-User-Role` et `X-Employe-Id` vers les services (les en-têtes du client sont supprimés)
- Rejet des refresh tokens utilisés comme access tokens
- CORS

Aucune logique métier, aucune base de données.

## Routes
| Chemin | Service | Port |
|---|---|---|
| /api/auth/**, /api/users/** | auth-service | 8081 |
| /api/employes/**, /api/departements/**, /api/postes/**, /api/profils/**, /api/creneaux/** | employee-service | 8082 |
| /api/attendance/** | attendance-service | 8083 |
| /api/leaves/** | leave-service | 8084 |
| /api/documents/**, /api/ocr/** | document-service | 8085 |
| /api/contracts/** | contract-service | 8086 |

`/internal/**` n'est routé vers aucun service : les appels entre services restent dans le réseau Docker.

Chemins publics : `/api/auth/login`, `/api/auth/refresh`, `/api/auth/logout`, `/actuator/health`, `/api/attendance/pointages/qr-code/genere` (QR code de l'écran d'entrée).

## Lancer seul
```bash
export JWT_SECRET=$(openssl rand -hex 32)   # texte brut, identique à auth-service
mvn spring-boot:run
```

## Contrat JWT attendu (émis par auth-service)
HS256, clé en texte brut. Claims : `userId`, `role` (ADMINISTRATEUR | RH | MANAGER | EMPLOYE), `employeId` (optionnel).
Voir `auth-service/README.md`.
