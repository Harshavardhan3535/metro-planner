# Decision Log

## Day 6 — Security review gate (second AI)

- What AI-1 (mentor chat) said: keep SecurityConfig, JWT filter, BCrypt; defer error-shape and public-read to Day 7.
- What AI-2 (reviewer) said:
  1. AdminSeeder uses System.getProperty → fails on Render env vars.
  2. Deleted-user token throws UsernameNotFoundException → 500 instead of 401.
  3. Filter DB failure via /error may become 401; /error must be tested.
  4. @Email accepts null; no length caps; password min too weak.
  5. Login may leak user existence; emails not normalized.
  6. EntryPoint body not the one-error-shape; 403 default format; no CORS; no public read rules yet.
- What I verified:
  - Tampered token → 401
  - Wrong password → 401; unknown email → 401 with same empty body (no enumeration)
  - Deleted-user token → 401
  - PASSENGER token → /api/auth/me → 200
  - PASSENGER token → /api/admin/anything → 403 (after full restart)
  - Valid token → /api/does-not-exist → 404 (after /error permitAll + restart)
  - Duplicate registration (same email) → 409; mixed-case duplicate → 409
  - Missing JWT_SECRET at startup → startup fails with unresolved placeholder (fail-fast)
  - Eclipse needed full stop+Run after SecurityConfig/JwtAuthenticationFilter edits to pick up changes; hot-swap silently kept old classes
  - Expired token (temporary -Djwt.expiration=2000, wait 3s) → /api/auth/me → 401 with ApiError shape ✅
  - 72+ byte UTF-8 password (30 Telugu chars, 90 bytes) at register → 400 BAD_REQUEST "Password exceeds 72 bytes (UTF-8)" ✅
  - DB failure mock (DataAccessResourceFailureException + CannotCreateTransactionException) → 503 in both cases ✅ (2 Mockito tests pass; ./mvnw clean test → Tests run: 3, Failures: 0, Errors: 0)
  - Mixed-case rows: 0 (SELECT count(*) FROM app_user WHERE email <> lower(email) = 0) — DB clean
  - log.error: filter logs only exception class name, no token/password
  - Default context test (MetroPlannerApplicationTests) neutralized to a placeholder until Day 29 (@SpringBootTest with test profile)
- Decision:
  1. AdminSeeder uses @Value("${ADMIN_EMAIL:}") and @Value("${ADMIN_PASSWORD:}") — works with Eclipse -D and Render env vars.
  2. JwtAuthenticationFilter catches JwtException | IllegalArgumentException | UsernameNotFoundException → anonymous/401; DataAccessException → 503 JSON written directly in filter (not via /error).
  3. RegisterRequest: @NotBlank @Email, @Size(min=8, max=72); LoginRequest: @NotBlank; login uses @Valid.
  4. Emails normalized (trim + lowercase) in register, login, seeder.
  5. Deferred to Day 7: one error JSON shape in GlobalExceptionHandler + entryPoint/accessDeniedHandler; public read rules; CORS.
  6. Kept allow-list catch approach. Noted CannotCreateTransactionException is not DataAccessException (future hardening). Token revocation and login rate limiting documented under README limitations.
  - Filter DB-failure policy: catch DataAccessException | CannotCreateTransactionException → log error + return 503 ApiError shape directly in filter. Any other unexpected exception → propagate (500 at container level). Kept allow-list approach; do not catch broad Exception.
  - BCrypt 72-byte limit: @Size(max=72) counts characters; a multibyte password could exceed BCrypt's byte limit. Documented under README limitations; validation may be tightened later to byte-length check.
  - Timing side-channel: unknown email returns faster than wrong password (skips BCrypt). Accepted for v1; noted under README limitations (no rate limiting).
  - Locale: lowercasing uses Locale.ROOT to avoid Turkish-locale surprises.

## Day 7 — Checkpoint Decision
- Continue Planned Metro Journey Planner (do not switch to college complaint system).
- Reason: verified domain data (AMRC source, DDL, importer), working security + read APIs, unique features (versions, compare, route search) still ahead in Days 8–20. Switching now would waste 7 days of verified work.
- Next: Day 8–14 graph engine (BFS, transfers) guided; then minimal React + deploy so a basic version is live early.


## Day 8 — Graph Model Decision
- Node = (station, line) pair, not physical station. Allows tracking line changes.
- Edges = consecutive stops along a line, bidirectional, stopCost=1, transferCost=0.
- Transfer edge = same physical station, different line: stopCost=0, transferCost=1.
- Alias (Thatichetlapalem III -> Tadichetlapalem I) modeled as transfer edge between lines at that station.
- Mode FEWEST_STOPS minimizes sum(stopCost); FEWEST_TRANSFERS minimizes sum(transferCost). Expected O(V+E) per query.

