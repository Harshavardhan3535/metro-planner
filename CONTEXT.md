//Major point
This is exactly what Version 2 of our app will do!
Right now, we have Version 1 (the 58 stations we just entered). On Day 15, we will create a Scenario Version (v2). You will log in as the Admin, clone v1, and say: "What if we added a station at Jagadamba Center?" You can move stations around, add new ones, and then our app will show a Compare View: "v2 added Jagadamba, removed X, moved Y."

This is the "killer feature" that will get you hired.


//Data Decisions
1.Are lines bidirectional?

Decision: YES.

Why: Trains run both ways (Steel Plant to Kommadi, and Kommadi to Steel Plant). Our algorithm will treat every line as a two-way street.

2.How do we handle distances?

Decision: Nullable.

Why: The DPR gives us total corridor lengths, but not the distance between each station. We will leave distance_from_previous_km empty (NULL) in the database for now. We will not invent numbers.

3.How do we handle the alias?

Decision: Thatichetlapalem (Corridor III) points to Tadichetlapalem (Corridor I).

Why: As you found out, it's the same palm tree neighborhood. The database will link them so they act as one station.

4.What about Version 2 (the revised 3-corridor plan)?

Decision: We will NOT create it today. We will create a SCENARIO version on Day 15 when we build the Admin panel.

Why: We don't have a reliable station-by-station list for the new plan. We will use our "What-If" feature to simulate it later.


# CONTEXT
Project: Planned Metro Journey Planner (Visakhapatnam, planned network)
Me: Harsha, fresher, Windows + Git Bash + Eclipse (Spring Tools) + VS Code
Stack: Java 17.0.19 (Temurin), Spring Boot 4.0.10, PostgreSQL on Neon, Flyway, Maven (wrapper), React (Vite) planned; Node v24.13.1
Accounts: GitHub (Harshavardhan3535), Neon, Render, Vercel, Postman
Repo: C:\Projects\metro-project (monorepo) | backend: metro-planner/ | remote: github.com/Harshavardhan3535/metro-planner
Rules: one class per reply, list assumptions first, no secrets, I write core logic, no Lombok, daily commits, no force push
Decisions: lines bidirectional; distances nullable + flagged UNKNOWN; Tadichetlapalem alias_of Thatichetlapalem (same palm-tree neighbourhood); v2 will be SCENARIO (not invented); fare/travel-time = ASSUMED tables; DB uses Boot 4 starters (webmvc, *-test)
Schema: 11 tables in V1__init.sql (city, plan_version, station, station_alias, line, line_station, app_user, audit_log, fare_rule, travel_time_setting, saved_journey)
Done so far: Day 0 tools/accounts; Day 1 v1_data.csv (58 rows, source+date); Day 2 ER diagram + data decisions; Day 3 Spring Boot 4.0.10 scaffold, Neon DB created, git init + push (commit 92e35de)
Today's task: Day 4 — Flyway V1__init.sql, JPA entities, repositories, ddl-auto=validate
Known issues: OneDrive old folder points to separate dsa-java repo (ignore/delete); mvnw printed harmless 401 warning for flyway-community-db-support metadata

Done so far: Day 0 tools/accounts; Day 1 v1_data.csv; Day 2 ER + decisions; Day 3 Spring Boot 4.0.10 scaffold + Neon + git push; Day 4 Flyway V1 (11 tables) + JPA entities + validate; Day 5 idempotent CSV importer (54 stations, 58 line_stations, 1 alias); Day 6 JWT auth + BCrypt + roles + review gate fixes; Day 7 public read APIs + pagination + unified ApiError shape + Postman + checkpoint decision
Today's task: Day 8 — graph modelling on paper (no code)

Done so far: ... Day 7 read APIs + error shape; Day 8 graph model on paper (node = station-on-line, edge = consecutive stops bidirectional, transfer = edge between same station on diff lines, alias links III to I)
Today's task: Day 9 — Plain Java graph builder + BFS for FEWEST_STOPS

