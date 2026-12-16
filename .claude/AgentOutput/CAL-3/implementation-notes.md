# Implementation Notes: CAL-3 - Add a new number and name to the database

## 0. Document Control
- Run ID / artifact directory: `CAL-3` / `.claude/AgentOutput/CAL-3/`
- Stage: 5 - Implementation (agent: implementation-agent, 2026-12-17), branch `feature/CAL-3`
- Authority: the user's message in the orchestrator session on 2026-12-17: "I've reviewed impl-plan.md for CAL-3. APPROVE. Proceed to the next stage - Stage 5, Implementation." (approves `impl-plan.md` and starts Stage 5 only; relayed by the orchestrator; this agent does not itself claim approval of anything).
- **Approval Status: APPROVED (Stage 5) by the user on 2026-12-17.** Evidence: user message "proceed to the next stage", in reply to the orchestrator's Stage 5 approval request. Scope: Stage 5 output and the go-ahead for Stage 6 only; no commit, push, PR, Jira or Confluence authorisation. Nothing has been committed, pushed, merged or published; no Jira or Confluence write was made. All new files are untracked.
- Scope: TASK-001 to TASK-017 of `impl-plan.md`. OQ-1..OQ-6 kept their planner defaults (Gherkin and Playwright authored in Stage 5; DR-1 as three regions).

## 1. Pre-edit checks (TASK-001)
`git status` and branch were checked before any edit. Branch `feature/CAL-3`. Pre-existing changes, none touched by this stage:
- modified: `.claude/AgentOutput/CAL-3/requirements.md`
- untracked: `.claude/AgentOutput/CAL-3/architecture.md`, `design-review.md`, `impl-plan.md`, `workflow-session.json`

`requirements.md`, `architecture.md`, `design-review.md`, `impl-plan.md`, `workflow-session.json`, `CLAUDE.md`, `.claude/config`, agent definitions and hooks were not modified. Toolchain observed: JDK Temurin 21.0.13, Maven 3.9.16, Node 22.23.4.

## 2. Task status

| Task | Status | Evidence |
|---|---|---|
| TASK-001 `.gitignore` | Done | Appended `target/`, `dist/`, `*.mv.db`, `*.trace.db`, `test-results/`, `playwright-report/`; existing rules unchanged; no build output appears in `git status` after builds |
| TASK-002 skeleton + spike | Done, spike passed | See section 4; `mvn -B clean verify` green with the context test; Cucumber + Playwright + Chromium actually launched |
| TASK-003 `schema.sql` + `SchemaTest` | Done | 5 tests passed; DDL ran unchanged on H2 (no syntax adjustment, section 5) |
| TASK-004 domain | Done | `PhoneNumber`, `ContactName`, `Messages`; no Spring/SQL/HTTP imports in `domain` |
| TASK-005 domain tests | Done | 29 tests passed (17 + 9 + 3); every architecture 8.3 row has a case |
| TASK-006 repository | Done | Only class with SQL; bound parameters; only `DuplicateKeyException` maps to `DUPLICATE`; no UPDATE/MERGE/upsert (grep checked) |
| TASK-007 repository tests | Done | 8 tests passed, incl. 23505 mapping demonstrated and DR-2 propagation |
| TASK-008 service + tests | Done | 7 tests passed with a stub repository |
| TASK-009 web layer | Done | Only routes: `POST /api/contacts` and static `GET /` (no lookup route) |
| TASK-010 filters | Done | `SecurityHeadersFilter`, `BodySizeLimitFilter` (limit constant `MAX_BODY_BYTES = 16 * 1024` in one place) |
| TASK-011 API integration tests | Done | 38 + 5 (repeated parallel test) + 2 tests passed |
| TASK-012 static UI | Done | `index.html`, `app.js`, `styles.css`; DR-1 resolution in section 3 |
| TASK-013 Gherkin | Done | 3 feature files, 9 scenario definitions (14 executed scenarios incl. Outline rows) |
| TASK-014 Cucumber + Playwright | Done | `scripts/test-e2e.ps1` run: 14 scenarios passed |
| TASK-015 build scripts | Done | `scripts/build.ps1` run; JAR + `BUILD-INFO.json` produced; JAR contents listed |
| TASK-016 README | Done | `README.md`; commands in it were executed (exceptions in section 8) |
| TASK-017 closeout | Done | This file; final full runs in section 6 |

## 3. Decisions

