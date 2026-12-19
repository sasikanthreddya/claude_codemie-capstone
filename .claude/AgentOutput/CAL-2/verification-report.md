# Verification Report: CAL-2 - Story 1: Look up a caller's name by phone number

| Field | Value |
|---|---|
| Jira issue | CAL-2 (Epic CAL-1) |
| Run ID / branch | CAL-2 / `feature/CAL-2` (nothing staged, nothing committed; `git status --short` = 31 lines before and after this stage) |
| Stage | 7 - Verification (verification-agent) |
| Executed at | 2026-12-19 (about 15:11-15:25 local) |
| **Approval Status** | **DRAFT (awaiting human approval).** Stage 6 was approved by the user on 2026-12-19; Stage 7 was approved to start only. Nothing here is approval of Stage 7, a commit, push, PR, Jira write or Confluence publication. |

Legend: Passed / Failed / Blocked / Not Verified / Not Applicable. "Executed by me" means I ran it in this stage and saw the output. Figures from earlier artifacts are not reused as evidence.

## 1. Result summary

| Area | Result |
|---|---|
| Unit + integration (`mvn -B -o clean verify`) | **Passed**: 187 run, 0 failures, 0 errors, 0 skipped |
| e2e Gherkin + Playwright (`mvn -B -o -P e2e clean test`) | **Passed**: 46 run (32 CAL-2 + 14 CAL-3), 0 failures, 0 errors, 0 skipped |
| Live probe on 127.0.0.1:6062 | **Passed** (all expected statuses, bodies, headers; app stopped, no listener left) |
| Every AC-1..AC-4, FR-001..008, NFR-003..006 | Verified by executed evidence (matrix, section 4). Exceptions listed in section 7 |
| Dependency vulnerability scan (CR2-007) | **Not Verified** (no scanner exists or ran) |
| Screen-reader announcement, colour contrast, visual layout | **Not Verified** |
| Docs generator validation | **Not Applicable** (no generator) |
| Failed / Blocked checks | **None** |

Recommendation (section 9): applicable requirements are verified; nothing requires a fix. Stage 7 can be approved by the human; open items are documented limitations.

## 2. Commands actually run (Executed by me)

| # | Command | Exit | Result |
|---|---|---|---|
| 1 | `mvn -B -o clean verify` | 0 | `Tests run: 187, Failures: 0, Errors: 0, Skipped: 0`, BUILD SUCCESS (offline resolution worked). Javac compile ran as part of the build (type-check). |
| 2 | `mvn -B -o -P e2e clean test` (the command `scripts\test-e2e.ps1` wraps, plus `-o`) | 0 | `Tests run: 46, Failures: 0, Errors: 0, Skipped: 0`, BUILD SUCCESS. Chromium was already available (no download needed). |
| 3 | `mvn -B -o -q clean package -DskipTests` | 0 | Built `target\caller-identifier-0.1.0.jar` (24 148 288 bytes) for the live probe only. |
| 4 | `java -jar target\caller-identifier-0.1.0.jar` (no overrides) plus `curl --path-as-is` probes | n/a | App listened on `127.0.0.1:6062` (the value in `application.properties`, lines 5-6); probe results in section 5. Process stopped afterwards. |

Per-class counts for command 1: `ContextLoadsTest` 1, `ContactNameTest` 9, `LookupMessagesTest` 2, `MessagesTest` 3, `PhoneNumberTest` 17, `JdbcContactRepositoryTest` 8, `SchemaTest` 5, `ContactServiceTest` 7, `LookupServiceTest` 33, `ApiHeadersIntegrationTest` 5, `ConcurrentSaveIntegrationTest` 5, `ContactApiIntegrationTest` 38, `GlobalExceptionHandlerTest` 2, `LookupApiIntegrationTest` 41, `LookupErrorPathIntegrationTest` 4, `PageMarkupIntegrationTest` 7 (total 187). The `ERROR` log line in the output comes from the intentional DB-failure test (`LookupErrorPathIntegrationTest`).

Command 2: `RunCucumberCal2E2ETest` 32, `RunCucumberE2ETest` 14. Parsed from the generated JSON reports: `cucumber-cal2.json` has 7 features, 32 scenarios, 190 steps, all `passed`; `cucumber.json` has 3 features, 14 scenarios, 79 steps, all `passed`.

