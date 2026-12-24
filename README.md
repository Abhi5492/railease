# RailEase 🚆

A train seat-booking system built from scratch to learn backend + system design.
See design docs in `~/Desktop/Notes/` (PRD, HLD, LLD, Start-Here).

## Structure
```
railease/
├── backend/    Spring Boot (Java 21, Maven) — REST API, runs on :8080
└── frontend/   React + Vite + TypeScript — runs on :5173
```

## Run it (two terminals)

**Terminal 1 — backend:**
```bash
cd backend
mvn spring-boot:run
# → http://localhost:8080/api/health
```

**Terminal 2 — frontend:**
```bash
cd frontend
npm install       # first time only
npm run dev
# → http://localhost:5173
```

Open http://localhost:5173 — you should see "Backend is UP ✅".

## Current phase
Phase 0 — skeleton + frontend/backend connection (health check). ✅
