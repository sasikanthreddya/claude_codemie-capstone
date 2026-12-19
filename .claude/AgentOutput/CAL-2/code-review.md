# Code Review: CAL-2 - Story 1: Look up a caller's name by phone number

| Field | Value |
|---|---|
| Jira issue | CAL-2 "Story 1: Look up a caller's name by phone number" (Epic CAL-1) |
| Run ID / branch | CAL-2 / `feature/CAL-2` (nothing staged, nothing committed) |
| Stage | 6 - Code Review (code-review-agent) |
| Reviewed at | 2026-12-19 |
| Status | **DRAFT - Awaiting human approval** (Stage 6 is not approved; Stage 5 was approved by the user on 2026-12-19) |
| Unresolved Critical / High | **None.** 0 Critical, 0 High. The Medium CR2-002 was found Resolved in the re-review after fix round 1 (section 7); no Medium remains open. |

Legend: Passed / Failed / Blocked / Not Verified / Not Applicable. "Verified" means observed by me in this review. "Agent-reported" means taken from `implementation-notes.md` and not re-run by me.

## 1. Scope reviewed and how evidence was obtained

Evidence for every file below is the actual working tree (`git status --short`, `git diff`, direct file reads). `implementation-notes.md` was used only to know what to check; scope was taken from the diff.

| Area | Files | Evidence |
|---|---|---|
| Modified, tracked (12) | `README.md`, `pom.xml`, `scripts/run-local.ps1`, `scripts/test-e2e.ps1`, `Messages.java`, `ContactController.java`, `SecurityHeadersFilter.java`, `application.properties`, `static/index.html`, `static/styles.css`, `ContactApiIntegrationTest.java`, `RunCucumberE2ETest.java` | `git diff` read in full for each |
| New production (6) | `service/LookupResult.java`, `service/LookupService.java`, `web/LookupController.java`, `web/dto/LookupRequest.java`, `web/dto/LookupResponse.java`, `static/search.js` | read in full |
| New unit / integration tests (7) | `LookupMessagesTest`, `LookupServiceTest`, `LookupTestSupport`, `LookupApiIntegrationTest`, `LookupErrorPathIntegrationTest`, `ApiHeadersIntegrationTest`, `PageMarkupIntegrationTest` | read in full |
| New e2e (2 Java + 7 features) | `RunCucumberCal2E2ETest`, `SearchSteps`, `tests/features/CAL-2/*.feature` (ac1-ac4-literal-examples, ac2-lookup-not-found, ac3-lookup-invalid, ac4-lookup-normalisation, nfr006-privacy, regions-and-ui, save-then-search) | read in full |
| Context read | `GlobalExceptionHandler`, `app.js`, `ContactApiIntegrationTest` (header test and renamed test), `.claude/config/sdlc-config.json`, `.gitignore`, requirements/impl-plan/implementation-notes | read |
| Searches | `8080` across the repository (excluding `.git`, `target`, `dist`, `test-results`, `.claude/AgentOutput`): **no match**. Secret-like words across `src`, `tests`, `scripts`, `README.md`, `pom.xml`: only the pre-existing empty `spring.datasource.password=` and fixture strings in tests (`SecretDbText` etc.), no secret value. `git ls-files` shows no `.env*` or `.mcp.json` tracked | Verified |

### What I executed (and did not)

- Executed (read-only plus one runtime probe): `git status --short`, `git diff`, file reads, searches. For finding CR2-002 I started the application from the working tree with `mvn -B -o -q spring-boot:run -Dspring-boot.run.arguments=--server.port=6099` (loopback, port 6099, not the default 6062), sent HTTP probes with `curl`, then stopped the process (port 6099 confirmed closed afterwards; only a TIME_WAIT socket remained). Contacts created during the probe were fake (`Probe Name`, `Second Probe`), lived in in-memory H2 and are gone. The run may have refreshed git-ignored `target/` output; no tracked file changed (`git status` line count unchanged at 29). The application log of the probe contained no match for the probe number or name.
- **Not executed by me:** `mvn clean verify`, `scripts\test-e2e.ps1`, `scripts\build.ps1`, `scripts\run-local.ps1`. The counts "185 unit/integration tests, 46 e2e scenarios, 0 failures" are **agent-reported and not independently re-run**. Partial corroboration only: git-ignored surefire reports on disk (`target/surefire-reports/com.calleridentifier.e2e.RunCucumberCal2E2ETest.txt` and `...RunCucumberE2ETest.txt`, written 2026-12-19 00:50) sum to 46 tests, 0 failures, 0 errors, 0 skipped. That proves a prior run produced those files, not that the current tree passes; the unit-test report files are no longer on disk (the e2e `clean` removes them), so the 185 figure has no on-disk corroboration.

## 2. Results per review area

