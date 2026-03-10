# ⚡ LifeSync AI — Full Stack Wellness Platform

AI-powered health, productivity, and mood tracking with intelligent scoring engines.

---

## 🏗️ Project Structure

```
lifesync/
├── backend/                          # Spring Boot 3.2 + Java 21
│   ├── src/main/java/com/lifesync/
│   │   ├── LifeSyncApplication.java  # Entry point
│   │   ├── config/
│   │   │   └── Config.java           # OpenAPI + Redis cache config
│   │   ├── controller/
│   │   │   └── Controllers.java      # Auth, User, Health, Productivity, Mood, Task, Analytics
│   │   ├── dto/
│   │   │   └── DTOs.java             # All request/response objects
│   │   ├── exception/
│   │   │   ├── Exceptions.java       # Custom exception classes
│   │   │   └── GlobalExceptionHandler.java
│   │   ├── model/
│   │   │   └── Models.java           # JPA entities + enums
│   │   ├── repository/
│   │   │   └── Repositories.java     # All Spring Data JPA repos
│   │   ├── security/
│   │   │   └── Security.java         # JWT, filter, SecurityConfig
│   │   └── service/
│   │       ├── impl/
│   │       │   ├── AuthService.java
│   │       │   └── Services.java     # User, Health, Productivity, Mood, Task, Analytics
│   │       └── scoring/
│   │           └── ScoringEngines.java  # Health, Productivity, Mood AI engines
│   ├── src/main/resources/
│   │   ├── application.properties
│   │   └── db/migration/
│   │       └── V1__initial_schema.sql
│   ├── src/test/java/com/lifesync/
│   │   ├── scoring/                  # Unit tests (JUnit 5 + Mockito)
│   │   │   ├── HealthScoringEngineTest.java
│   │   │   ├── ProductivityScoringEngineTest.java
│   │   │   └── MoodScoringEngineTest.java
│   │   ├── auth/
│   │   │   └── AuthIntegrationTest.java     # TestContainers
│   │   └── analytics/
│   │       └── AnalyticsIntegrationTest.java # TestContainers
│   ├── Dockerfile
│   └── pom.xml
│
├── frontend/                         # Next.js 14 + TypeScript + Tailwind
│   ├── src/
│   │   ├── app/
│   │   │   ├── layout.tsx            # Root layout
│   │   │   ├── page.tsx              # Redirect → /dashboard
│   │   │   ├── globals.css
│   │   │   ├── auth/login/page.tsx
│   │   │   ├── auth/register/page.tsx
│   │   │   ├── dashboard/page.tsx
│   │   │   ├── health/page.tsx
│   │   │   ├── mood/page.tsx
│   │   │   ├── tasks/page.tsx
│   │   │   ├── analytics/page.tsx
│   │   │   └── settings/page.tsx
│   │   ├── components/
│   │   │   ├── ui/index.tsx          # ScoreRing, ScoreCard, StatCard, Modal, etc.
│   │   │   ├── layout/
│   │   │   │   ├── AppShell.tsx
│   │   │   │   ├── Sidebar.tsx
│   │   │   │   └── Providers.tsx
│   │   │   └── errors/
│   │   │       └── ErrorBoundary.tsx # + CardErrorBoundary, RouteErrorBoundary, HOC
│   │   ├── hooks/                    # (extend as needed)
│   │   ├── lib/
│   │   │   └── api.ts                # Axios instance + all API functions
│   │   ├── store/
│   │   │   └── authStore.ts          # Zustand auth state
│   │   └── types/
│   │       └── index.ts              # All shared TypeScript types
│   ├── Dockerfile
│   ├── next.config.js
│   ├── package.json
│   └── tsconfig.json
│
├── k8s/
│   ├── config.yaml                   # Namespace, ConfigMap, Secrets, Redis
│   ├── backend-deployment.yaml       # Deployment, Service, HPA
│   └── frontend-deployment.yaml      # Deployment, Service, Ingress
│
├── docker-compose.yml                # Local dev: postgres + redis + backend + frontend
└── README.md
```

---

## 🚀 Quick Start (Local Dev)

### Prerequisites
- Java 21, Maven 3.9+
- Node.js 20+
- Docker + Docker Compose

### Option A — Docker Compose (recommended)
```bash
docker compose up --build
# Frontend: http://localhost:3000
# Backend:  http://localhost:8080
# Swagger:  http://localhost:8080/swagger-ui.html
```

### Option B — Manual
```bash
# 1. Start infra
docker compose up postgres redis -d

# 2. Backend
cd backend
mvn spring-boot:run

# 3. Frontend
cd frontend
npm install
npm run dev
```

---

## 🧪 Running Tests

```bash
cd backend

# Unit tests only (fast)
mvn test

# Integration tests (requires Docker for TestContainers)
mvn verify

# Both
mvn verify -P integration-test
```

---

## 🌐 API Documentation

Swagger UI: `http://localhost:8080/swagger-ui.html`  
OpenAPI JSON: `http://localhost:8080/api-docs`

### Key Endpoints
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/auth/register` | Register + get JWT tokens |
| POST | `/api/auth/login` | Login |
| POST | `/api/auth/refresh` | Refresh access token |
| GET  | `/api/analytics/dashboard` | AI scores dashboard |
| GET  | `/api/analytics/weekly` | 7-day report |
| GET  | `/api/analytics/recommendations` | AI recommendations |
| POST | `/api/metrics/health` | Log health metrics |
| POST | `/api/metrics/productivity` | Log productivity |
| POST | `/api/metrics/mood` | Log mood + journal |
| GET/POST/PUT/DELETE | `/api/tasks` | Task management |

---

## ☸️ Kubernetes Deployment

```bash
# Apply all manifests
kubectl apply -f k8s/config.yaml
kubectl apply -f k8s/backend-deployment.yaml
kubectl apply -f k8s/frontend-deployment.yaml

# Check rollout
kubectl rollout status deployment/lifesync-backend  -n lifesync
kubectl rollout status deployment/lifesync-frontend -n lifesync
```

> ⚠️ Replace `REPLACE_WITH_SEALED_SECRET` values in `k8s/config.yaml` with actual SealedSecrets or ExternalSecrets before deploying to production.

---

## 🏗️ Architecture

```
Browser → Next.js Frontend → Spring Boot API → PostgreSQL
                                             → Redis (JWT blacklist + cache)
                                             → AI Scoring Engines (in-process)
```

### AI Scoring Engines
- **HealthScoringEngine** — weights sleep (30%), steps (30%), heart rate (20%), hydration (20%)
- **ProductivityScoringEngine** — weights focus time (35%), task completion (30%), deep work (20%), distractions (15%)
- **MoodScoringEngine** — base mood level + NLP sentiment boost/penalty from journal notes

### Security
- JWT access tokens (15 min) + refresh tokens (7 days)
- Token rotation on refresh
- Redis blacklist for logout invalidation
- BCrypt password hashing (cost factor 12)
