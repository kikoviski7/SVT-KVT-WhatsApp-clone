# Projektni zadatak: SVT i KVT — SitApp

Student: SR 56/2023

## Structure

| Folder | Role |
|--------|------|
| `backend/` | Main Spring Boot API (port 8080) |
| `frontend/` | Angular 19 SPA (port 4200) |
| `media-service/` | Voice-message microservice (port 8081, grade 10) |

## Tech stack

- **Backend:** Spring Boot 4.0.7, Java 21, Spring Security + JWT, Spring Data JPA / Hibernate, MySQL
- **Frontend:** Angular 19 (standalone components), TypeScript
- **Realtime:** WebSocket + STOMP/SockJS on `/ws` (polling kept as fallback)
- **Media service:** Spring Boot 4.0.7 voice storage API (port 8081)
- **Database:** MySQL 8 via Hibernate `ddl-auto=update` (no Flyway/Liquibase)

## Prerequisites (when you need them)

Already on this machine: JDK 25 (compiles to Java 21), Maven 3.9, Node 22, npm, Angular CLI 19, MySQL Workbench 8.0 CE.

Still needed before running the backend against a database:

1. **MySQL Server 8** running locally (Workbench alone is only a client — if the server is not installed, install [MySQL Community Server 8](https://dev.mysql.com/downloads/mysql/)).
2. Copy `backend/src/main/resources/application-local.properties.example` to `application-local.properties` and set `spring.datasource.password` to your MySQL `root` password (file is gitignored; loaded via `spring.config.import=optional:...`).
3. Schema `sitapp` is created automatically via `createDatabaseIfNotExist=true` on first backend start (Hibernate `ddl-auto=update` creates/updates tables).
4. MySQL CLI: `C:\Program Files\MySQL\MySQL Server 8.0\bin` is on your User PATH — open a **new** terminal and run `mysql --version`.

You do **not** need MySQL for compiling the backend or for running only the Angular frontend / media-service health endpoint.

## Run (after MySQL is configured)

```bash
# backend
cd backend
./mvnw spring-boot:run

# media-service
cd media-service
./mvnw spring-boot:run

# frontend
cd frontend
npm start
```

Health checks:

- http://localhost:8080/api/health
- http://localhost:8081/api/health
- http://localhost:4200

## Local demo users (seeded on first backend start)

| Username | Password | Role |
|----------|----------|------|
| admin | admin123 | SYSTEM_ADMIN |
| ana | password123 | USER |
| marko | password123 | USER |
| iva | password123 | USER |

Open http://localhost:4200/login and sign in with a seeded user.  
New registrations stay `PENDING` until an admin approves them under **Registrations**.

### Admin registration flow (A1)

1. Register a new user at `/register`.
2. Login as `admin` / `admin123`.
3. Open **Registrations**, approve or reject.
4. Approved users can log in; an email is attempted via SMTP (`localhost:1025`, e.g. MailHog). If SMTP is down, the decision still succeeds and the message is written to backend logs.