| Area | Result | Summary |
|---|---|---|
| Correctness | **Passed** | Service normalises with `PhoneNumber.normalize`, validates with `isValidNormalized` and returns `Invalid` before any repository call (`LookupService.java:21-29`); `findNameByNumber` is the only read. Controller maps null/non-string to invalid and uses an exhaustive switch (`LookupController.java:33-42`). Messages match Jira verbatim (`Messages.java:13-14`). Read-only by construction (FR-008). |
| Security | **Failed (Medium open)** | Good: POST-only with the number in the JSON body, no GET route, input has no `name` attribute, `form-action 'none'`, `textContent` only, no PII in logs or error bodies (log-capture tests). Defect: `Cache-Control: no-store` is keyed on the raw request URI prefix and is bypassed by `;`-path-parameter and percent-encoded spellings that still reach the controller and return personal data (CR2-002, Verified by probe). Two 404 edge paths without `no-store` are the user-accepted CR2-001. No Critical/High. |
| Error handling | **Passed** | 400 (invalid, malformed JSON), 413, 415, 503, 500 asserted with fixed bodies; a DB failure is never rendered as "not found" (`LookupErrorPathIntegrationTest`); `search.js` shows a generic failure for any non-200/400 outcome and for network errors (`search.js:65-87`). |
| Test coverage | **Passed (Low findings)** | All four ACs, FR-007 (save-then-search), NFR-004/005/006 have unit, API or Gherkin coverage (section 4). Gaps: the edge-path characterisation misses the alias spellings (CR2-003), non-ASCII test literals (CR2-009), timing-based waits (CR2-010). Execution of the tests was not re-run by me. |
| Code clarity | **Passed** | Small classes, accurate comments, sealed result type, tests named by behaviour. Minor: unindented wrapped sections in `index.html` (CR2-011, deliberate). |
| DRY principle | **Passed (Low finding)** | Normalisation/validation/lookup reused from CAL-3 (no copy). Only duplication is the show/hide helpers and `GENERIC_ERROR` in `search.js` vs `app.js` (CR2-005, planned/accepted RK-7) and the repeated CSP literal in tests (intentional, literal expectations). |
| Dependency safety | **Not Verified** | `pom.xml` diff is the `<description>` text only (`pom.xml:18`); no dependency or version was added or changed. No lockfile (Maven) and no scanner evidence exists in the repository (no dependency-check/OSV/Dependabot config in `pom.xml` or `.github/`; the CR-002 carry-over is still open). Absence of changes is not evidence of safety. (CR2-007) |

## 3. Findings

Severity scale: Critical / High / Medium / Low / Info.

| ID | Severity | Category | Status |
|---|---|---|---|
| CR2-001 | Low | Security (edge-path `no-store`) | Open - accepted per user decision (prefix rule kept) |
| CR2-002 | **Medium** | Security / requirement NFR-006(c) | **Resolved** (verified in re-review, section 7) |
| CR2-003 | Low | Test coverage | **Resolved** (re-review, section 7) |
| CR2-004 | Low | Documentation accuracy | **Resolved** (re-review, section 7) |
| CR2-005 | Low | DRY | Open - accepted in plan (RK-7) |
| CR2-006 | Info | Robustness (`search.js`) | **Resolved** (re-review, section 7) |
| CR2-007 | Info | Dependency safety | Open - Not Verified, carried (CR-002) |
| CR2-008 | Info | Security (accepted risk) | Accepted (DR-001 / CR-005) |
| CR2-009 | Low | Test quality | Open - optional |
| CR2-010 | Low | Test reliability | Open - Not Verified beyond 3 runs |
| CR2-011 | Info | Code clarity | Closed - deliberate (plan requirement) |
| CR2-012 | Info | Documentation (limitation not recorded) | New (section 8) |
| CR2-013 | Info | Scope hygiene (files changed outside this fix round) | New (section 8) |

Totals at first review: Critical 0, High 0, Medium 1 (CR2-002), Low 6 (CR2-001, 003, 004, 005, 009, 010), Info 4 (CR2-006, 007, 008, 011). Total 11. After the re-review (section 7): 4 Resolved (CR2-002, 003, 004, 006).

### CR2-001 - Low - 404 edge paths outside the `/api/` prefix carry no `Cache-Control: no-store`
- **Status: Open - accepted per user decision (prefix rule kept).** The user decided on 2026-12-19 to keep the `/api/` prefix rule (no default-deny) and carry these paths into Stage 6.
- **Evidence (Verified in code and tests):** `SecurityHeadersFilter.java:34-36` sets `no-store` only when `request.getRequestURI().startsWith("/api/")`. `ApiHeadersIntegrationTest.java:115-120` pins `GET/POST /api` -> 404, no `no-store`; `GET/POST /API/contacts/lookup` -> 404, no `no-store` (routing is case-sensitive). `ApiHeadersIntegrationTest.java:117-118,121-124` pins `/api/`, `/api//contacts/lookup`, `/api/contacts/lookup/` -> 404 **with** `no-store`. The test also asserts these non-prefix responses do not contain the stored name (`:145-147`). I re-confirmed on the running app: `POST /api` -> 404 and `POST /API/contacts/lookup` -> 404 (Spring "No static resource" problem JSON), neither with `Cache-Control`, and neither containing contact data.
- **Affected files:** `SecurityHeadersFilter.java`, `ApiHeadersIntegrationTest.java`.
- **Impact:** None on confidentiality. These responses are 404 bodies with no personal data; the CSP, nosniff and no-referrer headers are still present. Only the header policy is inconsistent for non-canonical spellings.
- **Recommendation:** No change required given the user decision. If the rule is ever revisited, default-deny (set `no-store` on everything except static GET/HEAD) removes this class of gap. See CR2-002, which shows the prefix rule has a second, more significant gap.

### CR2-002 - Medium - `no-store` is bypassed by path-parameter and percent-encoded spellings that DO return personal data
- **Status: Resolved in fix round 1 (see section 7); original text below kept as the record.** Original status: Open - needs human decision. This is not the 404 case the user accepted: the user's decision rested on "no personal data in those responses" (implementation-notes section 7), which is true for `/api` and `/API/...` but **false for the two spellings below**. Raised in severity because data is actually returned without the header.
- **Evidence (Verified by runtime probe on 127.0.0.1:6099, working tree, contact `9876543210` saved as "Probe Name"):**

