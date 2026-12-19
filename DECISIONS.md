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
  - Tampered token → 401 ✅
  - Wrong password → 401 ✅
  - Unknown email → 401, same empty body as wrong password ✅ (no enumeration)
  - Deleted-user token → 401 ✅ (UsernameNotFoundException caught)
  - PASSENGER token → /api/auth/me → 200 ✅
  - PASSENGER token → /api/admin/anything → [fill: 403? 401?]
  - Valid token → /api/does-not-exist → [fill: 404? 401?]
  - Missing JWT_SECRET at startup → [fill: fails? starts?]
  - Missing JWT_SECRET at startup → startup fails with "Could not resolve placeholder 'JWT_SECRET'" (fail-fast, expected). ✅
- Decision:
  1. AdminSeeder uses @Value("${ADMIN_EMAIL:}") and @Value("${ADMIN_PASSWORD:}") — works with Eclipse -D and Render env vars.
  2. JwtAuthenticationFilter catches JwtException | IllegalArgumentException | UsernameNotFoundException → anonymous/401; DataAccessException → 503 JSON written directly in filter (not via /error).
  3. RegisterRequest: @NotBlank @Email, @Size(min=8, max=72); LoginRequest: @NotBlank; login uses @Valid.
  4. Emails normalized (trim + lowercase) in register, login, seeder.
  5. Deferred to Day 7: one error JSON shape in GlobalExceptionHandler + entryPoint/accessDeniedHandler; public read rules; CORS.
  6. Kept allow-list catch approach. Noted CannotCreateTransactionException is not DataAccessException (future hardening). Token revocation and login rate limiting documented under README limitations.

  ## Day 7 — Checkpoint Decision
- Continue Planned Metro Journey Planner (do not switch to college complaint system).
- Reason: verified domain data (AMRC source, DDL, importer), working security + read APIs, unique features (versions, compare, route search) still ahead in Days 8–20. Switching now would waste 7 days of verified work.
- Next: Day 8–14 graph engine (BFS, transfers) guided; then minimal React + deploy so a basic version is live early.