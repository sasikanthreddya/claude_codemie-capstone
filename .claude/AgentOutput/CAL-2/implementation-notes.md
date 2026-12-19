# Implementation Notes: CAL-2 (Stage 5, run ID CAL-2)

Status: TASK-001..TASK-022 complete in the working tree; **nothing is committed, staged, pushed or published**; awaiting human Stage 5 approval. Branch `feature/CAL-2`. Written 2026-12-19 by the implementation agent (through CodeMie per the orchestrator). Everything below was actually run unless stated "Not Verified".

## 1. Baseline (TASK-001) - executed before any edit

Pre-state `git status --short`: ` M src/main/resources/application.properties`, `?? .claude/AgentOutput/CAL-2/` (as expected). The uncommitted port change (`server.port=6062`) is untouched; the only diff on that file is still `-server.port=8080` / `+server.port=6062`.

| Command | Exit | Passed | Failed | Errors | Skipped | Not run |
|---|---|---|---|---|---|---|
| `mvn -B clean verify` | 0 (BUILD SUCCESS, 30.3 s) | 95 | 0 | 0 | 0 | none |
| `scripts\test-e2e.ps1` (`mvn -B -P e2e clean test`) | 0 (BUILD SUCCESS) | 14 scenarios (`RunCucumberE2ETest`, 11.4 s) | 0 | 0 | 0 | none |

Chromium/Playwright was available (no download blocker). The CAL-3 figures (95 tests / 14 scenarios) are now Verified on this branch.

## 2. After all edits (TASK-021) - executed

| Command | Exit | Passed | Failed | Errors | Skipped | Not run |
|---|---|---|---|---|---|---|
| `mvn -B clean verify` | 0 (BUILD SUCCESS) | **185** (95 baseline + 90 new) | 0 | 0 | 0 | none (e2e excluded from the default build by design) |
| `scripts\test-e2e.ps1` | 0 (BUILD SUCCESS) | **46 scenarios** = 32 CAL-2 (`RunCucumberCal2E2ETest`, 16.6 s) + 14 CAL-3 (`RunCucumberE2ETest`, 3.0 s) | 0 | 0 | 0 | none |

- All 95 baseline unit/integration tests and all 14 CAL-3 scenarios still pass: no regression. The one approved CAL-3 assertion edit (TASK-014) passes.
- Reports written: `target\cucumber-reports\cucumber.{html,json}` (CAL-3) and `cucumber-cal2.{html,json}` (CAL-2); git-ignored, not committed (OQ-3).
- New Maven tests by class: `LookupMessagesTest` 2, `LookupServiceTest` 33, `LookupApiIntegrationTest` 41, `LookupErrorPathIntegrationTest` 4, `ApiHeadersIntegrationTest` 3, `PageMarkupIntegrationTest` 7 (= 90). `ContactApiIntegrationTest` is 38 (unchanged count; `noGetLookupRouteExists` passes).
- Sanity check that the browser tests are not vacuous (temporary edit, reverted, then the full regression above was re-run on the restored tree): with the stale-response guard in `search.js` disabled and `form-action 'none'` removed from the CSP, `RunCucumberCal2E2ETest` failed (32 run, 4 failures reported by Maven: the stale "not found then Save" scenario, the stale "found then Save another" scenario, the in-flight scenario, and the native-submit scenario; the failing step lines were `no search result region is shown` at regions-and-ui.feature lines 63, 72, 90 and `the browser refused the submission under the form-action policy` at nfr006-privacy.feature line 27). The mutation also altered other `sequence += 1` lines, and the log's list of scenario names includes passing ones, so only the four failures counted by Maven are claimed. Both source files were restored from backup before the final regression.

## 3. Completed tasks

TASK-001, 002, 003, 004, 005, 006, 007, 008, 009, 010, 011, 012, 013, 014, 015, 016, 017, 018, 019, 020, 021, 022 (this file). Not done (not approved): TASK-023..TASK-027.

## 4. Files added (all untracked, to be committed at Stage 8)