| Request | Status | Body | `Cache-Control: no-store` |
|---|---|---|---|
| `POST /api/contacts/lookup` (canonical) | 200 | `{"found":true,"name":"Probe Name"}` | present |
| `POST /api;x=1/contacts/lookup` | 200 | `{"found":true,"name":"Probe Name"}` | **absent** |
| `POST /%61pi/contacts/lookup` (`%61` = `a`) | 200 | `{"found":true,"name":"Probe Name"}` | **absent** |
| `POST /%61pi/contacts` (save) | 201 | saved number and name echoed | **absent** |
| `POST /api/contacts;x=1/lookup` | 200 | found | present (starts with `/api/`) |
| `POST //api/contacts/lookup`, `/api/./contacts/lookup`, `/x/../api/contacts/lookup` | 404 | no data | n/a |

  Cause: `getRequestURI()` returns the raw, un-decoded, parameter-bearing string (`SecurityHeadersFilter.java:34`), while Tomcat and Spring MVC strip path parameters and decode before routing. CSP, nosniff and no-referrer are still present on these responses (they are unconditional, `:31-33`).
- **Affected files:** `src/main/java/com/calleridentifier/web/filter/SecurityHeadersFilter.java:34-36`; claims that become inaccurate: `ApiHeadersIntegrationTest.java:102-107` (Javadoc "the one edge path that reaches the controller is `/api/%63ontacts/lookup`"), README line "All responses under `/api/` carry `Cache-Control: no-store`" (CR2-004), requirement NFR-006(c) ("API responses that carry personal data send `Cache-Control: no-store`").
- **Impact:** Limited in practice. Responses are to POST requests without freshness information, so browsers and shared caches do not store them by default; the application is loopback-only; the app's own UI always uses the canonical path; a cross-origin page cannot send a JSON POST without CORS approval (a preflight test shows none is granted). The defect is nevertheless a real deviation from NFR-006(c) and from the stated invariant "a response containing a name is no-store", and it undermines the premise of the accepted CR2-001 decision. It is not Critical/High because no data reaches a party who did not already supply the number and no cache-poisoning route was found.
- **Recommended fix (needs approval; this edits a shared CAL-3 file, so the user decides):** choose one:
  1. Replace the raw-prefix check with a rule that cannot be bypassed by spelling: set `Cache-Control: no-store` on every response except `GET`/`HEAD` for the static assets (default-deny), or on all responses (the page and two scripts are tiny; static pages would then not be cached, which is acceptable for a local single-page app). This reverses the "prefix rule kept" decision and so needs the user's explicit consent.
  2. Keep the prefix rule but test the decoded, parameter-free path (`ServletRequestPathUtils` / `UrlPathHelper`, or `request.getServletPath()` plus `getPathInfo()`), so `;x=1` and `%61` normalise to `/api/...` first.
  3. Reject any `/api` request whose raw URI contains `;` or an encoded unreserved character (400/404) before routing.
  Add rows to `ApiHeadersIntegrationTest` for `/api;x=1/contacts/lookup`, `/%61pi/contacts/lookup`, `/%61pi/contacts` (and the save route), asserting `no-store` on every response that returns a name.
- **If the user keeps the behaviour:** record it as an accepted limitation, correct the README and the test Javadoc (CR2-003, CR2-004), and note that NFR-006(c) holds only for canonical spellings.

### CR2-003 - Low - Edge-path characterisation test omits the alias spellings and its Javadoc is inaccurate
- **Evidence:** `ApiHeadersIntegrationTest.java:109-149` covers 12 method/path pairs; none uses `;` path parameters or `%61`-style encoding of the first segment. The test's own invariant ("a response whose body contains the name must be `no-store`", `:142-144`) would have failed on `/api;x=1/contacts/lookup` had it been in the table. Javadoc at `:102-107` states `/api/%63ontacts/lookup` is "the one edge path that reaches the controller", which the probe disproves.
- **Affected files:** `src/test/java/com/calleridentifier/web/ApiHeadersIntegrationTest.java`.
- **Impact:** The test suite gives false assurance on the shared-header guarantee.
- **Recommendation:** add the rows named in CR2-002 and correct the Javadoc. **Status:** Resolved (section 7). Original: Open.

### CR2-004 - Low - README overstates the `no-store` guarantee
- **Evidence:** README API section (`README.md`, added paragraph after the lookup table): "All responses under `/api/` carry `Cache-Control: no-store`". Only requests whose raw URI starts with `/api/` do; see CR2-002. The same sentence is accurate for canonical paths.
- **Recommendation:** after the CR2-002 decision, either fix the code or reword to "API responses to canonical `/api/...` requests". **Status:** Resolved (section 7). Original: Open.

### CR2-005 - Low - `show`/`hide` helpers and `GENERIC_ERROR` duplicated between `app.js` and `search.js`
- **Evidence:** `search.js:21,27-35` vs `app.js:19-30`. The plan accepted this (RK-7: two independent IIFEs, no module system, `app.js` must not change).
- **Impact:** Two places to edit if the message or region behaviour changes. **Recommendation:** none now; if a third script is added, extract a shared `common.js`. **Status:** Open - accepted in plan.

### CR2-006 - Info - `search.js` null-guards only the form, input and button
- **Evidence:** `search.js:17-19` returns early if `form`, `input` or `searchButton` is missing, but the four result elements (`:11-14`) are used unguarded. `PageMarkupIntegrationTest` asserts all seven ids exist exactly once, so this cannot occur with the shipped page.
- **Recommendation:** optional hardening; no action required. **Status:** Resolved (section 7). Original: Open - optional.

### CR2-007 - Info - Dependency vulnerability scan has never run (Not Verified)
- **Evidence:** `pom.xml` has no scanner plugin; no `.github` workflow with a scanner; no lockfile (Maven); no report in `target/`. This change adds no dependency (diff of `pom.xml` is `<description>` only). Parent is Spring Boot 4.2.0, Playwright 1.66.0, Cucumber BOM 8.1.0, unchanged.
- **Impact:** Unknown. **Recommendation:** carry CR-002 (add OWASP Dependency-Check or OSV scanning in a later task). **Status:** Open - Not Verified, carried from CAL-3.

