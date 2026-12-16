# PR Summary: CAL-3 - Add a new number and name to the database

## 0. Document Control
- Run ID / artifact directory: `CAL-3` / `.claude/AgentOutput/CAL-3/`
- Stage: 8 - Pull Request Preparation (agent: pr-agent), 2026-12-17, branch `feature/CAL-3`, target `main`
- Authority: the user's message "proceed to the next stage" in the orchestrator session on 2026-12-17 (approves Stage 7, starts Stage 8 PREPARATION only), relayed by the orchestrator. This agent does not claim approval of anything.
- **Approval Status: Approved (2026-12-17).** Evidence: user message "APPROVE Stage 8. Use commit split Option B from pr-summary.md. Items 1-5 as you listed. Item 6 no Confluence or Jira. Item 7 you will not merge." (typed in the orchestrator session, after an earlier pasted-text approval was declined as not clearly the user's own). Authorises: README fix, Option B commits, push of `feature/CAL-3` (no force), creating the `ai-generated` label and the PR, posting the 18 findings as PR comments. Does not authorise Confluence/Jira or merging.
- **State when this file was committed (2026-12-17):** README "JUnit 5" typo fixed (now "JUnit 6"); commits 1-4 of Option B made (`a39175d`, `383a8e7`, `10b008a`, `e63a3a2`); this file is part of commit 5; artefact rebuilt from the clean source tree (`BUILD-INFO.json` `gitCommit` `e63a3a2`, 95 tests, 0 failures). The push, label, PR and PR comments follow this commit; their results are reported in the session, not in this file. No Confluence publication, no Jira write. Nothing was merged (agents never merge).
- Files modified by this stage: this file only. Source, tests, other artifacts, `workflow-session.json`, `CLAUDE.md` and config were not touched.

## 1. Jira issue and requirement summary
- Issue: `CAL-3` (Story 2 of Epic `CAL-1`, Calleridentifier): "Add a new number and name to the database". Site https://sasikanthreddy215.atlassian.net, project `CAL`.
- Goal: a user can store an Indian 10-digit phone number with a name so a caller can later be identified (lookup is CAL-2, out of scope).
- Acceptance criteria (see `requirements.md` for the approved text):
  - AC-CAL3-1: a valid new number and name is saved, "Contact saved" is shown, and a later search returns the name.
  - AC-CAL3-2: an existing number is rejected with "This number already exists"; the stored record is not overwritten, whatever name is submitted.
  - AC-CAL3-3: an invalid number or empty name shows a field message and nothing is saved.
- Key rules: `+91`, spaces and dashes are normalised before validation (FR-006); a valid number is exactly 10 digits, any first digit (BR-003); unique by normalised number (BR-001); a name must be non-empty after trimming, names need not be unique (BR-004, BR-005).

## 2. Implementation summary
- Stack (approved in Stage 2, revision 2): Java 21, Spring Boot 4.2.0 (MVC + JDBC), in-memory H2 2.5.252, built-in static HTML/JS UI, Maven. Layers: `domain` (PhoneNumber, ContactName, Messages), `repository` (the only SQL, bound parameters), `service`, `web` (controller, exception handler, DTOs, security-header and 16 KB body-limit filters).
- API: `POST /api/contacts` returns 201 (saved), 409 (`DUPLICATE_NUMBER`), 400 (`VALIDATION_ERROR` with per-field messages), plus 413, 415, 500 and 503 handling. UI served at `GET /`. No lookup route (CAL-2).
- Duplicates are decided only by the database UNIQUE constraint on the normalised number (no select-then-insert), so concurrent saves yield one 201 and the rest 409. There is no update/upsert path, so no overwrite.
- Tests: 95 JUnit unit/integration tests; 3 Gherkin feature files (`tests/features/CAL-3/`) executed as 14 Cucumber + Playwright (headless Chromium) scenarios.
- Build/deploy: `scripts\build.ps1` builds `dist\caller-identifier-0.1.0.jar` and `dist\BUILD-INFO.json`; `scripts\run-local.ps1` runs it on `127.0.0.1` (port overridable); `scripts\test-e2e.ps1` runs the browser suite. README documents all of this.
- Deviations from the plan (none change an approved decision; see `implementation-notes.md` section 8): `build-helper-maven-plugin` 3.6.1 added; a few extra helper files; `GlobalExceptionHandler` extends `ResponseEntityExceptionHandler`; non-object JSON bodies give `BAD_REQUEST`; whitespace-only name is a separate scenario.

## 3. Files changed or added (all would need committing; 55 files including this one)
Counts from `git status --short -uall` on 2026-12-17: 2 modified, 52 untracked, plus this new file.

**Modified (tracked)**
- `.gitignore` (+10 lines: `target/`, `dist/`, `*.mv.db`, `*.trace.db`, `test-results/`, `playwright-report/`; existing rules unchanged)
- `.claude/AgentOutput/CAL-3/requirements.md` (approval-status edit only)

**Workflow artifacts (new, 8 including this file)**
- `.claude/AgentOutput/CAL-3/`: `architecture.md`, `design-review.md`, `impl-plan.md`, `implementation-notes.md`, `code-review.md`, `verification-report.md`, `workflow-session.json`, `pr-summary.md`

**Build and docs (new, 5)**
- `pom.xml`, `README.md`, `scripts/build.ps1`, `scripts/run-local.ps1`, `scripts/test-e2e.ps1`

**Production code (new, 20)**
- Java (15), `src/main/java/com/calleridentifier/`: `CallerIdentifierApplication.java`; `domain/` ContactName, Messages, PhoneNumber; `repository/` ContactRepository, JdbcContactRepository; `service/` ContactService, SaveResult; `web/` ContactController, GlobalExceptionHandler; `web/dto/` ErrorResponse, SaveContactRequest, SaveContactResponse; `web/filter/` BodySizeLimitFilter, SecurityHeadersFilter
- Resources (5), `src/main/resources/`: `application.properties`, `schema.sql`, `static/index.html`, `static/app.js`, `static/styles.css`

**Tests (new, 20)**
- Unit/integration (11), `src/test/java/com/calleridentifier/`: `ContextLoadsTest`; `domain/` ContactNameTest, MessagesTest, PhoneNumberTest; `repository/` JdbcContactRepositoryTest, SchemaTest; `service/` ContactServiceTest; `web/` ApiTestSupport, ConcurrentSaveIntegrationTest, ContactApiIntegrationTest, GlobalExceptionHandlerTest
- Gherkin (3), `tests/features/CAL-3/`: `ac1-save-contact.feature`, `ac2-duplicate-number.feature`, `ac3-invalid-input.feature`
- Playwright/Cucumber e2e (6), `tests/e2e/java/com/calleridentifier/e2e/`: ContactSteps, E2eSpringConfiguration, Hooks, PlaywrightHolder, RunCucumberE2ETest, ScenarioContext

**Not committed (git-ignored, verified)**: `target/`, `dist/` (so the JAR and `BUILD-INFO.json` are rebuilt, not shipped in git), `test-results/`, `.claude/mcp.json` (ignored by `**/mcp.json`; contains server definitions with `${ENV}` placeholders only). `git check-ignore` returned nothing for `pom.xml`, `README.md`, `src`, `tests`, `scripts`, `tests/features`, `tests/e2e`, so `.gitignore` hides no needed file, and all new test files are among the files above (CLAUDE.md section 17 item 5).

Reconciliation: this list was built from the actual `git status --short -uall`, not from the implementation notes. It matches the notes' section 7 plus the Stage 5-8 artifacts; no unexpected files were found. Line-ending note: Git warns that LF will become CRLF for `.gitignore` and `requirements.md` on the next Git touch (autocrlf; not changed).

## 4. Test evidence
Sources: `verification-report.md` (Stage 7, approved) and this stage's own run on 2026-12-17.

**Passed**
- Stage 7: `mvn -B clean verify`, exit 0, 95 run, 0 failures, 0 errors, 0 skipped.
- Stage 7: `scripts\test-e2e.ps1`, exit 0, 14 Cucumber + Playwright scenarios run, 0 failures (all steps `passed` in `cucumber.json`).
- Stage 7: `scripts\build.ps1`, exit 0, 95 tests passed, JAR built.
- Stage 8 (my run): `scripts\build.ps1` (default execution policy, no Bypass flags): exit 0, `Tests run: 95, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`, `Done: dist\caller-identifier-0.1.0.jar and dist\BUILD-INFO.json`. JAR 24,136,900 bytes. `BUILD-INFO.json`: version 0.1.0, `gitCommit` `d83cb8b62167c744afc213a07b862b0861e7953a`, `builtAtUtc` 2026-12-16T19:41:53Z.
- Stage 8 (my run): local deploy with `scripts\run-local.ps1 -Port 18090` (started hidden; java listener on 127.0.0.1:18090). Smoke results:
  - `GET /` returned 200.
  - `POST /api/contacts` `{"number":"+91 98765-43210","name":"Asha"}` returned 201 `{"message":"Contact saved","contact":{"number":"9876543210","name":"Asha"}}`.
  - Same number as `9876543210` with name "Other" returned 409 `{"code":"DUPLICATE_NUMBER","message":"This number already exists"}`.
  - `{"number":"12","name":""}` returned 400 `VALIDATION_ERROR` with `number` "Phone number: enter a valid 10-digit number" and `name` "Name: enter a name".
  - The java process (pid 41772) and the launcher were then stopped; confirmed not running, port 18090 not listening, and a request returned "Unable to connect to the remote server". This is a local-environment smoke test only; no other environment was deployed to.
- Spec-to-evidence traceability (AC-CAL3-1..3, FR-001..006, BR-001..005) is in `verification-report.md` section 4.

**Failed**: none in the Stage 7 or Stage 8 runs. (Two diagnosed defects during Stage 5 were fixed before Stage 6; see `implementation-notes.md` section 6.)

**Skipped**: 0.

**Not run / Not Verified**
- I did not re-run `scripts\test-e2e.ps1` in Stage 8; the 14-scenario result is the Stage 7 result. No CI run exists (no PR, no remote branch), so no CI evidence is claimed.
- Dependency vulnerability scan (CR-002): no scanner configured or run.
- Lint/static analysis: none defined in the repository.
- Search half of AC-CAL3-1 / FR-003: evidenced only by a read-only database check (`findNameByNumber`), not by a search (CR-001); re-verify with CAL-2.
- Exact 16384/16385-byte body boundary (CR-007); a real H2 lock timeout (503 tested by mock only); `SERVER_ADDRESS` / `SPRING_DATASOURCE_URL` overrides; non-Windows OS; browsers other than Chromium; visual comparison with wireframes W1-W5.
- Note: the Mockito dynamic-agent JDK warning prints to stderr in every Maven run (CR-011); the exit code is 0.

## 5. Code review findings and resolution status
Stage 6 (approved): 0 Blocker, 0 High, **2 Medium**, 9 Low, 7 Info. The user did not select any finding for fixing, so **all 18 are Open and unfixed**. No finding blocks the PR.

**Medium (acknowledgement needed from the reviewer/human)**
- **CR-001 (Open)**: FR-003 / second half of AC-CAL3-1 ("a later search returns the name") is not exercised through any search; no lookup exists until CAL-2. Evidence is database level only. Re-verify with CAL-2.
- **CR-002 (Open)**: dependency safety Not Verified. No vulnerability scan; no lockfile or checksum verification; Playwright downloads Chromium outside Maven checksum control; Cucumber 8.1.0 with Boot-managed JUnit 6.x is an unusual pairing (it works).

**Low (all Open)**
- CR-003 the HTML form has no `method`, so a non-JavaScript submit would put the number and name in the URL (GET).
- CR-004 CSP lacks `form-action`; API responses have no `Cache-Control: no-store`.
- CR-005 no Host-header validation, rate limit or row cap (local single-user tool; README warns about no authentication).
- CR-006 all Spring test contexts share one named in-memory DB, so test isolation relies on sequential execution and per-test cleanup.
- CR-007 no exact 16384/16385-byte boundary tests.
- CR-008 invisible non-ASCII literals (NBSP etc.) in tests instead of escapes.
- CR-009 `BUILD-INFO.json` records the HEAD commit while the JAR is built from an uncommitted tree (visible in my build: `gitCommit` `d83cb8b` with a dirty tree); no dirty flag.
- CR-010 a stored name is trimmed (not stated in requirements or README).
- CR-011 Mockito agent self-attach warning will become a failure on a future JDK.

**Info (all Open)**: CR-012 404/405 use Spring problem+json; CR-013 new `build-helper-maven-plugin` to be acknowledged; CR-014 concurrency-test limits; CR-015 default-restating properties, unused `findNameByNumber` seam, scattered error codes; CR-016 no dedicated CSP test and wireframes not visually compared; CR-017 deviations 1-5 to be acknowledged; CR-018 capstone requirement that the findings also be posted as PR comments (not possible until a PR exists).

Capstone Stage 6 item: posting these findings as PR comments is pending (needs an existing PR and explicit authorisation); nothing has been posted.

## 6. Known limitations
- Data is held in in-memory H2 and is lost whenever the process stops (user-directed choice); no authentication, loopback bind only; 16 KB request-body cap; NBSP is not treated as whitespace (R-10). All are stated in the README.
- FR-003 "searchable" is verified at database level only (CR-001); a real search arrives with CAL-2.
- No dependency vulnerability scan was run (CR-002).
- README documentation defect: line 123 says unit/integration tests use "JUnit 5", but the project uses Boot-managed JUnit Jupiter/Platform 6.1.3. Not fixed (not authorised); listed here for the human to decide.
- `BUILD-INFO.json` commit SHA caveat: the recorded SHA is HEAD at build time; the artefact is built from the working tree, so with uncommitted changes it does not identify the exact source (CR-009). For a traceable artefact, commit first and rebuild.
- Chromium-only e2e; wireframes W1-W5 not visually reviewed; macOS/Linux not tested; scripts are PowerShell only.
- Confluence publication of requirements/architecture/design/wireframes and linking test results from Jira/Confluence are not done (see section 11).
- Whether this run used CodeMie (`codemie-claude --agent sdlc-orchestrator`) was not verified from inside the agents.

## 7. Remaining risks
- The PR needs the feature branch pushed (not authorised yet). GitHub access is now available and verified (section 13).
- `feature/CAL-3` already holds one unpushed local commit (`d83cb8b`, Stage 1 draft requirements) ahead of `main`; it will be part of the PR history.
- Any commit in this repository would trigger the SDLC hooks; the hook blocks commands containing the word merge, so review tooling must avoid it.
- Low-severity security items CR-003/CR-004/CR-005 remain unfixed; acceptable for a loopback, single-user, in-memory tool but should be a conscious human decision.
- After a commit, the artefact must be rebuilt (and ideally re-smoke-tested) so `BUILD-INFO.json` matches the committed tree.

## 8. Proposed PR content (not created)
Values come from `.claude/config/sdlc-config.json` (`pullRequest.aiGenerated`, `titlePattern`).

**Title**: `[AI-Generated] CAL-3: Add a new number and name to the database (run CAL-3)`
**Source / target**: `feature/CAL-3` into `main`
**Label (must exist and be applied; creating it is a repository change needing authorisation)**: `ai-generated` (colour `6f42c1`, "Pull request prepared by the Claude Code agentic SDLC workflow")

**Proposed description**
```
## Summary
Implements Jira CAL-3 (Story 2 of Epic CAL-1): add a new phone number and name to an in-memory H2 database through a small Spring Boot API and a built-in HTML form.
- POST /api/contacts: 201 saved, 409 duplicate (never overwrites), 400 per-field validation errors
- +91, spaces and dashes are normalised; valid = exactly 10 digits, any first digit
- Uniqueness decided by the database UNIQUE constraint (safe under concurrent saves)
- 95 unit/integration tests, 14 Gherkin + Playwright scenarios, build and run scripts, README

## Requirements covered
AC-CAL3-1, AC-CAL3-2, AC-CAL3-3, FR-001..FR-006, BR-001..BR-005. Search half of AC-CAL3-1 / FR-003 is verified at database level only (no lookup until CAL-2).

## Changelog
No changelog convention or release notes exist in the repository, so none was invented. Proposed entry for the first release notes (version not assigned by this workflow; the build is 0.1.0 per pom.xml):
- Added: store a phone number and name (POST /api/contacts and a web form) with +91/space/dash normalisation, duplicate rejection without overwrite, and field-level validation messages.

## Test evidence
- mvn -B clean verify: 95 run, 0 failures, 0 errors, 0 skipped (Stage 7 and Stage 8 runs)
- scripts\test-e2e.ps1: 14 scenarios passed (Stage 7)
- scripts\build.ps1: JAR dist\caller-identifier-0.1.0.jar built (24,136,900 bytes)
- Local deploy smoke test: GET / 200; POST 201; duplicate 409; invalid 400; process stopped
- Not run: dependency scan, lint (none configured), CI (none yet), non-Windows, non-Chromium

## Code review
Stage 6: 0 Blocker, 0 High, 2 Medium (CR-001 FR-003 DB-level only; CR-002 no dependency scan), 9 Low, 7 Info. All 18 Open, none fixed. See .claude/AgentOutput/CAL-3/code-review.md.

## Known limitations
In-memory data lost on restart; no authentication (loopback only); FR-003 search half not shown end to end; no dependency scan; README says JUnit 5 but project uses JUnit 6.1.3; BUILD-INFO commit SHA may not match an uncommitted tree; Chromium only.

## Out of scope
Lookup by number (CAL-2), persistence beyond memory, authentication, Confluence publication, Jira result links.

## AI Generation Disclosure
This PR was prepared by AI agents and has not been merged; human review is required. Agent output is not human authorship or human review.
Prepared with Claude Code by the pr-agent as part of the agentic SDLC workflow (stages 1-8 each had explicit human approval in the orchestrator session; agent artifacts are not human review).

## Reviewer checklist
(see the checklist in pr-summary.md section 9)

🤖 Generated with [Claude Code](https://claude.com/claude-code)
```

## 9. Reviewer checklist (to be completed by a human reviewer)
- [ ] Requirements/acceptance criteria: AC-CAL3-1/2/3 and FR/BR items traced in `verification-report.md` section 4; the FR-003 search half is accepted as database-level only (CR-001)
- [ ] Architecture: layering (domain/repository/service/web), UNIQUE-constraint-decided duplicates, no update path, loopback bind match `architecture.md` revision 2
- [ ] Correctness: normalisation and validation rules (`PhoneNumber`, `ContactName`); trimming of stored names accepted or changed (CR-010)
- [ ] Security: bound SQL parameters; `textContent`-only rendering; CSP and security headers; CR-003/004/005 accepted or fixed; no secrets in files (section 10)
- [ ] Error handling: 400/409/413/415/500/503 mapping; no stack traces or submitted data in responses or logs
- [ ] Tests: 95 unit/integration tests and 14 e2e scenarios reviewed; boundary and isolation gaps (CR-006, CR-007) accepted
- [ ] Dependencies: new `build-helper-maven-plugin`, Cucumber 8.1.0 with JUnit 6.x, Playwright Chromium download accepted; scan decision (CR-002)
- [ ] Documentation: README accuracy (JUnit 5 vs 6.1.3 at README.md:123; trimming statement); Confluence publication pending approval
- [ ] Changelog: proposed entry reviewed; no repository changelog convention exists, so none was added to the repo
- [ ] Generated documentation checks: Not Applicable (no documentation generator in the project)
- [ ] AI identification verified on the created PR: title prefix `[AI-Generated]`, label `ai-generated`, disclosure section and footer present

## 10. Secret scan
Performed 2026-12-17, values not printed.
- Pattern scan (GitHub tokens `ghp_`/`github_pat_`, AWS `AKIA`, private key headers, Slack, Atlassian `ATATT`, `sk-` keys, long Bearer/Basic strings) over the whole working tree (excluding `target`, `dist`, `test-results`, `.git`): 0 matches.
- Assignment scan (`password|secret|api_key|token|credential` followed by a value) over `pom.xml`, `README.md`, `.gitignore`, `scripts/`, `src/`, `tests/`, `.claude/AgentOutput/`: 0 matches.
- `.env` and `.mcp.json` are absent; `.claude/mcp.json` exists but is git-ignored (not scanned by the pattern tool because ignored files are skipped; I read only its server names and URLs, which hold no literal credentials). `GITHUB_PAT` and `ATLASSIAN_BASIC_AUTH` are not set in this shell.
- No tracked secret files (`git ls-files` shows `.env.example` and `.mcp.json.example` only). Code review (Stage 6) reported the same outcome.
- Limit: this is a pattern scan, not a history-wide scanner; only one local commit (`d83cb8b`) is unpushed. Re-scan the final staged diff and the commits before any push (CLAUDE.md section 16).

## 11. Pending items needing separate explicit approval
- Confluence publication of requirements/architecture/design/wireframes: **pending separate approval, not done**.
- Linking test results from Jira/Confluence: **pending separate approval, not done**; reports (`target\cucumber-reports\`) are ignored and were deleted by later `clean` builds, so they must be regenerated with `scripts\test-e2e.ps1` first.
- Jira writes (new stories/tasks for enhancements, comments, transitions): **pending, not done**.
- Posting the 18 findings as PR comments: **pending**, needs an existing PR.

## 12. Recommended commit grouping and message (recommendations only; nothing committed)
Recommended: stage by explicit file name (never `git add -A`) and re-check the staged diff against section 3.

Option A (one commit):
```
Implement CAL-3: add a new number and name to the database

Spring Boot + in-memory H2 API and HTML form with +91/space/dash
normalisation, duplicate rejection without overwrite and field-level
validation, 95 unit/integration tests, Gherkin + Playwright e2e,
build/run scripts, README and Stage 1-8 workflow artifacts.

Co-Authored-By: Claude Code <noreply@anthropic.com>
```

Option B (reviewable groups, each ending with the same `Co-Authored-By: Claude Code <noreply@anthropic.com>` trailer):
1. `Add CAL-3 backend, UI and build configuration`: `.gitignore`, `pom.xml`, `src/main/**`
2. `Add CAL-3 unit and integration tests`: `src/test/**`
3. `Add CAL-3 Gherkin features and Playwright e2e tests`: `tests/**`
4. `Add build, run and e2e scripts and README for CAL-3`: `scripts/**`, `README.md`
5. `Add CAL-3 workflow artifacts (stages 1-8)`: `.claude/AgentOutput/CAL-3/**`

If committing, commit first and then re-run `scripts\build.ps1` so `BUILD-INFO.json` matches a clean tree. Push only `feature/CAL-3` (no force push).

## 13. PR-readiness preflight (CLAUDE.md section 17), run 2026-12-17
| Item | Result |
|---|---|
| Workspace root | `C:/Users/SasikanthReddyA/Documents/claude-capstone`, branch `feature/CAL-3` |
| `git ls-remote --heads origin` | Exit 0; `origin` = `https://github.com/sasikanthreddya/claude_codemie-capstone.git` is reachable and now lists **`refs/heads/main` at `9342c164b7be`**. This differs from the earlier preflight (origin had no `main`): that blocker appears **resolved by someone else since**. I did not push anything. |
| Local `main` / `origin/main` | Local `main` and tracking ref `origin/main` both `9342c16`; `feature/CAL-3` is `d83cb8b`, one local commit ahead of `main` (so the branch is based on `main`). `feature/CAL-3` does not exist on `origin`. |
| Branch rule (CLAUDE.md 15) | First run for CAL-3, so `feature/CAL-3` is correct; its `workflow-session.json` shows an unfinished run, so it is resumed, not suffixed. |
| `gh` CLI | **Blocker**: not installed (`gh` not found on PATH). |
| GitHub MCP | **Passed (re-verified 2026-12-17 after the user connected it)**: `get_me` authenticated as `sasikanthreddya`; `list_branches` on `sasikanthreddya/claude_codemie-capstone` returns only `main` (`9342c16`, matches local); `list_pull_requests` (all states) returns none; `get_label ai-generated` returns not found, so the label must be created before the PR (repository change, needs authorisation). Read-only calls only; nothing was changed on GitHub. |
| Tracked secret files / secrets | None found (section 10) |
| New tests committed | Not yet: all are untracked (section 3) and must be committed with the branch |
| `.gitignore` hiding needed files | No |
| Worktree | Dirty by design: 2 modified, 52 untracked (section 3) |

**Blockers to creating the PR now**
1. ~~No GitHub access route~~ **Resolved 2026-12-17**: GitHub MCP is connected and verified (see table). `gh` remains not installed; not needed.
2. No authorisation for commit, push of `feature/CAL-3`, creating the `ai-generated` label (confirmed missing), PR creation, or PR comments.
3. Decision on `BUILD-INFO.json` traceability (commit then rebuild).

## 14. Explicit statement
**Superseded by the approval in section 0.** The text of this section described the pre-approval draft (nothing committed, pushed or created). As of this commit, commits 1-4 exist locally and this file is in commit 5; push, label, PR and PR comments are performed after it and reported in the session. No Jira write or Confluence publication was made. Merging is never performed by agents.

## 15. Human approval required
- Approve or reject this Stage 8 preparation draft (approval of this document is not authorisation to commit, push or create a PR).
- Separately and explicitly authorise, each on its own: (a) the commit (file list in section 3 and message in section 12), (b) push of `feature/CAL-3` to `origin`, (c) creating the `ai-generated` label and the PR with the title in section 8, (d) PR comments for the code review findings, (e) Confluence publication, (f) Jira writes and linking results.
- GitHub access: resolved (GitHub MCP verified); no decision needed.
- Decide on the README "JUnit 5" typo, the Medium findings CR-001/CR-002, and whether to fix any Low finding first.