Production (`src/main`):
- `java/com/calleridentifier/service/LookupResult.java` (sealed: Found / NotFound / Invalid) - TASK-003
- `java/com/calleridentifier/service/LookupService.java` (`lookup`: normalise, validate before any repository call, then `findNameByNumber`) - TASK-003
- `java/com/calleridentifier/web/dto/LookupRequest.java`, `LookupResponse.java` (`@JsonInclude(NON_NULL)`) - TASK-004
- `java/com/calleridentifier/web/LookupController.java` (`POST /api/contacts/lookup`, `consumes = application/json`, no class-level mapping, no GET) - TASK-004
- `resources/static/search.js` - TASK-007

Tests (`src/test`): `domain/LookupMessagesTest.java`, `service/LookupServiceTest.java` (TASK-010); `web/LookupTestSupport.java`, `web/LookupApiIntegrationTest.java` (TASK-011); `web/LookupErrorPathIntegrationTest.java` (TASK-012); `web/ApiHeadersIntegrationTest.java` (TASK-013); `web/PageMarkupIntegrationTest.java` (TASK-015).

E2E: `tests/e2e/java/com/calleridentifier/e2e/RunCucumberCal2E2ETest.java`, `SearchSteps.java` (TASK-016); `tests/features/CAL-2/` with `ac1-ac4-literal-examples.feature`, `ac2-lookup-not-found.feature`, `ac3-lookup-invalid.feature`, `ac4-lookup-normalisation.feature`, `save-then-search.feature`, `nfr006-privacy.feature`, `regions-and-ui.feature` (TASK-017).

## 5. Existing files edited (line refs are to the edited files)

| File | Lines | Change | Task |
|---|---|---|---|
| `src/main/java/.../domain/Messages.java` | 12-14 (additive) | `LOOKUP_NOT_FOUND`, `LOOKUP_INVALID_NUMBER` + comment; no existing line changed | 002 |
| `src/main/java/.../web/filter/SecurityHeadersFilter.java` | 16-19 (class comment), 26 (`CSP` gains `; form-action 'none'`), 34-36 (`Cache-Control: no-store` when `getRequestURI()` starts with `/api/`) | shared hardening, one place for Save and Search | 005 |
| `src/main/resources/static/index.html` | 6 (title), 12-13 (`<section>` + `id="save-heading"`), 15 (`method="post"` on `#contact-form`), 36 (`</section>`), 38-57 (new Search section), 60 (`<script src="search.js">`) | existing ids, test ids, labels, `novalidate`, three result regions unchanged (not re-indented, so those lines are byte-identical) | 006 |
| `src/main/resources/static/styles.css` | lines 132-142 (11 lines appended after the last existing line) | `section + section` separator (uses existing `var(--border)`, no new colour) and `.message-name { overflow-wrap: anywhere }`; no existing rule edited | 008 |
| `README.md` | intro, warning box, test section, run-local port (old line 53), usage, config table port (old line 67), behaviour, API, known limitations, layout, documentation | documents CAL-2; 8080 replaced by 6062; Q-3 data-loss wording; DR-001 enumeration/Host note; lookup API table | 018 |
| `scripts/run-local.ps1` | 5 (text 8080 -> 6062), 22-23 (comment line plus fallback `'6062'` plus one comment line) | nothing else changed | 019 |
| `pom.xml` | 18 `<description>` only | text only | 020 |
| `scripts/test-e2e.ps1` | 3 and 7 (`.SYNOPSIS` / `.DESCRIPTION` text) | text only | 020 |
| `tests/e2e/java/.../RunCucumberE2ETest.java` | Javadoc 11-16 (CAL-2 mention at 13) | text only; no annotation changed | 020 |

### 5.1 Approved CAL-3 files that were edited (for Stage 6 focus)

