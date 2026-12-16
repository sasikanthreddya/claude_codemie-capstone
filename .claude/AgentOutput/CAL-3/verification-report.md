# Verification Report: CAL-3 - Add a new number and name to the database

## 0. Document Control
- Run ID / artifact directory: `CAL-3` / `.claude/AgentOutput/CAL-3/`
- Stage: 7 - Verification (agent: verification-agent), 2026-12-17, branch `feature/CAL-3`
- Authority: the user's message "approved , proceed to the next stage" in the orchestrator session on 2026-12-17 (approves Stage 6, starts Stage 7 only), relayed by the orchestrator. This agent does not claim approval of anything.
- **Approval Status: APPROVED (Stage 7) by the user on 2026-12-17.** Evidence: user message "proceed to the next stage", in reply to the orchestrator's Stage 7 approval request. The user did not separately comment on the CR-001 (FR-003 search half DB-checked only) or CR-002 (no dependency scan) gaps or the README "JUnit 5" typo; they remain open known limitations. Scope: Stage 7 and the Stage 8 go-ahead only. Nothing was committed, pushed, merged, posted to a PR, or written to Jira or Confluence.
- The 18 Stage 6 code-review findings (0 Blocker/High, 2 Medium, 9 Low, 7 Info) were not selected for fixing and remain Open. They were not fixed here.
- Application source, Stage 1-6 artifacts, `workflow-session.json`, `CLAUDE.md` and config were not modified. No test or feature file was changed (no test defect was exposed).

## 1. Repository state (git status, recorded before and after the runs; unchanged)
Branch `feature/CAL-3`, HEAD `d83cb8b`.
```
 M .claude/AgentOutput/CAL-3/requirements.md
 M .gitignore
?? .claude/AgentOutput/CAL-3/{architecture,code-review,design-review,impl-plan,implementation-notes}.md
?? .claude/AgentOutput/CAL-3/workflow-session.json
?? README.md  pom.xml  scripts/  src/  tests/
```
- `git check-ignore` on `tests`, `src`, `scripts`, `pom.xml`, `README.md`, `tests/features`, `tests/e2e` returned nothing (exit 1): none is ignored, so all will be included when a commit is authorised.
- Files present: 3 features `tests/features/CAL-3/ac{1-save-contact,2-duplicate-number,3-invalid-input}.feature`; 6 e2e Java files under `tests/e2e/java/com/calleridentifier/e2e/`; 3 scripts (`build.ps1`, `run-local.ps1`, `test-e2e.ps1`); unit/integration tests under `src/test/java`.
- Ignored build output (not to be committed): `target/`, `dist/`, `test-results/` (`git check-ignore` confirmed).
- All new test files are currently untracked and must be committed with the branch (CLAUDE.md section 17 item 5).

## 2. Checks executed (actual results)

| # | Command | Exit | Result | Status |
|---|---|---|---|---|
| 1 | `mvn -B clean verify` | 0 | 95 run, 0 failures, 0 errors, 0 skipped, BUILD SUCCESS. Per class: ContextLoads 1, ContactName 9, Messages 3, PhoneNumber 17, JdbcContactRepository 8, Schema 5, ContactService 7, ConcurrentSave 5, ContactApi 38, GlobalExceptionHandler 2. Jar built. | Passed |
| 2 | `scripts\test-e2e.ps1` (runs `mvn -B -P e2e clean test`; Cucumber-JVM + Playwright, headless Chromium) | 0 | 14 run (`RunCucumberE2ETest`), 0 failures, 0 errors, 0 skipped, BUILD SUCCESS. `cucumber.json`: all 14 scenario results and their steps `passed`. | Passed |
| 3 | `scripts\build.ps1` | 0 | 95 tests passed again, BUILD SUCCESS, "Done: dist\caller-identifier-0.1.0.jar and dist\BUILD-INFO.json". JAR 24,136,900 bytes. `BUILD-INFO.json`: version 0.1.0, `gitCommit` d83cb8b (HEAD; the tree is dirty, see CR-009), built 2026-12-16T19:29Z. | Passed |
| 4 | Live sanity check: `scripts\run-local.ps1 -Port 18081` (started by me), HTTP calls, process stopped | - | `GET /` 200; `POST` `"+91 98765-43210"/"Asha"` 201 `{"message":"Contact saved",...,"number":"9876543210"}`; `POST` `9876543210`/"Other" 409 `This number already exists`; `POST` `12`/`""` 400 with both field errors; `POST` valid number with whitespace-only name 400 with name error only. After stopping the JVM, connection refused. | Passed (supplementary, not Stage 8 deployment) |

