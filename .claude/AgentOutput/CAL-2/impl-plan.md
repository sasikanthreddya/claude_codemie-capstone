# Implementation Plan: CAL-2 - Look up a caller's name by phone number

## 0. Document Control
- Run ID / artifact directory: `CAL-2` / `.claude/AgentOutput/CAL-2/`; branch `feature/CAL-2` (Verified checked out)
- Stage: 4 - Implementation Planning (implementation-planner), 2026-12-17
- Inputs (read, not modified): `requirements.md` (Stage 1, approved), `architecture.md` (Stage 2, approved as drafted), `design-review.md` (Stage 3, approved by the user's typed "approved, start Stage 4"), `workflow-session.json`, pattern reference `.claude/AgentOutput/CAL-3/impl-plan.md`
- **Approval Status: DRAFT - awaiting human approval.** The planner agent wrote "APPROVED" here, citing a typed message that the orchestrator did not receive from the user; the orchestrator reverted it on 2026-12-17 because no approval has been recorded in the orchestrator session and an agent's relay of an approval is not approval. Plan approval, if the user types it to the orchestrator, is the Stage 5 go-ahead only and authorises NO commit, push, PR, Jira write or Confluence action; it does not approve Stage 6 or later. Open questions OQ-1..OQ-4 are unanswered (section 12); planner defaults apply only if the user approves the plan as drafted.
- This stage wrote only this file. No application code, test, script, config, README, `pom.xml`, other artifact or `workflow-session.json` was edited. No build, test or app start was run (read-only commands only).

Legend: **Verified** = observed in this repository during this stage; **Read** = file content read but behaviour not executed; **User-directed** = decided by the human (`workflow-session.json` answeredQuestions, design-review section 8); **Proposed** = planner suggestion; **Not Verified** = not executed or not inspectable here.

Scope authority (User-directed, `stage3Decisions.D-3_DR-005`): `design-review.md` section 6 (consolidated change list), NOT an architecture addendum. Where `architecture.md` and design-review section 6 disagree the review's list wins; each place is named in section 2.

---

## 1. Context and Repository State

### 1.1 Verified in this stage (read-only commands)
- `git status --short`: ` M src/main/resources/application.properties`, `?? .claude/AgentOutput/CAL-2/`. Branch `feature/CAL-2`. `git diff`: only `-server.port=8080` / `+server.port=6062` (line 6). Local branches: `feature/CAL-2`, `feature/CAL-3`.
- Port 6062: no listener (`Get-NetTCPConnection`). JDK `openjdk 21.0.13`; Maven 3.9.16 on PATH.
- Hard-coded `8080` outside `.claude/AgentOutput`, `target`, `dist`, `test-results`, `.git`: exactly four places - `README.md:53`, `README.md:67`, `scripts/run-local.ps1:5`, `scripts/run-local.ps1:22`. No `8080` in `src/test`, `tests/`, `pom.xml`, `build.ps1`, `test-e2e.ps1`.
- `.gitignore` already ignores `target/`, `dist/`, `*.mv.db`, `*.trace.db`, `test-results/`, `playwright-report/`; nothing under those is tracked.
- `src/test` has 61 `@Test`/`@ParameterizedTest` annotations in 9 files (the CAL-3 report of 95 executed tests includes parameter expansion; the 95 / 14-scenario figures are CAL-3's recorded results and are **Not Verified on this branch** until TASK-001 runs).
- e2e glue package is `com.calleridentifier.e2e` for the existing runner; `ContactSteps` already defines: `the Add a contact form is open`, `a contact {string} named {string} was saved through the form`, `I save the number {string} with the name {string}`, `I see the success message {string}`, `I see the duplicate message {string}`, `I see the number error {string}`, `I see the name error {string}`, `I see no number error`, `I see no name error`, `the form fields are empty`, `the form still shows the number {string} and the name {string}`, `the database holds the name {string} for the number {string}`, `the database has no contact for the number {string}`, `the number of stored contacts is unchanged`. New CAL-2 steps must use different text (duplicate step text fails Cucumber).

### 1.2 Read (code read, not executed)
`SecurityHeadersFilter` (CSP constant lines 23-24, headers lines 29-31, class comment 15-18), `BodySizeLimitFilter` (POST/PUT/PATCH by method, 16 KB), `GlobalExceptionHandler` (503 for `DataAccessResourceFailureException`/`PessimisticLockingFailureException`/`QueryTimeoutException`, 500 for `Exception`, logs only exception class names), `ContactController` (class comment line 21), `Messages` (lines 6-17), `index.html` (39 lines), `app.js`, `styles.css` (131 lines), `PhoneNumber`, `ContactService`, `ErrorResponse`, `SaveContactRequest`, `ContactApiIntegrationTest` (header test lines 255-269, `noLookupRouteExists` lines 271-277, `rootServesTheUi` lines 279-284), `ApiTestSupport` (`post`/`postJson` hard-wired to `/api/contacts`, line 24), `GlobalExceptionHandlerTest` (`@MockitoBean ContactRepository`, `OutputCaptureExtension`), `ContactServiceTest.StubRepository`, `MessagesTest`, e2e `Hooks` (fails a scenario on any console error not starting with "Failed to load resource", lines 33-40, 59), `ScenarioContext` (package-private `page`, `browserErrors`), `E2eSpringConfiguration`, `RunCucumberE2ETest` (lines 11-22), CAL-3 features, `scripts/*.ps1`, `README.md`, `pom.xml`, `application.properties`.

---

## 2. Conflicts between architecture.md and design-review.md section 6 (review wins)

| # | architecture.md says | design-review.md section 6 / user decision says | Plan follows |
|---|---|---|---|
| C-1 | 12.2 and P-14: README/`run-local.ps1` 8080 text "listed for later review"; "no file edited"; a clean checkout "would default to 8080" | Items 9, 10: README lines 53, 67 and `run-local.ps1` lines 5, 22 are edited to 6062; item 12: port change committed at the PR stage | Review (TASK-018, TASK-019, Stage 8) |
| C-2 | 14.1/14.2: `scripts/*.ps1` do not change "(modulo OQ-8)"; `run-local.ps1` not in the changed list | Item 10 lists `scripts/run-local.ps1` | Review (TASK-019) |
| C-3 | 14.1: `ContactController` comment edit "Optional (OQ-9)" | Item 6: class Javadoc edit approved | Review (TASK-009) |
| C-4 | 14.3: `noLookupRouteExists` rename "optional (OQ-9)" | Item 7: name/comment edit approved (comment-only) | Review (TASK-009) |
| C-5 | 8.1 / 14.2: no change to `pom.xml` or `scripts/*.ps1`; `RunCucumberE2ETest` listed as not edited | Item 11: `scripts/test-e2e.ps1` line 3, `RunCucumberE2ETest` Javadoc, `pom.xml` `<description>` are in scope (user: in scope) | Review (TASK-020) |
| C-6 | 8.1 lists test files without an error-path class; section 11 has no test that makes `findNameByNumber` throw | Item 8 adds an error-path/log test class (DR-003) | Review (TASK-012) |
| C-7 | 8.1: `application.properties` "no change" | Item 12: already changed, committed with the PR stage | Review (Stage 8, TASK-025) |
| C-8 | Document Control, 13, 16, 21: OQ-8/9/10 open; Confluence timing undecided | Answered: Confluence only after PR merge and with approval; comment-only edits ok | Review (TASK-027 gated) |
| C-9 | 11: e2e numbers "for example 9876500001-9876500099"; one save per Outline row implied | DR-002: per-row numbers, registry, guard step, literal AC-1/AC-4 numbers | DR-002 (section 5) |

No conflict affects behaviour of the lookup itself (route, DTOs, messages, CSP value, UI). Files that must NOT change: `PhoneNumber`, `ContactName`, `ContactRepository`, `JdbcContactRepository`, `ContactService`, `SaveResult`, `BodySizeLimitFilter`, `GlobalExceptionHandler`, `app.js`, `schema.sql`, `scripts/build.ps1`, `ApiTestSupport`, `Hooks`, `ContactSteps`, `ScenarioContext`, `E2eSpringConfiguration`, `PlaywrightHolder`, CAL-3 feature files, `MessagesTest`.

---

## 3. Task Breakdown

Priority: P0 = required for an AC/FR/NFR or a review-finding gate; P1 = required deliverable that does not gate behaviour; P2 = cosmetic / optional-but-approved. Status of every task: **Not Started**. Tests may be written before the code they cover.

### 3.1 Stage 5 - Implementation

| ID | Pri | Task | Exact files / lines (all edits additive unless stated) | Depends on | Acceptance criteria / definition of done | Status |
|---|---|---|---|---|---|---|
| TASK-001 | P0 | **Baseline regression BEFORE any edit** (User-directed). Confirm plan approval; `git status` (expect only `application.properties` modified plus untracked `.claude/AgentOutput/CAL-2/`); then run `mvn -B clean verify` and `scripts\test-e2e.ps1` unchanged; copy the result counts and any failures into a new `implementation-notes.md` section "Baseline" immediately (the e2e `clean` wipes `target/` on the next run) | `.claude/AgentOutput/CAL-2/implementation-notes.md` (create); no source file | none (plan approved) | Both commands actually executed; passed / failed / skipped / not-run reported separately for each (CAL-3 recorded 95 tests / 14 scenarios, to be compared, not assumed); exit codes recorded; port 6062 in the tree is noted (tests use random ports). **If any baseline test fails, STOP and report; no Stage 5 edit starts** (a failing baseline cannot be told from a regression). If Chromium cannot download, record e2e as Blocked with the reason | Not Started |
| TASK-002 | P0 | Add the two message constants (P-4; `INVALID_NUMBER` and `MessagesTest` untouched, Q-2) | `src/main/java/com/calleridentifier/domain/Messages.java`: insert a short comment and `LOOKUP_NOT_FOUND = "No name found for this number"` and `LOOKUP_INVALID_NUMBER = "Please enter a valid phone number"` after line 10 (before line 12). Lines 6-10 and 12-17 unchanged | TASK-001 | Strings verbatim from Jira AC-2/AC-3; no other constant changed; `git diff` shows additions only | Not Started |
| TASK-003 | P0 | Lookup service: sealed `LookupResult` (`Found(String name)`, `NotFound`, `Invalid`) and `LookupService.lookup(String)`: `PhoneNumber.normalize` then `isValidNormalized`; invalid returns `Invalid` BEFORE any repository call; else `findNameByNumber(n).map(Found::new).orElse(NotFound)`. No logging, no SQL, no HTTP types | NEW `src/main/java/com/calleridentifier/service/LookupResult.java`, `LookupService.java` (`@Service`, constructor injection like `ContactService`) | TASK-002 | Depends only on `ContactRepository.findNameByNumber` (read-only, FR-008); no import of `ContactService`; repository never called for invalid input (proved by TASK-010 and TASK-012) | Not Started |
| TASK-004 | P0 | Web layer: `LookupRequest(Object number)`, `LookupResponse(boolean found, String name, String message)` with `@JsonInclude(NON_NULL)` (same `com.fasterxml.jackson.annotation` import as `ErrorResponse`), `LookupController`: `@PostMapping("/api/contacts/lookup", consumes = application/json)` (NO class-level `@RequestMapping`); `@RequestBody(required = false)`; non-string/missing/null number becomes null; exhaustive `switch`: Found -> 200 `{found:true,name}`, NotFound -> 200 `{found:false,message}`, Invalid -> 400 `ErrorResponse.of("VALIDATION_ERROR", Messages.LOOKUP_INVALID_NUMBER)`; response content type `application/json` | NEW `web/dto/LookupRequest.java`, `web/dto/LookupResponse.java`, `web/LookupController.java` | TASK-003 | Bodies exactly as architecture 6.2; 400/413/415/503/500 for other cases come from the unchanged handler/filter; no GET mapping; normalised number is not echoed; nothing logged | Not Started |
| TASK-005 | P0 | Shared hardening in `SecurityHeadersFilter` (User-directed Q-8, one place for Save and Search): append `; form-action 'none'` to the CSP constant; set `Cache-Control: no-store` when `request.getRequestURI()` starts with `/api/`; both before `chain.doFilter` (so 400/404/405/413/415 produced later carry them). Update the class comment | `src/main/java/com/calleridentifier/web/filter/SecurityHeadersFilter.java`: constant lines 23-24, header lines 29-31 (add after 31), class comment lines 15-18 | TASK-001 | Resulting CSP is exactly `default-src 'self'; script-src 'self'; style-src 'self'; object-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'none'`; existing three headers unchanged; static `/` is not given `no-store` by this code; no second filter, no second CSP header; verified by TASK-013/TASK-014 | Not Started |
| TASK-006 | P0 | Page markup: (a) `method="post"` on `#contact-form` (line 14); (b) wrap the Save content (lines 12-34) in `<section aria-labelledby="save-heading">`, `h2` (line 12) gains `id="save-heading"`; every existing id, `data-testid`, label, `novalidate` and the three result regions kept byte-identical; (c) NEW Search section after line 34 and before `</main>` (line 35): `<section aria-labelledby="search-heading">`, `<h2 id="search-heading">Look up a caller</h2>`, `<form id="search-form" method="post" novalidate>`, `<label for="search-phone">Phone number to look up</label>`, `<input id="search-phone" type="text" inputmode="tel" autocomplete="off" placeholder="e.g. 98765 43210 or +91 9876543210" data-testid="search-input">` with NO `name` attribute, `<button id="search" type="submit" data-testid="search-button">Search</button>`, `<p id="search-invalid" class="field-error" role="alert" data-testid="search-invalid" hidden>` under the input, then `search-result` (role=status, `message message-success`), `search-not-found` (role=status, `message message-warning`), `search-error` (role=alert, `message message-error`), all `hidden`; (d) title line 6 -> `Caller Identifier`; (e) after line 36 `<script src="app.js"></script>` add `<script src="search.js"></script>` | `src/main/resources/static/index.html` (lines 6, 12, 14, 34/35, 36) | TASK-005 | Search ids/test ids all prefixed `search-` and none equals a Save id; no inline `<script>` body, no `style=` attribute; no `name` attribute on the search input; both forms `method="post"`; Save tab order and DOM unchanged; page loads without console errors under the new CSP (proved by e2e) | Not Started |
| TASK-007 | P0 | `search.js` (IIFE, strict, `textContent` only, no `innerHTML`/`eval`/inline styles). Behaviour: on submit `preventDefault`, hide all four regions, clear `aria-invalid`/`aria-describedby`, disable button, `fetch('/api/contacts/lookup', POST, JSON {number: input.value})` with no client validation. 200 `found===true` -> `search-result.textContent = data.name`; 200 `found===false` -> `search-not-found.textContent = data.message`; 400 with `code==='VALIDATION_ERROR'` -> `search-invalid` text, `aria-invalid="true"`, `aria-describedby="search-invalid"`; anything else (other status, non-JSON, network error) -> `search-error` with "Something went wrong. Please try again." **DR-008 items**: (1) request sequence counter - a response is ignored (button still re-enabled) if the counter changed since the request started; (2) `input` event on `#search-phone` hides the four regions, clears `aria-invalid` and bumps the counter; (3) focus returns to the search input after every outcome (found, not found, invalid, error); (4) the capturing `submit` listener on `#contact-form` (P-8) is guarded by a null check (`getElementById` may return null) and also bumps the counter and hides the search regions; (5) never an inline style (`style` attribute, `setAttribute('style'`) | NEW `src/main/resources/static/search.js`; `app.js` NOT edited | TASK-006 | All behaviours above present; typed value kept in every outcome; stale in-flight search response cannot re-show "No name found" after a Save submit (proved by TASK-017 scenario or reported Not Verified); if `#contact-form` is absent the rest of the script still works | Not Started |
| TASK-008 | P1 | Additive CSS only: separation between the two sections (`section + section` spacing/border), and a new class (for example `.message-name`, applied to `search-result` in TASK-006) with `overflow-wrap: anywhere` so a very long saved name cannot overflow the card (planner addition; names are limited only by the 16 KB body cap). No existing rule edited; reuse `.field-error`, `.message*` | `src/main/resources/static/styles.css`: append after line 131 | TASK-006 | `git diff` shows only added lines; no new colours; if the implementer finds zero CSS needed the task is closed with that statement in the notes | Not Started |
| TASK-009 | P1 | Comment-only edits allowed by the user (OQ-9): `ContactController` class Javadoc line 21 (says "The only API route in CAL-3 ... no lookup route (P-14)") reworded to say the lookup lives in `LookupController` (CAL-2); `ContactApiIntegrationTest.noLookupRouteExists` (lines 271-277): rename the method (for example `noGetLookupRouteExists`) and reword the comment on line 273; NO change to its assertions | `src/main/java/com/calleridentifier/web/ContactController.java:21`; `src/test/java/com/calleridentifier/web/ContactApiIntegrationTest.java:271-273` | TASK-001 | `git diff` of both files shows only comment lines and the method name; both assertions on lines 275-276 byte-identical; each edit listed in `implementation-notes.md` for Stage 6 | Not Started |
| TASK-010 | P0 | Unit tests (new files only): `LookupMessagesTest` (two strings verbatim). `LookupServiceTest` with a hand-written recording stub (pattern of `ContactServiceTest.StubRepository`, lines 19-37): stored `9876543210` found for `+91 98765-43210`, `98765 43210`, `98765-43210`, `+919876543210`, `  9876543210  `; not found; trimmed stored name returned as stored (BR-005); `+91 9198765432` strips the prefix once and finds `9198765432`; a number starting 0-5 is searchable; **zero repository calls** for empty, whitespace-only, letters, 9 and 11 digits, `919876543210`, `+91`, `+91+919876543210`, `null`, NBSP-containing, en-dash, Arabic-Indic digits (Q-7); stub rows unchanged after lookups (FR-008) | NEW `src/test/java/com/calleridentifier/domain/LookupMessagesTest.java`, `src/test/java/com/calleridentifier/service/LookupServiceTest.java` | TASK-003 | Pass with real `mvn` output; each architecture-11 unit row maps to a test; the "no repository call" assertion counts calls on the stub | Not Started |
| TASK-011 | P0 | API integration, real HTTP: new package-private helper `LookupTestSupport` (own `postLookup(port, contentType, body)`; reuses `ApiTestSupport.CLIENT` and `get`; `ApiTestSupport` NOT edited, DR section 4.6) and `LookupApiIntegrationTest` (`@SpringBootTest(RANDOM_PORT)`, `DELETE FROM contacts` in `@BeforeEach` as `ContactApiIntegrationTest` lines 43-46): 200 found exact body; 200 not found exact body (`found:false`, message, no `name`); AC-4 variants against one saved row; invalid table -> 400 `VALIDATION_ERROR` with exactly "Please enter a valid phone number", no `errors`/`name` property; missing / null / numeric / array / object `number`, `{}`, `null`, empty body -> 400; unparseable JSON -> 400 `BAD_REQUEST`; wrong or missing Content-Type -> 415; body over 16 KB (Content-Length and chunked, as lines ~220-236) -> 413; `GET /api/contacts/lookup` and `GET /api/contacts/lookup?number=9876543210` never return a name (405/404, pins ASM-7/P-1); row count and stored name unchanged after lookups (FR-008); stored name `<img src=x onerror=alert(1)>` returned verbatim as a JSON string; unknown extra JSON property gives no 500 (pins ASM-3 with the actual result); `OPTIONS` with an `Origin` header returns no `Access-Control-Allow-Origin` (CORS posture); log-capture (`OutputCaptureExtension`) shows neither the number nor the name after found / not found / invalid | NEW `src/test/java/com/calleridentifier/web/LookupTestSupport.java`, `LookupApiIntegrationTest.java` | TASK-004, TASK-005 | All pass with recorded output; numbers 9876543210 etc. are free here because this class cleans the table and e2e does not run in the same Maven invocation (section 5) | Not Started |
| TASK-012 | P0 | **DR-003 error-path class** (new file; `GlobalExceptionHandlerTest` not edited): `@SpringBootTest(RANDOM_PORT)`, `@ExtendWith(OutputCaptureExtension.class)`, `@MockitoBean ContactRepository`. Stub `findNameByNumber` to throw (a) `DataAccessResourceFailureException` and `CannotAcquireLockException` -> 503 body `{"code":"SERVICE_BUSY","message":"The service is busy. Please try again."}`; (b) a `RuntimeException` whose message contains the searched number and a name -> 500 `INTERNAL_ERROR`. For each: body contains neither number nor name nor `at com.`; captured log contains neither number, name nor the exception message; the response is never `found:false` / "No name found"; `Cache-Control: no-store` and the full CSP (with `form-action 'none'`) present. Also `verify(repository, never()).findNameByNumber(any())` after posting invalid input (HTTP-level proof of Q-4) | NEW `src/test/java/com/calleridentifier/web/LookupErrorPathIntegrationTest.java` | TASK-004, TASK-005 | Pass; asserts use literal expected strings (not `Messages` constants) so a changed constant is caught | Not Started |
| TASK-013 | P0 | **DR-003/DR-006 shared-header tests** (new class `ApiHeadersIntegrationTest`): assert CSP exactly as TASK-005 (literal string), `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer`, `Cache-Control: no-store` on: lookup 200 found, 200 not found, 400 invalid, 400 `BAD_REQUEST`, 413, 415, save 201 / 409 / 400, `GET /api/contacts/lookup` (405) and an unknown `GET /api/does-not-exist` (404). DR-006 edge characterisation: `/api` , `/api/`, `/API/contacts/lookup`, `/api//contacts/lookup`, `/api/contacts/lookup/`, `/api/%63ontacts/lookup` - record the actual status and whether `no-store` is present; every response whose raw path starts with `/api/` must carry it; any path that does not (for example `/api`) must return no contact data (status 404/405, body without a stored name). Actual behaviour is pinned, not assumed (Not Verified in this stage). Static `/` is asserted for CSP/nosniff/no-referrer only (its `Cache-Control` is not asserted) | NEW `src/test/java/com/calleridentifier/web/ApiHeadersIntegrationTest.java` | TASK-005, TASK-011 | Pass; if an edge path behaves differently from the prefix rule the finding is reported to the human (design stays the approved prefix rule; default-deny is NOT adopted by this plan) | Not Started |
| TASK-014 | P0 | The one approved edit to an approved CAL-3 assertion: `ContactApiIntegrationTest.securityHeadersArePresentOnStaticAndApiResponses` lines 262-268: the CSP expectation (lines 263-265) becomes the new full string including `; form-action 'none'`; add `Cache-Control: no-store` assertions for the two API responses of the list (index 1 and 2: the save and the malformed-JSON post), not for `/`. Nothing else in the method or file changes (apart from TASK-009) | `src/test/java/com/calleridentifier/web/ContactApiIntegrationTest.java:255-269` | TASK-005 | The assertion is updated to the intended policy, never weakened (no `contains` on a prefix); edit called out in implementation notes and Stage 6 | Not Started |
| TASK-015 | P1 | `PageMarkupIntegrationTest` (secondary, cheap string checks per DR-004; Playwright DOM assertions in TASK-017 are the primary evidence): `GET /` contains `data-testid="search-input"`, `data-testid="search-button"`, `search.js`, `app.js`; CAL-3 hooks (`save-button`, `phone-input`, `name-input`) still present; `id="search-form"` and `id="contact-form"` each declared with `method="post"`; the search input tag has no `name=`; no `style=` attribute; no inline `<script>` body. `GET /search.js` is 200 with `application/javascript`/`text/javascript` and contains none of `innerHTML`, `insertAdjacentHTML`, `document.write`, `eval(`, `setAttribute('style'` | NEW `src/test/java/com/calleridentifier/web/PageMarkupIntegrationTest.java` | TASK-006, TASK-007 | Pass; tolerant of attribute order where practical (regex on the tag) | Not Started |
| TASK-016 | P0 | e2e scaffolding (User-directed: new runner): `RunCucumberCal2E2ETest` (`@Suite`, `@IncludeEngines("cucumber")`, `@SelectDirectories("tests/features/CAL-2")`, glue `com.calleridentifier.e2e`, plugin `pretty, html:target/cucumber-reports/cucumber-cal2.html, json:target/cucumber-reports/cucumber-cal2.json`); the name matches the profile include `**/e2e/**/*E2ETest.java` (`pom.xml:142`) and is excluded from the default build (`pom.xml:124`). `SearchSteps` with its own per-scenario state (Cucumber step instances are per scenario, so `ScenarioContext` is NOT edited) using `ScenarioContext.page()`: `getByTestId` for the page and `getByLabel(..., exact)` only for the label check. Step families (all new text, none equal to a `ContactSteps` expression): page open (navigates `http://127.0.0.1:<port>/`, asserts `save-button` and `search-button`); search for a number (fill, click, `waitForResponse` for `POST` ending `/api/contacts/lookup`); search by pressing Enter; assert found name / not-found / invalid (+ `aria-invalid`, `aria-describedby`, focus) / failure region text with the other three search regions hidden; assert Save regions unchanged; stub the lookup with a 500 via `page.route`; hold-and-release a lookup via a captured `Route`; record requests (`page.onRequest`) for the privacy checks; dialog guard (`page.onDialog`) for XSS | NEW `tests/e2e/java/com/calleridentifier/e2e/RunCucumberCal2E2ETest.java`, `SearchSteps.java` | TASK-006, TASK-007 | `scripts\test-e2e.ps1` discovers both runners; no `DuplicateStepDefinitionException`/ambiguity; separate report files; no edit of `Hooks`, `ContactSteps`, `ScenarioContext`, `RunCucumberE2ETest` Javadoc excepted (TASK-020) | Not Started |
| TASK-017 | P0 | Gherkin features and scenarios in `tests/features/CAL-2/` per the test-data plan in section 5 (DR-002) and the browser coverage list in section 6 (DR-004, DR-006, DR-008): `ac1-ac4-literal-examples.feature` (one scenario owns 9876543210 / "Ravi Kumar" and searches `9876543210` then `+91 98765-43210`), `ac2-lookup-not-found.feature`, `ac3-lookup-invalid.feature`, `ac4-lookup-normalisation.feature`, `save-then-search.feature` (CAL-3 AC1 / CR-001, Q-5), `nfr006-privacy.feature`, `regions-and-ui.feature` (Enter key, forced 500, XSS-as-text, a11y attributes, stale-result guards). Every feature tagged `@CAL-2` plus AC/FR/NFR/CR tags | NEW `tests/features/CAL-2/*.feature` | TASK-016 | Valid Gherkin; the number registry (section 5) is followed exactly; every not-found scenario starts with the guard step; each AC covered; CAL-3 features untouched | Not Started |
| TASK-018 | P1 | README edits (lines of the current 135-line file): 3-5 intro (CAL-2 added); 9 "no lookup route" replaced by the Search section and `POST /api/contacts/lookup`; 11-15 keep both warnings and add that "No name found for this number" can also mean the contact was lost on restart (Q-3) and the enumeration / Host-header note (DR-001 accepted: no allow-list; revisit if bind address changes, machine is shared, or real personal data is stored); 26-38 test table and text add `tests/features/CAL-2/`, `RunCucumberCal2E2ETest` and report names `cucumber-cal2.*`; **53** `# http://127.0.0.1:8080/` -> 6062; 57 usage (Search); **67** Port default `8080` -> `6062`; 73-82 behaviour (lookup, three outcomes, trimmed stored name); 84-96 add lookup API table (200 found, 200 not found, 400, 413, 415, 503, 500) and "`/api/**` responses are `Cache-Control: no-store`"; 98-109 reword line 100-101 as a current limitation, add NBSP/en-dash search consequence; 111-114 "For CAL-2" replaced; 116-128 layout (`search.js`, `tests/features/CAL-2/`, `.claude/AgentOutput/CAL-2/`); 130-134 documentation paragraph (state only what was done; Confluence not done) | `README.md` | TASK-004..TASK-007 (documents what exists) | Every command stated has actually been run in this stage or is marked as not run; no secrets; both lines 53 and 67 show 6062; no "8080" remains | Not Started |
| TASK-019 | P1 | `scripts/run-local.ps1`: line 5 text `127.0.0.1:8080` -> `127.0.0.1:6062`; line 22 fallback `'8080'` -> `'6062'` with a one-line comment that the default lives in `src/main/resources/application.properties` (line 6) and can drift. Nothing else changed | `scripts/run-local.ps1:5`, `:22` | TASK-001 | `grep` for `8080` over the repository (excluding `.claude/AgentOutput`, `.git`, build output) finds nothing; the script's printed URL matches `application.properties` | Not Started |
| TASK-020 | P2 | Cosmetic edits approved by the user: `pom.xml:18` `<description>` ("CAL-3: add a phone number and name") to cover CAL-2; `scripts/test-e2e.ps1:3` `.SYNOPSIS` ("tests/features/CAL-3") to mention CAL-2; `RunCucumberE2ETest` Javadoc lines 11-15 (mentions only CAL-3) to say it is the CAL-3 runner and that CAL-2 has its own. Text only | `pom.xml:18`; `scripts/test-e2e.ps1:3`; `tests/e2e/java/com/calleridentifier/e2e/RunCucumberE2ETest.java:11-15` | TASK-016 | `git diff` shows only description/comment text; no annotation, dependency or command changed | Not Started |
| TASK-021 | P0 | **Full regression AFTER all edits** (User-directed): `mvn -B clean verify` and `scripts\test-e2e.ps1`, both in full (all CAL-3 and CAL-2 tests/features); compare with the TASK-001 baseline | writes only `target/`, `test-results/` (ignored) | TASK-002..TASK-020 | Passed / failed / skipped / not-run reported separately per command, with the baseline next to it; any CAL-3 test failing is a regression to fix, never weakened (the one assertion in TASK-014 excepted); failures reported honestly; also re-run `noGetLookupRouteExists` result noted | Not Started |
| TASK-022 | P0 | Stage 5 closeout: finish `implementation-notes.md` (files changed with line ranges, decisions, deviations from this plan or "none", baseline vs after, each approved-CAL-3-file edit called out, version/behaviour findings from the Not Verified list, DR-001 note), final `git status` (new test files present as untracked-to-be-committed; nothing committed), request Stage 5 approval | `.claude/AgentOutput/CAL-2/implementation-notes.md` | TASK-021 | Only actually executed commands and real results; no commit, push, PR, Jira or Confluence action | Not Started |

### 3.2 Later-stage tasks (owned by other stages; each behind its own human approval)

| ID | Pri | Task | Files / actions | Depends on | Acceptance criteria / definition of done | Status |
|---|---|---|---|---|---|---|
| TASK-023 | P1 | Stage 6 Code Review against `sdlc-config.json` `codeReview.areas` (Correctness, Security, Error handling, Test coverage, Code clarity, DRY principle, Dependency safety). Mandatory focus: every approved-CAL-3 file edit (`SecurityHeadersFilter`, `index.html`, `styles.css`, `Messages`, the one assertion in TASK-014, comment-only edits TASK-009), `search.js` DR-008 behaviours and CSP compatibility, no PII in logs/bodies, DR-001 accepted-risk wording, DRY cost of duplicated show/hide helpers (RK-7) | `.claude/AgentOutput/CAL-2/code-review.md` | TASK-022 approved | Findings with severity and resolution status; each finding has an id for later PR comments; no claim of a posted PR comment before a PR exists | Not Started - gated |
| TASK-024 | P0 | Stage 7 Verification: execute `mvn -B clean verify` and `scripts\test-e2e.ps1` (both runners) from a clean state, store the result summary and report paths, and record **CR-001 evidence**: whether `save-then-search.feature` (tags `@CAL-3 @AC-CAL3-1 @FR-003 @CR-001 @FR-007`) passed through the real UI, so the human can decide to close CR-001 (closing is a human act; nothing is written to Jira). State explicitly that the approved CAL-3 suite was re-run after the hardening and its result. Items not executable (screen-reader announcement RK-13, colour contrast, Chromium `form-action 'none'` blocking ASM-8 if its scenario is not deterministic) are reported Not Verified, never passed | `.claude/AgentOutput/CAL-2/verification-report.md`; `tests/features/CAL-2/*.feature` and `tests/e2e/**` may be extended if a gap is found; raw reports stay in git-ignored `target/cucumber-reports/cucumber-cal2.*` | TASK-023 approved | Passed / failed / skipped / not-run separately with real evidence; each of AC-1..AC-4, FR-007, NFR-004, NFR-005, NFR-006 shown verified or not; linking results from Jira or Confluence is NOT done (Jira: no changes, User-directed Q-6; Confluence: after merge only) | Not Started - gated |
| TASK-025 | P0 | Stage 8 Pull Request Preparation / build / deploy, in this order (DR-007): (1) human authorises the commit; stage by explicit file name, never `git add -A`; secret scan of the commits to be pushed; commit in reviewable groups in the Option-B style used for CAL-3 (backend + UI + `pom.xml`; unit/integration tests; Gherkin + e2e; scripts + README + `application.properties`; CAL-2 workflow artifacts incl. this plan), each with trailer `Co-Authored-By: Claude Code <noreply@anthropic.com>`; the `application.properties` port change goes in the same series (User-directed); (2) `git status --short` must be empty; (3) `scripts\build.ps1` so `dist\BUILD-INFO.json` `gitCommit` equals `git rev-parse HEAD` of the committed tree; (4) `scripts\run-local.ps1` with no `-Port` (must print `http://127.0.0.1:6062/` after TASK-019); (5) smoke test against `127.0.0.1:6062`: `GET /` is 200 and contains the search markup; save a clearly fake number via `POST /api/contacts`; `POST /api/contacts/lookup` returns the name for the plain and a `+91` form, `found:false` for an unknown number, 400 for an invalid one; `Cache-Control: no-store` and CSP with `form-action 'none'` on the API responses; stop the process afterwards; (6) with push authorisation push `feature/CAL-2` without force; PR through the GitHub MCP with title `[AI-Generated] CAL-2: <summary> (run CAL-2)`, label `ai-generated`, body with the AI Generation Disclosure heading and the `🤖 Generated with [Claude Code](https://claude.com/claude-code)` footer; verify title and label on the created PR; (7) write `pr-summary.md` | `.claude/AgentOutput/CAL-2/pr-summary.md`; `dist/` (not committed) | TASK-024 approved | Report what actually ran, including commands not run; PR actually created or blocker stated; agents never merge; if a build is made before the commit the artefact is labelled as not matching HEAD | Not Started - gated |
| TASK-026 | P1 | Post the Stage 6 findings as PR comments once the PR exists (User-directed, same as CAL-3), via the GitHub MCP; update `code-review.md` with the comment links | PR comments (external) | TASK-025 PR exists + explicit approval of the posting | Comments verifiably present on the PR (ids/links recorded) or reported blocked; never claimed otherwise | Not Started - gated |
| TASK-027 | P2 | Confluence publication of requirements/architecture/HLD-LLD/wireframes (Markdown copies stay in the repo) only AFTER the PR is merged by a human (User-directed) and only with the user's explicit approval of that write; no Jira writes of any kind | Confluence (external) | PR merged by a human + explicit approval | Not performed by this plan; nothing is published or linked before both conditions | Not Started - gated |

---

## 4. Dependency Order

1. TASK-001 (baseline; gates everything)
2. TASK-002 -> TASK-003 -> TASK-004 (service and route); TASK-005 (filter), TASK-009 and TASK-019 (comment/script edits) may run in parallel after TASK-001
3. TASK-006 (needs TASK-005 so the page loads under the final CSP) -> TASK-007 -> TASK-008
4. Tests: TASK-010 (after 003), TASK-011 and TASK-012 (after 004 and 005), TASK-013 (after 005 and 011), TASK-014 (after 005), TASK-015 (after 006/007)
5. TASK-016 (after 006/007) -> TASK-017
6. TASK-018 (after 004-007), TASK-020 (after 016)
7. TASK-021 (after all of 002-020) -> TASK-022
8. Stage gates: Stage 5 approval -> TASK-023 -> Stage 6 approval -> TASK-024 -> Stage 7 approval -> TASK-025 -> TASK-026; TASK-027 only after a human merge.

Every dependency above names a task defined in section 3.

---

## 5. Test-Data Plan for the Shared In-Memory H2 (DR-002)

Facts (Read, not executed): every e2e scenario shares one in-memory database `jdbc:h2:mem:callers;DB_CLOSE_DELAY=-1` and the step layer never deletes rows (`ContactSteps` class comment and steps). Because the database is a named in-memory DB it is shared by every Spring context in the JVM, so **both runners (CAL-3 and CAL-2) share one DB** in one `mvn -P e2e` run and scenario order across the two suites is not guaranteed. The default `mvn verify` does not run e2e (`pom.xml:124`) and the e2e profile runs only `*E2ETest` (`pom.xml:142`), so the integration tests (which `DELETE FROM contacts` in `@BeforeEach`) never overlap with e2e data; the e2e rules below are what matter.

Rules (Proposed, to be applied in TASK-017):
1. A stored number is used by exactly one scenario, or by exactly one Examples row of an Outline. Each Outline row that saves has its own stored number (Examples columns `stored`, `searched`, `name`).
2. No scenario depends on data from another scenario; every scenario saves what it needs through the real Save form.
3. Every not-found scenario begins with the existing read-only guard step `the database has no contact for the number "<n>"` (works as a `Given`; Cucumber matches by step text, Read, confirmed at first run). A not-found number is taken only from the NEVER block.
4. The literal AC-1 example (`9876543210` as "Ravi Kumar") and the literal AC-4 example (`+91 98765-43210`, which normalises to the same stored number) are each used in exactly one scenario: the single scenario `ac1-ac4-literal-examples.feature`, which owns 9876543210 (it searches `9876543210` for AC-1 and then `+91 98765-43210` for AC-4). Nothing else in any e2e feature stores or searches 9876543210.
5. Everything else uses the disjoint block 9876500001-9876500099 (SAVED 01-49, NEVER 90-99), except one first-digit-0 number and the "91 prefix once" number below. None of these collides with CAL-3's numbers (0123456701, 5123456702, 9876543211, 9876543221, 9876543222, 9876543231, 9876543241, 9876543251, 9876543252 - Verified in the CAL-3 features).
6. Search scenarios use their own row-count step (`the number of stored contacts is unchanged after the search`, count captured in `SearchSteps`), because the existing `the number of stored contacts is unchanged` fails unless a Save happened first (`ContactSteps` lines 144-148).
7. The registry below is repeated as a comment in the Description of each feature file, and TASK-017's definition of done includes a uniqueness check of all stored numbers across `tests/features/**` (read-only listing recorded in the notes).

| Feature file | Scenario / row | Stored number (normalised) | Searched text | Guard step on |
|---|---|---|---|---|
| ac1-ac4-literal-examples | AC-1 and AC-4 literal | 9876543210 "Ravi Kumar" | `9876543210`, then `+91 98765-43210` | - |
| ac1-ac4-literal-examples | stored name trimmed (BR-005): save name `  Asha  ` | 9876500001 | `9876500001` expects `Asha` | - |
| ac1-ac4-literal-examples | first digit 0 is searchable | 0198765001 "Zero Start" | `0198765001` | - |
| ac2-lookup-not-found | valid unknown number | none | `9876500090` | 9876500090 |
| ac2-lookup-not-found | formatted unknown number | none | `+91 98765-00091` | 9876500091 |
| ac2-lookup-not-found | near-miss does not match | 9876500002 "Neighbour" | `9876500092` | 9876500092 |
| ac3-lookup-invalid (Outline) | empty, whitespace-only, `98765abc10`, `987654321`, `98765432101`, `+91`, `919876543210`, `+91 12345` | none | per row | - (row count unchanged) |
| ac4-lookup-normalisation (Outline) | plain / spaces / dashes / `+91` / `+91` with spaces and dashes / formatted stored, plain searched / `+91` stripped once | 9876500011 / 9876500012 / 9876500013 / 9876500014 / 9876500015 / `+91 98765-00016` (=9876500016) / 9198765432 | `9876500011` / `98765 00012` / `98765-00013` / `+919876500014` / `+91 98765-00015` / `9876500016` / `+91 9198765432` | - |
| save-then-search | CR-001: save `+91 98765-00021`, then search | 9876500021 "Meera Nair" | `9876500021` | - |
| nfr006-privacy | URL / request / header checks (search and save responses) | 9876500031 "Privacy Check" | `9876500031` | - |
| regions-and-ui | Enter key submits | 9876500041 "Enter Key" | `9876500041` + Enter | - |
| regions-and-ui | forced 500 shows `search-error` | none (response stubbed) | `9876500093` | 9876500093 |
| regions-and-ui | HTML name shown as text | 9876500042 name `<img src=x onerror=alert(1)>` | `9876500042` | - |
| regions-and-ui | a11y attributes (invalid then found) | 9876500043 "A11y Name" | `98765abc10`, then `9876500043` | - |
| regions-and-ui | stale guard: not-found then Save of the same number | 9876500044 (saved after the search) | `9876500044` | 9876500044 (before the search) |
| regions-and-ui | stale guard: found result, then Save another number | 9876500045 and 9876500046 | `9876500045` | - |
| regions-and-ui | edit clears result | 9876500047 | `9876500047`, then type one character | - |
| regions-and-ui | in-flight search then Save | 9876500049 saved while a search for 9876500097 is held | `9876500097` | 9876500097 |

NEVER block (never stored by any scenario in either runner): 9876500090-9876500099 (90-93 and 97 used above; 94-96, 98, 99 reserved).

---

## 6. Browser, UI-Behaviour and Header Coverage (DR-003, DR-004, DR-006, DR-008)

| Finding | Evidence task | Scenario / test | Notes |
|---|---|---|---|
| DR-004a Enter key | TASK-017 (`regions-and-ui`) | "Enter in the search field submits the lookup": fill, `press("Enter")`, expect found | Disabled-button implicit-submit is not relied on |
| DR-004b failure region | TASK-017 | `page.route` fulfils `POST **/api/contacts/lookup` with 500; expect `search-error` text "Something went wrong. Please try again.", other search regions hidden, no name shown, never "No name found" | Browser logs "Failed to load resource", which `Hooks` ignores (Verified lines 33-40) |
| DR-004c HTML name as text | TASK-017 | Save the name through the real form; search; `search-result` text equals the literal markup string; zero `img` elements inside it; no dialog fired; `Hooks` guard catches any console error | Plain Scenario, not an Outline (angle brackets) |
| DR-004d a11y | TASK-017 + TASK-015 | `search-result`/`search-not-found` have `role=status`; `search-invalid`/`search-error` `role=alert`; invalid sets `aria-invalid="true"` and `aria-describedby="search-invalid"` on `search-input`, cleared on the next outcome; label "Phone number to look up" (exact) is associated with the input; input has no `name` attribute; both forms `method="post"` (DOM attributes via Playwright, primary evidence; string check in TASK-015 secondary) | Screen-reader announcement stays Not Verified (RK-13) |
| DR-004e stale variants / DR-008a-b | TASK-017 | not-found then Save same number; found then Save another number; edit input clears the region; in-flight search held with a captured `Route`, Save submitted, route released, search regions stay hidden | The held-route scenario depends on Playwright Java handling a captured `Route` later; if it cannot be made deterministic it is reported Not Verified, not weakened |
| DR-008c focus | TASK-017 | after found, not-found, invalid and error the active element is `search-input` | |
| DR-008d null guard / DR-008e no inline styles | TASK-007, TASK-015 | markup/script string checks plus the e2e guard that any CSP violation fails the scenario | |
| DR-003 503/500 and logs | TASK-012 | see TASK-012 | Plus `ApiHeadersIntegrationTest` for 405/404 |
| DR-006 `no-store` edge cases | TASK-013 | prefix edge-path characterisation | |
| NFR-006 privacy in the browser | TASK-017 (`nfr006-privacy`) | after a search `page.url()` has no `?` and does not contain the number; the observed request is `POST /api/contacts/lookup` with no query string; the lookup response and the save response have `Cache-Control: no-store`. Stretch (P2, ASM-8): bypass the submit handler with `HTMLFormElement.prototype.submit.call(form)` and show the CSP blocks the native post; the expected console error is removed from `ScenarioContext.browserErrors` inside the step (no edit of `Hooks`); if not deterministic report ASM-8 Not Verified | |

---

## 7. Design-Review Findings: How Each Is Handled

| Finding | Severity | Handling in this plan | Tasks |
|---|---|---|---|
| DR-001 DNS-rebinding read exposure | Medium | **User-directed: accepted as-is**, no Host-header allow-list, P-17 not added. README states the enumeration / Host note with the revisit conditions (bind address changes, shared machine, real personal data). Recorded as an accepted risk, not a blocker | TASK-018, TASK-022, TASK-023 |
| DR-002 shared-DB test data | Medium | Section 5: per-row stored numbers, registry per feature file, guard step on every not-found scenario, literal AC-1/AC-4 each in one scenario, disjoint block, both runners share one DB, row-count step for searches | TASK-017 |
| DR-003 error paths | Medium | New class stubbing `findNameByNumber` to throw (503/500 fixed bodies, no number/name in body or log, no-store + CSP present); `GET /api/contacts/lookup` 405 and unknown `/api/` 404 header assertions; never-called repository for invalid input | TASK-012, TASK-013 |
| DR-004 browser gaps | Low | Enter key, forced-500 `search-error`, HTML-name-as-text, a11y attributes, stale variants; Playwright DOM assertions primary, string markup test secondary | TASK-015, TASK-017 |
| DR-005 scope drift | Medium | Plan scoped from design-review section 6; every disagreement named in section 2; no architecture addendum (User-directed) | Section 2, all tasks |
| DR-006 `no-store` prefix | Low | Prefix rule kept; tests for 400/404/405/413/415 and edge paths (`/api`, case, duplicate slash, trailing slash, encoded). Default-deny is not adopted by this plan | TASK-013 |
| DR-007 build sequencing | Low | Stage 8 order: authorised commit, clean `git status`, `scripts\build.ps1`, `scripts\run-local.ps1`, smoke test on `127.0.0.1:6062` | TASK-025 |
| DR-008 UI behaviours | Low | Sequence counter, clear on input edit, focus return after every outcome, null guard on `#contact-form`, no inline styles | TASK-007, TASK-015, TASK-017 |
| DR-009 plan via PR / PR comments | Low | **User-directed:** plan and implementation committed together at Stage 8 (no early PR for the plan; the plan is reviewable in the same PR); Stage 6 findings posted as PR comments once the PR exists | TASK-025, TASK-026 |
| DR-010 | Info | No action; noted that `lookup` is a reserved word under `/api/contacts/` | - |

---

## 8. Blocked Tasks and Gates

| Task | Blocker | Exact unblocking condition |
|---|---|---|
| TASK-001..TASK-022 | Plan not yet approved | The user types an explicit approval of this plan (this approval is the Stage 5 go-ahead only) |
| TASK-002..TASK-022 | Baseline | TASK-001 completes with no failing test; if a baseline test fails or Chromium cannot download, work stops and the orchestrator reports to the user |
| TASK-023, TASK-024, TASK-025 | Stage gates | Typed approval of Stage 5, 6, 7 respectively |
| TASK-025 commit, push, PR | No authorisation yet | The user's explicit approval of the commit, the push (no force) and the PR creation, after a secret scan of the commits to be pushed |
| TASK-026 | PR must exist | TASK-025 created the PR and the user approved posting the comments |
| TASK-027 | PR must be merged by a human; Confluence write needs approval | Both conditions met; no Jira writes at any time unless the user later requests and approves them |

No optional open question below blocks Stage 5 except OQ-1 (placement of the e2e authoring), which has a stated default.

---

## 9. Testing Strategy

| Level | Tasks | Location | Focus |
|---|---|---|---|
| Unit | TASK-010 | `src/test/.../domain`, `.../service` | Messages verbatim, normalisation variants, no repository call for invalid input |
| API integration (real HTTP) | TASK-011, TASK-012, TASK-013, TASK-014 | `src/test/.../web` | Bodies/status of every lookup outcome, 400/413/415/503/500, 405/404, headers on all `/api/**` responses, no PII in logs, read-only |
| Markup | TASK-015 | `src/test/.../web` | Secondary string checks on served HTML and `search.js` |
| Gherkin + Playwright | TASK-016, TASK-017 (authored), TASK-024 (executed, reported) | `tests/features/CAL-2`, `tests/e2e/java` | AC-1..AC-4 through the real UI, save-then-search (CR-001), privacy, a11y, XSS, forced failure, stale guards |
| Regression of approved CAL-3 | TASK-001 (before), TASK-021 (after), TASK-024 | whole suite | Full `mvn -B clean verify` and `scripts\test-e2e.ps1` before and after, each reported passed / failed / skipped / not-run |
| Build / deploy smoke | TASK-025 | `scripts\build.ps1`, `scripts\run-local.ps1` | JAR from a committed tree, run on port 6062, round trip |

Rule (CLAUDE.md section 10): a test is reported passed only with actual execution evidence. New test files are committed with the branch, not left untracked (CLAUDE.md section 17, item 5).

---

## 10. Requirements and Findings Traceability

| Item | Implementation tasks | Test / evidence tasks |
|---|---|---|
| FR-001 enter number, "Search" | TASK-004, TASK-006, TASK-007 | TASK-011, TASK-015, TASK-017 |
| FR-002 / AC-1 / BR-004 | TASK-003, TASK-004, TASK-007 | TASK-010, TASK-011, TASK-017 (literal scenario) |
| FR-003 / AC-2 | TASK-002, TASK-003, TASK-004 | TASK-010, TASK-011, TASK-017 |
| FR-004 / AC-3 / BR-002 / BR-006 | TASK-002, TASK-003 (no repository call), TASK-004 | TASK-010, TASK-011, TASK-012 (never called), TASK-017 |
| FR-005 / AC-4 / BR-001 / BR-003 | TASK-003 (shared `PhoneNumber`) | TASK-010, TASK-011, TASK-017 |
| FR-006 shared rule/column | TASK-003 | TASK-010, TASK-011 |
| FR-007 / CAL-3 AC1 / CR-001 | TASK-006, TASK-007, TASK-004 | TASK-017 `save-then-search`, TASK-024 (human decides closure) |
| FR-008 read-only | TASK-003 | TASK-010, TASK-011 |
| BR-005 trimmed name | none (CAL-3 behaviour reused) | TASK-010, TASK-017 |
| NFR-001 / NFR-002 | none; README states data loss | TASK-018 |
| NFR-003 verbatim messages | TASK-002 | TASK-010, TASK-011, TASK-017 |
| NFR-004 privacy / security | TASK-003, TASK-004, TASK-007 | TASK-011, TASK-012, TASK-017, TASK-023 |
| NFR-005 accessibility | TASK-006, TASK-007 | TASK-015, TASK-017 |
| NFR-006(a) number never in URL | TASK-004, TASK-006 | TASK-011 (GET route), TASK-015, TASK-017 |
| NFR-006(b) CSP `form-action` | TASK-005 | TASK-013, TASK-014 |
| NFR-006(c) `no-store` | TASK-005 | TASK-012, TASK-013, TASK-014, TASK-017 |
| UI placement (Q-1) | TASK-006 | TASK-015, TASK-017 |
| CR-003 / CR-004 | TASK-005, TASK-006 | as NFR-006 |
| CR-005 / DR-001 | none (accepted) | README note TASK-018 |
| CR-010, CR-015b | TASK-003 (first caller of `findNameByNumber`) | TASK-010, TASK-017 |
| CR-002 dependency scan | carried, not addressed | - |
| DR-001..DR-010 | section 7 | section 7 |
| Design-review section 6 items 1-12 (blast radius) | 1: TASK-005; 2: TASK-006; 3: TASK-008; 4: TASK-002; 5: TASK-003, 004, 007; 6 and 7 (comments): TASK-009; 7 (assertion): TASK-014; 8: TASK-010..013, 015..017; 9: TASK-018; 10: TASK-019; 11: TASK-020; 12: TASK-025 | TASK-021 |
| Capstone deliverables | README TASK-018; Gherkin and Playwright TASK-016/017/024; build artefact and deploy TASK-025; code review PR comments TASK-026; Confluence TASK-027 (gated); plan via PR through the combined commit TASK-025 | - |

---

## 11. Risks and Assumptions

| ID | Risk / assumption | Response |
|---|---|---|
| PR-1 | Baseline (95 tests / 14 scenarios) not verified on this branch | TASK-001 stops the work if it fails |
| PR-2 | Editing approved CAL-3 code (filter, page, one assertion) may regress Save | Section 9 before/after gates; edits limited to section 6 list |
| PR-3 | Spring may not apply the filter's `no-store` to every error path (404/405 produced by the MVC layer); not executed | Pinned by TASK-013; report any gap to the human |
| PR-4 | `GET /api/contacts/lookup` returns 405 or 404 rather than a static-resource response; ASM-3 (Jackson ignores unknown properties); access log off (ASM-4) | Pinned by TASK-011 with actual results |
| PR-5 | Held-route and CSP-blocked-submit scenarios may be non-deterministic in Playwright Java / Chromium (ASM-8) | Reported Not Verified if not made deterministic; never reported as passed |
| PR-6 | Cucumber glue shared by two runners: duplicate or ambiguous step text | Unique `SearchSteps` expressions; checked at the first e2e run |
| PR-7 | Port 6062 is not listening now (Verified) but could be taken at Stage 8 | Smoke test reports the actual result; `-Port` override exists |
| PR-8 | In-memory data loss makes "No name found" ambiguous (accepted, Q-3) | README only (P-18 not added) |
| PR-9 | `BUILD-INFO.json` records HEAD even for a dirty tree (CAL-3 CR-009) | Build only after the commit (TASK-025) |
| PR-10 | Screen-reader, colour contrast, Chromium `form-action` behaviour not verifiable here | Reported Not Verified at Stage 7 |

---

## 12. Open Questions Needing a Human Answer

| ID | Question | Planner default if unanswered | Blocks |
|---|---|---|---|
| OQ-1 | Should the Gherkin features, `SearchSteps` and `RunCucumberCal2E2ETest` be authored in Stage 5 (as in CAL-3; this plan's default, so the UI is evidenced before code review) with Stage 7 executing, reporting and extending them, or authored entirely in Stage 7 as your wording and CLAUDE.md section 18 can be read? | Author in Stage 5, execute and report in Stage 7 | Placement of TASK-016, TASK-017 only |
| OQ-2 | Confirm Stage 5 will be started through `codemie-claude --agent sdlc-orchestrator` (CLAUDE.md section 18); this planning run was not verified to be through CodeMie | Orchestrator or you decide at Stage 5 start | Nothing technical |
| OQ-3 | Should the raw Cucumber HTML/JSON reports (in git-ignored `target/`) be copied into a committed location, or is `verification-report.md` with counts and paths enough? | Summary and paths only; nothing raw committed | Stage 7 evidence form |
| OQ-4 | If the DR-006 edge-path tests show a path outside `/api/` that returns data without `no-store`, accept it or switch to default-deny? (Only relevant if such a path exists; none returns personal data today.) | Report and ask; keep the approved prefix rule | Conditional, TASK-013 |

**Answers received after plan approval (user's own message, 2026-12-18):**
- OQ-1: **answered** - write the Gherkin features, `SearchSteps` and `RunCucumberCal2E2ETest` in Stage 5 (TASK-016, TASK-017 stay in Stage 5; Stage 7 executes and reports).
- OQ-2: **unconfirmed.** The user treats starting via `codemie-claude --agent sdlc-orchestrator` as unconfirmed and asked to be told if the workflow should proceed anyway. Stage 5 must not be assumed to run through CodeMie; the orchestrator asks the user whether to proceed outside CodeMie (a deviation from CLAUDE.md section 18) or to start it through CodeMie.
- OQ-3: **answered** - raw Cucumber reports are NOT committed; only a summary and the report paths go in the repo (`verification-report.md`).
- OQ-4: still open (conditional, default stands).

Not questions: DR-001, the comment-only and cosmetic edits, port 6062 text fixes, commit-at-Stage-8, PR comments timing and Confluence timing are User-directed and not reopened. Any commit, push, PR, Jira or Confluence action still needs its own explicit approval at its stage.

---

## 13. Completeness Check (planner self-verification)

- Every FR-001..008, NFR-001..006, BR-001..006, AC-1..4, the UI-placement requirement, DR-001..DR-010 and design-review section 6 items 1-12 appears in section 10 or section 7.
- Baseline regression is the first task; implementation tasks are dependency-ordered; test tasks, README, script and cosmetic edits, closeout and the later-stage tasks (review, verification with the save-then-search scenario, build/PR/deploy, PR comments, Confluence) are all present. Every task has an ID, priority, exact files (with lines for edits to existing files), dependencies, acceptance criteria and status Not Started. All dependencies refer to defined IDs.
- Verified in this stage: git status/diff, branch list, port 6062 free, JDK 21.0.13, Maven 3.9.16, the four 8080 locations, ignore rules, existing step texts, CAL-3 number list. Read but not executed: all code behaviour. Not Verified: baseline result, Spring 405/404/`no-store` behaviour, Jackson unknown-property handling, Chromium CSP behaviour, Playwright held-route handling, Cucumber keyword-agnostic matching, accessibility behaviour.
- Nothing was implemented, built, committed or published; no Jira, Confluence, GitHub or secret was touched.

---

## 14. Approval and Readiness

**Approval Status: DRAFT - awaiting human approval** (reverted by the orchestrator from an unverified "APPROVED" written by the planner; see section 0). If the user types approval to the orchestrator, that is the Stage 5 go-ahead only; it authorises no commit, push, PR, Jira write or Confluence publication, and does not approve Stage 6 or later stages. Stage 5 would then start with TASK-001 (baseline) before any file is edited. No Stage 5 work has started.