### CR2-008 - Info - Number enumeration, no rate limit, no Host validation (accepted)
- **Evidence:** `LookupController.java:30` is an unauthenticated lookup; README "Known limitations" documents it (DR-001, CR-005). The server binds to `127.0.0.1` (`application.properties`, unchanged). Accepted by the user. **Status:** Accepted.

### CR2-009 - Low - Invisible and non-ASCII characters written literally in test source
- **Evidence:** `LookupServiceTest.java:105-107` contain a real NBSP (bytes `C2 A0`), an en dash (`E2 80 93`) and Arabic-Indic digits (verified with `od -c`). They are invisible or visually ambiguous in review and fragile if an editor or encoding setting normalises them (the NBSP row looks like an ordinary space and would then change the expected result).
- **Recommendation:** use ` `, `–` and `٩...` escapes. **Status:** Open - optional.

### CR2-010 - Low - Some browser steps rely on timing and on Chromium's console wording
- **Evidence:** `SearchSteps.java:143-146` and `:167-175` poll with `waitForTimeout(50)` (up to 5 s); `:279` waits a fixed 300 ms before asserting no dialog; the native-submit scenario depends on a Chromium console error containing the text "form-action" (`:170`). Implementation notes report 3 stable runs; stability beyond that is Not Verified. The scenario fails closed (it fails rather than passes) if the text changes.
- **Recommendation:** keep; if flakiness appears prefer event-based waits (`page.waitForConsoleMessage`). **Status:** Open - Not Verified.

### CR2-011 - Info - Wrapped `<section>` content not re-indented in `index.html`
- **Evidence:** `index.html:12-36`: inner Save lines keep their old indentation inside the new `<section>`. This was a plan requirement ("every existing line byte-identical"). Cosmetic only. **Status:** Closed - deliberate.

## 4. Acceptance-criteria and requirement traceability

| Req | Implementation (file:line) | Test evidence | Verdict |
|---|---|---|---|
| AC-1 / FR-001 / FR-002 | `LookupService.java:21-29`, `LookupController.java:37`, `search.js:70-71` | `LookupApiIntegrationTest.foundReturns200WithExactBody`; `LookupServiceTest.formattedVariantsOfTheStoredNumberAreFound`; `ac1-ac4-literal-examples.feature` (literal "Ravi Kumar") | Covered |
| AC-2 / FR-003 | `Messages.java:13`, `LookupController.java:38-39`, `search.js:72-73` | `notFoundReturns200WithExactBodyAndNoNameProperty`; `ac2-lookup-not-found.feature` (guard step on each) | Covered |
| AC-3 / FR-004 / Q-4 (validate before query) | `LookupService.java:23-25`, `LookupController.java:40-41` | `LookupServiceTest.invalidInputNeverCallsTheRepository` (13 inputs + null); `LookupErrorPathIntegrationTest.invalidInputNeverReachesTheRepository` (mock `never()`); `invalidNumberGives400ValidationErrorWithTheExactMessage`; `ac3-lookup-invalid.feature`. Note: the browser still sends the request; "no search runs" is met server-side as approved in Q-4. | Covered |
| AC-4 / FR-005 | `PhoneNumber.normalize` reused unchanged | `ac4VariantsFindTheSameStoredContact` (7 variants); `ac4-lookup-normalisation.feature` (7 rows, one number per row) | Covered |
| FR-006 reuse | `LookupService.java:22-23,26` use `PhoneNumber.normalize/isValidNormalized` and `ContactRepository.findNameByNumber`; no copy of the rule | `numberSavedInFormattedFormIsFoundByPlainNumber` | Covered |
| FR-007 / CR-001 | `index.html` Search section, `search.js` | `save-then-search.feature` (save `+91 98765-00021`, find `9876500021` through the UI) | Covered (execution result agent-reported) |
| FR-008 read-only | repository `find` only | `lookupsNeverChangeStoredData`; `lookupNeverChangesStoredRows`; e2e row-count step | Covered |
| NFR-003 verbatim text | `Messages.java:13-14` | `LookupMessagesTest` (literals); API tests assert literal strings | Covered |
| NFR-004 privacy / safe rendering | no logging in `LookupService`/`LookupController`; `textContent` in `search.js`; fixed error bodies | `neitherTheNumberNorTheNameIsLogged`; `LookupErrorPathIntegrationTest` (log and body); `PageMarkupIntegrationTest.searchScriptIsServedAndAvoidsUnsafeDomApis`; `scenario-xss` | Covered |
| NFR-005 a11y | labelled input, role=status/alert, `aria-invalid`/`aria-describedby`, focus return | `scenario-accessibility`, `PageMarkupIntegrationTest.regionRolesMatchTheDesign`. Screen-reader announcement and colour contrast: Not Verified (also by implementation) | Covered except screen-reader / contrast (Not Verified) |
| NFR-006(a) number not in URL | POST route, `method="post"`, no `name` on search input | `getOnTheLookupRouteNeverReturnsAName`, `nfr006-privacy.feature` | Covered |
| NFR-006(b) CSP `form-action` | `SecurityHeadersFilter.java:26` | `ApiHeadersIntegrationTest`, `ContactApiIntegrationTest.java:262-266`, `scenario-native-submit-blocked` | Covered |
| NFR-006(c) `no-store` on personal-data responses | `SecurityHeadersFilter.java:34-36` | Canonical paths asserted; **alias spellings not covered and fail** | **Partially met** (CR2-002) |
| UI placement (Q-1), BR-005 trimmed name | `index.html`; reuse of CAL-3 trimming | `storedNameIsTheTrimmedNameFromSave`, `scenario-trimmed-name` | Covered |
| Q-7 Unicode behaviour | shared `PhoneNumber` | `LookupServiceTest` NBSP / en dash / Arabic-Indic rows | Covered |