### DR-1 (success vs duplicate regions / test hooks) - resolved
Planner default adopted (OQ-6): three separate elements, only one populated at a time, all cleared at each submit:
- `data-testid="status-message"` - `role="status"`, success text only ("Contact saved")
- `data-testid="duplicate-message"` - `role="alert"`, 409 text only ("This number already exists")
- `data-testid="error-message"` - `role="alert"`, generic network/5xx/413/other failure ("Something went wrong. Please try again.")

Final `data-testid` list: `phone-input`, `name-input`, `save-button`, `status-message`, `duplicate-message`, `error-message`, `number-error`, `name-error`. Field errors use `aria-invalid="true"` and `aria-describedby` set dynamically; the first invalid field gets focus. Elements are hidden with the `hidden` attribute (CSP forbids inline styles). `architecture.md` was not edited.

### DR-2 (non-UNIQUE constraint violations) - resolved
- `JdbcContactRepository.insert` catches only `DuplicateKeyException` (Spring's translation of H2 23505). Any other exception, including a CHECK failure (`DataIntegrityViolationException`), propagates; a comment in the repository and Javadoc on `ContactRepository.insert` say so.
- `GlobalExceptionHandler.handleUnexpected` maps everything else to generic 500 `INTERNAL_ERROR` (explicit comment in the code). Lock timeout / resource failure / query timeout map to 503 `SERVICE_BUSY`.
- Logging: only exception class names (exception and root cause) are logged, never `getMessage()` or the stack trace, because database exception messages can embed the submitted number and name.
- Tests: `JdbcContactRepositoryTest` (9-digit number and empty name bypassing the service throw a non-duplicate exception), `GlobalExceptionHandlerTest` (generic 500, no DB text, and a log-capture assertion that the number, name and DB text are not logged; plus 503 for a lock timeout).

### Other implementation decisions
- Non-string JSON values (R-6): `SaveContactRequest` is `record(Object number, Object name)`; the controller accepts only `String` instances and treats anything else as missing, so numeric/boolean/array/object values give 400 `VALIDATION_ERROR` with no coercion, independent of Jackson's coercion settings. Empty body or JSON `null` also gives 400 `VALIDATION_ERROR`. Bodies that are not a JSON object (`[]`, `"text"`, `42`) or are unparseable give 400 `BAD_REQUEST` (the architecture allows either 400 code).
- `GlobalExceptionHandler` extends `ResponseEntityExceptionHandler` so framework problems such as 404/405 keep Spring's status handling (with Spring's default problem-detail body) and are not turned into 500s by the catch-all handler.
- 413 for chunked bodies: bodies without Content-Length are read up to 16 KB + 1 byte in `BodySizeLimitFilter` and replayed to the chain; a declared Content-Length over the limit is rejected without reading. Both paths are tested.
- Duplicates are decided only by the INSERT hitting the UNIQUE constraint (no SELECT-then-INSERT). `findNameByNumber` exists for CAL-2 and for read-only test checks.
- e2e steps never write to the database; saves go through the UI, and "nothing saved" is asserted by comparing the row count before and after the last save plus `findNameByNumber`. Each scenario uses its own numbers. A hook fails a scenario if the browser logged console errors other than the browser's own "Failed to load resource" line for expected 4xx responses (this is what would surface CSP violations).
- Features are one file per AC (planner default). The whitespace-only-name case is its own scenario because Gherkin table cells cannot hold a whitespace-only value. Scenario 9 (concurrency) is not a UI scenario; it is referenced in a comment in `ac2-duplicate-number.feature` and covered by `ConcurrentSaveIntegrationTest`.
- `@Scope("cucumber-glue")` `ScenarioContext` carries the page and counters between hooks and steps; one headless Chromium per test JVM (`PlaywrightHolder`, `E2E_HEADLESS=false` to watch it).

## 4. Version pins (TASK-002 spike result: PASSED, no fallback used)
Pinned in `pom.xml` / resolved by the Boot BOM (observed with `mvn dependency:tree`):

| Component | Version |
|---|---|
| Spring Boot (parent) | 4.2.0 (Spring Framework 7.1.0, Tomcat 11.0.27, Jackson 3.1.8 `tools.jackson`) |
| Starters | `spring-boot-starter-webmvc`, `spring-boot-starter-jdbc` (Boot 4 name for the MVC starter), `spring-boot-starter-test` |
| H2 (runtime) | 2.5.252 |
| JUnit | Jupiter / Platform 6.1.3 (Boot-managed), `junit-platform-suite` for the Cucumber runner |
| Cucumber-JVM | 8.1.0 (`cucumber-bom` 8.1.0; `cucumber-java`, `cucumber-spring`, `cucumber-junit-platform-engine`) |
| Playwright for Java | 1.66.0 (Chromium downloaded on first run; worked) |
| `build-helper-maven-plugin` | 3.6.1 (new build plugin, planner risk P-1) |
| Java | 21 (`java.version`) |