- **Functional edits (approved in design-review section 6):** `SecurityHeadersFilter` (CSP `form-action 'none'`, `no-store` for `/api/`), `index.html` (title, section wrappers, `method="post"`, Search section), `styles.css` (append only), `Messages.java` (two constants, append only).
- **The one edit to an approved CAL-3 assertion (TASK-014):** `src/test/java/.../web/ContactApiIntegrationTest.java`, `securityHeadersArePresentOnStaticAndApiResponses`, line 265: the expected CSP string now ends `...frame-ancestors 'none'; form-action 'none'` (still an exact equality via `Optional.contains`, not weakened), plus two new `Cache-Control: no-store` assertions at lines 269-271 for responses index 1 (save) and 2 (malformed JSON); the static `/` response is not asserted for `Cache-Control`.
- **Comment-only / name-only edits (TASK-009), listed explicitly:**
  1. `src/main/java/.../web/ContactController.java` line 21: class Javadoc reworded (was "The only API route in CAL-3 ... no lookup route (P-14)"; now says the lookup lives in `LookupController`). No code change.
  2. `src/test/java/.../web/ContactApiIntegrationTest.java` lines 275-276: method renamed `noLookupRouteExists` -> `noGetLookupRouteExists` and the comment on the next line reworded. The two assertions (`/api/contacts` is 404/405; `/api/contacts/9876543210` is 404) are unchanged and pass.
- Cosmetic text-only edits (TASK-020): `pom.xml` description, `scripts/test-e2e.ps1` comment, `RunCucumberE2ETest` Javadoc.
- Files that the plan said must NOT change were not touched: `PhoneNumber`, `ContactName`, `ContactRepository`, `JdbcContactRepository`, `ContactService`, `SaveResult`, `BodySizeLimitFilter`, `GlobalExceptionHandler`, `app.js`, `schema.sql`, `scripts/build.ps1`, `ApiTestSupport`, `Hooks`, `ContactSteps`, `ScenarioContext`, `E2eSpringConfiguration`, `PlaywrightHolder`, the CAL-3 features, `MessagesTest`, `GlobalExceptionHandlerTest`, `application.properties` (the pre-existing 6062 change left as found).

## 6. Decisions and deviations from impl-plan.md

No deviation changes behaviour, scope or the approved file list. Small implementation choices:
1. `search.js` has one guard not spelled out in the plan: a submit while the button is already disabled is ignored (`if (searchButton.disabled) return;`), so an Enter key cannot start a second concurrent search. It also returns early (does nothing) if `#search-form`, `#search-phone` or `#search` is missing; `#contact-form` may be null and only that listener is skipped (DR-008d). All five DR-008 items are implemented: sequence counter (stale response ignored, button still re-enabled), input edit hides regions/clears `aria-invalid` and bumps the counter, focus returns to the search input after found / not found / invalid / error (not after a stale response, so focus is not stolen from the Save form), capturing `submit` listener on `#contact-form` bumps the counter and hides the search regions, no inline style anywhere.
2. `index.html`: the Save content was wrapped in a `<section>` without re-indenting the inner lines, to keep every existing line byte-identical as the plan required (the new tags are slightly less tidy as a result).
3. `LookupApiIntegrationTest.unknownExtraPropertyDoesNotCauseA500`: pins the observed result: an unknown JSON property is ignored and the lookup answers 200 (ASM-3 now Verified).
4. `ApiHeadersIntegrationTest` edge-path table is pinned with the observed results (section 7).
5. `PageMarkupIntegrationTest` counts exactly two `<script>` tags and requires them to have empty bodies; it also checks that the page has no ` style=` attribute.
6. `SearchSteps` ASM-8 step moves the Chromium `form-action` CSP console error out of `ScenarioContext.browserErrors` inside the step (no `Hooks` edit), as the plan allowed.
7. Stored-number registry check (read-only listing over `tests/features/**`): no number is stored by two CAL-2 scenarios or by a CAL-2 and a CAL-3 scenario. The only repeats are the two numbers CAL-3's own duplicate-number scenarios save twice by design (9876543231, 9876543241, unchanged). Every not-found scenario begins with the guard step.

## 7. Findings to report (design stays as approved)