Other checks requested: reuse of `PhoneNumber` and `findNameByNumber` - Verified; validate-before-query - Verified (code and mock test); POST not GET - Verified (`LookupController.java:30`, GET tests, probe shows GET alias also 405); `Cache-Control: no-store` - present for canonical `/api/` paths, bypassable (CR2-002); no secrets - Verified by search; stray `8080` outside artifacts/build/git - none.

## 5. Edits to approved CAL-3 files (blast-radius check against the diff)

| # | File and lines (diff) | What the diff actually changes | Approved basis | Verdict |
|---|---|---|---|---|
| 1 | `ContactController.java:21` | Class Javadoc reworded only; no code change | OQ-9 / design-review item 6 (comment-only) | **Within radius** |
| 2 | `ContactApiIntegrationTest.java` `noLookupRouteExists` -> `noGetLookupRouteExists` and its comment | Method name and comment only; both assertions (`isIn(404,405)`, `/api/contacts/9876543210` 404) byte-identical | OQ-9 / design-review item 7 | **Within radius** (comment line is over 120 chars; cosmetic) |
| 3 | `ContactApiIntegrationTest.java:262-271` (header test) | CSP expectation extended with `; form-action 'none'` (still exact equality via `Optional.contains`); two new `no-store` assertions for the save and malformed-JSON responses; `/` not asserted for `Cache-Control` | TASK-014, CR-003/CR-004 hardening | **Within radius; not weakened** |
| 4 | `SecurityHeadersFilter.java:16-19,26,34-36` | Class comment; CSP gains `form-action 'none'`; `no-store` when raw URI starts with `/api/` | CR-003/CR-004 shared hardening, design-review item 1 | **Within radius**, but behaviour gap CR2-001 / CR2-002 |
| 5 | `Messages.java:12-14` | Two constants and a comment added; no existing line changed | Design-review item 4 | **Within radius** |
| 6 | `index.html` (title, `<section>` wrappers, `id="save-heading"`, `method="post"` on `#contact-form`, Search section, `search.js` script tag) | All existing ids, `data-testid`s, labels, `novalidate` and result regions unchanged; `PageMarkupIntegrationTest.cal3HooksAreStillPresent` guards them | Design-review item 2 | **Within radius** |
| 7 | `styles.css:132-142` | 11 lines appended; no existing rule edited; uses existing `var(--border)` | Design-review item 3 | **Within radius** |
| 8 | `pom.xml:18` | `<description>` text only (no dependency/plugin/version change - Verified from the diff) | Design-review item 11 | **Within radius** |
| 9 | `scripts/test-e2e.ps1:3,7` | `.SYNOPSIS` and `.DESCRIPTION` text only. Line 7 is an addition beyond the "line 3" named in the plan but is comment text needed for accuracy | Design-review item 11 (cosmetic) | **Within radius** (minor, comment-only extension) |
| 10 | `RunCucumberE2ETest.java` Javadoc | Text only; no annotation changed | Design-review item 11 | **Within radius** |
| 11 | `README.md` | 8080 -> 6062 (two places) plus CAL-2 documentation; claim in CR2-004 | TASK-018 | **Within radius** (accuracy finding CR2-004) |
| 12 | `scripts/run-local.ps1:5,22-23` | Text and fallback `'8080'` -> `'6062'` plus one comment; nothing else | TASK-019 / user-directed | **Within radius** |
| 13 | `application.properties:6` | `server.port=8080` -> `6062`; pre-existing uncommitted user change, untouched by implementation, committed at Stage 8 per user decision | User-directed | **Pre-existing; unchanged by CAL-2 work** |

No file listed as "must NOT change" in `impl-plan.md` section 2 appears in `git status` (checked: `PhoneNumber`, `ContactService`, `ContactRepository`, `JdbcContactRepository`, `BodySizeLimitFilter`, `GlobalExceptionHandler`, `app.js`, `schema.sql`, `scripts/build.ps1`, `ApiTestSupport`, `Hooks`, `ContactSteps`, `ScenarioContext`, CAL-3 features all absent from the status).

## 6. Conclusion

- **No Critical or High findings. Nothing blocks progression on those grounds.**
- **CR2-002 (Medium)** is the one item that needs a human decision before the PR: it shows personal data can be returned without `Cache-Control: no-store` through `;` and `%61` spellings, which contradicts NFR-006(c) and the premise of the accepted 404 edge-path decision (CR2-001). The 404 edge paths (CR2-001) are recorded as Open - accepted per user decision (prefix rule kept).
- Test execution results (185 / 46 / 0 failures) are agent-reported; I did not re-run the suites. Dependency safety is Not Verified. Findings have not been posted as PR comments (no PR exists); the IDs CR2-001..CR2-011 are intended for that later step.
- Approval required: human approval of this Stage 6 review (and a decision on CR2-002) before Stage 7. No fix has been applied.

## 7. Re-review after fix round 1

| Field | Value |
|---|---|
| Re-reviewed at | 2026-12-19 |
| Scope | CR2-002, CR2-003, CR2-004, CR2-006 and regressions; CR2-001 (accepted) and CR2-005/007/008/009/010/011 (left out by decision) confirmed untouched |
| Evidence | `SecurityHeadersFilter.java`, `ApiHeadersIntegrationTest.java`, `README.md`, `search.js` read in full; `git status --short` (29 lines, same count as the first review); `git diff` for the filter and README; implementation-notes section 10 compared with the tree; commands and runtime probe below |
| Actions not taken | Nothing staged, committed or pushed; no PR, Jira or Confluence action; no source file or `workflow-session.json` edited by me |

### 7.1 Commands actually run (results observed by me)

