# Implementation Plan: CAL-3 - Add a new number and name to the database

## 0. Document Control
- Run ID / artifact directory: `CAL-3` / `.claude/AgentOutput/CAL-3/`
- Stage: 4 - Implementation Planning (planner: implementation-planner, 2026-12-16)
- **Approval Status: APPROVED (Stage 4) by the user on 2026-12-17.** Evidence: user message in the orchestrator session: "I've reviewed impl-plan.md for CAL-3. APPROVE. Proceed to the next stage — Stage 5, Implementation." Scope: this plan and the go-ahead for Stage 5 only. It does not authorise any commit, push, PR, Jira write, or Confluence publication, and OQ-1..OQ-6 keep their planner defaults.
- Planning only: no application code, no config, and no other artifact was created or modified by this stage.

Legend: **Verified** = observed in this repository during this stage; **Approved-doc** = stated in an approved Stage 1-3 document; **Proposed** = planner suggestion needing approval; **Not Found** = no evidence.

---

## 1. Context

| Item | Detail |
|---|---|
| Jira | CAL-3 "Story 2: Add a new number and name to the database" (Epic CAL-1; sibling CAL-2 = look up caller by number) |
| Requirements source | `.claude/AgentOutput/CAL-3/requirements.md` - approved 2026-12-16 ("approved") |
| Architecture source | `.claude/AgentOutput/CAL-3/architecture.md` revision 2 - approved 2026-12-16 ("yes approved p1-13", P-14 via Q-5); Spring Boot (Spring Web MVC) on Java 21, Maven, in-memory H2, `JdbcClient`, static HTML/JS UI bundled in the JAR |
| Design review source | `.claude/AgentOutput/CAL-3/design-review.md` - approved 2026-12-16 per `workflow-session.json` ("approved till now"); no blockers; DR-1 and DR-2 (Low) carried to Stage 5 as implementation notes; DR-3 informational/accepted |
| Branch | `feature/CAL-3` (Verified) |

### 1.1 Repository state (Verified, 2026-12-16)
- `git status`: modified `.claude/AgentOutput/CAL-3/requirements.md`; untracked `architecture.md`, `design-review.md`, `workflow-session.json` (all pre-existing workflow artifacts, none to be overwritten by Stage 5).
- Tracked files outside `.claude/`: only `.env.example`, `.gitignore`, `.mcp.json.example`, `CLAUDE.md`.
- **There is no application code**: no `pom.xml`, no `src/`, no `tests/`, no `scripts/`, no `README.md`, no DB scripts, no CI configuration (`.github/` absent). Every file named in this plan is to be created; nothing exists to reuse. `.codemie/` exists and is empty.
- `.gitignore` has secrets, `node_modules/`, `*.log`, `.codemie/AgentOutput/`, `chat.txt`; it lacks `target/`, `dist/`, `*.mv.db`, `*.trace.db`, Playwright output (R-7).
- Toolchain per architecture section 3 (observed in Stage 2, not re-run here): JDK Temurin 21.0.13, Maven 3.9.16, Node 22; no Gradle, no `gh`. Cucumber-JVM, Playwright for Java and Chromium availability: **Not Found / not verified**.
- Workflow preflight per `workflow-session.json`: `origin` reachable but **`main` does not exist on origin**; `gh` not installed; GitHub MCP not found in the orchestrator session. This blocks PR creation (TASK-020), not coding.

---

## 2. Task Breakdown

Priority: P0 = required for AC/FR coverage or a prerequisite of one; P1 = required capstone deliverable (CLAUDE.md section 18) that does not gate behaviour; P2 = nice to have (none proposed).
Status for every task: **Not Started** (nothing implemented). "Test-first" is encouraged where noted but not mandated.

### 2.1 Stage 5 - Implementation (TASK-001 to TASK-017)

