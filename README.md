# Plateforme RH (monorepo)

Employés, pointage, congés, documents (OCR CIN), signature électronique de contrats.

## Structure
| Dossier | Rôle | Port | Base |
|---|---|---|---|
| api-gateway | Routage, validation JWT, CORS | 8080 | – |
| auth-service | Login, utilisateurs, rôles (voir auth-service/README.md) | 8081 | auth_db |
| employee-service | Employés, départements | 8082 | employee_db |
| attendance-service | Pointage, retards | 8083 | attendance_db |
| leave-service | Congés, circuit Employé→Manager→RH | 8084 | leave_db |
| document-service | Documents + OCR CIN | 8085 | document_db |
| contract-service | Contrats PDF, signature RH→Directeur→Employé | 8086 | contract_db |
| frontend | React | 3000 | – |
| infra | Scripts d'infrastructure (init PostgreSQL) | – | – |

## Règles
- Le frontend n'appelle que le gateway (`http://localhost:8080/api/...`).
- Chaque service a sa base ; pas d'accès à la base d'un autre service.
- Les services lisent l'identité dans `X-User-Id` / `X-User-Role` / `X-Employe-Id` (injectés par le gateway) et contrôlent le rôle eux-mêmes. Exception : auth-service valide lui-même le JWT.
- Rôles : ADMINISTRATEUR, RH, MANAGER, EMPLOYE. ADMINISTRATEUR et RH créent des comptes ; seul un ADMINISTRATEUR crée un ADMINISTRATEUR ou change un rôle.
- Un endpoint n'est ajouté que s'il correspond à une exigence du cahier des charges (EF-xx).
- Un service = un dossier = un `Dockerfile`.

## Démarrage
```bash
cp .env.example .env        # puis renseigner JWT_SECRET, POSTGRES_PASSWORD, ADMIN_EMAIL, ADMIN_PASSWORD
docker compose up --build
```
Vérification : `curl http://localhost:8080/actuator/health`

## Git
Commits au format `type(service): message`, ex. `feat(auth-service): login`.
