# api-gateway

Point d'entrée unique de la plateforme RH (Spring Cloud Gateway).

## Responsabilités (et rien d'autre)
- Routage `/api/**` vers les microservices
- Validation du JWT (signature + expiration)
- Injection de `X-User-Id` / `X-User-Role` vers les services (les en-têtes du client sont supprimés)
- CORS

Aucune logique métier, aucune base de données.

## Routes
| Chemin | Service | Port |
|---|---|---|
| /api/auth/**, /api/users/** | auth-service | 8081 |
| /api/employees/**, /api/departments/** | employee-service | 8082 |
| /api/attendance/** | attendance-service | 8083 |
| /api/leaves/** | leave-service | 8084 |
| /api/documents/**, /api/ocr/** | document-service | 8085 |
| /api/contracts/** | contract-service | 8086 |

Chemins publics : `/api/auth/login`, `/actuator/health`.

## Lancer seul
```bash
export JWT_SECRET=$(openssl rand -base64 32)
mvn spring-boot:run
```

## Contrat JWT attendu (émis par auth-service)
HS256, `sub` = id utilisateur, claim `role` = ADMIN | RH | MANAGER | EMPLOYE.
