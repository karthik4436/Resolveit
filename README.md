# ResolveIT 2.0
Existing React design and Spring Boot application extended with technician and admin workflows, assignment, manual escalation, AI API integration and Flyway.

## Run on Windows / Docker Desktop
Install Docker Desktop and Git. Open a terminal in this folder. Copy `.env.example` to `.env` (PowerShell: `Copy-Item .env.example .env`). Replace every placeholder with unique secrets; JWT secret must be at least 32 bytes. Set an admin email and strong password. Optional: set OPENAI_API_KEY for live AI; without it the assistant reports it is not configured.

```
docker compose up --build -d
docker compose logs -f backend
```
Open http://localhost:8080. Register employee and technician candidate accounts. Sign in as admin, promote the candidate, assign a ticket. Sign in as technician again, move assigned ticket to IN_PROGRESS then RESOLVED or ESCALATED. Employee can close a resolved ticket. Admin can reassign escalated tickets. Users can edit/delete only open tickets. Admin can escalate an open ticket. Escalation sets priority CRITICAL.

## Database
Fresh MySQL database: Flyway applies V1 and V2. For existing Hibernate-created databases, back up and verify schema against V1, then explicitly baseline at version 1 using Flyway before applying V2. Do not baseline an unknown schema or delete existing data. Hibernate validates schema.

## Tests
With Java 21, Maven and Docker running: `cd backend; mvn test`. H2 tests run without Docker; MySQL Testcontainers tests require Docker and skip otherwise. Frontend: `cd frontend; npm ci; npm run build`. CI runs both jobs. Tests and builds were not executed in the generation environment (Maven and Docker unavailable).

## GitHub
Create an empty repository on GitHub, then in the project root:
```
git init
git add .
git commit -m "ResolveIT 2.0"
git branch -M main
git remote add origin https://github.com/YOUR_USERNAME/resolveit.git
git push -u origin main
```
Never commit `.env` or credentials.

## Deployment
On a Linux VM with Docker and Compose, clone the repository, create `.env` with production secrets, run `docker compose up --build -d`. Configure a TLS reverse proxy on the host forwarding your domain to 127.0.0.1:8080; set CORS_ALLOWED_ORIGINS to your HTTPS origin. Keep MySQL and backend private, back up dbdata, and rotate secrets. This is a deployment configuration, not a live deployed service.

## Security and limitations
JWT access token is held in browser memory only, expires after 15 minutes by default; reload or expiry requires login. No refresh cookie implemented. Existing JWTs remain valid until expiry. Authorization is enforced by backend. AI sends the question to the configured external provider; do not submit confidential data or credentials. No persistent knowledge-base retrieval, automatic SLA scheduler, exhaustive authorization matrix, or production security audit yet. Manual escalation is implemented. Existing UI styling retained. Review and run tests before production.
