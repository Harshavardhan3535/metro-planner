# Interview Q&A: Planned Metro Journey Planner

## Environment & Setup

**Q1: What did `java -version` and `javac -version` prove, and what would it mean if only one worked?**
**A:** It proved we have a JDK (Java Development Kit), not just a JRE (Java Runtime Environment). `java` runs the app, `javac` compiles the code. Spring Boot/Maven requires `javac` to build the project. If only `java` worked, we couldn't compile our code.

**Q2: Why `git init` inside the project folder and not the parent folder?**
**A:** If you initialize Git in a parent folder (like `C:\`), it will track every single file on your computer, including other projects. Initializing inside the specific project folder isolates the repository so it only tracks the code for this specific app.

**Q3: Why did we choose to keep Node v24 instead of forcing an install of v26?**
**A:** v24 is a modern, stable version that fully supports Vite and React. Forcing an upgrade and fighting Windows PATH variables wastes time. We prioritize stability and productivity over chasing the absolute latest version number.


## Data Collection

**Q: Why track the source and capture date for every row?**
**A:** Because planning documents change. A news report from 2024 might have a different plan than a 2026 report. By tracking the source and date, we can audit our data and honestly say exactly where a station came from. It prevents inventing data.

**Q: What is the difference between `OFFICIAL` and `REPORTED` origin?**
**A:** `OFFICIAL` means it came from a government DPR or official authority page. `REPORTED` means it came from a news article or a project page summarizing the plan. We used `OFFICIAL` for the AMRC website data.


## Database Design (Schema)

**Q: Why do we need a `line_station` join table instead of just linking a line directly to a station?**
**A:** Because a station can be on multiple lines (e.g., RTC Complex), and we need to store the sequence (e.g., it's the 3rd stop on Line II, but the 5th stop on Line III). The join table holds this sequence data and the distance between stops.

**Q: Why are the metro lines modeled as bidirectional in your graph?**
**A:** Because the metro trains will run in both directions. Modeling them as directed graphs would halve the possible routes a user could take and give incorrect results.

**Q: What is the purpose of the `plan_version` table?**
**A:** It allows us to group lines and stations by the specific plan (e.g., the older 4-corridor plan vs. a revised 3-corridor plan). It lets us compare versions and keeps published plans immutable.


## Database Design & Setup (Days 2–3)

**Q: Why do we need a `line_station` join table instead of linking `line` directly to `station`?**
**A:** A station can be on multiple lines (e.g. RTC Complex), and its position (`sequence_no`) differs per line. The join table models the stop, not the station, and holds per-stop data like sequence and optional distance.

**Q: Why are metro lines modeled as bidirectional in the graph?**
**A:** Trains run both ways. Treating lines as directed would halve valid routes and break correct shortest-path results. We add edges in both directions when building the graph.

**Q: Why is `plan_version` the parent of `line`, not `city`?**
**A:** A city can have multiple plans (older 4-corridor vs revised vs scenarios). Lines belong to a specific version so published versions stay immutable and compare works between versions of the same city.

**Q: Why Spring Boot 4.0.10 and why does `pom.xml` say `spring-boot-starter-webmvc` instead of `spring-boot-starter-web`?**
**A:** 4.0.10 is the stable maintenance line we generated from start.spring.io. Boot 4 split/renamed starters: web MVC is now `spring-boot-starter-webmvc` and test starters are per-module (`spring-boot-starter-data-jpa-test`, etc.). We kept the generated names and verified them against the generated `pom.xml` instead of relying on older tutorials.

**Q: Why did we use the Maven wrapper (`./mvnw`) instead of installing Maven globally?**
**A:** The wrapper pins the Maven version in the repo so every machine and CI (Render Docker build later) builds identically without a global Maven install.

**Q: Why move the project out of OneDrive and avoid spaces in the path?**
**A:** OneDrive background sync can lock `target/` files during Maven/Eclipse builds, and spaces break some Maven/Docker/shell commands later. `C:\Projects\metro-project` avoids both.


How do you make a data importer idempotent, and why does it matter?

Answer: Check existence (existsByCityIdAndLabel) and skip on re-run; or upsert; or delete-then-insert. It matters because dev restarts and deploys happen often; without it you get duplicates or crash on unique constraints. For immutable PUBLISHED versions, skipping is safest.

How do you model an alias, and why not just create a second station?

Answer: station_alias maps one alias name to a canonical station_id. Creating a second station would break the graph—route search would treat two spellings of the same place as different nodes and miss transfers.

How does the schema ensure interchanges are recognized?

Answer: station unique on (city_id, normalized_name). Both corridors' "Gurudwara" normalize to the same value and therefore share one station_id; line_station then references that same station from two different lines, creating the interchange.

What happens if CSV file order changes and the alias target appears after the alias?

Answer: A single pass that assumes ordering breaks. Safer: two-pass (create all canonical stations first, then resolve aliases), or lookup-or-create on demand.


## CSV Import & Idempotency (Day 5)

**Q: How do you make a data importer idempotent, and why does it matter?**
**A:** We check if the city + version label already exists before importing. If it exists, we log "skipping" and return. It matters because Spring Boot restarts often in dev and deploys happen repeatedly — without this check, you either crash on unique constraints or insert duplicate data. For an immutable PUBLISHED version, skipping is the safest strategy.

**Q: How do you model an alias, and why not create a second station?**
**A:** `station_alias` maps one alias name to a canonical `station_id`. Creating a second station would break the graph — route search would treat two spellings of the same place as different nodes and miss transfers. We saw this directly: `Thatichetlapalem` → `Tadichetlapalem` created a logical interchange between Corridor I and III.

**Q: How does the schema ensure interchanges are recognized?**
**A:** `station` has a unique constraint on `(city_id, normalized_name)`. Normalization is `trim().toLowerCase().replaceAll("\\s+", " ")`. Both corridors' "Gurudwara" normalize to the same value and therefore share one `station_id`; `line_station` then references that same station from two different lines, creating the interchange.

**Q: Why two passes over the CSV instead of relying on file order?**
**A:** Pass 1 creates all canonical (non-alias) stations first, keyed by normalized name. Pass 2 resolves aliases and inserts `line_station`. This makes the import order-independent — if `Thatichetlapalem` (alias row) ever appears before `Tadichetlapalem` in the CSV, the alias lookup still works.

**Q: Why did we leave `distance_from_previous_km` null with `distance_basis=UNKNOWN`?**
**A:** Honesty rule. The AMRC table gives corridor totals, not per-station distances. Inventing numbers would make fares and travel times wrong. Leaving them null + flagging UNKNOWN tells the app not to claim distance accuracy.

**Q: What would break if we removed `-1` from `split(",", -1)`?**
**A:** Trailing empty columns would be dropped, so `parts.length` would be 10 instead of 11 and our column-count check would throw. The `-1` flag keeps trailing empty fields (e.g. empty `notes`).


## Security & JWT (Day 6)

**Q: Why BCrypt and not SHA-256 for passwords?**
**A:** SHA-256 is fast and deterministic — attackers can brute-force billions of hashes per second, and identical passwords produce identical hashes. BCrypt is intentionally slow with a per-password salt, so brute force is expensive and rainbow tables don't work.

**Q: Why stateless JWT instead of session cookies? What are the trade-offs?**
**A:** Stateless JWT means the server doesn't store session state, so it scales horizontally and works well with separate frontend/backend deployments (Vercel + Render). The trade-off is that tokens can't be revoked before expiry and must be stored carefully on the client (localStorage is XSS-exposed; httpOnly cookies need CSRF protection).

**Q: What's the difference between 401 and 403?**
**A:** 401 means "not authenticated" — no token, invalid token, expired token. 403 means "authenticated but not allowed" — valid token, but the user's role lacks permission for that endpoint. We configure an `AuthenticationEntryPoint` to return 401 for anonymous requests, and role checks return 403.

**Q: Where do you store the JWT secret, and what happens if it leaks?**
**A:** In an environment variable (`JWT_SECRET`), never in the repo. If it leaks, anyone can forge tokens for any user/role until the secret is rotated. Rotation invalidates all existing tokens. In production we'd keep it in a secret manager and set short expirations.

**Q: Why is `/api/auth/**` permitted but `/api/auth/me` protected?**
**A:** Register and login must be callable without a token (that's how you get one). `/api/auth/me` returns the current user, so it requires authentication. The path prefix is the same, but the rule is: `permitAll` only for `/api/auth/register` and `/api/auth/login` — `/me` falls under `anyRequest().authenticated()`. (If we've permitted all of `/api/auth/**`, note that `/me` is still protected because the filter leaves the context anonymous and the controller now returns 401 on null principal. Cleaner: narrow the `permitAll` matchers to `/api/auth/register` and `/api/auth/login` only.)

**Q: Why does `JwtAuthenticationFilter` catch exceptions instead of letting them propagate?**
**A:** An invalid or expired token would otherwise throw a 500. Catching it leaves the request anonymous, and the security chain's `AuthenticationEntryPoint` returns the correct 401.

**Q: Why does `UserDetailsServiceImpl` prepend `ROLE_` to the authority?**
**A:** Spring Security's `hasRole("ADMIN")` check expects authority `ROLE_ADMIN`. Without the prefix, the role check fails and everyone gets 403.

**Q: If `JWT_SECRET` is missing at startup, what happens?**
**A:** `@Value("${jwt.secret}")` fails to resolve → Spring throws `IllegalArgumentException` during bean creation and the application refuses to start. Failing fast is correct: running without a signing key would be a security hole.


**Q: Why is `/api/auth/me` still 401 without token even though `/api/auth/login` is public?**
**A:** Only `/api/auth/register` and `/api/auth/login` are `permitAll`; everything else including `/api/auth/me` falls under `anyRequest().authenticated()`. Public read endpoints are only `GET /api/cities/**` and `GET /api/versions/**`. Narrow rules are safer than permitAll on a whole prefix.


Why this is gold for interviews:
When asked "How do you find fewest stops vs fewest transfers?", you can say: "I build the graph with nodes as (station, line) pairs and two edge types. For FEWEST_STOPS, I run BFS where normal edges cost 1 and transfer edges cost 0 (or 0.5/0). For FEWEST_TRANSFERS, I use 0-1 BFS or Dijkstra where normal edges cost 0 and transfer edges cost 1. Because transfer edges have 0 stop cost, the user doesn't pay extra 'stops' for walking across the platform."


## Graph Modelling (Day 8)

**Q: In your route-finding graph, what is a node and what is an edge?**
**A:** A node is a **station-on-a-specific-line** (e.g., `CorridorII:RTC Complex` and `CorridorIII:RTC Complex` are two separate nodes). An edge is either a normal ride between two consecutive stops on the same line (bidirectional), or a transfer edge connecting two line-nodes at the same physical station. Keeping the line in the node identity allows us to track when a passenger changes corridors and apply a transfer cost.

**Q: Why didn't you just make one node per physical station (e.g., one "RTC Complex" node)?**
**A:** If RTC Complex were a single shared node, the algorithm wouldn't know when a passenger switched lines. A route hopping from Corridor II to III would look like 0 transfers, breaking the `FEWEST_TRANSFERS` mode. By splitting interchanges into line-specific nodes connected by a transfer edge, we can cleanly separate "stop cost" (riding between stations) from "transfer cost" (changing platforms).

**Q: How do you represent direction, and why?**
**A:** Metro lines are bidirectional, so every consecutive stop pair gets two directed edges (`A -> B` and `B -> A`). In the `MetroGraph.addEdge()` builder method, we add the forward edge and immediately add the reverse edge, so we never have to manually add both directions.

**Q: How do you model a station alias (like Tadichetlapalem vs Thatichetlapalem)?**
**A:** Since the alias connects Corridor III's start to Corridor I, we treat it as a physical interchange/transfer edge between the two line-specific nodes (`C3:Thatichetlapalem` → `C1:Tadichetlapalem`) with `stopCost = 0` and `transferCost = 1`. This connects the two corridors in the graph without creating a duplicate station.

**Q: What is the time complexity of BFS on this graph, and what are V and E?**
**A:** Standard BFS is **O(V + E)**. Here, `V` is the number of station-on-line nodes (~58–60 for Visakhapatnam's 54 unique stations), and `E` is the number of adjacent-stop edges (~112–116 directed ride edges) plus the transfer edges (2–3 for interchanges). Because every node and edge is visited once, it's linear in the graph size.

**Q: How do transfer costs differ from stop costs when finding a route?**
**A:** For `FEWEST_STOPS`, a normal ride edge costs `1` and a transfer edge costs `0` (walking across the platform doesn't add a station stop). For `FEWEST_TRANSFERS`, a normal ride edge costs `0` and a transfer edge costs `1`. Because we have two cost fields on `GraphEdge`, we can run the same graph structure for both modes.


## Graph Engine: BFS & 0-1 BFS (Day 9)

**Q: Why use 0-1 BFS instead of plain BFS for FEWEST_STOPS?**
**A:** Edge weights are 0 (transfers) and 1 (rides). Plain BFS treats all edges as equal, so it can pop a node with higher stopCost before a 0-cost update arrives. 0-1 BFS uses a deque — 0-cost edges go to the front, 1-cost to the back — keeping the queue ordered by distance. It guarantees minimum total stopCost in O(V + E), faster than Dijkstra's O((V+E) log V).

**Q: How does early exit work in 0-1 BFS?**
**A:** Because the deque is ordered by distance, the first time we pop a node, its distance is final. So when we pop `end`, no later path can beat it — we can break. If we wanted to be extra safe we could process the whole queue, but it's unnecessary.

**Q: How does path reconstruction work?**
**A:** Keep a `cameFrom` map: child -> parent. When `end` is reached, walk backwards via `cameFrom` to `start`, collect nodes, then `Collections.reverse`. If `end` isn't in `cameFrom`, there was no path — return empty.

**Q: Why does `GraphNode` being a Java `record` matter for HashMap/Set?**
**A:** Records auto-generate `equals()` and `hashCode()` based on all components. So `new GraphNode("RTC Complex","II")` equals any other instance with the same station+line. That's essential because we use GraphNode as a Map key for `dist` and `cameFrom`, and as a Set element for visited nodes.

**Q: Why do we split RTC Complex into II and III nodes in the graph?**
**A:** A single "RTC Complex" node would make the transfer free (0 cost) — the router couldn't tell you changed lines. Splitting into `(RTC Complex, II)` and `(RTC Complex, III)` with an explicit transfer edge lets us attach separate stopCost and transferCost, which is the whole point of FEWEST_TRANSFERS and FEWEST_STOPS being different modes.

**Q: What's the counterexample where plain BFS would pick a more expensive path?**
**A:** Suppose at node A there's a 0-cost transfer to B, and B has a 1-cost ride to C; while A also has a 1-cost ride to D, and D has a 1-cost ride to C. Plain BFS could enqueue C via A→D→C (distance 2) before processing A→B (distance 0+1=1) — because BFS's queue ordering doesn't account for edge weight. 0-1 BFS always dequeues the lower-distance node first, so it finds cost 1. (For our metro graph, transfers = 0 stopCost, so plain BFS could choose a route with more actual station stops if it happened to enter a 1-cost chain first.)

**Q: Why keep `MetroGraph` plain Java (no Spring) at this stage?**
**A:** To isolate algorithm bugs from framework bugs. The graph builder and BFS are pure logic — they don't need DB or Spring context to test. On Day 13 we'll wire `RouteFinder` into a Spring service, but the algorithm itself stays pure and unit-tested.

## Day 10 — FEWEST_TRANSFERS

**Q: How do you support two different route modes (fewest stops vs fewest transfers) on the same graph?**
**A:** We keep the same graph structure and the same 0-1 BFS algorithm, but swap the edge weight field. `GraphEdge` carries both `stopCost` and `transferCost`. `findFewestStops` relaxes using `e.stopCost()`, while `findFewestTransfers` relaxes using `e.transferCost()`. No second graph is built.

**Q: Why does 0-1 BFS still work for FEWEST_TRANSFERS?**
**A:** Because `transferCost` is also binary: 0 for riding between stations, 1 for changing lines. 0-1 BFS requires edge weights of exactly 0 or 1, which holds here. It runs in O(V+E), faster than Dijkstra's O((V+E) log V).

**Q: If two routes have the same number of transfers, does your FEWEST_TRANSFERS pick the one with fewer stops?**
**A:** Not strictly in v1. Our 0-1 BFS minimizes transfer cost only; ties are broken by traversal order. To guarantee "fewest transfers, then fewest stops", we would store a lexicographic pair `(transfers, stops)` as the distance. We documented this as a v1 limitation; adding the pair tie-breaker is a small extension.

**Q: Give a real-world case where FEWEST_STOPS and FEWEST_TRANSFERS give different answers.**
**A:** Suppose a passenger wants to go from A to C. Route 1 is on one line: A → X → Y → C (3 stops, 0 transfers). Route 2 goes A → B (1 stop), transfer, B → C (1 stop) = 2 stops, 1 transfer. FEWEST_STOPS picks Route 2 (2 < 3), FEWEST_TRANSFERS picks Route 1 (0 < 1). Both are valid answers for different user priorities. (In our Visakhapatnam v1 network, because Corridors II and III only intersect at RTC Complex, many queries produce the same path in both modes — but the algorithm handles both.)

## Day 11 — Route by Station (Dijkstra + tie-break)

**Q: Why is the route query by station, not by (station, line) node?**
**A:** Passengers think in stations, not lines. A query from `Gurudwara` to `RTC Complex` should let you board any line at Gurudwara and get off at any line at RTC Complex without paying fake endpoint transfers. The graph still uses line-specific nodes internally so mid-route transfers cost something, but the query layer seeds all `(startStation, line)` nodes at distance 0 (multi-source) and stops when any `(endStation, line)` is popped (multi-target). Boarding and alighting are free.

**Q: Why Dijkstra now instead of 0-1 BFS?**
**A:** Because of the tie-break and two-dimensional cost. We minimize a lexicographic pair `(primary, secondary)` — e.g. `(stops, transfers)` for FEWEST_STOPS and `(transfers, stops)` for FEWEST_TRANSFERS. Edge weights become pairs, not 0/1, so 0-1 BFS (which requires binary weights) no longer applies. Dijkstra with a `PriorityQueue` and a `PathCost.compareTo` comparator handles it cleanly. Complexity O((V+E) log V) — for our ~60 nodes / ~120 edges, sub-millisecond.

**Q: How do you handle stale priority-queue entries?**
**A:** Dijkstra's lazy-deletion: when we pop `(node, cost)`, if `cost > best.get(node)`, we skip it. Relaxed nodes may be inserted multiple times with different costs; only the smallest-cost entry matters.

**Q: How does multi-source work in path reconstruction?**
**A:** All start nodes are seeded with `cameFrom` absent (no parent). When we pop any end node, walk `cameFrom` backward until a node with no parent — that's the chosen start node. The path is reversed and returned. This handles start-station-has-multiple-lines and end-station-has-multiple-lines naturally.

**Q: How do you build the graph from the database?**
**A:** For each line in the version, fetch `line_station` rows ordered by `sequence_no`, add bidirectional `addEdge(stop_i, stop_{i+1}, stopCost=1, transferCost=0)`. Then, for every pair of lines that share a physical station (found by comparing their station-id sets), add a transfer edge `addEdge((station, line1), (station, line2), stopCost=0, transferCost=1)`. Multiple lines at one station get pairwise transfer edges — 3 lines → 3 edges at that station.

**Q: Why is `PathCost` a record with `compareTo`?**
**A:** It's a value object representing two costs lexicographically. Records give free `equals`/`hashCode`/`toString`; `compareTo` makes it sortable for the priority queue. `plus` combines two costs. The primary field is what the mode minimizes; the secondary breaks ties.

## Day 13 — Fare & Travel-time Estimates

**Q: Why do you have a `fare_rule` table instead of hard-coding fares?**
**A:** No official fare exists for the planned Visakhapatnam network. We seed example slab amounts marked `source = ASSUMED` and allow admin editing (Day 15+). This keeps the estimation editable and honest: the app clearly says "Estimated fare — assumption, not official."

**Q: How does `estimateFare` pick an amount?**
**A:** It looks at `totalStops` and finds the `fare_rule` row where `min_stops <= totalStops <= max_stops`, returns `amount` with the currency from that row. If no slab matches (e.g. more stops than the last slab's max), we fall back to the last slab's amount; if there are no rules at all, fare = `0.00`. Every returned fare has `basis = "ASSUMED"` and a note that says it's an assumption.

**Q: How does the time estimate work?**
**A:** `totalStops * minutesPerStop + totalTransfers * minutesPerTransfer`, read from the `travel_time_setting` row for the version. Defaults are 3 min/stop and 5 min/transfer if the row is missing. The result carries `basis = "ASSUMED"` and a note.

**Q: Where does `Stop.stationId` come from now?**
**A:** `CachedGraph.nodesByStationId` maps `stationId → Set<GraphNode>`. In `toResult`, we build a reverse index `GraphNode → stationId` once, then for each path node look it up and set the Stop's stationId. Before Day 13, Stop had only the station name; now the client gets the station id for linking to station detail pages.

**Q: Why is `Stop.sequence` continuous across legs (1..n) and not 1..leg_length per leg?**
**A:** `sequence` is the user-facing position in the whole journey. On the schematic diagram (Day 25), stops are listed top-to-bottom in overall order. If the user sees `1, 2, 3` on leg 1 and `4, 5` on leg 2, the transfer point at end of leg 1 shows stop 3 and start of leg 2 shows stop 4 — continuous and easy to count.

## Day 14 — Version Lifecycle, Immutability, Audit

**Q: How do you guarantee published plan versions never change?**
**A:** Admin mutation services call `AdminVersionService.assertDraft(version)` before any write. If `version.status != DRAFT`, it throws 409 Conflict. There's no code path that can mutate a PUBLISHED version (we also skip DB triggers — simpler and testable). Combined with Flyway-migrated schema, immutable versions are guaranteed.

**Q: Why clone instead of editing a published version?**
**A:** Immutable published data is a core requirement for the project — compare view (Day 20) relies on stable snapshots. Editing published would lose history and break comparisons. Clone creates a new DRAFT (origin SCENARIO) with copied lines/line_stations/fare/time settings; you edit the DRAFT; publish creates a new frozen version.

**Q: What does publish validate, and why?**
**A:** Every line has ≥ 2 stations (a 1-station line is not a route); sequence_no is continuous from 1 (guarantees a valid path); no orphan line_station (FK already enforces station exists, but we also check the station is in the same city as the version via FK on station.city_id — Day 4 schema enforces this). On any failure, publish returns 400 with the list of problems (not a silent partial publish).

**Q: How does optimistic locking work here?**
**A:** `PlanVersion.rowVersion` is `@Version` (Hibernate/JPA). Every `save()` increments it. If two admins load the same draft and both save, the second save throws `OptimisticLockException` (mapped to 409 by our exception handler). We also have an explicit "already PUBLISHED" guard for the publish flow.

**Q: Why an audit log table instead of log files?**
**A:** Structured, queryable, filterable by version/user/time. Interviewers ask "who changed what" — a log file can't answer that. We store `(user_id, action, entity_type, entity_id, version_id, details, created_at)` and expose paginated GET /api/admin/audit. Useful for compliance and debugging.

## Day 15 — Admin CRUD & Immutability

**Q: How do you ensure a published version can't be edited?**
**A:** Every AdminCrudService method begins with `requireDraftVersion(versionId)`, which loads the version and calls `AdminVersionService.assertDraft(v)` → throws 409 if `v.status != DRAFT`. No controller bypasses the service, so no admin write path can touch a PUBLISHED version.

**Q: Why reject deleting a station that is used on a line?**
**A:** A line_station row has `ON DELETE RESTRICT` on `station_id` in the schema, so the DB would throw FK violation. We pre-check via `existsByStationId` and return 409 with a clear message ("Station is used on one or more lines"). Alternative (not chosen for v1): cascade — but silent cascade would delete a stop from a route without warning.

**Q: How does reorder work transactionally?**
**A:** Validate first (≥2 ids, no duplicates, all exist, all in the version's city). Then inside `@Transactional`: `deleteByLineId(lineId)` removes all line_station rows for that line; loop inserts new ones with `sequence_no = 1..n`. If any insert fails, the whole transaction rolls back — no partial state. Cache is evicted after success.

**Q: Why do stations live at city level, not per version?**
**A:** A station is a physical place (a neighborhood). Two versions of the same city (older 4-corridor plan, what-if scenario) should refer to the same station identity — otherwise the compare view couldn't say "this station exists in both plans". So `station` has `city_id`, and `line_station` (per version, via `line` → `version`) decides which stations are in which plan.

**Q: How do you ensure an alias doesn't break graph identity?**
**A:** We normalize alias and check it does not match another station's `normalized_name` in the same city (`existsByCityIdAndNormalizedName`), and is unique per station (`existsByStationIdAndAliasName`). This way alias lookup is unambiguous; adding an alias that duplicated a canonical name would create two physical stations competing for the same name — confusing for route search.