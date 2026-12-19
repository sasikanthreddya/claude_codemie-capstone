# Requirements: CAL-2 — Look up a caller's name by phone number

**Run ID:** CAL-2 (first run) | **Branch:** feature/CAL-2 | **Stage:** 1 Requirements Analysis | **Draft date:** 2026-12-17

## Approval Status
**APPROVED (Stage 1, revision 2) by the user on 2026-12-17.** Evidence: the user's own typed message "approved", sent after revision 2 was presented with the answers to Q-1..Q-8 folded in. The earlier pasted block of answers was treated as answers only, not approval. Scope: this requirements document, including assumptions A-4 and A-6 as written (no question covered them; the approval did not amend them). It does NOT approve Stage 2, any Jira or Confluence write (the Jira proposals stay on hold per the answer to Q-6), or any commit, push or PR. Still open for Stage 2: whether the CR-003/CR-004 hardening (NFR-006) may edit approved CAL-3 code, and what to do with the unrelated uncommitted `application.properties` port change.

## Jira Reference (retrieved via Atlassian MCP on 2026-12-17)
- Retrieved and read in full: CAL-2, CAL-1, CAL-3 (site sasikanthreddy215.atlassian.net, project CAL "callernamefinder").
- CAL-2: "Story 1: Look up a caller's name by phone number", type Story, status **To Do**, priority Medium, unassigned, parent Epic CAL-1, created 2026-12-16, last updated 2026-12-16. Reporter: sasikanthreddy annapureddy.
- CAL-1: Epic "Calleridentifier", status To Do. Description (verbatim, incl. typos): "using this we if enter number then it search in his db and gives name".
- CAL-3: Story "Add a new number and name to the database", status **Done** (resolved 2026-12-17). Merged to main via PR #1.
- Comments: CAL-2 has 0 comments, CAL-1 has 0 comments. CAL-3 has 1 comment (id 10040, a workflow-completion note posted by this workflow on 2026-12-17: PR #1 link, test results, Confluence links, and the open items CR-001 and CR-002).
- Linked issues: the MCP response for CAL-2 contained no issue-link data. Whether any formal Jira issue links exist was not shown by the response and is **not verified**. The only relationship confirmed is the parent Epic CAL-1.
- Attachments, sub-tasks, fix versions, labels and components: none returned for CAL-2.

## Business Objective and Scope
Objective (CAL-2 description, verbatim): "As a user, I want to enter a phone number and see the name saved for it, so that I know who is calling."

In scope (confirmed by the Jira text):
- Accept a phone number from the user and a "Search" action.
- Show the saved name when the number exists.
- Show "No name found for this number" when it does not.
- Show "Please enter a valid phone number" and run no search when the input is invalid.
- Match the same saved number when the input has spaces, dashes or a +91 prefix.

Out of scope (not stated in Jira; recorded as scope boundaries, not as requirements): edit/delete of contacts, bulk import, partial or fuzzy search, search by name, listing all contacts, call-log or telephony integration, authentication.

Channel: CAL-2 AC wording ("I enter ... choose 'Search' ... I see ...") describes a user interface. CAL-3 was confirmed by the human as a UI-level feature. For CAL-2 the UI-level scope is an **Assumption** (A-1) because no human answer for CAL-2 exists yet.

## Functional Requirements
- FR-001 (Confirmed, AC-1/AC-2/AC-3/AC-4): The system shall let the user enter a phone number and trigger a "Search" action.
- FR-002 (Confirmed, AC-1): When the normalised number exists, the system shall show the saved name for it (example: 9876543210 saved as "Ravi Kumar" shows "Ravi Kumar").
- FR-003 (Confirmed, AC-2): When the input is a valid number that is not in the database, the system shall show exactly "No name found for this number".
- FR-004 (Confirmed, AC-3): When the input is empty, contains letters, or has the wrong length (after normalisation), the system shall show exactly "Please enter a valid phone number" and shall not run the search (no database lookup).
- FR-005 (Confirmed, AC-4): Before validation and lookup the input shall be normalised by ignoring spaces, dashes and a +91 prefix, so "+91 98765-43210" matches the number saved as 9876543210.
- FR-006 (Derived, CAL-3 dependency): Lookup shall use the same normalisation and the same validity rule as saving (the shared `PhoneNumber.normalize` / `isValidNormalized`) and the same stored column, so a number accepted by CAL-3 can always be found by CAL-2. Source: CAL-3 FR-003/FR-006, CAL-3 architecture R-3.
- FR-007 (Derived, CAL-3 FR-003 / CR-001): After a contact is saved through the UI, searching for the same number through the UI shall return the saved name. This is the end-to-end half of CAL-3 AC1 that was only checked at database level.
- FR-008 (Derived): A lookup shall be read-only. It shall not create, change or delete any contact.

## Non-Functional Requirements
- NFR-001: Not Found - no performance, scale, concurrency or availability targets in CAL-1/CAL-2/CAL-3. (Technical note, not a requirement: the existing UNIQUE index on `phone_number` makes an equality lookup indexed.)
- NFR-002: Not Found - no persistence/durability requirement. The existing system stores data in memory only (CAL-3 decision P-8, user-directed), so any lookup after a restart finds nothing. See Q-3.
- NFR-003 (Confirmed text): Three messages are fixed verbatim by Jira: "No name found for this number", "Please enter a valid phone number". The success output for a hit is the name itself; there is no fixed surrounding text.
- NFR-004 (Derived, project rules and CAL-3 conventions): Security and privacy. Phone numbers and names are personal data. Lookup must not log numbers or names, must not leak stack traces or SQL, must render server text without HTML interpolation (existing UI uses `textContent`), and must keep the loopback-only, no-authentication posture documented in CAL-3 (R-2, P-11).
- NFR-005 (Derived): Accessibility and consistency with the existing UI: the result must be exposed in a status region and the input must be labelled, as for the save form. Exact visual design is Stage 2.
- NFR-006 (Confirmed by answer Q-8, scope of CR-003/CR-004 carried into CAL-2): Hardening for the lookup: (a) a search submit must never place the number in the URL, browser history or access logs (no plain GET form submission; CR-003); (b) the Content-Security-Policy gains a `form-action` directive (CR-004); (c) API responses that carry personal data (lookup and save) send `Cache-Control: no-store` (CR-004). Whether this also changes the existing save form is a Stage 2 decision to be flagged to the human because it touches approved CAL-3 code.
- UI placement (Confirmed by answer Q-1): the Search section is added to the existing single HTML page (`index.html`) alongside the Save form. No new page and no client-side routing.

## Acceptance Criteria (verbatim from Jira CAL-2)
- AC-1: Given the number 9876543210 is saved under the name "Ravi Kumar", when I enter 9876543210 and choose "Search", then I see "Ravi Kumar".
- AC-2: Given the number isn't in the database, when I search for it, then I see "No name found for this number".
- AC-3: Given I enter something that isn't a valid phone number (empty, letters, or the wrong length), when I choose "Search", then I see "Please enter a valid phone number" and no search runs.
- AC-4: Given I enter the number with spaces, dashes or a +91 prefix (for example +91 98765-43210), when I search, then it matches the same saved number.

## Business and Validation Rules
- BR-001 (Confirmed, AC-4 + CAL-3 BR-001): A contact is identified by its normalised phone number only.
- BR-002 (Confirmed by CAL-3 BR-003, applies to CAL-2 AC-3): A number is valid when, after normalisation, it is exactly 10 ASCII digits. Any first digit is allowed (no 6-9 rule). Empty, letters and wrong length are invalid. CAL-2 AC-3 names exactly these three cases ("empty, letters, or the wrong length"), which is consistent with that rule.
- BR-003 (Confirmed, CAL-3 FR-006 as implemented): Normalisation order is: remove all whitespace characters and ASCII hyphens, then strip one leading "+91". Implemented in `PhoneNumber.normalize` and approved at CAL-3 Stage 3-8.
- BR-004 (Derived): A lookup returns at most one name, because the number is unique (UNIQUE constraint). Several numbers may share a name (CAL-3 BR-005), which does not affect lookup.
- BR-005 (Derived from CAL-3 as built, CR-010): Names are stored with leading and trailing whitespace removed, so lookup returns the trimmed name, not necessarily the exact characters the user typed when saving.
- BR-006 (Derived): Invalid input and "not found" are two different outcomes with two different messages. An invalid number never reaches the database.

## Comparison: CAL-2 AC-4 normalisation vs CAL-3 FR-006 / BR-003
CAL-3 deliberately did not analyse CAL-2 AC-4 (CAL-3 decision P-12, Q-2). This section checks alignment against the Jira text and the code in the repository (`PhoneNumber.java`, `Messages.java`, `ContactService.java`, `JdbcContactRepository.java`, `schema.sql`, `index.html`, `app.js`).

| Topic | CAL-2 (Jira) | CAL-3 (approved and implemented) | Result |
|---|---|---|---|
| Separators stripped | "spaces, dashes" | All whitespace per `Character.isWhitespace` plus ASCII hyphen "-" | Aligned. CAL-3 is a superset (tabs, line breaks also stripped). Not a conflict. |
| Country prefix | "+91 prefix" | One leading "+91" stripped after separators are removed | Aligned. Example "+91 98765-43210" -> 9876543210 works. |
| Valid number | "isn't a valid phone number (empty, letters, or the wrong length)" | Exactly 10 ASCII digits after normalisation, any first digit (BR-003) | Aligned. No Indian-mobile (6-9) rule on either side. |
| Behaviour on invalid input | Message "Please enter a valid phone number", **no search runs** | Nothing is saved; field-level message | Aligned in intent. Different action and different message. See next rows. |
| Invalid-number message text | Fixed verbatim: "Please enter a valid phone number" | Not fixed by Jira; implemented as "Phone number: enter a valid 10-digit number" (`Messages.INVALID_NUMBER`) | **Difference, not a contradiction.** Same condition produces two different texts on the same page. CAL-3 may not be reused for lookup; a new constant is required. The user may want the texts aligned (Q-2). |
| Unknown number | "No name found for this number" | Not applicable (save has a duplicate message instead) | CAL-2 only. New message constant required. Must be visually and semantically distinct from the invalid message. |
| UI vs API | Wording is UI-level (a "Search" choice) | UI-level confirmed; `POST /api/contacts` exists; there is **no lookup route and no lookup UI** (`ContactController` comment: P-14) | CAL-2 must add both a route and UI. Whether CAL-2 is UI-level is an Assumption (A-1, Q-1). |
| "No search runs" | Search must not run on invalid input | Server is the single validation authority; `app.js` does no client validation | Interpretation needed (Q-4): either the UI blocks the request, or the server rejects it before querying the database. The second matches the existing design. |
| Where the shared code is | uses the same stored number | `normalize`, `isValidNormalized` and `findNameByNumber` exist; `findNameByNumber` has no production caller (CR-015b) | Reusable as is. |
| Unicode edge cases | not mentioned | Non-breaking space (NBSP) is NOT whitespace per `isWhitespace`; en/em dash is NOT stripped; non-ASCII digits (e.g. Arabic-Indic) are invalid (CAL-3 P-12, risk R-10) | Both stories behave identically because they share the code, but a number pasted with NBSP or an en dash gives "Please enter a valid phone number" on search. Accepted limitation unless the human widens it (Q-7). |
| "91" without plus | not mentioned | "919876543210" is 12 digits, so invalid | Same on both sides. Stated here as a confirmed consequence of the shared rule, not a Jira requirement. |

**Conflict result:** No functional conflict was found between CAL-2 AC-4 and CAL-3 FR-006/BR-003. The normalisation rule and validity rule are the same. The differences are (1) the invalid-number message text, (2) the CAL-2 "no search runs" wording, and (3) CAL-3 has no lookup route or UI, so everything user-facing for CAL-2 must be added. Item (1) is a wording inconsistency that needs a human decision.

## Error Scenarios and Edge Cases
Confirmed by Jira:
- Empty input -> "Please enter a valid phone number", no search (AC-3).
- Letters in input (e.g. "abcdefghij") -> same (AC-3).
- Wrong length, too short or too long after normalisation (e.g. 12345, 98765432101) -> same (AC-3).
- Valid number not stored -> "No name found for this number" (AC-2).
- Number typed with spaces, dashes, or +91 -> matches the stored number (AC-4).

Derived from the shared rule and CAL-3 behaviour (not stated in Jira):
- Whitespace-only input normalises to empty -> invalid.
- "+91" alone normalises to empty -> invalid.
- "+91" prefix with a number already starting with 91 (e.g. "+91 9198765432") strips the prefix only once -> valid, matches 9198765432.
- A number saved with "+91 98765-43210" is stored as 9876543210 (CAL-3), so searching "9876543210" finds it, and the reverse.
- Number with a first digit 0-5 and exactly 10 digits is valid and searchable if saved (no 6-9 rule).
- Search before anything is saved, or after an application restart (in-memory H2) -> "No name found for this number". The user cannot tell "never saved" from "lost on restart".
- Name containing HTML or script text saved under CAL-3 must be shown as plain text, never interpreted.
- Missing or non-string value in an API request must be treated as invalid (same handling as CAL-3's null/non-string tolerance).
- Very long input (CAL-3 enforces a 16 KB request limit; the shared limit applies to any new POST body, not automatically to a GET query).
- Concurrent save and search of the same number: a search is either before or after the insert is committed; both outcomes are acceptable. Not specified in Jira.
- Name case or trimming: a name saved as "  Asha  " is returned as "Asha" (CAL-3 CR-010).

## Dependencies on CAL-3 (verified by repository inspection on 2026-12-17)
Reused as is (no change needed):
- `com.calleridentifier.domain.PhoneNumber.normalize` / `isValidNormalized`.
- `ContactRepository.findNameByNumber(String normalizedNumber): Optional<String>` and `JdbcContactRepository` implementation (parameterised SQL `SELECT name FROM contacts WHERE phone_number = :number`).
- Table `contacts` with UNIQUE index on `phone_number`; no schema change is expected.
- `SecurityHeadersFilter`, `GlobalExceptionHandler`, loopback binding, the pattern of one `Messages` class for user-facing text, `textContent` rendering.
- Test and build tooling (Maven, JUnit, Cucumber + Playwright via `scripts/test-e2e.ps1`, `scripts/build.ps1`, `scripts/run-local.ps1`).

Must be added or changed for CAL-2:
- A lookup operation in the service layer and a lookup route in the web layer. The existing `ContactController` class comment ("There is deliberately no lookup route (P-14)") and the README sentences "There is no lookup route or screen yet" and "For CAL-2" will need updating.
- New constants in `Messages` for "No name found for this number" and "Please enter a valid phone number" (existing `INVALID_NUMBER` text is different and must not be changed silently).
- UI: `index.html` currently has the title "Caller Identifier - Add a contact" and only the save form. A search input, "Search" button and result/message regions must be added (location and layout are Stage 2 decisions), plus `app.js` handling.
- Tests: new unit/API tests, Gherkin features in `tests/features/CAL-2/*.feature`, and Playwright e2e steps (capstone Stage 7 requirement).
- README, build and deploy scripts: update the feature list and run notes.

Inherited open items from CAL-3 that CAL-2 must address or consciously carry:
- CR-001 (Medium): CAL-3 AC1/FR-003 "searching returns the name" was verified at database level only. CAL-2 is where it can be verified end to end. Requirement FR-007 covers this; Stage 7 must include a UI-driven save-then-search scenario and Stage 7 must record that CR-001 can be closed (a human closes it).
- CR-003 (Low): the existing form has no `method` attribute, so a non-JS submit would put form fields in the URL. A new search form must not repeat this (the number must not end up in the URL, browser history or access logs through a plain GET form submit).
- CR-004 (Low): CSP lacks `form-action`; API responses carry personal data without `Cache-Control: no-store`. Lookup responses return a name for a number, so this is now more relevant. Decision needed in Stage 2/3 whether CAL-2 fixes it.
- CR-005 (Low): no rate limit, no Host validation, no authentication. A lookup route allows enumeration of the whole number space (10^10 values) by a local client. Acceptable only if the loopback-only posture is kept.
- CR-010 (Low): trimming of stored names (BR-005 above).
- CR-015b: `findNameByNumber` was explicitly a seam waiting for CAL-2.
- CR-002 (Medium): no dependency vulnerability scan. Not CAL-2-specific; carried unless the human assigns it.
- Persistence (R-2/P-8): in-memory data; a restart empties the lookup data.
- P-12/Q-2: alignment now checked (comparison section above); no code change is needed for normalisation itself.

## Assumptions (all seven were answered by Q-1..Q-8, see "Answers Received"; kept for the audit trail)
- A-1: CAL-2 is a UI-level feature: a Search input and button on the existing page, backed by a server route. (Basis: Jira wording and CAL-3 precedent. Not confirmed for CAL-2.)
- A-2: "No search runs" means no database lookup is performed. The request may still reach the server, which rejects it as invalid. (Basis: CAL-3 design where the server is the single validation authority.)
- A-3: The two new messages are used verbatim and the existing CAL-3 messages are left unchanged.
- A-4: The lookup result is shown as plain text only (no phone number echo format, no extra decoration) and the lookup does not modify data.
- A-5: Data remains in memory (no persistence) for CAL-2 unless the human decides otherwise.
- A-6: The existing loopback-only, no-authentication posture stays; no rate limiting is added.
- A-7: Unicode edge cases (NBSP, en/em dash, non-ASCII digits) stay as in CAL-3.

## Answers Received (2026-12-17, pasted block in the user's message; these are answers, not approval)

| Q | Answer (as given) | Effect on this document |
|---|---|---|
| Q-1 | Same page as Save: add a search section to the existing single HTML page, no new routing. | A-1 confirmed: CAL-2 is a UI-level feature. UI placement fixed (see NFR list). |
| Q-2 | Keep the two invalid-number message variants as-is; do not touch CAL-3's approved, merged code or tests for wording consistency. | A-3 confirmed. Search uses its own constant "Please enter a valid phone number"; CAL-3's `Messages.INVALID_NUMBER` and its tests stay unchanged. R-1 accepted. |
| Q-3 | Keep in-memory H2; do not reverse decision P-8. Document the restart-data-loss limitation again for CAL-2. | A-5 confirmed. No persistence proposal. README and the CAL-2 documents must restate the limitation (a "No name found" result can mean "lost on restart"). R-2 accepted. Proposed Jira task 5 (persistence) is dropped from the proposals. |
| Q-4 | Yes: reject invalid input before any database query. | A-2 confirmed: server-side rejection before any query satisfies "no search runs". |
| Q-5 | Yes: add a Stage 7 Gherkin scenario for save-then-search covering CAL-3 AC1 and CR-001. | FR-007 confirmed. Stage 7 must include it in `tests/features/CAL-2/`. Existing CAL-3 feature files stay untouched. Closing CR-001 remains a human decision. |
| Q-6 | Hold off on the nine proposed Jira changes; the user will review them separately. Make none yet. | No Jira write of any kind. The proposals below stay as proposals only. |
| Q-7 | Yes: keep CAL-3's existing Unicode edge-case behaviour. | A-7 confirmed. NBSP and en dash are not stripped; non-ASCII digits are invalid. |
| Q-8 | Yes: carry CR-003/CR-004 hardening into CAL-2. | New NFR-006. Open point for Stage 2: whether hardening the existing save form and shared headers is in scope, since that edits approved CAL-3 code (Q-2 said not to change its wording; hardening is a different matter and should be flagged, not assumed). |

Not answered and still open: A-4 (lookup is read-only plain-text output) and A-6 (loopback-only posture, no rate limit, no authentication) were not covered by a question. They stay as stated assumptions and need the human's confirmation or correction at approval time.

## Original Questions (all answered above; kept for the audit trail)
1. Q-1 (blocking for design): Confirm CAL-2 is a UI feature (Search box + button) backed by an API route, as for CAL-3, rather than API-only. Should search live on the same page as the Save form or on a separate page?
2. Q-2: The invalid-number text is "Please enter a valid phone number" for search and "Phone number: enter a valid 10-digit number" for save. Keep both as they are (assumed), or change the save wording to match? Changing it modifies approved CAL-3 code and its tests.
3. Q-3: Data is in memory only, so a lookup after any restart finds nothing. Accept this again for CAL-2 (assumed), or should a persistent store (for example a file-based H2/SQLite database) be proposed in Stage 2? This changes CAL-3 decision P-8, which was user-directed.
4. Q-4: Confirm the reading of AC-3 "no search runs": a server-side rejection before any database query is acceptable (assumed), versus blocking the request in the browser.
5. Q-5: Should the Stage 7 evidence include a UI-driven "save, then search" scenario that is also used to re-verify CAL-3 AC1 and propose closing CR-001, and may the existing CAL-3 feature files stay untouched (assumed)?
6. Q-6: Which of the Jira updates proposed below, if any, should be made (each needs separate approval)?
7. Q-7 (minor): Keep the Unicode edge cases as in CAL-3 (NBSP, en dash not stripped)? Assumed yes.
8. Q-8 (minor, Stage 2): Carry CR-003, CR-004 (form method, `form-action`, `no-store`) into CAL-2 scope, since the lookup returns personal data? Assumed to be decided in Stage 2/3.

## Proposed Jira Changes (PROPOSALS ONLY - ON HOLD by the user's answer to Q-6; none has been made; each needs explicit human approval before any Jira write; proposal 5 is withdrawn because Q-3 kept in-memory storage)
No Jira issue, comment or link has been created or edited by this stage.
1. Comment on CAL-2: record the confirmed clarifications (UI-level scope, message handling, persistence decision) once the human answers Q-1 to Q-4, so the story text and decisions stay together.
2. Optional edit of CAL-2 acceptance criteria: add a fifth criterion "Given a contact was saved through the Save form (CAL-3), when I search for that number, then I see the saved name", to make FR-007 / CR-001 closure a story-level requirement. Only if the human wants Jira text changed.
3. Transition CAL-2 To Do -> In Progress when Stage 5 starts, and To Do -> Done after the human merges the PR, mirroring what was done for CAL-3.
4. Link CAL-2 to CAL-3 ("relates to"). No link data was shown by the MCP response, so this may already exist or not.
5. New Task under Epic CAL-1: "Persist contacts across restarts" (only if Q-3 is answered with a persistent store).
6. New Task: "Dependency vulnerability scan in the build" (CR-002, carried over from CAL-3).
7. New Task: "Harden web security headers and form (CR-003, CR-004)" (only if the human wants it done in this epic).
8. New Story, optional and not requested in Jira: "Edit or delete a saved contact". Listed only as an identified enhancement; CAL-3 BR-002 excluded an update path.
9. Epic CAL-1: no change proposed now; propose moving it to Done only after CAL-2 is merged.

## Capstone deliverables mapped to later stages (proposals; each still needs human approval at its stage)
- Stage 2-3: architecture, HLD/LLD, wireframes for the Search UI; Markdown copy in `.claude/AgentOutput/CAL-2/`; Confluence publication (only after approval; use the "Software Development" space as for CAL-3).
- Stage 4: plan committed and reviewed through a PR.
- Stage 5: UI + API for lookup, README update, code on branch `feature/CAL-2`.
- Stage 6: findings also added as PR comments.
- Stage 7: Gherkin `tests/features/CAL-2/*.feature`, Playwright e2e, execution results stored and linked from Jira/Confluence (after approval).
- Stage 8: build script produces the deployable JAR; deploy to the local environment and report what actually ran.

## Requirements Traceability Matrix
| Req ID | Source | Description |
|---|---|---|
| FR-001 | AC-1, AC-2, AC-3, AC-4 | Enter number, choose "Search" |
| FR-002, BR-004 | AC-1 | Show saved name for an existing number |
| FR-003 | AC-2 | "No name found for this number" for a valid, unknown number |
| FR-004, BR-002, BR-006 | AC-3 | "Please enter a valid phone number"; no database search |
| FR-005, BR-001, BR-003 | AC-4 | Spaces, dashes, +91 ignored; same stored number |
| FR-006 | AC-4; CAL-3 FR-006/BR-003 | Shared normaliser and validity rule |
| FR-007 | CAL-3 AC1 / FR-003 / CR-001 | End-to-end save then search through the UI |
| FR-008 | Derived | Lookup is read-only |
| NFR-002 | Not Found; CAL-3 P-8 | In-memory data, restart empties lookups (Q-3) |
| NFR-003 | AC-2, AC-3 | Verbatim message strings |
| NFR-004 | Project rules; CAL-3 CR-003/004/005 | Privacy, no logging of PII, safe rendering, loopback posture |
| NFR-005 | CAL-3 UI conventions | Labelled input, status region |

## Risks
- R-1: Wording inconsistency between two invalid-number messages on one page (Q-2).
- R-2: In-memory data means "No name found" can be a false negative after restart (Q-3).
- R-3: A lookup route plus no authentication and no rate limit allows number enumeration by a local client (CR-005); acceptable only while bound to loopback.
- R-4: A GET-based search could put numbers in URLs, history and logs (CR-003); design choice for Stage 2.
- R-5: Responses with personal data lack `Cache-Control: no-store` (CR-004).
- R-6: Ambiguity of "no search runs" could lead to a wrong test (Q-4).
- R-7: NBSP and en-dash input is rejected as invalid on both stories (A-7).
- R-8: Dependency scan was never run (CR-002).

## What could not be verified
- Formal Jira issue links of CAL-2 (none returned by the API response).
- Whether the application currently starts and the existing tests pass on the feature branch (not run in this stage; Stage 1 does not execute builds).
- Preflight items (origin reachable, GitHub MCP authentication, no open PRs, no tracked secrets) are recorded from the orchestrator's report; this stage re-checked only that the working tree was clean at the start.
