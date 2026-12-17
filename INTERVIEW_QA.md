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