- `mvn -B -o clean verify`: **187 tests, 0 failures, 0 errors, 0 skipped, BUILD SUCCESS** (`ApiHeadersIntegrationTest` 5, `PageMarkupIntegrationTest` 7, `LookupApiIntegrationTest` 41, `ContactApiIntegrationTest` 38, `LookupServiceTest` 33). This now independently confirms the unit/integration count for the current tree (185 before the round, +2 new tests).
- `mvn -B -o -P e2e clean test`: **46 tests, 0 failures, 0 errors, 0 skipped, BUILD SUCCESS** (`RunCucumberCal2E2ETest` 32, `RunCucumberE2ETest` 14). `scripts\test-e2e.ps1` itself was not run; the Maven command is the one it wraps (plus `-o`).
- Runtime probe on 127.0.0.1:6099 with fake data (`Probe Name`, number `9876543210`, in-memory H2): app started with `mvn -B -o -q spring-boot:run -Dspring-boot.run.arguments=--server.port=6099`, then stopped; port 6099 has no listener afterwards.

### 7.2 Per-finding status

| ID | Status | Evidence |
|---|---|---|
| CR2-002 | **Resolved** | `isApiPath` (`SecurityHeadersFilter.java:48-53`) tests `getServletPath()+getPathInfo()`, the container-decoded, `;`-stripped, normalised path that MVC routes on. Probe (200 with the name, all with `Cache-Control: no-store`): `/api;x=1/contacts/lookup`, `/%61pi/contacts/lookup`, `/api/contacts/lookup;`, `/api/contacts/%6Cookup`, and `/api\contacts/lookup` (the container maps the backslash to `/` and routes it; no-store present). Before the fix the first two had no `Cache-Control` (first review). |
| CR2-003 | **Resolved** | New `aliasSpellingsThatReachTheControllerAreNoStore` (10 rows incl. the two save routes, plus three 404-without-`Cache-Control` rows) and `malformedSpellingsNeverReturnContactData` (6 paths, status >= 400, no name). Javadoc at `:102-109` corrected. Would the alias test fail on the old filter: yes, by inspection (`/api;x=1/...` and `/%61pi/...` raw URIs do not start with `/api/`, so `no-store` is absent while the body carries the name); this matches the notes' reported pre-fix failure, which I did not reproduce. The malformed-spellings test is a guard and passes on both filters (as the notes state). |
| CR2-004 | **Resolved** | `README.md:124-127` now says responses to requests whose decoded path (percent-encoding and `;` removed) is under `/api/` carry `no-store`, and `/api` and `/API/...` return 404 without it and without personal data. Matches the probe: `/api`, `/API/contacts/lookup`, `/%41pi/...` -> 404, no `Cache-Control`, no name. |
| CR2-006 | **Resolved** | `search.js:17-20` returns early if any of the seven elements is missing; this is the only change. The shipped page has all seven ids exactly once (`PageMarkupIntegrationTest` 7/7 passed; the 32 CAL-2 e2e scenarios pass), so there is no behaviour change on the shipped page. |
| CR2-001 | Unchanged, accepted | `/api` and `/API/contacts/lookup` still 404 without `Cache-Control` and without data (probe, and existing test rows `:116-121`, untouched). |
| CR2-005/007/008/009/010/011 | Unchanged | `search.js`/`app.js` helpers still duplicated; `pom.xml` diff still `<description>` only (no scanner; dependency safety remains Not Verified); `LookupServiceTest` and `SearchSteps` not in the fix round. |

### 7.3 Targeted checks requested

- **(a) Bypass attempts** (probe, `curl --path-as-is`): `/%2561pi/...` and `/api%252F...` (double encoding) -> 404, no data; `/%41pi/...` -> 404, no data; encoded `%2F` and `%5C` -> 400, no data; `/api/contacts/lookup%00` -> 400; `/api/contacts/lookup%3Bx` -> 404 (no-store, no data); matrix params in other segments (`/api/;a/contacts/...`, `/;a=b/api/...`) -> 404, no data; `/%2e/api/...` and `/api/%2e%2e/api/...` -> 404, no data. Every response that returned the name had `no-store`. False positives: only 404/405 responses under the `/api/` prefix get `no-store`, which is intended and harmless. Error dispatch: `OncePerRequestFilter` does not re-run on the ERROR dispatch, and headers set on the original response survive (`/api/contacts/lookup/` 404 and `GET /api/contacts/lookup` 405 carry `no-store`). Forwards: none in the application. Context path: none configured (no `server.servlet.context-path` in `application.properties`); `getServletPath()+getPathInfo()` excludes any context path, so the rule stays right if one is added. Only embedded Tomcat was tested.
- **(b) Tests meaningful, pre-existing assertions intact:** `everyLookupAndSaveOutcomeCarriesAllHeadersIncludingNoStore`, `staticPageCarriesCspNosniffAndNoReferrer` and the 12 rows of `edgePathsFollowThePrefixRuleAndNeverLeakContactData` are present with the same content as in the first review (only the Javadoc above the edge test changed). `ContactApiIntegrationTest` is not part of this round. The edge test's raw `path.startsWith("/api/")` invariant is still correct for its 12 rows (none uses an alias spelling). Caveat: the file is untracked, so "intact" is judged against my first-review notes, not a git diff.
- **(c) README accuracy:** accurate (see CR2-004).
- **(d) `search.js`:** pure guard extension; `PageMarkupIntegrationTest` constraints (seven ids once; no unsafe DOM APIs; script served) hold and the test passes.
- **(e) CAL-3 regression:** the filter is shared; `ContactApiIntegrationTest` 38/38 and the 14 CAL-3 e2e scenarios pass. CSP, nosniff and no-referrer remain unconditional (`:33-35`) and were present on the probed responses. The only behavioural change is that more spellings now receive `no-store`.
- **(f) Notes section 10 vs reality:** matches what I found (filter, tests with the 10 alias rows and 6 malformed paths, README sentence, `search.js` guard; counts 187 and 46 reproduced). One imprecision, no impact: the notes say `//api/...` and `/api/./...` "also carry no-store now"; that is a side effect of normalisation and the test correctly asserts only "no data".