## Day 9 — BFS Algorithm Choice
- FEWEST_STOPS uses 0-1 BFS (Deque, addFirst for stopCost=0, addLast for stopCost=1). O(V+E).
- Path reconstruction via `cameFrom` child->parent map; walked back and reversed.
- `GraphNode` is a Java record so equals/hashCode work as HashMap keys.
- Early exit valid because 0-1 BFS deque is distance-ordered.

## Day 10 — Review fixes
- MetroGraph returns unmodifiable views (safe for Day 13 shared cache).
- RouteFinder refactored into findPath(..., ToIntFunction<GraphEdge>) — findFewestStops/findFewestTransfers delegate with method refs.
- Added tests: unreachable pair → empty; unknown node in findFewestTransfers → empty.
- Deferred to Day 11 (per graph review): query by physical station (multi-source/multi-target), station_id-based node identity, lexicographic (transfers, stops) tie-break via Dijkstra, real DB-backed builder, 3-line disagreement test.

## Day 11 — Graph Engine Finalized
- PathCost(primary, secondary) lexicographic. FEWEST_STOPS = (stops, transfers); FEWEST_TRANSFERS = (transfers, stops).
- RouteFinder: multi-source (Set<GraphNode> starts), multi-target (Set<GraphNode> ends), Dijkstra with PriorityQueue + stale-entry skip. O((V+E) log V).
- Real DB graph builder: lines from line table, stops from line_station ordered by sequence, transfer edges auto-derived pairwise for shared stations.
- RouteQueryService: resolves version/from/to; builds graph; calls RouteFinder; assembles RouteResult legs/transferPoints/counts + ASSUMED fare/time placeholders.
- RouteController: GET /api/versions/{versionId}/route?from=&to=&mode=.
- Alias Thatichetlapalem/Tadichetlapalem: ASSUMPTION (MEDIUM confidence). Etymology (Thati chetlu = palm trees) + common usage suggests same neighborhood, but NOT verified against an official alignment map. Modeled as an assumed interchange. README/app label: "assumed interchange".
- Dwaraka Nagar → New Railway Colony: Gurudwara route = 4 stops / 2 transfers; RTC route = 4 stops / 1 transfer. Tie-break selects RTC.
- Day 14 gate ready: full engine + service + test suite.
- Alias Thatichetlapalem/Tadichetlapalem is an ASSUMPTION (MEDIUM confidence), not verified. Modeled as assumed interchange; to be verified against DPR alignment map. README/app must label it as assumed.
- Tie-break: FEWEST_STOPS compares (stops, transfers); FEWEST_TRANSFERS compares (transfers, stops). Both use PathCost.compareTo → same comparator for PQ and relaxation.
- Priority queue: stale entries skipped when cur.cost() > best.get(node).
- Dwaraka Nagar → New Railway Colony: via Gurudwara = 4 stops / 2 transfers; via RTC = 4 stops / 1 transfer. Tie-break picks RTC (fewer transfers). Verified.
- Synthetic 3-line disagreement test: FEWEST_STOPS picks 4-stop / 1-transfer route; FEWEST_TRANSFERS picks 6-stop / 0-transfer route.

