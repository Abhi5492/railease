# RailEase — Learnings

What I didn't know before each milestone, in my own words, with numbers I measured.

---

## M1 — Data model

**Validation & enums**
- `@Valid` on the controller only validates the top-level object. Nested lists need
  `List<@Valid CoachDto>` or their contents are never checked.
- Enums use `EnumType.STRING`. `ORDINAL` stores the position, so inserting a new constant
  in the middle later silently remaps every existing row.
- A bad enum value (`"SLEEPR"`) fails in Jackson *before* validation:
  `HttpMessageNotReadableException`, not `MethodArgumentNotValidException`.

**Errors**
- Own exception types (`NotFoundException`, `ConflictException`) instead of JDK ones, so a
  library bug can't masquerade as a 404/400. Unknown exceptions → logged 500, no details leaked.
- One error shape everywhere: `{code, message, fields}`. `code` is for programs, `message` for humans.
- Duplicate = **409 Conflict**, not 400: the input is valid, it clashes with existing data.
- The DB unique constraint is the real guard: two concurrent creates can both pass
  `existsByNumber()`; only the constraint stops the second one (→ `DataIntegrityViolationException` → 409).

**N+1**
- Reading a train with 3 coaches ran **5 queries** (1 train + 1 coaches + 1 per coach for seats).
- Fix: `@EntityGraph("coaches")` + `hibernate.default_batch_fetch_size: 50` → **2 queries**, constant.
- Can't join-fetch two `List` collections at once (`MultipleBagFetchException`, and rows multiply).
  Join one level, batch the next.
- `open-in-view: false` so lazy loading can't hide inside JSON serialization.

**Modeling**
- A seat is physical; availability belongs to (trip, seat). No `status` column on `seat`.
- `train` = template, `trip` = one run on one date.
- `route_station` is a junction table with its own data (sequence, times) → a real entity.
- Hibernate runs INSERTs before DELETEs at flush. Replacing a route needs `flush()` after
  `clear()`, or `UNIQUE(train_id, sequence)` fails.

**Testing**
- Testcontainers runs a real Postgres 16, so tests use the real migrations and SQL.
- A test can guard performance: Hibernate `Statistics.getPrepareStatementCount()` asserts
  that the query count doesn't grow with data size.
- Docker Engine 29 rejects old API versions → `docker-java.properties: api.version=1.44`.
- Spring Data trap: adding a `getTrainId()` getter to an entity broke the derived query
  `findByTrainId…` — Spring tried to use a `trainId` property that JPA doesn't know.

---

## M2 — Search at scale

Dataset: 203 trains, 49 stations, 12,180 trips, 88,922 seats, 10,350 fares (`scripts/seed_bulk.py`).

**Measured before → after**

| Endpoint | Queries | Latency (warm, best of 3) |
|---|---|---|
| `GET /api/trains/search` NDLS→PRYJ, 14 results | 35 → **5** | 75 ms → **26 ms** |
| `GET /api/admin/trains` | 41 → **5** | 393 ms → **22 ms** |

**Why search was slow:** for each matching train it ran a trip lookup, a fare lookup, and
loaded every coach and seat just to count them (~2.5 queries per result).
**Fix:** collect all train ids first, then one query each for trips (`IN` trains and dates),
fares (`IN` trains and sequences), and seat counts (`COUNT … GROUP BY train, class` via a
JPQL constructor expression). Match in memory with maps.

**Why the admin list was slow:** it returned all 203 trains and loaded ~89k `Seat` entities
to call `.size()`. **Fix:** DB pagination (`Pageable` → `LIMIT/OFFSET` + `COUNT(*)`), and
counting in SQL. Own `PageResponse` record instead of serializing Spring's `Page`.

**Indexes — `EXPLAIN ANALYZE`** (drop inside `BEGIN … ROLLBACK`, DDL is transactional in Postgres)

| Query | With index | Without |
|---|---|---|
| Stops at station NDLS (`idx_route_station_station`) | Bitmap Index Scan, 118 rows, 0.37 ms | Seq Scan of all 1,316 rows, 0.48 ms |
| Trips on a date (`idx_trip_travel_date`) | Bitmap Index Scan, 203 rows, 0.37 ms | Seq Scan of all 12,180 rows, 0.76 ms |

Small today, but a Seq Scan grows linearly with the table while an index lookup grows
logarithmically. At 1M trips the difference is seconds, not microseconds.

**Pagination choices**
- Admin list: offset pagination — fine for jumping to page N in a few hundred rows.
  For deep pages on huge tables, keyset pagination (`WHERE number > :last ORDER BY number`)
  avoids scanning skipped rows.
- Search results are not paginated: per station pair they're naturally bounded (tens of
  trains), and sorting by price/duration happens on the client instantly.

**Open questions for later**
- Cache search results in Redis (M10) — what invalidates them once bookings change availability?