No Spring Security, Actuator, DevTools, JPA or Lombok. Cucumber 8.1.0 with JUnit 6 prints a non-critical discovery notice only when `cucumber.features` is used; the runner uses `@SelectDirectories` and prints no such notice in the final runs.

## 5. H2 syntax adjustments
None. `schema.sql` is exactly architecture 8.2 (`GENERATED BY DEFAULT AS IDENTITY`, `REGEXP_LIKE`, `TIMESTAMP WITH TIME ZONE`, `CHAR_LENGTH`) and ran on H2 2.5.252 unmodified. The H2 unique violation is translated to `DuplicateKeyException` as assumed (A-7 confirmed by `JdbcContactRepositoryTest.h2UniqueViolationIsTranslatedToDuplicateKeyException`).

## 6. Commands actually run and results
All runs on Windows 11 in `C:\Users\SasikanthReddyA\Documents\claude-capstone`. Counts are from the Maven summary lines.

| Command | Exit | Result |
|---|---|---|
| `mvn -B -q clean verify` (TASK-002, context test only) | 0 | passed |
| `mvn -B -P e2e -Dtest=SpikeE2ETest test` (throwaway Cucumber + Playwright spike, files since deleted) | 0 | first run failed (cucumber-spring needs a `@CucumberContextConfiguration`), second run: 1 scenario passed incl. Chromium launch |
| `mvn -B clean test` (after TASK-008) | 0 | 50 passed |
| `mvn -B clean test` (after web layer) | 0 | 95 passed, 0 failed, 0 skipped |
| `mvn -B -P e2e test` (first full e2e) | 0 | 14 scenarios passed (107 step/hook results `passed` in `cucumber.json`, none other) |
| `scripts\build.ps1` (first attempt) | 1 | **failed**: under `$ErrorActionPreference = 'Stop'` Windows PowerShell 5.1 turned Maven's stderr warning into an error; fixed in the script (judge by exit code) |
| `scripts\build.ps1` (after fix) | 0 | 95 tests passed, BUILD SUCCESS, `dist\caller-identifier-0.1.0.jar` (24,136,900 bytes) and `dist\BUILD-INFO.json` written |
| JAR entry listing via .NET zip | - | 213 entries; none matching `.env*`, `tests/`, `.claude`, `.mcp`, `.git`; app classes, `schema.sql`, `static/*`, `application.properties` present |
| `scripts\run-local.ps1 -Port 18080` + HTTP calls, then process stopped | - | `GET /` 200; `POST` valid 201; same number other name 409; both fields invalid 400 with both errors. This is a pre-Stage-8 sanity check, not the Stage 8 deployment |
| `mvn -B clean verify` (final) | 0 | **95 run, 0 failures, 0 errors, 0 skipped**: ContextLoads 1, ContactName 9, Messages 3, PhoneNumber 17, JdbcContactRepository 8, Schema 5, ContactService 7, ConcurrentSave 5 (RepeatedTest x5), ContactApi 38, GlobalExceptionHandler 2 |
| `scripts\test-e2e.ps1` (final) | 0 | **14 run, 0 failures, 0 errors, 0 skipped** (`RunCucumberE2ETest`) |
| Negative control: one expected message temporarily altered in a feature, `mvn -B -P e2e test` | 1 | 14 run, 1 failure, as expected; the feature was reverted (grep confirmed) |
| `mvn -B -P e2e clean test` (after the revert) | 0 | 14 run, 0 failures |

Passed: everything above marked 0. Failed: only the two intentional/diagnosed items shown (spike config error, PowerShell stderr handling), both fixed. Skipped: none. Not run: see section 8.

The parallel same-number test (10 threads, 5 different spellings of one number) ran 5 times in each of three full-suite executions (about 15 repetitions) with exactly one 201 and nine 409 every time and no flake observed.

## 7. Files created or changed
Changed (tracked): `.gitignore` (+10 lines).

