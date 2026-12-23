# Attendance App

Employees check in and out, apply for leave and ask for corrections. Admins see who is in, decide requests and download reports.

**Stack:** Spring Boot 3 (Java 21), React 19 + Vite, Keycloak, MySQL, MongoDB, Redis, RabbitMQ

## Run it locally

You need Docker Desktop (at least 4 GB of memory) and Node.js 20.19+ or 22.12+.

**1. Backend and its services, in Docker**

```bash
docker compose up -d --build      # the first run takes a few minutes
docker compose ps                 # wait until every service is "healthy"
```

**2. Frontend, in a second terminal**

```bash
cd frontend
npm install                       # first time only
npm run dev
```

**3. Open http://localhost:5173**

| What | URL | Login |
|---|---|---|
| App | http://localhost:5173 | `user@example.com` / `User@123`, `admin@example.com` / `Admin@123` |
| Backend API | http://localhost:8081/api/health | |
| Keycloak admin console | http://localhost:8080 | `admin` / `admin` |
| RabbitMQ management | http://localhost:15673 | `attendance` / `attendance` |
| MySQL / MongoDB / Redis | localhost:3307 / 27018 / 6380 | `attendance` / `attendance` (MySQL) |

These logins are for local use only. The Keycloak realm, roles and demo users are imported on the first start.

## Project structure

```
backend/              Spring Boot API, with its Dockerfile
  src/main/java/com/ampliedtech/attendance/
    controller/       REST endpoints
    service/          Business logic (implementations in impl/)
    repository/       MySQL (jpa/) and MongoDB (mongo/) access
    entity/ document/ Stored data: MySQL tables and MongoDB documents
    dto/              API requests and responses
    config/ security/ Spring setup, login and roles
    messaging/        RabbitMQ events
frontend/             React app
  src/
    pages/            One file per screen, grouped into admin/ and employee/
    components/       Shared UI parts
    hooks/ utils/     Data loading and helpers
    auth/ api/        Keycloak login and the API client
infra/keycloak/       Realm import and login page theme
deploy/               Kubernetes: manifests, Helm chart, Argo CD and scripts
docs/                 Guides and troubleshooting
docker-compose.yml    Backend and its services for local use
```

## Everyday commands

```bash
docker compose logs -f backend          # follow backend logs
docker compose up -d --build backend    # rebuild after backend changes
docker compose down                     # stop; data is kept
docker compose down -v                  # stop and delete all data

cd backend && ./mvnw test               # backend tests
cd frontend && npm run lint             # frontend checks
```

## Settings

Environment variables for the backend:

| Variable | Default | Meaning |
|---|---|---|
| `APP_TIME_ZONE` | `Asia/Kolkata` | Office time zone; decides which date a check-in belongs to |
| `APP_WORKING_DAYS` | `MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY` | Days on which a missing check-in counts as absent |
| `APP_LEAVE_CASUAL_DAYS` | `12` | Casual leave per employee per calendar year, in working days |
| `APP_LEAVE_SICK_DAYS` | `12` | Sick leave per employee per calendar year, in working days |

## More

- [Run without Docker](docs/setup-without-docker.md)
- [Keycloak setup](docs/keycloak-setup.md)
- [Deploy to Kubernetes](docs/kubernetes.md)