- **OQ-4 / DR-006 edge paths (observed in `ApiHeadersIntegrationTest`, method path -> status, `no-store`):** `/api` -> 404, **no `no-store`**; `/API/contacts/lookup` -> 404, **no `no-store`** (case-sensitive routing; also 404 for POST); `/api/` -> 404, no-store; `/api//contacts/lookup` -> 404, no-store (not routed); `/api/contacts/lookup/` -> 404, no-store; `/api/%63ontacts/lookup` (percent-encoded `c`) GET -> 405 and POST -> 200 found, no-store. So two paths outside the `/api/` prefix lack `no-store` (`/api`, and any `/API/...`), but **both return a 404 with no contact data** (asserted), and the one non-canonical spelling that does reach the controller starts with `/api/` and is no-store. The approved prefix rule is kept; default-deny not adopted. **User decision (OQ-4, recorded 2026-12-19):** keep the approved `/api/` prefix rule; carry the 404 edge paths (`/api`, `/API/...`) forward as a Stage 6 finding.
- `GET /api/contacts/lookup` is 404/405 and never returns a name (asserted for the plain path and with `?number=`); `OPTIONS` with an `Origin` header returns no `Access-Control-Allow-Origin`.
- Log capture (`OutputCaptureExtension`) shows neither the searched number nor the name for found / not-found / invalid and for the 503/500 error paths; response bodies for 503/500 contain no number, name, exception text or `at com.`, and are never "found:false".
- DB-failure behaviour: `DataAccessResourceFailureException` and `CannotAcquireLockException` -> 503 `SERVICE_BUSY`; a `RuntimeException` -> 500 `INTERNAL_ERROR`; all carry `Cache-Control: no-store` and the full CSP.
- Browser: the CSP-blocked native submit (ASM-8) was deterministic in 3 runs of the CAL-2 runner on this machine (2 normal, 1 mutation run where it failed as intended); it relies on Chromium reporting the violation as a console error containing "form-action". Held-route stale-response scenario was likewise stable in those runs. Stability beyond these runs is Not Verified.

## 8. Not Verified / not done

- Screen-reader announcement of regions that become visible (RK-13), colour contrast of the reused palette, and visual/layout appearance (no screenshot review was done) - Not Verified.
- `Cache-Control` of static assets is intentionally not asserted (only `/api/` is `no-store`).
- Scenario flakiness beyond the runs listed above - Not Verified.
- Not performed (outside the approved batch): Stage 6 code review, Stage 7 verification report, build artefact / smoke test / deploy on port 6062 (TASK-025; `scripts\build.ps1` and `scripts\run-local.ps1` were NOT run), PR comments, Confluence, any Jira write. No commit, `git add`, push, PR or merge was performed.
- Line endings: several existing files use CRLF in the working tree (`index.html`, `styles.css`, `Messages.java`, `app.js`); new files were written with LF. `git` reported "LF will be replaced by CRLF" for `styles.css` (core.autocrlf is true); this is normal for the repository and not a content change.

## 9. Final working-tree review

`git status --short` at the end: modified `README.md`, `pom.xml`, `scripts/run-local.ps1`, `scripts/test-e2e.ps1`, `Messages.java`, `ContactController.java`, `SecurityHeadersFilter.java`, `application.properties` (pre-existing), `index.html`, `styles.css`, `ContactApiIntegrationTest.java`, `RunCucumberE2ETest.java`; untracked new files exactly as listed in section 4 plus the `.claude/AgentOutput/CAL-2/` artifacts. No other file changed. A grep for `8080` outside `.claude/AgentOutput`, `target`, `dist`, `test-results`, `.git` finds nothing. A grep for secret-like words over `src`, `tests`, `scripts` matched only the pre-existing empty `spring.datasource.password=` in `application.properties` and a comment in `scripts/build.ps1` ("No secrets are read or written"); no secret value was added. Build output (`target/`, `dist/`, `test-results/`) is git-ignored and untracked-clean.

## 10. Code review fix round 1 (CR2-002/003/004/006)

Scope approved by the user in typed messages on 2026-12-19 (CR2-006 added mid-round). Stage 6 is NOT approved; a re-review follows. No git add/commit/push/stash, PR, Jira or Confluence action was performed.