### 7.4 New findings

None at Critical, High, Medium or Low. Observation (pre-existing, unaffected by this change, not a finding): `GET /error` returns 500 with CSP present and no data.

### 7.5 Recommendation

Fix round 1 resolves CR2-002 (Medium), CR2-003, CR2-004 and CR2-006 with no regression found. Unresolved Critical/High: none. Open Medium: none. Remaining items are the documented limitations only. Updated totals: Critical 0, High 0, Medium 0; Low open 4 (CR2-001 accepted, CR2-005, CR2-009, CR2-010); Info 3 (CR2-007 Not Verified, CR2-008 accepted, CR2-011 closed); Resolved 4 (CR2-002, 003, 004, 006). Findings are not yet posted as PR comments (no PR exists).

Approval required: explicit human approval of Stage 6 before Stage 7. Nothing in this review is approval.

## 8. Independent re-review after fix round 1 (2026-12-19), second pass

Note on provenance: while I was running this re-review, section 7 above appeared in this file (file modified 14:26; I did not write it, and it reaches the same conclusions). I kept it intact and add my own checks here rather than overwrite it. Where the two differ, this section is additive. Approval status is unchanged: **DRAFT / Awaiting human approval**; Stage 6 is not approved.

### 8.1 Commands actually run by me (observed results)

| Command | Result |
|---|---|
| `git status --short`, `git diff` (filter, README), full reads of `SecurityHeadersFilter.java`, `ApiHeadersIntegrationTest.java`, `search.js`, `implementation-notes.md` section 10 | read-only |
| `mvn -B -o clean verify` | **Tests run: 187, Failures: 0, Errors: 0, Skipped: 0, BUILD SUCCESS** (`ApiHeadersIntegrationTest` 5, `ContactApiIntegrationTest` 38, `LookupApiIntegrationTest` 41, `LookupServiceTest` 33, `PageMarkupIntegrationTest` 7). The ERROR log lines in the output come from intentional error-path tests. |
| `mvn -B -o -P e2e clean test` | **Tests run: 46, Failures: 0, Errors: 0, Skipped: 0, BUILD SUCCESS** (`RunCucumberCal2E2ETest` 32, `RunCucumberE2ETest` 14). `scripts\test-e2e.ps1` itself was not run. |
| `mvn -B -o -q spring-boot:run -Dspring-boot.run.arguments=--server.port=6099` plus `curl --path-as-is` probes (fake data `Probe Name`, `Alias ...`) | see 8.2. My first start was killed by my own cleanup command mid-probe; I restarted it and repeated the HEAD, OPTIONS and save probes. The app was then stopped; port 6099 has no listener (only TIME_WAIT sockets); the run log has no match for the probe number or names. |

Not run: `scripts\build.ps1`, `scripts\run-local.ps1`, `scripts\test-e2e.ps1`, any dependency scanner.

### 8.2 CR2-002 probe results (fix verified)

Rule: `isApiPath` = `getServletPath()` + `getPathInfo()` (null-safe, `SecurityHeadersFilter.java:48-53`), case-sensitive `startsWith("/api/")`. The DispatcherServlet is mapped on `/`, so the servlet path is the container-decoded, `;`-stripped, normalised path and path info is null (handled).

| Request | Status | Name or saved number in body | `Cache-Control` |
|---|---|---|---|
| `POST /api/contacts/lookup`, `/api;x=1/...`, `/%61pi/...`, `/%61pi;x=1/...`, `/api/contacts/lookup;jsessionid=x`, `/api/%63ontacts/lookup`, `/api/contacts/%6cookup` | 200 | yes | `no-store` on all |
| `POST /api;x=1/contacts`, `/%61pi/contacts`, `/api/contacts;x=1` (save) | 201 | yes | `no-store` on all |
| `POST /%2561pi/contacts/lookup`, `/%2561pi/contacts` | 404 | no | none (double encoding decodes once to `/%61pi`, which is not a route; no data) |
| `POST /API/contacts/lookup`, `/API/contacts`, `/api` | 404 | no | none (CR2-001 pins hold) |
| `POST /api/`, `//api/contacts/lookup`, `/api/contacts/lookup/`, `/api/contacts/lookup%3Bx`, `/api/%2e/contacts/lookup` | 404 | no | `no-store` (harmless) |
| `POST /api%2Fcontacts/lookup`, `/api/contacts%2Flookup`, `/api/contacts/lookup%2F`, `/api/contacts/lookup%00` | 400 | no | none (rejected by the container; no data) |
| `HEAD` on `/api/contacts`, `/api/contacts/lookup` and the `;x=1` and `%61pi` spellings | 405 | no | `no-store` |
| `OPTIONS` on the same paths | 200 (`Allow: POST,OPTIONS`) | no | `no-store` |
| `HEAD`/`OPTIONS` on `/API/contacts` | 404 | no | none |
| `GET` on `/api/contacts`, `/api/contacts/lookup` and the alias spellings | 405 | no | `no-store` |
| `GET /API/contacts` | 404 | no | none |

Result: **no spelling returned a name or saved number without `Cache-Control: no-store`.** A null servlet path or path info is handled by the null checks. The ERROR dispatch is not filtered again (`OncePerRequestFilter`), but the headers set on the original response survive (the 404 and 405 responses above carry `no-store`). There is no HEAD or OPTIONS alias test, but those responses carry no data and were probed with `no-store`.

### 8.3 Checklist verdicts