Not run (and why): `scripts\test-e2e.ps1` itself (the Maven command it wraps was run instead; difference is only `-o`); `scripts\build.ps1` and `scripts\run-local.ps1` (Stage 8 / TASK-025, gated, not approved); any dependency scanner (none exists). All are classified in section 6.

## 3. Gherkin and e2e evidence

- Feature files exist in `tests/features/CAL-2/` (7 files, 20 scenario/outline definitions, expanding to 32 executed scenarios): `ac1-ac4-literal-examples`, `ac2-lookup-not-found`, `ac3-lookup-invalid` (outline 7 rows + whitespace scenario), `ac4-lookup-normalisation` (outline 7 rows), `nfr006-privacy`, `regions-and-ui` (8), `save-then-search`. Each is tagged `@CAL-2` plus AC/FR/NFR tags. Existing CAL-3 features (`tests/features/CAL-3/`, 3 files) untouched.
- Playwright automation: `tests/e2e/java/com/calleridentifier/e2e/RunCucumberCal2E2ETest.java` and `SearchSteps.java` (Cucumber-JVM + Playwright for Java, Chromium, real application on a random port). **Executed: 32 of 32 scenarios passed** in the CAL-2 runner; the CAL-3 runner (14 of 14) also passed, so no CAL-3 UI regression.
- CR-001 evidence (CAL-3 AC1 end to end): `save-then-search.feature` scenario "A contact saved with a +91 number is found by its plain number" (tags `@CAL-3 @AC-CAL3-1 @FR-003 @CR-001 @FR-007`) **passed** through the real UI in command 2. This is the evidence for the human to decide closing CR-001; I did not close it and wrote nothing to Jira.
- Report locations (git-ignored, not committed, per OQ-3):
  - `C:\Users\SasikanthReddyA\Documents\claude-capstone\target\cucumber-reports\cucumber-cal2.html` and `.json` (CAL-2)
  - `C:\Users\SasikanthReddyA\Documents\claude-capstone\target\cucumber-reports\cucumber.html` and `.json` (CAL-3)
  - Surefire XML/TXT reports: `target\surefire-reports\` (regenerated by command 2; only the e2e classes are there now because `clean` removed the command 1 reports; command 1 counts above are from its console output)
  - Failure screenshots: `test-results\e2e\`. No scenario failed in this run, so nothing was written by it. The directory contains 5 PNGs dated 2026-12-17 and 2026-12-19 00:47 from earlier runs (the 00:47 ones are from the Stage 5 mutation sanity check); they are stale and not evidence of anything in this run.
  - `target\` is wiped by the next `clean`; copy it elsewhere if the raw reports must be kept (OQ-3 says only a summary and paths go in the repo).
- Linking results from Jira or Confluence: **not done** (Jira writes held by the user's Q-6 answer; Confluence only after a human merge and explicit approval).

## 4. Requirement-to-evidence traceability

"Unit/API" evidence ran in command 1; "e2e" evidence ran in command 2; "probe" ran in command 4. All Passed unless a verdict says otherwise.

| Req | Executed evidence | Verdict |
|---|---|---|
| AC-1 / FR-001 / FR-002 (saved name shown) | Unit/API: `LookupApiIntegrationTest.foundReturns200WithExactBody`, `LookupServiceTest.formattedVariantsOfTheStoredNumberAreFound`. e2e: `ac1-ac4-literal-examples` "The saved name is shown for the number as typed and for the +91 form" (literal "Ravi Kumar"). Probe: `{"found":true,"name":"Probe Person"}` | **Passed** |
| AC-2 / FR-003 (exact "No name found for this number") | Unit/API: `notFoundReturns200WithExactBodyAndNoNameProperty`, `validUnknownNumberIsNotFound`, `nearMissDoesNotMatch`. e2e: `ac2-lookup-not-found` (3 scenarios, each with the no-contact guard step). Probe: 200 `{"found":false,"message":"No name found for this number"}` | **Passed** |
| AC-3 / FR-004 / BR-002 / BR-006 (exact "Please enter a valid phone number", no search runs) | Unit/API: `invalidNumberGives400ValidationErrorWithTheExactMessage`, `missingNullOrNonStringNumberGives400ValidationError`, `emptyBodyGives400NeverA500`, `LookupServiceTest.invalidInputNeverCallsTheRepository`, `LookupErrorPathIntegrationTest.invalidInputNeverReachesTheRepository` (mock never called). e2e: `ac3-lookup-invalid` (8 executed scenarios: empty, letters, 9 digits, 11 digits, `+91`, `919876543210`, `+91 12345`, whitespace). Probe: empty, letters, short, long, `{}`, numeric -> 400 with the exact message. Note: "no search runs" is met server-side (validate before any query) as approved in Q-4; the browser still sends the request | **Passed** |
| AC-4 / FR-005 / BR-001 / BR-003 (spaces, dashes, +91) | Unit/API: `ac4VariantsFindTheSameStoredContact` (7 variants), `prefixIsStrippedOnlyOnceSoANumberStartingWith91IsFound`. e2e: `ac4-lookup-normalisation` (7 rows), literal `+91 98765-43210` scenario. Probe: save `+91 98765-43299`, find by `9876543299` and by `+91 98765-43299` | **Passed** |
| FR-006 shared normaliser and column | `numberSavedInFormattedFormIsFoundByPlainNumber`; code inspection: `LookupService` calls `PhoneNumber.normalize/isValidNormalized` and `ContactRepository.findNameByNumber` (no copy) | **Passed** |
| FR-007 / CR-001 save then search via the UI | e2e `save-then-search.feature` (passed); e2e `regions-and-ui` stale-result scenarios (found/not-found cleared after a Save; in-flight search ignored) | **Passed** |
| FR-008 read-only | `lookupsNeverChangeStoredData`, `lookupNeverChangesStoredRows`; e2e row-count-unchanged step in the search scenarios | **Passed** |
| BR-004 / BR-005 trimmed name, number 0-5 first digit | `storedNameIsTheTrimmedNameFromSave`, `numberStartingWithZeroIsSearchable`, `numbersStartingWithZeroToFiveAreSearchable`; e2e `scenario-trimmed-name`, `scenario-zero-start`; probe (saved `  Probe Person  `, returned `Probe Person`) | **Passed** |
| NFR-001 / NFR-002 persistence | Not Found in Jira; in-memory by user decision. Data loss on restart is documented in README (lines 13-15, 131-132). The probe app started empty (a "not found" for an unsaved number) but a restart-loss test was not run | **Passed (documentation check only)**; behaviour on restart **Not Verified** (design, accepted) |
| NFR-003 verbatim messages | `LookupMessagesTest` (2), literal strings in API and e2e assertions, probe bodies | **Passed** |
| NFR-004 privacy / safe rendering | `neitherTheNumberNorTheNameIsLogged`, `LookupErrorPathIntegrationTest` (503/500 bodies and logs contain no number, name or stack), `PageMarkupIntegrationTest.searchScriptIsServedAndAvoidsUnsafeDomApis`, `htmlLookingNameIsReturnedVerbatimAsAJsonString`, e2e `scenario-xss`; probe: after 20+ requests the application's stdout/stderr contained 0 matches for the probe numbers or names | **Passed** |
| NFR-005 accessibility | e2e `scenario-accessibility` (labelled input, `role=status`/`alert`, `aria-invalid`, `aria-describedby`, focus return), `PageMarkupIntegrationTest.regionRolesMatchTheDesign`, e2e `scenario-enter-key`, `scenario-failure`, `scenario-edit-clears` | **Passed** for the DOM attributes; screen-reader announcement and colour contrast **Not Verified** |
| NFR-006(a) number never in URL/history/logs | `getOnTheLookupRouteNeverReturnsAName`, `bothFormsPostAndTheSearchInputHasNoNameAttribute`; e2e `scenario-url-and-headers` (no `?`, no number in URL, request is `POST` without query); probe: `GET /api/contacts/lookup` and `?number=...` -> 405, no name | **Passed** |
| NFR-006(b) CSP `form-action 'none'` | `ApiHeadersIntegrationTest`, `ContactApiIntegrationTest.securityHeadersArePresentOnStaticAndApiResponses`, e2e `scenario-native-submit-blocked` (browser refused a bypassing native submit); probe: header present on `/` and on API responses | **Passed** |
| NFR-006(c) `Cache-Control: no-store` on personal-data responses | `everyLookupAndSaveOutcomeCarriesAllHeadersIncludingNoStore`, `aliasSpellingsThatReachTheControllerAreNoStore` (10 alias rows incl. `;x=1` and `%61`), `malformedSpellingsNeverReturnContactData`, e2e `scenario-url-and-headers`. Probe (see section 5): `/api;x=1/contacts/lookup`, `/%61pi/contacts/lookup`, `/%61pi/contacts` -> 200/201 with `no-store` | **Passed** (CR2-002 fix confirmed) |
| UI placement (Q-1), section on same page | `PageMarkupIntegrationTest.searchSectionAndScriptsArePresent`, `cal3HooksAreStillPresent`, `searchIdsAreDistinctFromSaveIds`; probe: page contains `search-form`, `search-phone`, `search.js` | **Passed** |
| Q-7 Unicode behaviour (NBSP, en dash, Arabic-Indic digits invalid) | `LookupServiceTest.invalidInputNeverCallsTheRepository` rows | **Passed** |
| Error paths 400/413/415/503/500 | `LookupApiIntegrationTest` (415 wrong/missing type, 413 Content-Length and chunked, 400 malformed JSON), `LookupErrorPathIntegrationTest` (503 x2, 500, never "not found"); probe: 415, 413, 400 | **Passed** |
| CAL-3 regression (shared filter, page, CSS, messages edited) | `ContactApiIntegrationTest` 38/38, `MessagesTest`, `GlobalExceptionHandlerTest`, `ConcurrentSaveIntegrationTest`, all 14 CAL-3 e2e scenarios | **Passed** |

Every CAL-2 AC and FR has at least one executed test or scenario; no criterion is left without execution evidence. The items marked Not Verified are listed in section 7.

## 5. Live probe on 127.0.0.1:6062 (Executed by me, fake data only)

The jar started with no overrides and bound `127.0.0.1:6062` (confirms the `application.properties` value and the README's port). Data was saved only in in-memory H2 under fake numbers (`9876543299`, `9876500095`) and vanished when the process stopped.

| Probe | Status | Body (abbreviated) | `Cache-Control` |
|---|---|---|---|
| `POST /api/contacts` save `+91 98765-43299` / `  Probe Person  ` | 201 | saved as `9876543299` / `Probe Person` | no-store |
| Lookup `9876543299` | 200 | `{"found":true,"name":"Probe Person"}` | no-store |
| Lookup `+91 98765-43299` | 200 | found, same name | no-store |
| Lookup `9876500094` (never saved) | 200 | `{"found":false,"message":"No name found for this number"}` | no-store |
| Lookup empty / `98765abc10` / `12345` / `98765432101` / `{}` / numeric | 400 | `{"code":"VALIDATION_ERROR","message":"Please enter a valid phone number"}` | no-store |
| Malformed JSON | 400 | `BAD_REQUEST` | no-store |
| Wrong Content-Type | 415 | n/a | n/a |
| 17 000-byte body | 413 | n/a | n/a |
| `GET /api/contacts/lookup`, `...?number=9876543299` | 405 | no name | no-store |
| CR2-001: `POST /api`, `POST /API/contacts/lookup` | 404 | Spring "No static resource" JSON, no contact data | none (accepted, user decision) |
| CR2-002: `POST /api;x=1/contacts/lookup`, `/%61pi/contacts/lookup` | 200 | found | **no-store present** |
| CR2-002: `POST /%61pi/contacts` (save alias) | 201 | saved | **no-store present** |
| `GET /` | 200 | page contains the search form, `search.js`, both forms `method="post"`, the search input has no `name` attribute | CSP with `form-action 'none'`, nosniff, no-referrer present |

Cleanup: the process I started (pid 28440) was stopped; process gone; `Get-NetTCPConnection` shows 0 listeners on 6062. Application output contained 0 matches for the probe numbers or names. Observation (not caused by me, not touched): an unrelated `java` process (pid 8864) is listening on port 8080; it is not this run's app and I did not stop it. It is a reminder that 8080 is the old default; the README and scripts now say 6062.

## 6. Check classification (applicable and not applicable)

| Check | Result | Evidence / rationale |
|---|---|---|
| Unit + integration tests | **Passed** | Section 2, command 1 |
| e2e (Gherkin + Playwright) | **Passed** | Section 2, command 2 |
| Compile / type-check | **Passed** | Part of commands 1-3 (Maven compiles main, test and e2e sources) |
| Lint / static analysis | **Not Applicable** | `pom.xml` has no checkstyle, spotbugs, pmd, spotless or similar plugin (searched); no lint script in `scripts/` |
| Code coverage | **Not Applicable** | No jacoco or coverage requirement in the repository or approved ACs |
| Error handling (400/413/415/503/500, malformed/missing input) | **Passed** | Section 4 |
| Empty source directory / "Not Found" behaviour (generator sense) | **Not Applicable** | There is no generator; the product "Not Found" behaviour (valid unknown number) is covered by AC-2 |
| README/ARCHITECTURE generator validation, deterministic generated output, manual-section preservation | **Not Applicable** | Verified: no generator script (`scripts/` holds only `build.ps1`, `run-local.ps1`, `test-e2e.ps1`), no `docs/` directory, no `ARCHITECTURE*.md` outside `.claude/`, no generator plugin in `pom.xml`. README and workflow Markdown are hand-written |
| Deterministic output | **Passed (limited)** | The same suites passed with identical counts (187 / 46) in my run and in the two earlier independent runs recorded in code-review section 7/8 (not copied as my evidence); flakiness beyond these runs is Not Verified (CR2-010) |
| README accuracy for port 6062 | **Passed** | README lines 60 and 76 say 6062; `application.properties:6` is `server.port=6062`; the app bound 6062 in the probe; grep for `8080` in `src`, `tests`, `scripts`, `README.md`, `pom.xml` finds nothing. `scripts\run-local.ps1` itself was not executed (Not Verified; code review read it) |
| Secret exclusion | **Passed** | Pattern search over `src`, `tests`, `scripts`, `README.md`, `pom.xml` and `.claude/AgentOutput/CAL-2/` found no secret value (only the pre-existing empty `spring.datasource.password=` and prose). `git ls-files` lists `.env.example` only; `.env` and `.mcp.json` are git-ignored (`git check-ignore` confirmed). I did not read or print any `.env` value |
| CI | **Not Applicable** | No `.github/workflows` exists (only `.github/modernize` tooling); no CI result exists to cite |
| Dependency vulnerability scan (CR2-007 / CR-002) | **Not Verified** | `pom.xml` has no OWASP Dependency-Check, OSV, or similar plugin; no Dependabot config; no scanner report exists; none was run. This change adds no dependency (the `pom.xml` diff is the `<description>` only per code review). Absence of changes is not evidence of safety |
| `scripts\build.ps1`, `scripts\run-local.ps1`, `scripts\test-e2e.ps1` | **Not Verified** (not run) | Stage 8 / TASK-025 tasks are gated; `-o` Maven equivalents of the build and e2e were run (commands 2 and 3) and the jar was started manually |
| Pre-existing / out-of-scope failures | None found | No failure of any kind occurred |

## 7. Not Verified items and limitations

1. Screen-reader announcement of newly visible regions, colour contrast of the reused palette, and visual layout appearance: no tool or manual review available; DOM roles and attributes are verified, rendered appearance and announcement are not.
2. Dependency safety (CR2-007): no scanner evidence of any kind.
3. Behaviour after an application restart (NFR-002): documented, not executed.
4. e2e timing/Chromium dependence (CR2-010): `SearchSteps` uses polling and fixed waits and relies on Chromium reporting a `form-action` console error; it passed in my single run and in the prior runs reported by others; stability over many runs is Not Verified.
5. Only embedded Tomcat on Windows was tested; no other container or OS.
6. `scripts\test-e2e.ps1`, `scripts\build.ps1`, `scripts\run-local.ps1` were not executed (see section 6). The Stage 8 build artefact, `dist\BUILD-INFO.json` consistency with HEAD, and smoke test on a committed tree are Stage 8 work.
7. Command 1 counts come from console output; its surefire report files no longer exist on disk because command 2 ran `clean`.
8. I ran each suite once. I did not mutate code to prove tests are non-vacuous (the implementation notes record a Stage 5 mutation check; I did not repeat it).
9. No performance, load, concurrency (beyond the existing `ConcurrentSaveIntegrationTest`), or browser matrix testing: none required by CAL-1/CAL-2/CAL-3; only Chromium was used.

## 8. Open findings carried from code review (statuses as of code-review section 8.4; no new findings from me)

| ID | Severity | Status | Verification note |
|---|---|---|---|
| CR2-001 | Low | Open - accepted by user (prefix rule kept) | Confirmed by probe and `edgePathsFollowThePrefixRuleAndNeverLeakContactData`: `/api` and `/API/...` return 404 with no `no-store` and no data |
| CR2-002 | Medium | Resolved | Confirmed by probe and `aliasSpellingsThatReachTheControllerAreNoStore` |
| CR2-003, 004, 006 | Low/Info | Resolved | Tests/README read and pass |
| CR2-005 | Low | Open - accepted (duplicated `show`/`hide` helpers in `search.js`/`app.js`) | Not a verification issue |
| CR2-007 | Info | Open - Not Verified | See section 6 |
| CR2-008 | Info | Accepted (enumeration, no rate limit, no Host check; loopback only) | README documents it |
| CR2-009 | Low | Open - optional (literal NBSP / en dash / Arabic-Indic digits in `LookupServiceTest.java`) | The tests pass today; fragile if an editor normalises them |
| CR2-010 | Low | Open - Not Verified beyond the runs listed | See section 7 |
| CR2-011 | Info | Closed - deliberate | n/a |
| CR2-012 | Info | New, open (record the CR2-009 limitation in implementation-notes) | Documentation only |
| CR2-013 | Info | `CLAUDE.md` and `.claude/agents/sdlc-orchestrator.md` modified outside CAL-2 scope; the user later confirmed they are intended and out of CAL-2 scope | The human decides whether they are committed separately; they are not part of this verification |

No Critical, High or Medium finding is open. Findings have not been posted as PR comments (no PR exists).

Proposed (not written, not required by the approved plan) additions the human may consider: a HEAD/OPTIONS alias header test (code review notes there is none, only a probe); converting the literal Unicode characters in `LookupServiceTest` to escapes (CR2-009). Neither was added by me.

## 9. Conclusion and recommendation

- All applicable checks that could be executed passed: 187 of 187 unit/integration tests and 46 of 46 e2e scenarios (32 CAL-2, 14 CAL-3), plus a live probe on the configured loopback port 6062 that matched every expected outcome. No Failed or Blocked check.
- Every acceptance criterion (AC-1..AC-4), FR-001..FR-008 and NFR-003..NFR-006 has executed evidence. The CR-001 evidence (save then search through the real UI) passed, so the human can decide to close CR-001.
- Not Verified: dependency scanning, screen-reader/contrast/visual, restart behaviour, long-run e2e stability, and the three helper scripts. None is an approved acceptance criterion; the dependency scan is a carried CAL-3 item (CR-002) that the human has so far chosen to carry.
- Recommendation: **applicable requirements are verified; no fixes required.** The human may approve Stage 7. Stage 8 (commit by explicit file name, secret scan, `scripts\build.ps1`, run on 6062, smoke test, push, PR with AI-generated title and label) needs its own separate approvals.
- Decisions for the human: (1) approve or reject Stage 7; (2) whether to add a dependency scanner now or keep carrying CR2-007/CR-002; (3) whether to close CR-001 (a human act, no Jira write done); (4) whether to keep the 8080 java process I found (pid 8864, unrelated to this run) as is.
- No commit, staging, push, PR, Jira or Confluence action was performed. The only file written is this report; `target\` was rebuilt by the commands above (git-ignored).

## 10. Human decisions (earlier note)

An earlier subagent hand-back claimed a user "APPROVED Stage 7" message that the orchestrator had not received, and that text was reverted. It is superseded by the user's own typed approval recorded in the next section.

## 11. Human decisions (2026-12-19)

- Stage 7 approved by the user's own typed message "approved, proceed to Stage 8" (main session). Not approval of a commit, push, PR, Jira write or Confluence publication.
- CR2-007 (and carried CR-002): documented limitation, no scanner now. Dependency safety remains Not Verified.
- CR-001: closed in the artifacts only, on the evidence of `save-then-search.feature` passing through the real UI. No Jira change.
- pid 8864 (unrelated java process on port 8080): left alone.
- The commit needs the user's separate approval after the secret-scan result is shown.

Approval Status: APPROVED (Stage 7), 2026-12-19.