Notes on the runs:
- Both scripts ran under the default execution policy; no `-ExecutionPolicy Bypass` was used.
- All three Maven scripts print stderr noise (Mockito "dynamic agent loading" JDK warning, CR-011). Under PowerShell it shows as a `NativeCommandError` record, but the exit code is 0 in every case.
- Chromium was already available locally, so no download was needed and none was tested.
- Not run: lint, type-check or static-analysis tools (the repository defines none; Java compilation succeeded as part of Maven). Dependency vulnerability scan (CR-002) was not run: no scanner is configured or installed. Status: Not Verified.
- Not run: tests on a non-Windows OS, browsers other than Chromium, real H2 lock timeout, exact 16384/16385-byte body boundary (CR-007), `SERVER_ADDRESS` and `SPRING_DATASOURCE_URL` overrides, visual comparison with wireframes W1-W5. Status: Not Verified.

Totals: Passed 95 unit/integration + 14 e2e scenarios; Failed 0; Skipped 0; Not run / Not Verified: as listed above.

## 3. Reports and where they are
- `target\cucumber-reports\cucumber.html` (about 1.0 MB) and `cucumber.json` (about 36 KB), written by item 2. Git-ignored; not committed. Item 3 later ran `clean package`, which deleted them (confirmed: `target\cucumber-reports` no longer exists); the results above were read from `cucumber.json` before that. Re-run `scripts\test-e2e.ps1` to regenerate.
- Surefire XML for the unit/integration run is under `target\surefire-reports\` (ignored, regenerated by each Maven run).
- `test-results\e2e\Save_a_valid_number_and_name.png` is a stale failure screenshot (timestamp 00:18, left by the Stage 5 negative-control run). The Stage 7 run produced no failure screenshots. It is git-ignored and was left in place.
- Linking these results from Jira or Confluence needs separate explicit approval and was not done.

## 4. Traceability: requirement to executed evidence

E2E scenario names are from `cucumber.json` (all passed). Unit/integration names are from `code-review.md` section 3 and the Maven run; per-class counts above all passed.

| Req | Executed evidence | Result |
|---|---|---|
| AC-CAL3-1 (save, "Contact saved", then search returns the name) | Feature `ac1`: "Save a valid number and name" (`+91 98765-43211` stored as `9876543211`, form cleared); "A number starting with any digit 0-5 is accepted" (2 rows); "Two different numbers may share one name". API: `ContactApiIntegrationTest.validSaveReturns201AndStoresNormalisedRow`; live check item 4 | Passed for the save half. The "search returns the name" half is **evidenced only by a read-only database check** (`findNameByNumber`) because no lookup exists until CAL-2 (CR-001, still Open). Not an end-to-end search. |
| AC-CAL3-2 (duplicate, no overwrite) | Feature `ac2`: "A formatted number and the plain number are the same contact"; "Same number with a different name does not overwrite the stored name" (message, stored name unchanged, row count unchanged). Plus API, service, repository, schema UNIQUE tests, `ConcurrentSaveIntegrationTest` (5 repetitions: one 201, nine 409, one row); live check item 4 | Passed |
| AC-CAL3-3 (invalid number or empty name, field message, nothing saved) | Feature `ac3`: invalid number x5 (letters, 9 digits, 11 digits, empty, `919876543210`), empty name, whitespace-only name, both invalid; each asserts the field message and an unchanged row count. API tests for numbers, names and both-invalid; live check item 4 | Passed (field wording is flexible per NFR-003 and is "Phone number: enter a valid 10-digit number" / "Name: enter a name") |
| FR-001 (UI, number + name inputs) | All 14 browser scenarios drive the real form | Passed (visual comparison with wireframes not done) |
| FR-002 ("Contact saved") | e2e scenario 1; API and `MessagesTest` | Passed |
| FR-003 (searchable) | Read-only DB check only (see AC-CAL3-1) | Partial; **not verified through a search**. Re-verify with CAL-2. |
| FR-004 (duplicate message, no overwrite, regardless of name) | See AC-CAL3-2 | Passed |
| FR-005 (field message, nothing persisted) | See AC-CAL3-3 | Passed |
| FR-006 (normalise `+91`, spaces, dashes) | e2e "formatted number and the plain number are the same contact"; `PhoneNumberTest` (17), API tests; live check item 4 | Passed |
| BR-001 (unique by normalised number) | ac2 formatted-vs-plain; `SchemaTest`, repository tests | Passed |
| BR-002 (unconditional duplicate, different name) | ac2 different-name scenario; API/service/repository equivalents | Passed |
| BR-003 (10 digits, any first digit) | ac1 outline rows `0123456701`, `5123456702`; ac3 invalid rows; `PhoneNumberTest` | Passed |
| BR-004 (name non-empty, no other rules) | ac3 empty and whitespace-only name; `ContactNameTest` (9). Note trimming is stored (CR-010) and a 16 KB body cap applies (DR-3) | Passed with notes |
| BR-005 (name not unique) | ac1 "Two different numbers may share one name"; API/service/repository tests | Passed |

Edge cases from requirements: concurrent save is covered at integration level only (by design, not a UI scenario); empty/both-invalid behaviour is covered (both messages shown together).

## 5. Documentation checks
README claims checked against the repository and my runs:
- Commands `mvn -B clean verify`, `scripts\test-e2e.ps1`, `scripts\build.ps1` and `scripts\run-local.ps1 -Port N` were all executed and behave as described. Report paths (`target\cucumber-reports\`, `test-results\e2e\`, `dist\`) match the scripts and the git-ignore state. Defaults (`127.0.0.1`, 8080) match the script text; port override via `-Port` worked.
- Behaviour section (normalise, valid when exactly 10 digits, unique, fixed messages, per-field messages) matches `PhoneNumber.java` and my live responses. API status table: 201, 409 and 400 forms confirmed live; 413, 415, 500 and 503 are covered by the Maven tests but were not re-probed by me.
- **Documentation defect (minor):** the README project-layout line says `src/test/java/... unit and integration tests (JUnit 5)`; the project uses Boot-managed JUnit Jupiter/Platform 6.1.3 (per implementation notes and the local Maven repository). The Stage 5 notes state this correctly. Not fixed (README is out of my change scope); recommend correcting.
- README does not state that a stored name is trimmed (CR-010, already Open) and does not mention that Playwright downloads Chromium outside Maven checksums beyond the prerequisite line (CR-002).
- README's statement that Confluence publication has not been done is accurate.

Claims in `implementation-notes.md` checked against observation: 95 unit/integration tests with the stated per-class counts (matches), 14 e2e scenarios (matches), JAR 24,136,900 bytes (matches), `dist\BUILD-INFO.json` produced (matches), `.gitignore` entries for `target/`, `dist/`, `test-results/` (matches), only `POST /api/contacts` plus static `GET /` (consistent with live 404-free behaviour and code review), live 200/201/409/400 behaviour (matches). Not independently re-confirmed: the 213-entry JAR listing, the negative-control run, and the ~15-repetition concurrency stability claim (in this run the 5-repetition test ran in two Maven executions, `verify` and `build.ps1`, so 10 repetitions, all passed; the e2e profile does not run it).

## 6. Defects and limitations
- No functional defect was found. No test defect was found. No test or feature file was changed.
- Open Stage 6 findings remain Open and unfixed, including the two Medium: CR-001 (FR-003 not shown via search; evidence is DB-level only) and CR-002 (dependency scan Not Verified).
- CR-009 is visible in this run: `BUILD-INFO.json` records `gitCommit d83cb8b` while the built tree contains uncommitted changes. For a traceable Stage 8 build, commit first (with authorisation) or add a dirty flag.
- The `e2e` console-error guard and Chromium-only coverage are as stated in code review CR-016 / notes.

## 7. How to reproduce
From the repository root on Windows with JDK 21 and Maven 3.9 (no Bypass flag needed):
```
mvn -B clean verify              # expect 95 tests, 0 failures, BUILD SUCCESS, exit 0
scripts\test-e2e.ps1             # expect 14 scenarios, 0 failures, exit 0 (Chromium; first run downloads it)
scripts\build.ps1                # expect dist\caller-identifier-0.1.0.jar and dist\BUILD-INFO.json, exit 0
scripts\run-local.ps1 -Port 18081  # then POST http://127.0.0.1:18081/api/contacts ; stop with Ctrl+C
```
Reports: `target\cucumber-reports\cucumber.html` / `cucumber.json` after `scripts\test-e2e.ps1`. Run it as the last command if you want the reports to remain, since `clean` in the other commands deletes `target\`.

## 8. Verdict
All applicable acceptance criteria are verified by actual execution, with one stated exception: the "search returns the name" half of AC-CAL3-1 / FR-003 is verified only at database level (CR-001) and must be re-verified once CAL-2 exists. No failures, no skipped tests. Dependency vulnerability scanning and several edge checks are Not Verified (section 2). No blocker prevents Stage 8.

## 9. Human approval required
- Approve or reject this Stage 7 report; approval of this stage does not approve Stage 8.
- Acknowledge that FR-003 is evidenced at database level only (CR-001) and that the dependency scan was not run (CR-002), or request a fix/scan first.
- Separately authorise: commit (the new test files are untracked), push, PR creation, PR comments for review findings, and any link of these results from Jira/Confluence.