**Changes**
- **CR2-002 (Medium)** `SecurityHeadersFilter.java`: the raw-URI check `request.getRequestURI().startsWith("/api/")` is replaced by `isApiPath(request)`, which builds `getServletPath() + getPathInfo()` (the container-decoded, `;param`-stripped, normalised path that Spring MVC routes on) and tests `startsWith("/api/")`. Case-sensitive prefix rule unchanged (no default-deny). CSP (incl. `form-action 'none'`), nosniff and no-referrer remain unconditional and unchanged. Class Javadoc updated to describe the decoded-path rule.
- **CR2-003 (Low)** `ApiHeadersIntegrationTest.java`: Javadoc corrected (no longer says `/api/%63ontacts/lookup` is the only edge path reaching the controller). New test `aliasSpellingsThatReachTheControllerAreNoStore` (10 rows: `/api/contacts/lookup`, `/api;x=1/contacts/lookup`, `/%61pi/contacts/lookup`, `/%61pi;x=1/contacts/lookup`, `/api/contacts;x=1/lookup`, `/api/contacts/lookup;x=1`, `/api/contacts/lookup;`, `/api;x=1/%63ontacts;y=2/lookup;z=3`, save `/api;x=1/contacts`, save `/%61pi/contacts`) asserting status, all headers and `no-store` on every response that carries a name; plus 404-without-`Cache-Control`-and-without-data for `/API;x=1/contacts/lookup`, `/%41PI/contacts/lookup`, `/api;x=1`. New test `malformedSpellingsNeverReturnContactData` (`/api%2Fcontacts/lookup`, `/api%2fcontacts%2flookup`, `/api/contacts%2Flookup`, `//api/contacts/lookup`, `/api/./contacts/lookup`, `/x/../api/contacts/lookup`): status >= 400 and no stored name. All existing assertions untouched.
- **CR2-004 (Low)** `README.md`: the one sentence now says responses to requests whose decoded path is under `/api/` carry `no-store`, and that `/api` and case variants such as `/API/...` return 404 without it and carry no personal data. No other README text changed.
- **CR2-006 (Info)** `search.js`: the early-return guard now also returns if any of `invalidMessage`, `resultMessage`, `notFoundMessage`, `errorMessage` is missing. No other change.
- **CR2-001**: no code change; the `/api/` prefix rule is unchanged and its pins (`/api`, `/API/...` -> 404, no `no-store`) pass unchanged.

**Verification (actual execution)**
- Before the fix (filter temporarily reverted to the raw-URI check, marked and then restored): `mvn -B -o test -Dtest=ApiHeadersIntegrationTest` -> 5 run, 1 failure (`aliasSpellingsThatReachTheControllerAreNoStore`, `no-store` absent on the first alias row); `malformedSpellingsNeverReturnContactData` passed (it is a guard, not a regression pin).
- After the fix: same command -> 5 run, 0 failures, BUILD SUCCESS.
- `mvn -B -o clean verify` (after the filter/test/README change and again after the search.js change): 187 tests, 0 failures, 0 errors, 0 skipped, BUILD SUCCESS (previously 185; +2 new tests). `PageMarkupIntegrationTest` 7/7.
- e2e: `mvn -B -o -P e2e clean test` (same Maven profile `scripts/test-e2e.ps1` runs, plus `-o`; the script itself was not run) -> exit 0; CAL-2 runner 32 run, CAL-3 runner 14 run, total 46, 0 failures/errors/skipped.
- Runtime probe on 127.0.0.1:6099 (jar built with `mvn -B -o clean package -DskipTests`, fake data): `/api/contacts/lookup`, `/api;x=1/contacts/lookup`, `/%61pi/contacts/lookup`, `/api/contacts;x=1/lookup` -> 200 found with `Cache-Control: no-store`; `POST /%61pi/contacts` -> 201 with `no-store`; `/api` and `/API/contacts/lookup` -> 404, no `Cache-Control`; `/api%2Fcontacts/lookup` -> 400, no data; `//api/contacts/lookup`, `/api/./contacts/lookup`, `/x/../api/contacts/lookup` (curl `--path-as-is`) -> 404, no data (these also carry `no-store` now; asserted only that they return no data). Note: without `--path-as-is`, curl itself collapses `/./` and returns 200 for the canonical path; that is a client artefact. App stopped; no listener left on 6099.

**Deviations / not done**: none from the approved scope. `scripts/test-e2e.ps1` not run itself (equivalent mvn command used with `-o`). CR2-005, 007, 008, 009, 010, 011 untouched and remain documented limitations. Stage 6 remains unapproved.