Done so far: ... Day 9 graph engine — MetroGraph + RouteFinder (0-1 BFS FEWEST_STOPS) + 5 tests on Corridors II & III
Today's task: Day 10 — FEWEST_TRANSFERS mode using transferCost

Done so far: ... Day 10 RouteFinder FEWEST_TRANSFERS + tests (10 tests green)
Today's task: Day 11 — RouteResult DTO + GET /api/versions/{id}/route endpoint + edge cases

Done so far: ... Day 11 multi-source/multi-target Dijkstra (PathCost), DB graph builder, RouteQueryService + RouteResult + /route endpoint, 15 tests
Today's task: Day 12 — Spring Cache for graph per version + fare/time settings + complexity notes

Done so far: ... Day 12 cache + status tests; 31 tests green; distance mode deferred; Day 13 fare/time settings next
Today's task: Day 13 — fare_rule + travel_time_setting tables → real estimated fare/time in RouteResult; Stop.stationId enrichment

Today's task: Day 14 — admin: version lifecycle (DRAFT/PUBLISHED), clone to SCENARIO, station/alias/line CRUD on drafts, publish with validation, audit log

Done so far: ... Day 14 admin version lifecycle (clone → SCENARIO DRAFT, publish validation + cache evict, AuditLogService + paginated DTO endpoint), 41 tests
Today's task: Day 15 — admin station/alias/line CRUD on drafts + reorder line-stations + immutability guard

Done so far: ... Day 15 admin CRUD on drafts (stations, aliases, lines, reorder line_stations, immutability guard, audit); 49 tests green
Today's task: Day 16 — version compare (stations added/removed/moved, lines added/removed) + compare endpoint + tests
Done so far: ... Day 15 admin CRUD on drafts + AdminVersionDto for clone/publish; 49 tests green

Today's task: Day 16 — version compare (stations added/removed/moved, lines added/removed) + GET /api/versions/compare?base=&target= + tests
Done so far: ... Day 16 version compare + review gate closed (61 tests, real-DB reorder verified, audit paginated, q=null fix, locks); ready for React frontend
Today's task: Day 17 — React frontend (Vite + MUI + Axios + AuthContext + Login/Register + Search + Result with schematic + Lines/Compare/Admin pages + backend CORS)
Today's task: Day 17 — (review gate with second AI on admin/versions/compare) then start React frontend (Day 17/18 in compressed plan)  
Known issues:
- Lock timeout: spring.jpa.properties.jakarta.persistence.lock.timeout=3000 — untested two-session scenario; verify by holding SELECT FOR UPDATE on a version row and calling publish (should return 409, not hang). Add to Day 30 (pre-deploy) checklist.
- Compare stationsMoved is sequence/position-based — removals from one line not detected (station removed from a line only). Edge-based connectionsAdded/connectionsRemoved deferred to polish after frontend. Document in README (Day 33).
- Rename/alias policy: stations used by any PUBLISHED version cannot be renamed or given aliases (409). Consequence: cloned scenarios inherit those stations as read-only. README limitation (Day 33).
- Alias collisions across stations not enforced (only alias vs canonical name + per-station uniqueness). Documented in README.
- Status checks (PUBLISHED-only) are repeated in VersionController.linesForVersion, VersionController.lineStations, StationController.search, RouteQueryService, VersionCompareService — consider a shared helper in a polish pass.
- GET /api/versions/{id} single-version endpoint doesn't exist (only /versions/{id}/lines, /stations, /route, /compare). Add if needed by frontend.

Done so far: ... Day 22 React frontend live at http://localhost:5173 (Vite + MUI); login/register/search/result/lines/compare/admin pages working; backend CORS config live
Today's task: Day 23 — polish (compare detail view already in), or jump to Day 29 tests + Day 30 deploy