Created (all untracked, none ignored):
- Build/config: `pom.xml`, `src/main/resources/application.properties`, `src/main/resources/schema.sql`
- Main code: `src/main/java/com/calleridentifier/CallerIdentifierApplication.java`; `domain/PhoneNumber.java`, `ContactName.java`, `Messages.java`; `repository/ContactRepository.java`, `JdbcContactRepository.java`; `service/SaveResult.java`, `ContactService.java`; `web/ContactController.java`, `GlobalExceptionHandler.java`, `web/dto/SaveContactRequest.java`, `SaveContactResponse.java`, `ErrorResponse.java`, `web/filter/SecurityHeadersFilter.java`, `BodySizeLimitFilter.java`
- UI: `src/main/resources/static/index.html`, `app.js`, `styles.css`
- Tests: `src/test/java/com/calleridentifier/ContextLoadsTest.java`; `domain/PhoneNumberTest.java`, `ContactNameTest.java`, `MessagesTest.java`; `repository/SchemaTest.java`, `JdbcContactRepositoryTest.java`; `service/ContactServiceTest.java`; `web/ApiTestSupport.java`, `ContactApiIntegrationTest.java`, `ConcurrentSaveIntegrationTest.java`, `GlobalExceptionHandlerTest.java`
- Gherkin: `tests/features/CAL-3/ac1-save-contact.feature`, `ac2-duplicate-number.feature`, `ac3-invalid-input.feature`
- E2E code: `tests/e2e/java/com/calleridentifier/e2e/E2eSpringConfiguration.java`, `PlaywrightHolder.java`, `ScenarioContext.java`, `Hooks.java`, `ContactSteps.java`, `RunCucumberE2ETest.java`
- Scripts/docs: `scripts/build.ps1`, `scripts/run-local.ps1`, `scripts/test-e2e.ps1`, `README.md`, this file

Build output (ignored): `target/`, `dist/`, `test-results/`.

## 8. Deviations from the plan, limitations, not-run items
Deviations (none change an approved decision):
1. New build plugin `build-helper-maven-plugin` 3.6.1 (anticipated as planner risk P-1) to add `tests/e2e/java` as a test source root. The e2e code is compiled in the default build (so it cannot rot unnoticed) but excluded from the default surefire run (`**/e2e/**`); the `e2e` profile runs only `*E2ETest.java`. Surface to Stage 6 dependency review.
2. Extra small files not listed in the plan: `ContextLoadsTest`, `ApiTestSupport`, and the e2e support classes `E2eSpringConfiguration`, `PlaywrightHolder`, `ScenarioContext`, `Hooks`.
3. `GlobalExceptionHandler` extends `ResponseEntityExceptionHandler` (so 404/405 are not turned into 500).
4. Non-object JSON bodies (`[]`, `"text"`, `42`) return 400 `BAD_REQUEST` rather than `VALIDATION_ERROR` (architecture permits either 400).
5. The whitespace-only name case is a separate Gherkin scenario (see section 3).

Known limitations / honest gaps:
- Data is in memory and lost on restart (user-directed); no authentication, loopback bind only; 16 KB body cap (DR-3); NBSP is not treated as whitespace (R-10) - all stated in the README.
- Wireframes W1-W5 were not compared visually and no screenshots were reviewed; the UI behaviour is evidenced by the 14 browser scenarios and `GET /` tests only. Visual quality is unreviewed.
- Chromium only (A-2). Browser-level CSP is covered indirectly (a scenario fails on any non-4xx console error); no dedicated CSP-violation test.
- 503 from a real H2 lock timeout was not provoked; it is tested by throwing `CannotAcquireLockException` from a mocked repository.
- `README.md` configuration overrides `SERVER_ADDRESS` and `SPRING_DATASOURCE_URL` were not individually tested (standard Spring relaxed binding); `SERVER_PORT` was exercised through `run-local.ps1 -Port 18080`.
- The Mockito inline-mock-maker self-attach warning appears in test output (cosmetic; not addressed).
- An initial attempt to run a build script with `-ExecutionPolicy Bypass` was blocked by the session's permission classifier; the scripts were then run without that flag. On a machine whose PowerShell policy blocks local scripts the user may need `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned`; not changed here.
- Git reports that line endings in `.gitignore` will be converted LF to CRLF on next Git touch (repository autocrlf behaviour; not changed).
- Not done, by design (other stages or needing approval): commit/push/PR (OQ-1: `origin` has no `main`, no `gh`/GitHub MCP at preflight), code review comments on a PR (Stage 6), formal verification report and Jira/Confluence links (Stage 7), Stage 8 build/deploy report, Confluence publication, `codemie-claude --agent sdlc-orchestrator` confirmation (OQ-5; not verified from inside this run).
- New test files and all sources are untracked and must be committed with the branch when a commit is authorised (CLAUDE.md section 17 item 5).

## 9. Human approval required
Stage 5 (Implementation) needs explicit approval before Stage 6 (Code Review). No commit, push, PR, Jira write or Confluence publication is authorised by this document; each needs its own explicit authorisation (OQ-4: commit policy still open).