1. CR2-002: **Fixed.** Correct and robust for every spelling tried; no gap found.
2. CR2-003: **Fixed.** `aliasSpellingsThatReachTheControllerAreNoStore` asserts status, all four headers, `no-store`, and that the body carries the stored or saved name (10 rows), and keeps case-sensitive 404-without-`Cache-Control` rows (`/API;x=1/...`, `/%41PI/...`, `/api;x=1`). The CR2-001 pins (`/api`, `/API/contacts/lookup` -> 404, no `no-store`) are still in `edgePathsFollowThePrefixRuleAndNeverLeakContactData`. No existing assertion was removed or weakened (only the Javadoc above that test changed; the file is untracked, so I compared with my first-review notes, not a git diff). Javadoc is accurate. Brittle assumption: the tests rely on the JDK `HttpClient` sending `%61` and `;` literally (it does; the tests pass). The `Alias Saved` substring check also matches `Alias Saved 2`, which is intended.
3. CR2-004: **Fixed.** README diff against HEAD shows the CAL-2 documentation from the first round plus the single reworded sentence; it is accurate against the probe (`/api` and `/API/...` 404 without `no-store`, no personal data) and does not over-claim.
4. CR2-006: **Fixed.** `search.js:17-19` returns early if any of the seven elements is missing. Behaviour on the shipped page is unchanged (all ids present once; 32 CAL-2 e2e scenarios pass). No `innerHTML`, `eval`, `document.write` or inline style is introduced (`textContent` only); `PageMarkupIntegrationTest` 7/7.
5. Regressions: the shared filter only adds `no-store` to more spellings; CSP, nosniff and no-referrer stay unconditional. `ContactApiIntegrationTest` 38/38 and the 14 CAL-3 e2e scenarios pass, so no CAL-3 regression.
6. Files unchanged by this round (timestamps and content): `app.js` (2026-12-17), `LookupServiceTest.java`, `SearchSteps.java`, `pom.xml` (all 2026-12-19 00:3x to 00:48, before the first review). Files newer than the first review: the filter, `ApiHeadersIntegrationTest`, `README.md`, `search.js`, `implementation-notes.md`, `workflow-session.json` (orchestrator-owned) and, see CR2-013, two files that were not part of the round.

### 8.4 Final status of every finding

| ID | Final status | Documented where a reviewer will see it |
|---|---|---|
| CR2-001 | Open - accepted per user decision | Test pins; this review; implementation-notes section 10 |
| CR2-002 | **Fixed** (tests and probe) | n/a |
| CR2-003 | **Fixed** | n/a |
| CR2-004 | **Fixed** | n/a |
| CR2-005 | Open - documented limitation | `impl-plan.md` (RK-7) and this review |
| CR2-006 | **Fixed** | n/a |
| CR2-007 | Open - documented limitation (Not Verified) | `impl-plan.md:233`, `design-review.md:219` (carried CR-002), CAL-3 `pr-summary.md`, this review |
| CR2-008 | Accepted | README Known limitations (DR-001) |
| CR2-009 | Open - documented limitation, **only in this review** | see CR2-012 |
| CR2-010 | Open - documented limitation; Not Verified beyond 3 runs | `implementation-notes.md` sections 7 and 8 |
| CR2-011 | Closed - deliberate | `impl-plan.md` requirement |
| CR2-012 | New, Info | below |
| CR2-013 | New, Info | below |

### 8.5 New findings

- **CR2-012 - Info - the test-source Unicode literals (CR2-009) are not recorded in the README, implementation-notes or the plan.** Evidence: `LookupServiceTest.java:105-107` writes a real NBSP, en dash and Arabic-Indic digits literally; my search of README, `implementation-notes.md` and `impl-plan.md` found only the product-level NBSP limitation in the README, not the test-source fragility. Impact: a future editor may normalise the characters and silently change the expected result. Recommendation: add one line to implementation-notes section 8, for example "`LookupServiceTest` contains a literal NBSP, en dash and Arabic-Indic digits; keep them as raw characters or convert them to unicode escapes, because an editor that normalises them changes the test." (I did not edit it.)
- **CR2-013 - Info - two tracked files outside the CAL-2 scope were modified while this re-review was running.** Evidence: `git status --short` now lists `M CLAUDE.md` and `M .claude/agents/sdlc-orchestrator.md` (both modified 14:25; absent from the status at the start of the task and from section 1). `git diff` shows a new "Prompt Discipline" section in `CLAUDE.md` and a changed requirement-approval commit rule in the orchestrator prompt. I did not make them and they are not part of fix round 1. Impact: they are workflow-policy files; if committed with the CAL-2 branch without review they would be an unreviewed change to the SDLC rules. Recommendation: the human should confirm they are intended and commit them separately or exclude them from the CAL-2 PR. `git status --short` is now 31 lines, not 29.

### 8.6 NFR-006(c) traceability and verdict

| Req | Implementation | Test evidence | Verdict |
|---|---|---|---|
| NFR-006(c): API responses that carry personal data send `Cache-Control: no-store` | `SecurityHeadersFilter.java:36-38, 48-53` (decoded servlet path + path info, `/api/` prefix) | `aliasSpellingsThatReachTheControllerAreNoStore` (10 alias rows), `everyLookupAndSaveOutcomeCarriesAllHeadersIncludingNoStore`, `edgePathsFollowThePrefixRuleAndNeverLeakContactData`, `malformedSpellingsNeverReturnContactData`; probe in 8.2 | **Covered** |

Unresolved Critical: none. Unresolved High: none. Open Medium: none. Open Low: CR2-001 (accepted), CR2-005, CR2-009, CR2-010 (documented limitations). Open Info: CR2-007 (Not Verified), CR2-008 (accepted), CR2-012, CR2-013. Findings are not yet posted as PR comments (no PR exists).

Approval required: explicit human approval of Stage 6 before Stage 7. Nothing in this review is approval.