| Task ID | Priority | Task | Affected files (all to be created unless noted) | Dependencies | Acceptance criteria / Definition of done | Status |
|---|---|---|---|---|---|---|
| TASK-001 | P0 | Pre-edit checks and `.gitignore` update. Re-run `git status`/branch check, record unrelated changes, confirm plan approval, then add ignore entries before any build | `.gitignore` (modify: append `target/`, `dist/`, `*.mv.db`, `*.trace.db`, Playwright output dirs e.g. `test-results/`, `playwright-report/`) | none (plan approved) | Existing ignore rules unchanged; `git status` shows no build output after TASK-002 build; no secret-like file tracked; pre-edit findings noted for `implementation-notes.md` | Not Started |
| TASK-002 | P0 | Maven project skeleton and **version-compatibility spike** (A-3, R-1, R-9): pick the Boot line (default: current stable at implementation time; architecture saw 4.2.0, 3.x is the stated fallback), resolve starters, `h2`, JUnit/Spring Boot Test, Cucumber-JVM (+ JUnit Platform engine + Spring), Playwright for Java; app class; non-secret config (port, `server.address=127.0.0.1` [P-11], datasource `jdbc:h2:mem:callers;DB_CLOSE_DELAY=-1`, `spring.sql.init.mode=always`, H2 console disabled, `server.error.include-stacktrace=never`, no SQL/param logging); configure extra test source root `tests/e2e/java` and an `e2e` profile that excludes e2e from the default `mvn verify` | `pom.xml`; `src/main/java/com/calleridentifier/CallerIdentifierApplication.java`; `src/main/resources/application.properties` | TASK-001 | `mvn -B clean verify` resolves all dependencies and starts an empty context test green (actual output recorded); Spring Boot line and exact dependency versions pinned and recorded; if resolution/compatibility fails, work **stops and is reported** (see OQ-2); no secret in any file; no Spring Security/Actuator/DevTools/JPA/Lombok dependency | Not Started |
| TASK-003 | P0 | Database script `schema.sql` exactly per architecture 8.2 (table `contacts`, UNIQUE `uq_contacts_phone_number`, CHECKs `ck_contacts_phone_number` and `ck_contacts_name`, `id`, `created_at` per P-13), plus a test proving the DDL runs on H2 | `src/main/resources/schema.sql`; `src/test/java/com/calleridentifier/repository/SchemaTest.java` | TASK-002 | Application context starts and the script is idempotent (`IF NOT EXISTS`); test shows UNIQUE rejects a second identical `phone_number`, CHECK rejects non-10-digit and empty name; any H2 syntax adjustment (`REGEXP_LIKE`, identity column, A-7) is recorded as an implementation decision in `implementation-notes.md` | Not Started |
| TASK-004 | P0 | Domain classes (pure, no Spring): `PhoneNumber.normalize` / `isValidNormalized` (algorithm 8.3: remove `Character.isWhitespace` chars and ASCII `-`, then strip a leading `+91` once, then `[0-9]{10}`), `ContactName.validate` (strip, non-empty), `Messages` (the only home of "Contact saved", "This number already exists", "Phone number: enter a valid 10-digit number", "Name: enter a name", the 400 summary and error-body strings) | `src/main/java/com/calleridentifier/domain/PhoneNumber.java`, `ContactName.java`, `Messages.java` | TASK-002 | Behaviour identical to the 8.3 table; no leading-digit rule; null-safe; strings verbatim from Jira for the two fixed messages; no SQL/HTTP/Spring imports in `domain` | Not Started |
| TASK-005 | P0 | Unit tests for domain: every row of the architecture 8.3 table (incl. `0123456789` valid, `919876543210` invalid, `+91+919876543210` invalid, `+91` invalid, null/empty), name tests (null, empty, spaces, tab, valid, emoji/HTML-looking text kept verbatim, stripping of leading/trailing whitespace [P-6]), `Messages` exact-string assertions | `src/test/java/com/calleridentifier/domain/PhoneNumberTest.java`, `ContactNameTest.java`, `MessagesTest.java` | TASK-004 | All tests pass with actual `mvn` output recorded; each 8.3 row maps to a test case | Not Started |
| TASK-006 | P0 | Repository: `ContactRepository` interface (`insert`, `findNameByNumber`; no update/delete) and `JdbcContactRepository` using `JdbcClient` with bound parameters; `insert` returns `CREATED`, maps `DuplicateKeyException` to `DUPLICATE`, lets all other exceptions propagate; `findNameByNumber` returns `Optional<String>` | `src/main/java/com/calleridentifier/repository/ContactRepository.java`, `JdbcContactRepository.java` | TASK-003 | No string-built SQL; no `UPDATE`/`MERGE`/upsert anywhere (grep-able); only place in the codebase containing SQL; Javadoc/comment states that non-unique constraint violations propagate (DR-2) | Not Started |
| TASK-007 | P0 | Repository integration tests: insert then `findNameByNumber`; second insert of same number returns `DUPLICATE` (same name and different name) and stored name is unchanged; two numbers may share a name (BR-005); confirms the H2 23505 to `DuplicateKeyException` mapping (A-7); **DR-2 test**: calling `insert` with a value that breaks a CHECK (e.g. 9-digit number, bypassing the service) throws a non-`DuplicateKeyException` that propagates (not reported as `DUPLICATE`) | `src/test/java/com/calleridentifier/repository/JdbcContactRepositoryTest.java` | TASK-006 | Tests pass with real execution output; mapping is demonstrated, not assumed | Not Started |
| TASK-008 | P0 | Service layer: `SaveResult` sealed interface (`Saved`, `Invalid`, `Duplicate`) and `ContactService.save` per 8.4: normalise, validate **both** fields (P-4: both errors, number first), return `Invalid` before any write, call `insert` with normalised number and stripped name, map `DUPLICATE` to `Duplicate` | `src/main/java/com/calleridentifier/service/SaveResult.java`, `ContactService.java` | TASK-004, TASK-006 | No SQL or HTTP types in the service; service never inspects the submitted name when deciding duplicate (BR-002); service unit tests (JUnit, fake/stub repository) cover Saved, Invalid number only, Invalid name only, both invalid (no repository call), Duplicate with different name (`src/test/java/com/calleridentifier/service/ContactServiceTest.java`) | Not Started |
| TASK-009 | P0 | Web layer: DTO records (`SaveContactRequest`, `SaveContactResponse`, `ErrorResponse`), `ContactController` (`POST /api/contacts`, `consumes=application/json`, exhaustive `switch` on `SaveResult`), `GlobalExceptionHandler` mapping malformed JSON (400 `BAD_REQUEST`), wrong content type (415), DB unavailable/lock timeout (503), and **everything else including non-unique constraint violations to a generic 500 `INTERNAL_ERROR` with no stack trace or DB text, logged without request body or PII (DR-2)**. Non-string/missing/null JSON values must yield 400 `VALIDATION_ERROR` (preferred) and never 500 (R-6) | `src/main/java/com/calleridentifier/web/ContactController.java`, `GlobalExceptionHandler.java`, `web/dto/SaveContactRequest.java`, `SaveContactResponse.java`, `ErrorResponse.java` | TASK-008 | Status codes and JSON bodies match architecture 8.6 exactly (201 / 400 / 409 / 413 / 415 / 500 / 503); explicit statement of the DR-2 fall-through is present in a code comment on the handler; no routes other than `POST /api/contacts` and static `GET /` (no lookup route, P-14) | Not Started |
| TASK-010 | P1 | Servlet filters: `SecurityHeadersFilter` (CSP `default-src 'self'; script-src 'self'; style-src 'self'; object-src 'none'; base-uri 'none'; frame-ancestors 'none'`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer`) and `BodySizeLimitFilter` (16 KB: Content-Length check plus counting wrapper for chunked bodies; returns the 413 `PAYLOAD_TOO_LARGE` JSON body) | `src/main/java/com/calleridentifier/web/filter/SecurityHeadersFilter.java`, `BodySizeLimitFilter.java` | TASK-002 (verified together with TASK-009 in TASK-011) | Filters registered by Spring Boot component scan/config; headers present on both static and API responses; oversize body rejected without reaching the controller; limit value lives in one constant/property | Not Started |
| TASK-011 | P0 | API integration tests (`@SpringBootTest` random port, real HTTP, read-only `JdbcClient`/repository checks): 201 body and stored normalised row; formatted-then-plain duplicate -> 409; same number/different name -> 409 and stored name unchanged; invalid-number matrix (letters, 9 digits, 11 digits, empty, `919876543210`) -> 400 with `errors.number` only and zero rows; empty and whitespace-only name -> 400 `errors.name`; both invalid -> both errors; `0123456789` accepted; missing/null/numeric JSON values and non-object body never give 500 (R-6); malformed JSON -> 400; wrong Content-Type -> 415; body over 16 KB -> 413; security headers present; **parallel same-number POSTs (e.g. 10 threads, differing names): exactly one 201, the rest 409, exactly one row (P-5, scenario 9)**; **DR-2 handler test**: a `DataIntegrityViolationException` that is not a duplicate yields generic 500 `INTERNAL_ERROR` with no DB message | `src/test/java/com/calleridentifier/web/ContactApiIntegrationTest.java`, `ConcurrentSaveIntegrationTest.java`, `GlobalExceptionHandlerTest.java` | TASK-009, TASK-010 | All pass with recorded actual output; concurrency test deterministic (latch-started threads) and run several times without flake; response JSON compared against 8.6 | Not Started |
| TASK-012 | P0 | Static UI: `index.html` (form `novalidate`, fields "Phone number" `type=text inputmode=tel autocomplete=off`, "Name", **Save** button, no inline script/style), `app.js` (fetch POST, disable button during request, all text via `textContent`, 201 -> success + clear fields + focus phone; 409 -> duplicate message, values kept; 400 -> per-field messages with `aria-describedby`/`aria-invalid`, focus first invalid, values kept; network/5xx -> generic error; clear prior messages on each submit), `styles.css`. **DR-1 decision recorded here** (see section 4.1) | `src/main/resources/static/index.html`, `app.js`, `styles.css` | TASK-009 | Wireframes W1-W5 reproducible by hand; stable `data-testid` hooks `phone-input`, `name-input`, `save-button`, `status-message`, `number-error`, `name-error` plus the DR-1 resolution; no client-side format validation; page loads under the CSP with no console errors; `GET /` returns 200 | Not Started |
| TASK-013 | P0 | Gherkin features for the 9 scenarios in architecture section 12 (scenario 9, concurrency, stays integration-level and is referenced, not run through the UI), tagged with FR/BR/AC IDs; Scenario Outline for invalid numbers | `tests/features/CAL-3/save-contact.feature` (single file, or split e.g. `duplicate-contact.feature`, `invalid-input.feature`; planner default = one file per AC: `ac1-save-contact.feature`, `ac2-duplicate-number.feature`, `ac3-invalid-input.feature`) | TASK-001 (wording only; can start in parallel with code) | Valid Gherkin; every scenario tagged (`@AC-CAL3-1`, `@FR-004`, ...); exact strings "Contact saved" / "This number already exists" appear verbatim; each AC covered by at least one scenario; no step requires a lookup UI (FR-003 is evidenced by the read-only DB check, P-14) | Not Started |
| TASK-014 | P0 | Cucumber-JVM + Playwright-for-Java step definitions and runner in the same JVM as the app (Q-7): start app on random port, launch Chromium, drive the form via the `data-testid` hooks, after each UI save assert the stored name with a read-only `findNameByNumber`/`JdbcClient` check, row-count assertions for "nothing saved"; unique numbers per scenario; `scripts/test-e2e.ps1` (browser install + `mvn -P e2e ...`); Playwright output dirs git-ignored | `tests/e2e/java/com/calleridentifier/e2e/**` (steps, Spring/Cucumber config, runner, hooks), `scripts/test-e2e.ps1`; `pom.xml` (modify: e2e profile, `cucumber.features=tests/features/CAL-3`) | TASK-011, TASK-012, TASK-013 | `scripts/test-e2e.ps1` runs all UI scenarios green with actual output captured under an ignored/report dir; Chromium download works or the blocker is reported (A-4, R-1); fallback if Cucumber/Playwright incompatible is plain JUnit 5 + Playwright with tag-mirrored scenarios (needs OQ-2 confirmation before switching) | Not Started |
| TASK-015 | P1 | Build scripts: `scripts/build.ps1` (`mvn -B clean package`, copy executable JAR to `dist/`, write `dist/BUILD-INFO.json` with version, git SHA, UTC time, no secrets) and `scripts/run-local.ps1` (`java -jar dist\caller-identifier-<version>.jar`, port via `SERVER_PORT`, default `127.0.0.1:8080`) | `scripts/build.ps1`, `scripts/run-local.ps1`; `pom.xml` (modify: `spring-boot-maven-plugin` repackage, final name/version) | TASK-002, TASK-011 | `scripts/build.ps1` actually run: produces JAR and `BUILD-INFO.json`; JAR contains no `.env*`, `tests/`, `.claude/` (checked by listing the JAR); `dist/` ignored by git; scripts fail non-zero on error; artefact name `caller-identifier-<version>.jar` (architecture 13) | Not Started |
| TASK-016 | P1 | `README.md` in repo root: purpose, prerequisites (JDK 21, Maven), run, test (`mvn -B clean verify`, `scripts/test-e2e.ps1`), build, configuration (port, bind address), API summary, **warning that all data is lost on restart (P-8/R-2) and no authentication/localhost-only bind (R-5)**, link to artifacts/Gherkin location, CAL-2 shared-seam note | `README.md` | TASK-014, TASK-015 | Every command in the README has actually been executed; no secrets; warnings present; states that Confluence holds FRD/architecture/design/wireframes only after separately approved publication | Not Started |
| TASK-017 | P0 | Stage 5 closeout: full `mvn -B clean verify` and e2e run with actual results, final `git status` review (new test files present, build output ignored), write `implementation-notes.md` (files changed, decisions incl. **DR-1 and DR-2 resolutions**, version pins, H2 syntax adjustments, deviations from this plan, tests run with real results, failures/skips honestly reported), request Stage 5 approval | `.claude/AgentOutput/CAL-3/implementation-notes.md` | TASK-001..TASK-016 | Notes list actual executed commands and results; deviations stated explicitly or "none"; no commit/push done without explicit authorisation (OQ-4) | Not Started |

### 2.2 Later-stage tasks (owned by other stages; listed so deliverables are not lost)

| Task ID | Priority | Task | Affected files | Dependencies | Acceptance criteria / DoD | Status |
|---|---|---|---|---|---|---|
| TASK-018 | P1 | Stage 6 Code Review: review all changed files against `sdlc-config.json` areas (Correctness, Security, Error handling, Test coverage, Code clarity, DRY, Dependency safety - incl. the pinned Cucumber/Playwright/Boot/H2 versions); post findings as PR comments **only if a PR exists and posting is authorised** | `.claude/AgentOutput/CAL-3/code-review.md`; PR comments (external) | TASK-017 (approved); PR existence for the comment part | Findings with severity and resolution status; comment posting reported as done or blocked, never claimed without evidence | Not Started - gated |
| TASK-019 | P0 | Stage 7 Verification: execute unit/integration and Gherkin/Playwright suites, store the report; link results from Jira/Confluence only after separate approval of those writes | `.claude/AgentOutput/CAL-3/verification-report.md`; test report output (location decided at Stage 7, git-ignored raw output vs committed summary); `tests/features/CAL-3/*.feature` and `tests/e2e/` may be extended | TASK-018 | Passed/failed/skipped/not-run reported separately with actual evidence; AC-CAL3-1..3 each shown as verified or not | Not Started - gated |
| TASK-020 | P0 | Stage 8 Build / PR / local deploy: run `scripts/build.ps1`, deploy locally via `scripts/run-local.ps1`, smoke check (`GET /` 200; `POST /api/contacts` 201 round trip; duplicate 409), PR summary, commit recommendations, PR creation with `[AI-Generated]` title prefix and `ai-generated` label (verify both on the created PR), secret scan of commits before any push; Confluence publication of FRD/architecture/design/wireframes (A-6, Q-3) only with explicit approval | `.claude/AgentOutput/CAL-3/pr-summary.md`; `dist/` artefact (not committed) | TASK-019 | Report what actually ran; PR actually created or the blocker stated (origin has no `main`; `gh`/GitHub MCP unavailable at preflight); agents never merge | Not Started - gated |

---

## 3. Dependency Order

Linear critical path with parallelisable items marked.

1. TASK-001
2. TASK-002 (spike; gates everything else)
3. TASK-003; TASK-004 (parallel after TASK-002); TASK-013 (can run in parallel any time after TASK-001)
4. TASK-005 (after 004); TASK-006 (after 003)
5. TASK-007 (after 006); TASK-008 (after 004 and 006); TASK-010 (after 002)
6. TASK-009 (after 008)
7. TASK-011 (after 009 and 010); TASK-012 (after 009)
8. TASK-014 (after 011, 012, 013); TASK-015 (after 002 and 011)
9. TASK-016 (after 014 and 015)
10. TASK-017 (after all of 001-016)
11. Stage gate: Stage 5 approval, then TASK-018 -> TASK-019 -> TASK-020, each behind its own stage approval.

All dependencies reference task IDs defined in section 2.

---

## 4. Carried Design-Review Items (implementation notes, not architecture changes)

### 4.1 DR-1 (Low) - success vs duplicate message regions / test hooks
- **Handled in:** TASK-012 (UI), TASK-014 (steps use the chosen hooks), recorded in TASK-017 `implementation-notes.md`.
- **Planner default (Proposed; implementer may choose either option the review allows):** two separate elements instead of one element whose `role` and text swap, because changing a live region's role after render is unreliable for assistive technology and for deterministic tests: `data-testid="status-message"` (`role="status"`, success text only) and `data-testid="duplicate-message"` (`role="alert"`, the 409 text only), plus `data-testid="error-message"` (`role="alert"`, generic network/5xx failure). Only one is populated at a time; all are cleared at each submit. Step definitions assert "Contact saved" on `status-message` and "This number already exists" on `duplicate-message`.
- Whichever option is chosen, the decision and final `data-testid` list are written to `implementation-notes.md`. `architecture.md` is **not** edited (per design review recommendation).

### 4.2 DR-2 (Low) - non-UNIQUE constraint violations
- **Handled in:** TASK-006 (comment on repository contract), TASK-009 (explicit handler comment/behaviour), TASK-007 and TASK-011 (tests), recorded in TASK-017 notes and mirrored in the README troubleshooting/limitations line.
- **Decision:** only `DuplicateKeyException` (H2 23505) maps to `DUPLICATE`/409. Any other constraint violation (for example a CHECK failure, SQLSTATE 23513) propagates from the repository and is handled by `GlobalExceptionHandler` as the generic 500 `INTERNAL_ERROR`, logged server-side without request data and never leaking stack trace or DB text. Because C5 validation mirrors the CHECKs, this path is unreachable through the service; it is exercised only by tests that bypass the service.
- DR-3 (16 KB cap vs "no length limit") remains accepted; the only plan impact is the 413 test in TASK-011 and the README limitation note.

---

## 5. Blocked Tasks

No Stage 5 task is blocked by a missing human decision, assuming plan approval. Conditional and gated items:

| Task | Blocking item | Exact unblocking condition |
|---|---|---|
| TASK-001..TASK-017 (all Stage 5) | Plan approval | User explicitly approves this `impl-plan.md` (CLAUDE.md sections 8, 9) and, per section 18, Stage 5 is run through `codemie-claude --agent sdlc-orchestrator` (execution-environment note, see OQ-5) |
| TASK-002 / TASK-014 (conditional) | Version incompatibility or blocked Maven Central / Chromium download (A-3, A-4, R-1, R-9) | Spike shows resolvable, compatible pins, or the user approves the stated fallback (Boot 3.x line and/or plain JUnit 5 + Playwright with tag-mirrored features); this is an accepted risk, not a current blocker |
| TASK-018 (PR-comment part) | No PR can exist: `origin` has no `main`, `gh` not installed, GitHub MCP not found at preflight (`workflow-session.json`) | User resolves: `main` pushed to `origin` with authorisation, and `gh auth login` or GitHub MCP available; the review document itself is not blocked |
| TASK-019, TASK-020 | Stage 6/7 approvals; Jira/Confluence writes need explicit approval; commit/push need explicit approval | Each stage approved by the user; each write/push separately authorised |
| Stage 4 deliverable "plan committed and reviewable through a PR" (CLAUDE.md section 18) | Same GitHub blocker plus commit authorisation | Commit authorised (nothing is committed by this stage) and PR path available; does not block Stage 5 coding |

---

## 6. Testing Strategy

| Level | Tasks | Tooling / location | Focus |
|---|---|---|---|
| Unit - domain | TASK-005 | JUnit 5, `src/test/java/.../domain` | 8.3 table, name rules, messages |
| Unit - service | TASK-008 | JUnit 5 + stub repository | outcomes, both-fields-invalid, no write on invalid, name-independent duplicate |
| Schema / repository integration | TASK-003, TASK-007 | `@SpringBootTest`/JDBC, in-memory H2 | DDL runs (A-7), UNIQUE/CHECK enforced, `DuplicateKeyException` mapping, no overwrite, DR-2 propagation |
| API integration | TASK-011 | `@SpringBootTest` random port, real HTTP | all response codes/bodies, normalisation duplicates, JSON edge cases (R-6), 413/415, headers, **parallel same-number saves (scenario 9, P-5)**, DR-2 generic 500 |
| Gherkin / E2E | TASK-013, TASK-014 (authored Stage 5), TASK-019 (executed/reported Stage 7) | `tests/features/CAL-3/*.feature`, Cucumber-JVM + Playwright Chromium in the app JVM, `tests/e2e/java` | scenarios 1-8 through the real form with read-only DB check after each UI save (P-14); `data-testid` hooks |
| Build / smoke | TASK-015, TASK-020 | `scripts/build.ps1`, `scripts/run-local.ps1` | JAR builds, contents clean, app starts, round trip works |

Edge cases explicitly required: number starting 0-5 (valid), whitespace-only name, both fields invalid, `+91` handling (stripped once, only literal `+91`), same number/different name, same name/different numbers, simultaneous saves, oversize/malformed/non-string bodies, NBSP behaviour documented not "fixed" (R-10).

Execution rule: a test is reported passed only with actual run output (CLAUDE.md section 10). Stage 5 tests actually run belong in `implementation-notes.md`; failures are reported, not hidden. New test files must be committed with the branch, not left untracked (CLAUDE.md section 17 item 5).

---

## 7. Requirement Traceability

| Requirement | Implementation tasks | Test / evidence tasks |
|---|---|---|
| FR-001 (accept number + name via UI) | TASK-009, TASK-012 | TASK-011, TASK-013, TASK-014 |
| FR-002 (persist, "Contact saved") | TASK-003, TASK-004 (`Messages`), TASK-006, TASK-008, TASK-009, TASK-012 | TASK-007, TASK-011, TASK-014 (scenario 1) |
| FR-003 (saved number searchable) | TASK-004 (normalise), TASK-006 (`findNameByNumber`) | TASK-007, TASK-014 (read-only DB check, P-14) |
| FR-004 (duplicate rejected, no overwrite) | TASK-003 (UNIQUE), TASK-006, TASK-008, TASK-009, TASK-012 | TASK-003, TASK-007, TASK-011, TASK-014 (scenarios 2, 3) |
| FR-005 (field message, nothing saved) | TASK-004, TASK-008, TASK-009, TASK-012 | TASK-005, TASK-008, TASK-011, TASK-014 (scenarios 4-6) |
| FR-006 (normalise first) | TASK-004 | TASK-005, TASK-011, TASK-014 (scenario 2) |
| BR-001 (identity = normalised number) | TASK-003, TASK-004 | TASK-007, TASK-014 |
| BR-002 (name-independent duplicate, no update path) | TASK-006, TASK-008 | TASK-007, TASK-011, TASK-014 (scenario 3) |
| BR-003 (10 digits, no leading-digit rule) | TASK-003 (CHECK), TASK-004 | TASK-005, TASK-011, TASK-014 (scenarios 4, 7) |
| BR-004 (name non-empty only) | TASK-003 (CHECK), TASK-004 | TASK-005, TASK-011, TASK-014 (scenario 5) |
| BR-005 (name not unique) | TASK-003 (no index on `name`) | TASK-007, TASK-014 (scenario 8) |
| AC-CAL3-1 / 2 / 3 | as FR rows above | TASK-013 (features), TASK-014, TASK-019 |
| NFR-001 (Not Found) | none required | Not Applicable |
| NFR-002 (Not Found, user-directed in-memory H2 / P-8) | TASK-002 (datasource config), TASK-016 (README warning) | Documented limitation; no persistence test |
| NFR-003 (fixed strings, flexible field wording) | TASK-004 (`Messages`, P-3 wording) | TASK-005, TASK-011, TASK-014 exact-string assertions |
| Edge: both invalid (P-4) | TASK-008, TASK-009, TASK-012 | TASK-008, TASK-011, TASK-014 (scenario 6) |
| Edge: concurrent saves (P-5) | TASK-003, TASK-006 | TASK-011 (parallel test) |
| Security (arch. 10), P-9, P-11 | TASK-002 (bind address, error config), TASK-009, TASK-010, TASK-012 | TASK-011 |
| DR-1 | TASK-012 | TASK-014, TASK-017 |
| DR-2 | TASK-006, TASK-009 | TASK-007, TASK-011, TASK-017 |

Architecture components: C1 -> TASK-012; C2 -> TASK-010; C3 -> TASK-009; C4 -> TASK-008; C5 -> TASK-004; C6 -> TASK-006; C7 -> TASK-003 (+TASK-002 config); C8 -> TASK-009; C9 -> TASK-002; C10 -> TASK-015 (+TASK-002 `pom.xml`); C11 -> TASK-005, 007, 008, 011, 013, 014.
Capstone deliverables: README -> TASK-016; DB scripts -> TASK-003; build script/artefact -> TASK-015, TASK-020; Gherkin -> TASK-013; Playwright -> TASK-014; code committed to git -> TASK-017/020 (needs authorisation); code-review comments -> TASK-018; local deploy -> TASK-020; Confluence/Jira writes -> TASK-019/020 (gated, approval required).

---

## 8. Risks, Assumptions, Open Questions

### 8.1 Risks (carried from architecture/design review plus planner observations)
| ID | Risk | Plan response |
|---|---|---|
| R-1/R-9 | Boot 4.x vs Cucumber/Playwright compatibility; starter names differ by line | TASK-002 spike gates all work; stop-and-report rule; 3.x fallback needs user nod (OQ-2) |
| R-2 | Data lost on restart (in-memory H2) | README warning (TASK-016) |
| R-3 | Normalisation drift with CAL-2 | Single `PhoneNumber` class (TASK-004); noted in README |
| R-5 | No authentication | Default bind `127.0.0.1` (TASK-002), README warning |
| R-6 | JSON coercion of non-string values | Explicit test and handler behaviour (TASK-009, TASK-011) |
| R-7 | `.gitignore` gaps | TASK-001 first |
| R-8 | H2 lock timeout -> 503 under extreme concurrency | Covered by parallel test (TASK-011) |
| R-10 | NBSP not treated as whitespace | Documented, not changed |
| P-1 (planner) | Extra test source root outside `src/test/java` and feature path outside resources may need an extra Maven plugin (e.g. build-helper) or `testSourceDirectory`/`cucumber.features` config not named in the approved architecture | Resolve in TASK-002 spike; if a new build plugin is required it is recorded in `implementation-notes.md` and surfaced to Stage 6 dependency review |
| P-2 (planner) | Playwright Chromium download needs network/space; unverified | TASK-014; blocker reported if it fails |
| P-3 (planner) | Scope creep from authoring e2e tests in Stage 5 vs CLAUDE.md placing them in Stage 7 | Default stated in OQ-3 |

### 8.2 Assumptions (unverified)
- A-1..A-7 from architecture section 14.4 stand as written (not re-verified here).
- Base package `com.calleridentifier` and artefact name `caller-identifier` are as shown in architecture 8.1/13 ("proposed", approved with the document).
- The default Maven `verify` excludes browser-based e2e; the `e2e` profile runs it (architecture 13: "separate profile because it needs browsers").
- Windows PowerShell scripts are acceptable for build/run helpers (platform is win32; architecture lists `.ps1` files). A cross-platform shell variant is not planned.
- Existing `.claude/` artifacts and the modified `requirements.md` are left untouched by Stage 5 except via the orchestrator.

### 8.3 Open questions needing a human decision
| ID | Question | Planner default if unanswered | Blocks |
|---|---|---|---|
| OQ-1 | `origin` has no `main`, and neither `gh` nor GitHub MCP is available: how should this be resolved (push `main` to `origin` with your authorisation, install `gh`, or configure GitHub MCP)? Also: authorise committing this plan so it can be reviewed through a PR (CLAUDE.md section 18)? | Nothing committed or pushed | TASK-018 PR comments, TASK-020, plan-via-PR deliverable; not Stage 5 coding |
| OQ-2 | If the TASK-002 spike finds the newest Spring Boot line incompatible with Cucumber-JVM/Playwright for Java, may the implementer fall back to a Boot 3.x line and/or plain JUnit 5 + Playwright with tag-mirrored features (both are stated fallbacks in architecture 6/15)? | Stop and report to the orchestrator for a decision | TASK-002/014 only if the spike fails |
| OQ-3 | Should Gherkin features and Playwright specs be authored in Stage 5 (planner default, TASK-013/014) with Stage 7 executing and extending them, or deferred entirely to Stage 7 as CLAUDE.md section 18 groups them? | Author in Stage 5; execute and report in Stage 7 | Scope placement of TASK-013, TASK-014 |
| OQ-4 | Commit policy for Stage 5: one commit at Stage 5 end, or several (e.g. per logical group)? Either requires explicit authorisation at that time. | Request authorisation at Stage 5 closeout; commits use trailer `Co-Authored-By: Claude Code <noreply@anthropic.com>` | Code-in-git deliverable only |
| OQ-5 | Section 18 asks for Stage 5 to run through `codemie-claude --agent sdlc-orchestrator`. Confirm that is how Stage 5 will be started (this planning run itself was not verified to be through CodeMie). | Orchestrator/user decides at Stage 5 start | None technical |
| OQ-6 | DR-1 UI hook layout: accept planner default (three separate regions `status-message`, `duplicate-message`, `error-message`) or prefer a single swapping element? | Planner default | TASK-012/014 detail only |

None of OQ-1..OQ-6 is a hard blocker for starting Stage 5 after plan approval, except as noted conditionally.

---

## 9. Completeness Check (planner self-verification)
- Every FR-001..006, BR-001..005, AC-CAL3-1..3, NFR-001..003 and the two unresolved-question/edge items is mapped (section 7).
- Every architecture component C1..C11 has an owning task (section 7).
- Tests, documentation (README), DB script, build scripts, Gherkin, Playwright, DR-1 and DR-2 are explicit tasks.
- No task marked complete; nothing implemented; no code written in this stage.
- Verified in this stage: repository inspected with `git status`/`git ls-files`; no application code exists. Not verified: toolchain versions beyond architecture's Stage 2 observations, dependency availability, Chromium download.

## 10. Approval and Readiness

**Status: APPROVED 2026-12-17** (evidence in section 0). The user also directed that Stage 5 begin. This plan does not approve Stage 6 or later stages and authorises no commit, push, PR, Jira write, or Confluence publication. OQ-1..OQ-6 keep their planner defaults unless the user states otherwise; OQ-1 (origin `main`, `gh`/GitHub MCP, commit of the plan) remains unresolved.
