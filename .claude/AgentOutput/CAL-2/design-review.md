# Design Review: CAL-2 - Look up a caller's name by phone number

## Document Control
- Jira: CAL-2 "Story 1: Look up a caller's name by phone number" (Epic CAL-1; sibling story CAL-3, Done and merged via PR #1)
- Run ID / artifact directory: `CAL-2` / `.claude/AgentOutput/CAL-2/`
- Stage: 3 - Design Review (agent: design-review-agent), 2026-12-17
- Inputs reviewed:
  - `.claude/AgentOutput/CAL-2/requirements.md` (revision 2, human-approved 2026-12-17 by the user's typed "approved")
  - `.claude/AgentOutput/CAL-2/architecture.md` (revision 1, human-approved 2026-12-17 by the user's typed "approved"; read as approval of the document as drafted - OQ-1..OQ-10 were not answered individually; P-17 and P-18 not included)
  - `.claude/AgentOutput/CAL-2/workflow-session.json` (read only; later user decisions under `answeredQuestions.stage2Followup` and `stage2Followup2`)
  - Repository code actually read for this review: `src/main/**` (filters, controller, handler, DTOs, domain, repository, service, static UI, `application.properties`), `src/test/**` (all test classes' structure; `ContactApiIntegrationTest`, `ApiTestSupport`, `GlobalExceptionHandlerTest`, `MessagesTest` in full), `tests/e2e/java/**` (all six files), `tests/features/CAL-3/*.feature`, `scripts/*.ps1`, `README.md`, `pom.xml`, `.gitignore`, `git status` / `git diff` of `application.properties`
  - Reference for structure only: `.claude/AgentOutput/CAL-3/design-review.md`
- **Approval Status: APPROVED (Stage 3) by the user on 2026-12-17.** Evidence: the user's own typed message "approved, start Stage 4" (after an earlier pasted block that began "APPROVE Stage 3" was not accepted as the gate approval). The user's decisions on the review's questions, received in that pasted block and not contradicted by the typed message, are recorded in `workflow-session.json` under `answeredQuestions.stage3Decisions`: DR-001 accepted as-is (no Host-header allow-list); Stage 4 scope comes from section 6 of this review; plan and implementation are committed together at Stage 8 and Stage 6 findings are posted as PR comments; the cosmetic edits are in scope; README and `scripts\run-local.ps1` 8080 text is fixed to 6062. Scope: this design review only. It approves Stage 4 starting but does NOT approve the Stage 4 plan, and does not authorise any commit, push, PR, Jira write, Confluence publication, or edit of approved CAL-3 code.
- This review did not modify `architecture.md`, `requirements.md`, `workflow-session.json`, application code, tests, scripts, README or configuration. No build, test run, application start, commit, push, PR, Jira or Confluence action was performed. No secrets were read or written.

Legend: **Verified** = observed by reading the repository files named in this stage; **Read-only inference** = follows from reading code/framework behaviour but was not executed; **Not Verified** = could not be checked here.

---

## 1. Method

1. Read `requirements.md` and `architecture.md` in full and cross-checked every FR, NFR, BR, AC and edge case against architecture sections 4-14 and 19 (not only against its own traceability table).
2. Read the actual code that architecture sections 3 and 14 make claims about, and checked each claim (SecurityHeadersFilter, BodySizeLimitFilter, GlobalExceptionHandler, ContactController, index.html, app.js, styles.css, the header assertion in `ContactApiIntegrationTest`, the e2e Hooks/steps/runner, scripts, README, pom).
3. Grepped the repository (excluding `.git`, `target`, `.claude/AgentOutput`) for `8080`, `6062`, `Content-Security`, `CSP`, `form-action`, `no-store`, `Cache-Control`, `title`, `getByLabel`, `getByText`, `getByRole`, `locator(`, form/id/test-id references in `src/test` and `tests/`.
4. Checked the user's later decisions (port 6062 kept; README, `run-local.ps1` and any other 8080 file updated in Stage 5; comment-only edits allowed; port change committed at the PR stage; Confluence only after PR merge; no Jira changes) against every architecture section that mentions them.
5. Read-only environment check: port 6062 is not inside a Windows excluded TCP port range and nothing was listening on it at review time.

Items the architecture already accepted with the human's approval (in-memory H2, two different invalid messages, Unicode edge cases, loopback/no-auth posture per A-6, POST-with-body route, CSP `form-action 'none'`, Search below Save, bare name display, new CAL-2 e2e runner) are treated as decided and are not re-opened except where a genuine gap lies underneath them.

---

## 2. Requirement Coverage Verification

| Req | Mapped to (architecture) | Supported by code reading / planned test | Verdict |
|---|---|---|---|
| FR-001 enter number, "Search" | C12 form/input/button, C13 route (4.2, 8.4) | Markup test, e2e. Enter-key submission is claimed in 8.6 but has no planned scenario (DR-004) | Pass (test gap, Low) |
| FR-002 / AC-1 / BR-004 saved name | C14 `Found`, `findNameByNumber` (Verified: bound parameter, `.optional()`), UNIQUE column | Unit, API, e2e. AC-1's literal example (9876543210 / "Ravi Kumar") is not planned for the UI (DR-002) | Pass |
| FR-003 / AC-2 not found | `NotFound`, `Messages.LOOKUP_NOT_FOUND`, 200 `found:false` | Unit, API, e2e. A "never saved" number must be guaranteed in the shared DB (DR-002) | Pass |
| FR-004 / AC-3 / BR-002 / BR-006 invalid, no lookup | `Invalid` before any repository call (User-directed Q-4), 400 `VALIDATION_ERROR`; `PhoneNumber.normalize(null)` returns "" and `isValidNormalized` rejects it (Verified) | Unit with recording stub (strongest evidence), API invalid table, e2e | Pass |
| FR-005 / AC-4 / BR-001 / BR-003 normalisation | `PhoneNumber.normalize` reused unchanged (Verified: whitespace and `-` removed, one leading `+91` stripped) | Unit table, API variants, e2e outline (needs a per-row data plan, DR-002) | Pass |
| FR-006 shared rule/column | C14 reuses C5/C6; no new SQL | Unit, API round trip | Pass |
| FR-007 / CR-001 save-then-search | C1 + C12 + C3 + C13 over the same row | `save-then-search.feature` (User-directed Q-5). Closing CR-001 stays a human decision | Pass |
| FR-008 read-only | C14 depends only on `findNameByNumber`; `ContactRepository` has no update/delete (Verified in `JdbcContactRepository`: only `insert` and `findNameByNumber`) | API row-count/name unchanged | Pass |
| BR-005 trimmed stored name | `ContactName` strip at save (CAL-3); lookup returns stored value | API/e2e save `"  Asha "`, search `Asha` | Pass |
| NFR-001 / NFR-002 | Not Found / in-memory (User-directed Q-3) | Documentation only; the "can mean lost on restart" wording must reach README and any UI text (P-18 not included, so README and Confluence only) | Pass |
| NFR-003 verbatim messages | `Messages` constants | `LookupMessagesTest`, exact-text assertions | Pass |
| NFR-004 privacy | POST body, `textContent`, fixed error bodies, no logging of request data (Verified in `GlobalExceptionHandler`: only class names logged; `spring.mvc.log-request-details=false`) | Log-capture test for the happy path only (DR-003) | Pass with test gap |
| NFR-005 accessibility | Labels, `role=status/alert`, `aria-invalid`, focus (8.4, 8.6) | "Markup test; E2E attribute assertions; manual note" - but no a11y scenario is listed in section 11 (DR-004) | Partially supported by the plan |
| NFR-006 (a)(b)(c) hardening | P-1, P-9, P-10, P-11 | Header and markup tests; e2e URL/header scenario; one CAL-3 assertion edited | Pass (see DR-006 for the `/api/` prefix check) |
| UI placement (Q-1) | Same page, own `<form>` | Markup test, e2e | Pass |
| AC-1..AC-4 | As above | As above | Pass |
| Edge: HTML in a stored name shown as text | `textContent` in `search.js`; API returns verbatim JSON string | API test only. No browser test proves it is rendered as text (DR-004) | Partially supported |
| Edge: very long input | 16 KB filter applies to the POST (Verified: `declared > MAX` for any method; chunked POST read up to limit) | API 413 test; e2e not needed | Pass |
| Edge: DB busy | 503 `SERVICE_BUSY`, never "not found" (handler mapping Verified) | No planned lookup test (DR-003) | Claim not evidenced |
| Edge: concurrent save and search | Either outcome acceptable | Explicitly not tested (accepted, section 10) | Accepted |
| Inherited CR-001/003/004/005/010/015b | See architecture 19 | As stated there | Consistent |

No FR, NFR, BR or AC is unmapped. Three planned-evidence gaps (DR-002, DR-003, DR-004) are recorded as findings; none is a coverage hole in the design itself.

---

## 3. Findings

No Critical and no High findings. Severity scale: Critical / High / Medium / Low / Info. "Blocker" means the finding must be resolved before the next stage can proceed.

| ID | Severity | Category | Summary | Blocker? | Status |
|---|---|---|---|---|---|
| DR-001 | Medium | Security | Lookup turns the CAL-3 DNS-rebinding exposure from write-only into read of personal data; the default (no Host allow-list) was not individually answered | No - accepted risk, confirmation requested | Open (needs human acceptance at approval) |
| DR-002 | Medium | Test design | Shared in-memory H2 across e2e scenarios and across both runners: Scenario Outline rows, "never saved" numbers and the literal AC-1 example are not planned | No | Open (resolve in Stage 4 plan) |
| DR-003 | Medium | Test coverage / error handling | 503/500 on the lookup route, no-PII logging on error paths, and security headers on 404/405 under `/api/` have no planned test | No | Open (resolve in Stage 4 plan) |
| DR-004 | Low | Test coverage / accessibility | No planned e2e for Enter-key submit, `search-error` region, HTML-name-as-text, a11y attributes, or stale-guard variants | No | Open |
| DR-005 | Medium | Documentation / scope | `architecture.md` sections 12.2, 14.1, 14.2, 16, 21 and Document Control are out of date against the user's later decisions; blast radius is wider than 14.1 states | No - Stage 4 must plan from this list (or the human re-approves an addendum) | Open |
| DR-006 | Low | Security / robustness | `Cache-Control: no-store` keyed on `getRequestURI().startsWith("/api/")` - edge cases untested | No | Open |
| DR-007 | Low | Build / deploy | Stage 8 order (commit before build) not defined; `BUILD-INFO.gitCommit` would not describe the built tree | No | Open |
| DR-008 | Low | UI | Search UI: stale result after editing input, search-in-flight vs Save race can re-show a stale "not found", focus not returned after found/not-found, no null guard | No | Open |
| DR-009 | Low | Process | CLAUDE.md section 18 "plan committed and reviewable through a PR" and Stage 6 "findings as PR comments" conflict with the user's "commit at the PR stage" decision | No - human decision at Stage 4 | Open |
| DR-010 | Info | Maintainability | Rationale (c) in 6.3 is inconsistent with the chosen 400 for invalid; route name `lookup` as a reserved path word; duplicated null-tolerance code | No | Noted |

### DR-001 - Medium - Security: read exposure through DNS rebinding (architecture RK-2 / P-17)
- **Evidence:** `application.properties` binds `server.address=127.0.0.1` (Verified) and nothing in the codebase validates the `Host` or `Origin` header (Verified: only `SecurityHeadersFilter` and `BodySizeLimitFilter` exist as filters). `ContactController` and the planned `LookupController` both use `consumes = application/json`, which triggers a CORS preflight for a cross-origin page, but a DNS-rebound page is same-origin to the browser and sends `application/json` without a preflight (read-only inference from standard browser behaviour). Architecture section 9 and RK-2 state this correctly.
- **Impact:** CAL-3 exposed only a write (a web page could add contacts). With `POST /api/contacts/lookup` a malicious page open in the user's own browser could read the name for any number it guesses (enumeration of 10^10 numbers is network-local and fast). Loopback binding does not prevent it. Severity was Low as CR-005 in CAL-3; it is Medium now because the feature reads personal data.
- **Recommendation:** The human approved Stage 2 as drafted, so P-17 (Host-header allow-list filter) is not in scope and A-6 stands. Because OQ-4 was not individually answered, ask the human to confirm, in the same message that approves Stage 3, that this is accepted for CAL-2 (single-user local use, loopback only) and that README must state it (architecture 12.3 already plans an enumeration/Host note). Conditions to revisit: the bind address is ever changed from `127.0.0.1`, the app runs on a shared or multi-user machine, or real personal data is stored. If the human wants it closed now, P-17 is a small new filter plus tests and no edit of approved CAL-3 files.
- **Blocker?** No. **Status:** Open - accepted-risk confirmation requested.

### DR-002 - Medium - Test design: shared data across scenarios and runners
- **Evidence:** All e2e scenarios share one in-memory H2 (`jdbc:h2:mem:callers;DB_CLOSE_DELAY=-1`) inside one Spring context (`E2eSpringConfiguration`, RANDOM_PORT; Verified). The step layer deliberately never writes to the DB (`ContactSteps` class comment and steps; Verified), so there is no per-scenario cleanup. The `a contact {string} named {string} was saved through the form` step asserts "Contact saved" (Verified), so saving an already-stored number fails the step with the duplicate message. The architecture adds a second runner (`RunCucumberCal2E2ETest`); two `@Suite` classes in one surefire JVM use the same `@CucumberContextConfiguration` and Spring's context cache, so the DB is shared between CAL-3 and CAL-2 runs (read-only inference, not executed). The CAL-3 features use 0123456701, 5123456702, 9876543211, 9876543221/22, 9876543231, 9876543241, 9876543251/52 (Verified in the feature files); 9876543210 is not used by any CAL-3 feature.
- **Impact:** (1) A Scenario Outline for AC-4 (`plain`, `spaces`, `dashes`, `+91`, `+91 98765-43210`) that contains a Given-save would try to save the same stored number on every row and fail from the second row on, unless each row uses a different stored number or the outline is restructured. (2) A scenario "not found" is only valid if its number is never saved by any scenario in the run; the plan states disjoint ranges but not a rule or a guard. (3) Because the AC-1 literal example (9876543210 saved as "Ravi Kumar") is free in e2e, the plan "range 9876500001-9876500099" would leave the Jira example unexercised through the UI, weakening traceability of AC-1 and AC-4's literal example (+91 98765-43210) to Jira text.
- **Recommendation:** In the Stage 4 plan (not an architecture change): (a) give every outline row its own stored number via an Examples column (stored vs searched), or save once and search several variants inside one scenario; (b) keep a small registry of numbers per feature file in the plan and use the existing read-only step `the database has no contact for the number {string}` as a precondition guard on every "not found" scenario; (c) use the literal AC-1/AC-4 example in exactly one scenario each, and a disjoint range elsewhere; (d) state that the two runners share one DB so the disjoint-range rule also protects CAL-3 scenarios from CAL-2 data and vice versa.
- **Blocker?** No. **Status:** Open - resolve in the Stage 4 plan.

### DR-003 - Medium - Error handling and test coverage on the new route
- **Evidence:** Architecture 6.2 states "DB unavailable / lock or query timeout -> 503 ... never reported as 'not found'" and "Unexpected error -> 500", and NFR-004 requires no PII in logs. Section 11 plans API tests for 200, 400, 413, 415, 405/404 GET, and a log-capture check, but lists no test that makes `findNameByNumber` throw. The existing pattern for this is `GlobalExceptionHandlerTest` (`@MockitoBean ContactRepository`, `OutputCaptureExtension`; Verified), which only exercises the save path. The handler mappings themselves are Verified (`DataAccessResourceFailureException`, `PessimisticLockingFailureException`, `QueryTimeoutException` -> 503; `Exception` -> 500; log line contains only exception class names). Separately, the header tests are planned for 200/400/413/415 only; 405 (GET on the lookup route) and 404 under `/api/` are produced by Spring's `ResponseEntityExceptionHandler` path and are part of the `no-store` and CSP claim "all `/api/**` responses".
- **Impact:** The two claims most relevant to a read of personal data (a failure is never presented as "no name found"; nothing request-derived is logged on failure) would be asserted in the document but not evidenced at Stage 7. A UI that mapped 503 to "No name found for this number" would mislead the user in exactly the way RK-1 warns about.
- **Recommendation:** Add to the Stage 4 plan a new test class (same pattern as `GlobalExceptionHandlerTest`, new file, no edit of the approved one) that stubs `findNameByNumber` to throw a data-access exception and a generic runtime exception, and asserts: 503 and 500 bodies are the fixed bodies, neither contains the searched number or a name, the captured log contains neither, and `Cache-Control: no-store` plus the CSP are present. Add `GET /api/contacts/lookup` (405) and an unknown `/api/...` path (404) to the header assertions.
- **Blocker?** No. **Status:** Open - resolve in the Stage 4 plan.

### DR-004 - Low - Browser-level test coverage gaps against stated design behaviour
- **Evidence:** Section 11's Gherkin list is `ac1`..`ac4`, `save-then-search`, `nfr006-privacy`, `regions`. Against the design text: (a) 8.6 states "Enter submits the Search form" (FR-001/NFR-005) - no scenario uses the keyboard; (b) region S5 / `search-error` (network error, 5xx, 413, 415, non-JSON) - no scenario forces a failure (Playwright can fulfil a route with a 500); (c) the edge case "name containing HTML must be shown as plain text" is covered only by an API test that the JSON string is verbatim; nothing proves `search.js` uses `textContent` in a browser (a regression to `innerHTML` would pass the API test); (d) NFR-005 verification says "E2E attribute assertions" but no a11y scenario is listed (`role` of each region, `aria-invalid` and `aria-describedby` on the input, label association); (e) P-8 is covered for "No name found, then Save the same number"; the reverse and invalid-Save variants are not mentioned (see DR-008).
- **Impact:** Low: each is a regression that CAL-3-style checks would catch only if written. (c) is the most security-relevant.
- **Recommendation:** Add to the plan: an Enter-key scenario; one failure scenario with a forced 500 asserting `search-error` and no name; an XSS-as-text scenario (save a name such as `<img src=x onerror=alert(1)>` through the Save form, search, assert the literal text and no dialog and, via the existing Hooks guard, no console error); a11y attribute assertions reusing `hasAttribute("aria-invalid","true")` as `ContactSteps` already does for Save. Markup assertions in `PageMarkupIntegrationTest` are string matches on served HTML (fragile to attribute order and whitespace); prefer the Playwright DOM assertions as the primary evidence for "no `name` attribute" and `method="post"`, and keep the string match as a cheap secondary check.
- **Blocker?** No. **Status:** Open.

### DR-005 - Medium - Documentation and blast radius out of date against the user's later decisions
- **Evidence (Verified by reading architecture.md against `workflow-session.json`):**
  - Document Control (line 11) and section 21 say OQ-8, OQ-9, OQ-10 "remain decisions for the human"; section 16 lists OQ-8/9/10 as open; section 13 says Confluence timing is open (OQ-10). They are answered: OQ-8 port stays 6062 and README, `scripts\run-local.ps1` and any other 8080 file are updated; OQ-9 comment-only edits allowed; OQ-10 Confluence only after the PR is merged and with approval; the port change is committed with the PR stage.
  - Section 12.2 and P-14 describe the 8080 text as "listed for later review" and "no file edited"; 12.2 line 496 says a clean checkout "would default to 8080". Superseded: those edits are in scope for Stage 5, and the committed value becomes 6062 at the PR stage.
  - Section 14.1 (production files that change) does not list `scripts/run-local.ps1` or the README port lines; section 14.2 says `scripts/*.ps1` do not change "(modulo OQ-8)". 14.3 does not list the comment-only edit to the `noLookupRouteExists` test name/comment as approved.
  - Not listed anywhere: `scripts/test-e2e.ps1` line 3 (`.SYNOPSIS` says it runs "tests/features/CAL-3") and the `RunCucumberE2ETest` Javadoc ("tests/features/CAL-3") become incomplete once a CAL-2 runner exists; `pom.xml` `<description>` says "CAL-3: add a phone number and name" (optional, cosmetic; changing the pom has a blast radius of its own, so list it explicitly if wanted).
  - `workflow-session.json` still shows `currentStage: "Requirements Analysis"` and a `nextAction` that says Stage 3 has not started; this is orchestrator housekeeping, not an architecture defect.
- **Impact:** The Stage 4 planner would otherwise scope Stage 5 from sections that understate the approved blast radius, risking silent scope expansion (CLAUDE.md section 9) or a plan that omits `run-local.ps1`.
- **Recommendation (do not edit `architecture.md` in this stage):** either (a) the Stage 4 plan states the consolidated list in section 6 below as its authority and references this review, or (b) the human approves a short addendum/revision 2 of `architecture.md` that updates the sections named above. Option (a) avoids re-opening an approved document; the human chooses.
- **Blocker?** No. **Condition to avoid a later blocker:** the Stage 4 plan must name the exact files and lines in section 6 (the user's own wording in `stage2Followup2`).
- **Status:** Open.

### DR-006 - Low - `no-store` selection by URI prefix
- **Evidence:** Architecture 8.3(c): set `Cache-Control: no-store` "for responses whose request URI starts with `/api/`" in `SecurityHeadersFilter` (Verified: the filter currently has no path logic and sets headers before `chain.doFilter`, so 413/415/400 produced later still carry them). A prefix test on the raw request URI does not cover `/api` itself, differently-encoded or duplicate-slash paths, or a future context path (none is configured; `application.properties` has no `server.servlet.context-path`, Verified). None of these routes returns personal data today.
- **Impact:** Low. The risk is a future route outside the prefix returning personal data, or a false sense of coverage in the test.
- **Recommendation:** Keep the design; add tests for `GET /api/contacts/lookup` (405), an unknown `/api/x` (404) and `POST` 400/413/415 (see DR-003); optionally apply `no-store` to everything except static asset requests (default-deny) if the plan can do so without editing more approved code.
- **Blocker?** No. **Status:** Open.

### DR-007 - Low - Build and deploy sequencing with an uncommitted tree (carries CAL-3 CR-009)
- **Evidence:** `scripts/build.ps1` writes `gitCommit` from `git rev-parse HEAD` regardless of a dirty tree (Verified, lines 43-47). `git status` shows `M src/main/resources/application.properties` plus the untracked CAL-2 artifact directory; the user decided all CAL-2 work (and the port change) is committed at the PR stage (`stage2Followup2.portCommit`). Stage 8 per CLAUDE.md section 18 builds the deployable artefact and deploys locally.
- **Impact:** If Stage 8 builds before the commit, `dist\BUILD-INFO.json` records the pre-CAL-2 commit for a JAR that contains CAL-2 code and port 6062. The `-Port` / `SERVER_PORT` override in `run-local.ps1` still works (line 21 exports it only when `-Port` is given; Verified).
- **Recommendation:** The Stage 4 plan should fix the Stage 8 order (commit with human authorisation, then build, then deploy and smoke test against 6062) or record that the artefact predates the commit. Smoke test target is `127.0.0.1:6062`.
- **Blocker?** No. **Status:** Open.

### DR-008 - Low - Search UI behaviours not covered by the design
- **Evidence:** `app.js` (Verified) disables the Save button during the request and re-enables it afterwards; the planned `search.js` copies the pattern. (a) The P-8 guard hides the search regions only on Save submit. If a Search request is still in flight when Save is submitted (the Search button disabled does not stop a Save click), the search response arrives afterwards and re-renders a stale "No name found for this number" next to "Contact saved". (b) After a result is shown the user can edit the number; the old result stays until the next submit and then no longer matches the input. (c) The button is disabled during the request; in Chromium a focused disabled button loses keyboard focus, and the design only specifies focus handling for the invalid outcome (Save moves focus to the field on success). (d) The capturing listener on `#contact-form` throws if the element is absent, which would also stop the rest of `search.js`. (e) Under CSP `style-src 'self'`, only the `style` attribute and `setAttribute('style', ...)` are blocked; the planned code uses `hidden` and `textContent`, so no issue is expected (read-only inference).
- **Impact:** Low; cosmetic or minor accessibility. (a) is the one case where a misleading message can persist.
- **Recommendation:** In Stage 4/5: a request sequence counter in `search.js` (ignore a response if a newer submit, or a Save submit, happened since); clear the search regions on `input` events in the search field; return focus to the search input after every outcome; guard the Save-form lookup with a null check; and never use inline styles. Optionally, make the result container a persistent `role="status"` wrapper so the announcement does not depend on a `hidden` element becoming visible (RK-13), if a11y evidence is wanted.
- **Blocker?** No. **Status:** Open.

### DR-009 - Low - Process: CLAUDE.md section 18 deliverables vs "commit at the PR stage"
- **Evidence:** CLAUDE.md section 18 says Stage 4's plan is "committed and reviewable through a Pull Request" and Stage 6 findings are "added as comments on the PR". The user decided (stage2Followup2) that the port change is committed with the PR stage and the CAL-3 run followed a single end-of-workflow PR; CAL-3's `pr-summary.md` records that posting Stage 6 findings as PR comments stayed pending until a PR existed (CR-018).
- **Impact:** Not a design defect. These two deliverables cannot be met before a PR exists unless the human authorises an earlier commit/draft PR.
- **Recommendation:** The Stage 4 plan should state how it handles both deliverables and ask the human once; nothing is committed or pushed by this review.
- **Blocker?** No. **Status:** Open.

### DR-010 - Info - Minor design and rationale notes
- Architecture 6.3 argument (c) says a 404 for "unknown" would add noisy browser console errors to the Hooks guard. The chosen 400 for invalid input produces the same browser "Failed to load resource" console line, and `Hooks` ignores exactly that prefix (Verified, `Hooks.java` lines 33-39). The decision (200 for unknown) stands on arguments (a) and (b); (c) is not a real differentiator. No change needed.
- `/api/contacts/lookup` makes `lookup` a reserved word under `/api/contacts/`; Spring prefers the literal over a future `{id}` path variable, so it is safe, but a later `GET /api/contacts/{number}` would still be undesirable for the privacy reasons in 6.1.
- `LookupController` repeats the `instanceof String` null-tolerance code of `ContactController`; acceptable duplication to keep approved code untouched (RK-7 pattern).
- Enumeration (CR-005): the 200-for-unknown choice does not change enumerability relative to 404; verified reasoning in 6.3(d) is correct. Not a finding.

---

## 4. Specific Checks

### 4.1 POST-vs-GET, 200-for-unknown, enumeration (CR-005)
- POST is the right choice for NFR-006(a): a GET route would put the number in the URL, history and any access log, and would break the approved `noLookupRouteExists` assertion for `GET /api/contacts/{number}` (that test: `get(port, "/api/contacts/9876543210")` must be 404; Verified in `ContactApiIntegrationTest` lines 271-277).
- With `@PostMapping("/api/contacts/lookup", consumes = JSON)` a GET to the path is rejected by Spring's request-mapping step as 405 before any static-resource handler is considered (read-only inference; to be pinned by the planned test). `GET /api/contacts` and `GET /api/contacts/9876543210` keep their current 404/405 outcomes because `ContactController` maps only `POST` on the class path and the new route is a distinct literal path. `noLookupRouteExists` is expected to pass unchanged; this was **not executed**.
- 200 `{found:false}` vs 400 `VALIDATION_ERROR` keeps the two outcomes distinct in status, code and region (BR-006). The UI only treats `400` with `code === 'VALIDATION_ERROR'` as "invalid"; any other 400 (for example `BAD_REQUEST`) shows the generic `search-error`, which is correct because the UI never sends a non-object body.
- Enumeration is not made worse or better by 200 vs 404. The design correctly leaves A-6 (loopback, no auth, no rate limit) as the control and flags the DNS-rebinding read path (DR-001).
- Body handling: `@RequestBody(required = false)` with `Object number` tolerance copies CAL-3's pattern; the CAL-3 test `missingNullOrNonStringValues...` already pins `{}`, `null`, non-string values to 400 `VALIDATION_ERROR` for save (Verified), so the same behaviour for lookup is plausible. Whether Jackson ignores unknown properties on the new record (ASM-3) is not pinned anywhere yet; the planned test is appropriate.

### 4.2 Logging, error handling, CSP and no-store
- `GlobalExceptionHandler` (Verified) returns fixed bodies and logs only exception class names; `ResponseEntityExceptionHandler` handlers for 405/404 do not log request data. The new classes must log nothing (stated).
- `no-store` on `/api/**` and CSP are set before the chain by the highest-precedence filter (Verified), so the 413 produced by `BodySizeLimitFilter` (order HIGHEST_PRECEDENCE+1) carries them. Not executed.
- `form-action 'none'` and the JS submits: both forms call `event.preventDefault()` before navigation, and the submits use `fetch`, which is governed by `connect-src` (falls back to `default-src 'self'`), not `form-action` (read-only inference from the CSP specification, not executed in a browser here - ASM-8 stands). With JS failing or not loaded a native submit now POSTs to `/` and is blocked by the CSP; the user sees nothing (RK-6, accepted). The number is never placed in the URL because the Search input has no `name` and the method is POST.
- `Hooks` (Verified) fails a scenario on any console error that does not start with "Failed to load resource" and on page errors. A CSP violation such as "Refused to send form data ..." would therefore fail the scenario; this makes the hardening self-testing. A 400 from an invalid search is filtered; no new console noise is introduced.

### 4.3 Hardening blast radius - verified against code (architecture section 14)
| Claim in architecture 14 | What the code shows | Result |
|---|---|---|
| `SecurityHeadersFilter` is the single place and sets headers before the chain | Verified (`SecurityHeadersFilter.java` lines 26-33); `CSP` is a `static final String` constant (package-private) | Confirmed |
| Only one existing assertion depends on the exact CSP | `grep` for `Content-Security`, `CSP`, `form-action`, `no-store`, `Cache-Control` in `src/test` and `tests/` returns only `ContactApiIntegrationTest.java:263` (assertion lines 263-265, `Optional.contains(<exact string>)`; `OptionalAssert.contains` is an equality check, so appending `form-action 'none'` makes it fail - read-only inference) | Confirmed; no other file asserts the header set |
| `index.html` changes do not break CAL-3 tests | e2e uses only `data-testid` selectors (grep for `getByLabel`, `getByText`, `getByRole`, `locator(` in `tests/` returns nothing); `src/test` references the page only at `ContactApiIntegrationTest.java:283` (`data-testid="save-button"`); no test asserts the `<title>` or the h1/h2 text (grep) | Confirmed |
| `<h2>Add a contact</h2>` and `<form id="contact-form" novalidate>` have no `method` attribute | Verified (`index.html` lines 12 and 14) | Confirmed |
| `RunCucumberE2ETest` selects only `tests/features/CAL-3`, reports to `cucumber.{html,json}` | Verified | Confirmed; the new runner name must match `**/e2e/**/*E2ETest.java` (profile `e2e` include, Verified in `pom.xml`) and is excluded from the default build by `**/e2e/**` |
| CAL-3 steps match the save API by `endsWith("/api/contacts")` and method POST | Verified (`ContactSteps.java` lines 77-79). `/api/contacts/lookup` does not end with `/api/contacts`, so CAL-2 lookups cannot be mistaken for a save response | Confirmed (new insight, no risk) |
| `noLookupRouteExists` expected to pass | See 4.1 | Plausible, not executed |
| e2e and integration tests do not use 6062 or 8080 | Verified: all `@SpringBootTest(RANDOM_PORT)` tests read `${local.server.port}`; the other `@SpringBootTest` classes use the default MOCK environment (no port bound); e2e builds the URL from `local.server.port` | Confirmed |
| Page `<title>` changes with no test dependency | Confirmed by grep | Confirmed |

Result: the approved CAL-3 files that actually change are `SecurityHeadersFilter.java`, `index.html`, `styles.css`, `Messages.java` (additive), one assertion in `ContactApiIntegrationTest`, plus the comment-only edits to the `ContactController` class Javadoc and the `noLookupRouteExists` name/comment, plus `README.md`, `scripts/run-local.ps1`, and the small documentation/comment items in DR-005. Nothing in the repository asserts the exact header set other than the one known assertion. The architecture's blast-radius analysis for the filter, page and tests is accurate; its error is only the staleness described in DR-005.

### 4.4 Hard-coded 8080 and 6062 (grep of the repository excluding `.git`, `target`, `.claude/AgentOutput`)
| Location | Text | Action (user decision: update to 6062 in Stage 5) |
|---|---|---|
| `README.md:53` | `scripts\run-local.ps1            # http://127.0.0.1:8080/` | Update to 6062 |
| `README.md:67` | `| Port | `8080` | `SERVER_PORT` |` | Update to 6062 |
| `scripts/run-local.ps1:5` | `Default address is 127.0.0.1:8080 ...` (comment-based help) | Update to 6062 |
| `scripts/run-local.ps1:22` | `$shownPort = if ($env:SERVER_PORT) { $env:SERVER_PORT } else { '8080' }` - prints the wrong URL when no override is given | Change the fallback to 6062; note that this duplicates `application.properties:6` and can drift again, so add a short comment pointing at that file |
- `src/main/resources/application.properties:6` is `server.port=6062` (Verified; `git diff` shows `-server.port=8080` / `+server.port=6062`, the only uncommitted change to a tracked file). No `8080` remains in `src/test`, `tests/`, `pom.xml`, `scripts/build.ps1`, `scripts/test-e2e.ps1`, or the `.claude` configuration outside `AgentOutput`.
- Historical approved CAL-3 artifacts also contain 8080 (for example `.claude/AgentOutput/CAL-3/verification-report.md:74`, `architecture.md:498`, `impl-plan.md:56`; lines in `implementation-notes.md` and `pr-summary.md` match only as part of `18080`/`18090`). They are history and are not edited.
- Environment check (read-only): 6062 is not inside a Windows excluded TCP port range and nothing was listening on it at review time. (From memory, not verified here: 6062 is not on Chromium's restricted-port list.)

### 4.5 UI design (section 8.4-8.6)
- Distinct regions and ids: all new ids/test ids carry a `search-` prefix and none reuses a Save id (checked against `index.html`: `status-message`, `duplicate-message`, `error-message`, `number-error`, `name-error`, `phone-input`, `name-input`, `save-button`), so Playwright strict mode will not hit duplicates.
- Labels: Save is "Phone number"; Search is "Phone number to look up" (distinct accessible name). Playwright `getByLabel("Phone number")` (substring) would match both, but no existing test uses it (grep); steps must keep using `getByTestId`.
- Search field naming vs CR-003: the input has no `name` attribute and the form is `method="post"` with CSP `form-action 'none'`; the Save form keeps `name` attributes (needed? `app.js` reads `.value` directly, so they are not needed by the JS) - leaving them is harmless with POST and a blocked native submit.
- Behaviour with JS failing: no feedback in either form (accepted RK-6). Scripts are separate (`app.js`, `search.js`), so a failure in one does not take down the other (positive).
- Stale-result guard P-8: sound for the stated case; see DR-008 for the in-flight and edit cases.
- Accessibility: roles and `aria-invalid` mirror the Save form; contrast not measured (unchanged palette); screen-reader announcement of `hidden` toggled regions not verified (RK-13).

### 4.6 Test strategy adequacy
- Unit (recording stub proves "no repository call" for AC-3), API (real HTTP, `DELETE FROM contacts` in `@BeforeEach` as `ContactApiIntegrationTest` does; Verified), page-markup, Gherkin and Playwright layers are appropriate. The save-then-search scenario addresses CR-001 as the user directed.
- Baseline-then-regression gates (P-13, 14.4) are sound and are the right control for editing approved code. A note for the plan: the integration tests run in one JVM with a shared H2 and cached Spring contexts (`GlobalExceptionHandlerTest` uses `@MockitoBean`, a second context against the same named in-memory database); the existing `DELETE FROM contacts` pattern keeps them independent and the new class should follow it. `ApiTestSupport.post(...)` is hard-wired to `/api/contacts` (Verified, line 24), so lookup tests need their own request helper; adding an overload would edit an approved test file and is not necessary.
- Gaps: DR-002, DR-003, DR-004.

### 4.7 Maintainability, build/deploy and CLAUDE.md conflicts
- New code in new files, no new dependency, no schema change, `pom.xml` untouched: consistent with CLAUDE.md sections 6 and 9 (small, focused changes; reuse of existing utilities).
- Confluence: user decision (after the PR is merged, with approval) is consistent with CLAUDE.md section 18 and section 3 approvals; nothing published now. Jira: no writes (Q-6).
- Secrets: no secret appears in the architecture or in files read; no new configuration with secrets.
- Tension with CLAUDE.md section 18: DR-009.

---

## 5. Risks

### 5.1 Accepted by the human through Stage 1/2 decisions (not re-opened)
| Item | Basis |
|---|---|
| In-memory H2; "No name found" can mean "lost on restart" (RK-1) | Q-3 |
| Two different invalid-number messages (RK-5) | Q-2 |
| NBSP / en-dash input invalid (RK-9) | Q-7 |
| POST used for a read (RK-8), 200 for unknown | Stage 2 approval of P-1, P-2 |
| No JS means no feedback (RK-6), duplicated show/hide helpers (RK-7) | Stage 2 approval |
| Dependency scan not run (RK-10 / CR-002) | Carried from CAL-3, not CAL-2 scope |
| Concurrent save and search not tested (either outcome acceptable) | Requirements edge case |

### 5.2 Accepted by default but needing explicit confirmation
| Item | Why |
|---|---|
| DNS-rebinding read exposure (RK-2 / DR-001) | OQ-4 was not individually answered; P-17 not included |
| A-4 (bare name, no decoration) and A-6 (loopback, no auth, no rate limit) | Requirements approved them "as written" without a question; the human may still correct them |

### 5.3 New risks raised by this review (all non-blocking)
DR-002, DR-003 (evidence gaps), DR-005 (scope/documentation drift), DR-006, DR-007, DR-008, DR-009 (see section 3).

---

## 6. Consolidated Change List for the Stage 4 Plan (to avoid scope drift)

Approved by the user's decisions or by the approved architecture; the plan must list exact lines:
1. `src/main/java/.../web/filter/SecurityHeadersFilter.java` - CSP `form-action 'none'`; `Cache-Control: no-store` for `/api/`.
2. `src/main/resources/static/index.html` - `method="post"` on `#contact-form`; Search section; `search.js` script tag; title/headings as needed.
3. `src/main/resources/static/styles.css` - additive rules only.
4. `src/main/java/.../domain/Messages.java` - two additive constants.
5. New: `LookupController`, `LookupService`, `LookupResult`, `LookupRequest`, `LookupResponse`, `static/search.js`.
6. `src/main/java/.../web/ContactController.java` - class Javadoc comment only (OQ-9 answered "ok").
7. `src/test/.../web/ContactApiIntegrationTest.java` - the one header assertion (lines 263-265) plus `no-store` assertions on its API responses; the `noLookupRouteExists` test name/comment (comment-only, OQ-9).
8. New tests: `LookupServiceTest`, `LookupMessagesTest`, `LookupApiIntegrationTest`, `PageMarkupIntegrationTest`, an error-path/log test class (DR-003), `SearchSteps`, `RunCucumberCal2E2ETest`, `tests/features/CAL-2/*.feature`.
9. `README.md` - sections listed in architecture 12.3, plus lines 53 and 67 (6062).
10. `scripts/run-local.ps1` - lines 5 and 22 (6062).
11. Small documentation/comment edits to name in the plan if the human wants them: `scripts/test-e2e.ps1` line 3 (`.SYNOPSIS`), `RunCucumberE2ETest` Javadoc, `pom.xml` `<description>` (cosmetic; optional).
12. `src/main/resources/application.properties` - already changed (uncommitted); committed with the PR stage per the user.

No change to `PhoneNumber`, `ContactName`, `ContactRepository`, `JdbcContactRepository`, `ContactService`, `SaveResult`, `BodySizeLimitFilter`, `GlobalExceptionHandler`, `app.js`, `schema.sql`, `scripts/build.ps1`.

---

## 7. Proposed Design Decisions (for the human; none is applied)

| ID | Proposal | Needs |
|---|---|---|
| D-1 | Confirm accepted risk DR-001 (no Host-header allow-list), or ask for P-17 | Human decision at Stage 3 approval |
| D-2 | Stage 4 plan to include the test-data plan (DR-002), error-path tests (DR-003) and browser scenarios (DR-004) | Plan approval |
| D-3 | Use section 6 of this review as the blast-radius authority for Stage 4, or approve an architecture addendum (DR-005) | Human choice |
| D-4 | Stage 8 order: commit (authorised), then build, then deploy and smoke test on 6062 (DR-007) | Plan approval |
| D-5 | UI refinements in DR-008 (sequence guard, clear on edit, return focus) | Plan approval |
| D-6 | State in the plan how the "plan via PR" and "Stage 6 PR comments" deliverables are handled (DR-009) | Human decision |

## 8. User-Approved Decisions Relevant to This Review (recorded, not changed)
- Stage 1 requirements and Stage 2 architecture approved as drafted (2026-12-17); P-17 and P-18 not included.
- Port stays 6062; README, `scripts\run-local.ps1` and any other 8080 file updated in Stage 5; the port change is committed at the PR stage (not a commit authorisation).
- Comment-only edits to the `ContactController` class comment and the `noLookupRouteExists` test name/comment allowed.
- Confluence publication only after the PR is merged and only with approval; no Jira changes.

## 9. Unresolved Questions
1. Does the human accept DR-001 (no Host-header filter) for CAL-2, or want P-17?
2. Authority for Stage 4's scope: this review's section 6, or an approved `architecture.md` addendum?
3. How should the plan treat "plan committed via PR" and "Stage 6 findings as PR comments" given commit-at-PR-stage (DR-009)?
4. Optional cosmetic edits (`pom.xml` description, `test-e2e.ps1` synopsis): in or out of scope?

## 10. Unverified Areas (explicitly distinguished from passed review areas)
- Nothing was built, run or started: the 95-test and 14-scenario CAL-3 baselines were not re-run on this branch; `noLookupRouteExists` and the header assertion were analysed by reading, not executed.
- Spring behaviour that `GET /api/contacts/lookup` returns 405 (and `HEAD`/`OPTIONS` outcomes), that `Cache-Control` set by the filter survives Spring's error handling for 404/405, that Boot's Jackson ignores unknown properties (ASM-3), and Tomcat's access log default off (ASM-4): read-only inference, to be pinned by tests.
- Chromium behaviour under `form-action 'none'` and in-flight focus behaviour: not executed (ASM-8).
- Colour contrast, screen-reader announcement of `hidden`-toggled regions (RK-13): not checked.
- Whether the two Cucumber suites share one Spring context and one H2 instance in one surefire JVM: inferred from the configuration, not run.
- Jira issue links of CAL-2 (inherited from requirements): Not Found. Confluence: no action, nothing read or written.
- Windows excluded-port and listener check for 6062 is a point-in-time read-only observation.

## 11. Passed Review Areas
Requirements coverage and traceability (section 2); component boundaries and reuse of `PhoneNumber` / `findNameByNumber` (Verified in code); POST contract, status/body design and the distinction between invalid and not found; SQL-injection posture (bound parameter, Verified); XSS posture by design (`textContent`; to be evidenced in a browser, DR-004); error-body safety and no-PII logging in the existing handler (Verified); blast radius for filter, page, and tests (section 4.3); port inventory (section 4.4); no new dependency or schema change; compatibility with CLAUDE.md sections 5-12 and 16 (apart from DR-009).

## 12. Overall Verdict and Final Review Status
- **Blockers: none.** Every FR, NFR, BR and AC is mapped to a component and a planned test; the design is consistent with the approved requirements and with the code that was read. No Critical or High findings.
- **Findings:** 4 Medium (DR-001, DR-002, DR-003, DR-005), 5 Low (DR-004, DR-006, DR-007, DR-008, DR-009), 1 Info (DR-010). All are risks or plan inputs, not blockers; none requires a change to the approved architecture to proceed, although DR-005 needs either plan-level handling or a small approved addendum before Stage 4.
- **Architecture errors/misses:** Hard-coded 8080 inventory and the filter/test/page blast radius are accurate. Missed or stale: sections that treat OQ-8/9/10 as open and the README/script updates as optional (DR-005); `scripts/test-e2e.ps1`, `RunCucumberE2ETest` Javadoc and `pom.xml` description wording; no planned test for the 503/500 claim (DR-003); unplanned e2e data design for Scenario Outlines (DR-002); the rationale in 6.3(c) is inconsistent but harmless (DR-010).
- **Final review status: DRAFT - awaiting human approval of Stage 3.** This review does not approve itself, Stage 4 or any write. After the human approves (or asks for changes) in their own typed message, the orchestrator may proceed to Stage 4 only with that approval recorded.