## Day 12 — Status tests + method handling
- RouteQueryServiceTest helpers use doReturn().when() to avoid nested stubbing (UnfinishedStubbingException fixed).
- Added HttpRequestMethodNotSupportedException handler → 405; HttpMediaTypeNotSupportedException → 415.
- Manual: POST /api/versions/1/route → 405; POST /api/auth/register malformed JSON → 400; validation error → 400; missing from → 400; invalid mode → 400; /api/does-not-exist with token → 404; same-station → 200.
- SecurityConfig: permitAll on /api/versions/** and /api/cities/** (all methods) so 405 surfaces for wrong-method requests to read paths. Will narrow back to GET + admin-specific rules on Day 15.
- ./mvnw clean test → 31 tests, 0 failures, BUILD SUCCESS.

## Day 13 — Fare & travel-time settings
- SettingsSeeder seeds v1 defaults: fare_rule slabs (1-3=15, 4-8=25, 9-15=35, 16+=45 INR) and travel_time_setting (3 min/stop, 5 min/transfer). All marked source = ASSUMED with notes ("example slab by stop count — assumption").
- RouteQueryService.estimateFare: finds slab where min_stops <= totalStops <= max_stops; falls back to last slab if no match; empty if no rules (0.00).
- estimateTime: totalStops * minutesPerStop + totalTransfers * minutesPerTransfer from TravelTimeSetting; defaults 3/5 if settings missing.
- RouteResult.Estimated now filled with real BigDecimal fare and integer minutes; basis = "ASSUMED", notes state "assumption, not official".
- Stop.stationId filled from CachedGraph.nodesByStationId via reverse-index; Stop.stationName stays.
- RouteQueryService constructor now takes FareRuleRepository + TravelTimeSettingRepository.
- Tests: EstimateTest (3 tests) — fare slab 4-stops=25, time 4-stops*3min=12, stationId fill. Full suite: 34 tests, 0 failures.

## Day 14 — Version lifecycle + audit
- Clone: copies lines + line_stations + fare_rule + travel_time_setting. Origin SCENARIO. Status DRAFT. New label must be unique per city (409 on duplicate).
- Publish: validates every line has >=2 stations and continuous sequence_no starting at 1; sets status PUBLISHED + publishedAt; evicts metroGraph cache; audit logs PUBLISH_VERSION.
- Immutability: AdminVersionService.assertDraft(version) throws 409 for any edit attempt on PUBLISHED version (used by Day 15 CRUD endpoints).
- Optimistic locking: PlanVersion has @Version row_version. Concurrent publish/publish → 409 (OptimisticLockException mapped by GlobalExceptionHandler later; for now, the "already PUBLISHED" guard catches it).
- Audit log: every admin mutation calls AuditLogService.record(userId, action, entityType, entityId, versionId, details). Endpoint GET /api/admin/audit paginated by createdAt desc, optional versionId filter. @EntityGraph fetches user+version to avoid LazyInitializationException on serialization.
- Security: /api/admin/** requires ROLE_ADMIN (already in SecurityConfig).
- Tests: AdminVersionServiceTest (5 tests) + AuditLogServiceTest (1). Total 40 tests.
- AuditLogDto: audit endpoint returns flat DTO (id, userId, userEmail, action, entityType, entityId, versionId, details, createdAt). Prevents leaking AppUser.passwordHash and LazyInitializationException through PlanVersion relations.
- v1 published_at backfill: UPDATE plan_version SET published_at = created_at WHERE id=1 AND published_at IS NULL.

## Day 15 — Admin CRUD on drafts
- AdminCrudService methods all call requireDraftVersion → assertDraft → 409 on PUBLISHED.
- Station add: unique (city_id, normalized_name) → 409 on duplicate. Rename: same uniqueness check (excluding self). Delete: blocked (409) if any line_station references the station.
- Alias add: alias must not normalize-match another station's name in same city; unique per station. Delete: alias must belong to the station.
- Line create: unique (version_id, code) → 409 on duplicate. Update/delete: line must belong to version; delete also removes line_stations (deleteByLineId).
- Reorder: requires ≥2 stations, no duplicates, every station must exist in the version's city. deleteByLineId + reinsert in order; sequence starts at 1. Cache evicted.
- Every mutation writes an audit row via AuditLogService with action name (ADD_STATION, RENAME_STATION, DELETE_STATION, ADD_ALIAS, DELETE_ALIAS, ADD_LINE, UPDATE_LINE, DELETE_LINE, REORDER_LINE_STATIONS).
- Tests: AdminCrudServiceTest (8 Mockito tests). Suite: 49 tests.
## Day 15 — Final fixes
- AdminController returns AdminVersionDto for clone/publish (fixes 500 on lazy PlanVersion.city serialization). AdminVersionDto: id, cityId, label, status, origin, sourceUrl, capturedOn, publishedAt, notes.
- AdminCrudServiceTest reorder_happyPath: extracted Station mocks before when(...) to avoid Mockito UnfinishedStubbingException.
- Suite: 49 tests green.

## Day 16 — Version compare
- GET /api/versions/compare?base=&target= returns VersionCompareDto: base/target refs, linesAdded/Removed/Modified (by code), stationsAdded/Removed (by normalized_name), stationsMoved (same (lineCode, normalizedName) but sequence changed).
- Cross-city compare → 400. Unknown version → 404. All arrays empty when identical.
- Public GET (permitAll on /api/versions/** already).
- Tests: VersionCompareServiceTest (5 Mockito tests). Suite 54 tests.
## Day 16 — Review gate (final)
- Locks: AdminVersionService.publish and cloneVersion use findByIdForUpdate; AdminCrudService.requireDraftVersion uses findByIdForUpdate. PessimisticLockingFailureException / CannotAcquireLockException → 409.
- Reorder distance preservation: distanceFromPreviousKm + distanceBasis preserved only when the station's predecessor is unchanged; otherwise null + UNKNOWN.
- Rename/delete/alias on station used by any PUBLISHED version → 409. Consequence: cloned scenarios inherit stations from published version, so existing stations are not editable through the app (only stations newly created in the draft). README limitation.
- Public GET endpoints (lines, line stations, station search) check PUBLISHED → 403 for drafts.
- Compare: sequence-based `stationsMoved` in v1; edge-based connections diff deferred to pre-deploy polish. DRAFT compare → 403.