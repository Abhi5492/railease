# RailEase 🚆

A train seat-booking system built from scratch to learn backend + system design.
See design docs in `~/Desktop/Notes/` (PRD, HLD, LLD, Start-Here).

## Structure
```
railease/
├── backend/    Spring Boot (Java 21, Maven) — REST API, runs on :8080
└── frontend/   React + Vite + TypeScript — runs on :5173
```

## Run it

**1. Database** (Docker Desktop must be running):
```bash
docker compose up -d
```

**2. Backend** — Spring Boot on :8080 (Flyway creates/updates the schema on startup):
```bash
cd backend
mvn spring-boot:run
# → http://localhost:8080/api/health
```

**3. Demo data** (first time; safe to re-run):
```bash
python3 scripts/seed.py         # 15 stations, 3 hand-made trains
python3 scripts/seed_bulk.py    # optional: +34 stations, +200 generated trains (performance work)
```

**4. Frontend** — React + Vite on :5173:
```bash
cd frontend
npm install       # first time only
npm run dev
# → http://localhost:5173
```

**Tests** (needs Docker; starts a throwaway Postgres via Testcontainers):
```bash
cd backend && mvn test
```

## API so far
| Method | Path | Purpose |
|---|---|---|
| GET | `/api/stations?q=` | List / autocomplete stations |
| GET | `/api/trains/search?from=&to=&date=` | Trains between two stations on a date |
| GET | `/api/trips/{id}/seatmap?classType=` | Coaches and seats for a trip |
| POST | `/api/admin/stations` | Create a station |
| GET/POST | `/api/admin/trains?q=&page=&size=` | Paginated list / create trains with coaches and seats |
| GET | `/api/admin/stats` | Network totals |
| POST | `/api/bookings` | Book seats (⚠ naive in M3 — see LEARNINGS.md) |
| GET | `/api/bookings/{pnr}` | Ticket |
| GET | `/api/bookings?email=` | My trips |
| POST | `/api/bookings/{pnr}/cancel` | Cancel (needs contact email) |
| GET | `/api/admin/trains/{id}` | Train with route and seat map |
| PUT | `/api/admin/trains/{id}/route` | Replace the ordered route |
| GET/PUT | `/api/admin/trains/{id}/fares` | Read / replace fares |
| GET/POST | `/api/admin/trains/{id}/trips` | List / schedule trips for a date range |

Errors always look like `{"code": "...", "message": "...", "fields": {...}}`.

## Frontend stack
React 19, TypeScript, Vite, Tailwind CSS v4, Motion (Framer Motion) for animation,
TanStack Query for server state, React Router, Sonner toasts, NumberFlow animated numbers.

## Current phase
- Phase 0 — skeleton ✅
- M1 — data model: stations, routes, trips, fares, validation, error handling, N+1 fix, Testcontainers ✅
- M2 — search at scale: constant query count (35 → 5), DB pagination, indexes verified with EXPLAIN ANALYZE ✅ — see LEARNINGS.md
- M3 — naive booking: passengers → ticket → my trips; 50-user race sells one seat 10 times ✅ (`python3 scripts/race.py`)
- Next: M4 — fix double booking three ways (pessimistic lock, optimistic @Version, unique constraint)
