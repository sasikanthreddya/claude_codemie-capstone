# PR Summary: CAL-2 - Story 1: Look up a caller's name by phone number

| Field | Value |
|---|---|
| Jira issue | CAL-2 (Epic CAL-1), run ID `CAL-2` |
| Source / target | `feature/CAL-2` -> `main` |
| Stage | 8 - Pull Request Preparation (pr-agent) |
| **Approval Status** | **DRAFT.** Stages 1-7 are approved by the user's own typed messages (Stage 7: "approved, proceed to Stage 8", 2026-12-19). Stage 8 is approved to PREPARE ONLY. Nothing here authorizes staging, a commit, a build, a push, a PR, a label creation, a Jira write or a Confluence publication. |

Status update: see section 15 (execution record). The sections above describe the state when this summary was drafted.

## 1. Preflight (CLAUDE.md section 17), run read-only on 2026-12-19

| # | Check | Result |
|---|---|---|
| 1 | `origin` exists and is reachable | **Passed.** `git ls-remote --heads origin` answered: `main` = `80de16f`, `feature/CAL-3` = `ee1ffe4`. `origin` = `https://github.com/sasikanthreddya/claude_codemie-capstone.git` |
| 2 | GitHub authentication (MCP or `gh`) | **BLOCKED.** GitHub MCP failed to connect (HTTP 400, "Authorization header is badly formatted"). `gh` is not installed (`gh: command not found`). Atlassian MCP also failed (HTTP 401, not needed for this stage). PR creation, label creation and PR verification cannot be done until the user fixes the GitHub token configuration or installs and logs in `gh`. Nothing was faked. |
| 3 | `main` exists locally and on `origin`; branch based on it | **Passed.** Local `main` and `origin/main` are both `80de16f`. `feature/CAL-2` HEAD is also `80de16f` (0 commits ahead of main), so the work is entirely uncommitted and the branch is based on current main. `feature/CAL-2` does not exist on `origin`. |
| 4 | No tracked secret files, no secrets in what will be committed | **Passed.** Tracked: `.env.example` and `.mcp.json.example` only. `.env`, `.mcp.json`, `target/`, `dist/`, `test-results/` are git-ignored (`git check-ignore -v` confirmed). Secret scan in section 5. |
| 5 | New test files are committed with the branch | **Pending commit.** All new test files are untracked and are listed in the commit groups below. They must be included, not left behind. |

Other observation: `git diff` warns that LF will become CRLF for `CLAUDE.md`, `.claude/agents/sdlc-orchestrator.md` and `styles.css`. This is line-ending normalisation only; the user may want to confirm `core.autocrlf` is as intended before committing.

## 2. Jira issue and requirement summary

CAL-2: "As a user, I want to enter a phone number and see the name saved for it, so that I know who is calling."

| AC | Requirement (verbatim messages) |
|---|---|
| AC-1 | A saved number shows its saved name (9876543210 saved as "Ravi Kumar" shows "Ravi Kumar") |
| AC-2 | A valid unknown number shows exactly `No name found for this number` |
| AC-3 | Empty, letters or wrong length shows exactly `Please enter a valid phone number`, no search runs |
| AC-4 | Spaces, dashes and a `+91` prefix are ignored (`+91 98765-43210` matches 9876543210) |

Derived: FR-006 (reuse CAL-3 normaliser and column), FR-007 (save then search through the UI, closes the end-to-end half of CAL-3 CR-001), FR-008 (read-only), NFR-003..006 (verbatim text, privacy, accessibility, number never in URL, CSP `form-action 'none'`, `Cache-Control: no-store`). NFR-001/002 (persistence) were Not Found in Jira; storage stays in-memory H2 by user decision.

## 3. Implementation summary

- New `POST /api/contacts/lookup` (number in the JSON body, never in the URL; no GET route). `LookupService` normalises and validates with the shared `PhoneNumber` rules before any query, then reads through `ContactRepository.findNameByNumber`. A sealed `LookupResult` maps to 200 found, 200 not found, or 400 validation error. 413/415/503/500 paths return fixed bodies that never contain the number or name.
- UI: a Search section on the same page (`index.html`, `search.js`, `styles.css`), labelled input, `role=status`/`alert`, `aria-invalid`, `aria-describedby`, `textContent` only (no unsafe DOM APIs), stale results cleared on Save or edit.
- Shared hardening of CAL-3 files: CSP gains `form-action 'none'`; `SecurityHeadersFilter` sets `Cache-Control: no-store` for responses whose decoded servlet path is under `/api/` (fix for CR2-002).
- Default port changed from 8080 to 6062 (`application.properties`, README, `scripts/run-local.ps1`), a user-directed change.
- README documents lookup, the API, port 6062, privacy and known limitations.
- Deviations from the approved plan: none beyond the CR2 fix round (implementation-notes section 10) and the user-directed port change.

## 4. Test evidence (Executed by the verification agent on 2026-12-19; source: `verification-report.md`)

| Check | Result |
|---|---|
| `mvn -B -o clean verify` (unit + integration) | **Passed**: 187 run, 0 failures, 0 errors, 0 skipped |
| `mvn -B -o -P e2e clean test` (Gherkin + Playwright, Chromium) | **Passed**: 46 run (32 CAL-2 + 14 CAL-3), 0 failures, 0 errors, 0 skipped |
| Live probe on `127.0.0.1:6062` with fake data (jar started, probed, stopped) | **Passed**: all expected statuses, bodies and headers |
| Every AC-1..AC-4, FR-001..008, NFR-003..006 | Executed evidence exists (traceability matrix, verification report section 4) |
| Dependency vulnerability scan (CR2-007 / CR-002) | **Not Verified** (no scanner exists, none ran) |
| Screen-reader announcement, colour contrast, visual layout | **Not Verified** |
| Restart behaviour (NFR-002), e2e stability beyond 3-4 runs (CR2-010) | **Not Verified** |
| `scripts\build.ps1`, `scripts\run-local.ps1`, `scripts\test-e2e.ps1` | **Not Run** (Stage 8 items; the underlying Maven commands were run) |
| Lint, coverage, docs generator | **Not Applicable** (none configured) |
| CI | **Not Applicable**: no `.github/workflows`, so no CI run exists to cite. No CI link is claimed. |

Reports (git-ignored, not committed): `target\cucumber-reports\cucumber-cal2.html`, `cucumber.html`, `target\surefire-reports\`. `target\` is wiped by the next `clean`.

## 5. Secret scan (pre-commit, over the 44 changed and untracked files that existed before this summary was written)

Method: regex search for GitHub/Slack/AWS/Atlassian/OpenAI-style token prefixes, PEM private-key headers, and `password|secret|token|api key|authorization` followed by `=` or `:` and a value; plus `git ls-files` and `git check-ignore` for secret files. Matching values were not printed.

Result: **no secret found.** The only hits are prose in Markdown (verification-report, code-review, implementation-notes, and the CLAUDE.md policy text describing the secret rules). The pre-existing `spring.datasource.password=` in `application.properties` is empty. No `.env` or `.mcp.json` content was read. Repeat the scan on the staged diff immediately before the commit, as required.

## 6. Code review findings and resolutions

Stage 6 (approved). 0 Critical, 0 High, 0 Medium open.

| ID | Sev | Status |
|---|---|---|
| CR2-002 | Medium | Resolved (`no-store` bypass via `;` and `%61` spellings; filter now uses the decoded servlet path; 10 alias tests; probe confirmed) |
| CR2-003, 004, 006 | Low/Info | Resolved (test gap, README overstatement, `search.js` guard) |
| CR2-001 | Low | Open, accepted by user: `/api` and `/API/...` return 404 without `no-store`, no personal data |
| CR2-005 | Low | Open, accepted in plan: duplicated `show`/`hide` helpers in `search.js` and `app.js` |
| CR2-007 | Info | Open, Not Verified: no dependency scanner (carried CR-002) |
| CR2-008 | Info | Accepted: number enumeration, no rate limit, no Host check; loopback only (README) |
| CR2-009 | Low | Open, optional: literal NBSP, en dash, Arabic-Indic digits in `LookupServiceTest.java` |
| CR2-010 | Low | Open, Not Verified beyond the recorded runs: timing and Chromium-wording dependence in `SearchSteps` |
| CR2-011 | Info | Closed, deliberate |
| CR2-012 | Info | Open: CR2-009 limitation not recorded in implementation-notes |
| CR2-013 | Info | `CLAUDE.md` and `sdlc-orchestrator.md` edits are outside CAL-2 scope; see group 5 |
| CR-001 (CAL-3) | n/a | Closed in artifacts only, on the evidence of `save-then-search.feature`; no Jira change made |

Findings have not been posted as PR comments (no PR exists). After the PR is open, post CR2-001..013 as PR comments (capstone Stage 6 deliverable); this needs GitHub access and the user's go-ahead.

## 7. Known limitations and remaining risks

- No dependency vulnerability scanning (CR2-007 / CR-002). Dependency safety is Not Verified.
- Storage is in-memory H2: contacts are lost on restart (documented; NFR-001/002 Not Found in Jira).
- Lookup is unauthenticated and unrate-limited; numbers can be enumerated. Server binds loopback only (CR2-008).
- "No search runs" on invalid input is enforced server-side (validation before any query); the browser still sends the request (approved Q-4).
- `/api` and `/API/...` 404 responses carry no `no-store` (CR2-001, accepted).
- Unicode digits, NBSP and en dash are treated as invalid input (Q-7); test literals are fragile if an editor normalises them (CR2-009/012).
- e2e tests depend on Chromium and polling waits (CR2-010); only embedded Tomcat on Windows was exercised.
- Screen-reader, contrast and visual layout are Not Verified.
- Out of scope: edit/delete, bulk import, fuzzy or name search, call logs, persistence beyond in-memory.
- Confluence publication and Jira links to test results: not done; require separate approval.
- `target\` build output and e2e reports are git-ignored and not part of the PR.

## 8. Exact files to commit (44 files)

Verified against `git status --short` and `git ls-files --others --exclude-standard`. Nothing outside this list is to be staged. Stage by explicit file name, never `git add -A` or `.`.

### Group 1 - plan and workflow artifacts (9)
- `.claude/AgentOutput/CAL-2/requirements.md`
- `.claude/AgentOutput/CAL-2/architecture.md`
- `.claude/AgentOutput/CAL-2/design-review.md`
- `.claude/AgentOutput/CAL-2/impl-plan.md`
- `.claude/AgentOutput/CAL-2/implementation-notes.md`
- `.claude/AgentOutput/CAL-2/code-review.md`
- `.claude/AgentOutput/CAL-2/verification-report.md`
- `.claude/AgentOutput/CAL-2/pr-summary.md`
- `.claude/AgentOutput/CAL-2/workflow-session.json`

### Group 2 - production code (11)
- `src/main/java/com/calleridentifier/service/LookupResult.java` (new)
- `src/main/java/com/calleridentifier/service/LookupService.java` (new)
- `src/main/java/com/calleridentifier/web/LookupController.java` (new)
- `src/main/java/com/calleridentifier/web/dto/LookupRequest.java` (new)
- `src/main/java/com/calleridentifier/web/dto/LookupResponse.java` (new)
- `src/main/resources/static/search.js` (new)
- `src/main/java/com/calleridentifier/domain/Messages.java`
- `src/main/java/com/calleridentifier/web/ContactController.java` (Javadoc only)
- `src/main/java/com/calleridentifier/web/filter/SecurityHeadersFilter.java`
- `src/main/resources/static/index.html`
- `src/main/resources/static/styles.css`

### Group 3 - tests, features, e2e (18)
- `src/test/java/com/calleridentifier/domain/LookupMessagesTest.java` (new)
- `src/test/java/com/calleridentifier/service/LookupServiceTest.java` (new)
- `src/test/java/com/calleridentifier/web/ApiHeadersIntegrationTest.java` (new)
- `src/test/java/com/calleridentifier/web/LookupApiIntegrationTest.java` (new)
- `src/test/java/com/calleridentifier/web/LookupErrorPathIntegrationTest.java` (new)
- `src/test/java/com/calleridentifier/web/LookupTestSupport.java` (new)
- `src/test/java/com/calleridentifier/web/PageMarkupIntegrationTest.java` (new)
- `src/test/java/com/calleridentifier/web/ContactApiIntegrationTest.java` (modified)
- `tests/e2e/java/com/calleridentifier/e2e/RunCucumberCal2E2ETest.java` (new)
- `tests/e2e/java/com/calleridentifier/e2e/SearchSteps.java` (new)
- `tests/e2e/java/com/calleridentifier/e2e/RunCucumberE2ETest.java` (modified, Javadoc only)
- `tests/features/CAL-2/ac1-ac4-literal-examples.feature`
- `tests/features/CAL-2/ac2-lookup-not-found.feature`
- `tests/features/CAL-2/ac3-lookup-invalid.feature`
- `tests/features/CAL-2/ac4-lookup-normalisation.feature`
- `tests/features/CAL-2/nfr006-privacy.feature`
- `tests/features/CAL-2/regions-and-ui.feature`
- `tests/features/CAL-2/save-then-search.feature` (7 feature files)

### Group 4 - docs, scripts, config (5)
- `README.md`
- `pom.xml` (`<description>` text only)
- `scripts/run-local.ps1` (port fallback 6062)
- `scripts/test-e2e.ps1` (comment text only)
- `src/main/resources/application.properties` (`server.port=6062`, user-directed)

### Group 5 - OPTIONAL, outside CAL-2 scope (2) - user decision required
- `CLAUDE.md` (new "Prompt Discipline" section, +8 lines)
- `.claude/agents/sdlc-orchestrator.md` (changed requirement-approval commit rule)

The user confirmed these edits are intended but they are not CAL-2 work and are SDLC policy files. Recommendation: commit them separately (own commit, or better a separate PR) so the CAL-2 PR contains only CAL-2 changes and reviewers do not approve workflow-policy changes by accident. Default if the user does not decide: leave them uncommitted and uncommitted-safe in the working tree.

Totals: group 1 = 9, group 2 = 11, group 3 = 18, group 4 = 5, so the CAL-2 PR = 43 files; group 5 adds 2 optional files (45 paths). The secret scan covered 44 files (all of these except `pr-summary.md`, which was written afterwards and contains no secret). Recount against `git status` at commit time.

## 9. Proposed commits (each needs explicit user authorization; all end with the trailers below)

Trailer on every commit: `Co-Authored-By: Claude Code <noreply@anthropic.com>` (from `sdlc-config.json`) and the session attribution line `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`.

1. `CAL-2: Add workflow artifacts for the caller lookup story (stages 1-8)` - group 1
2. `CAL-2: Add phone-number lookup API, service and Search UI` - group 2
3. `CAL-2: Add unit, API, Gherkin and Playwright tests for lookup` - group 3
4. `CAL-2: Document lookup, set default port 6062 and update scripts` - group 4
5. (optional, separate) `Add prompt-discipline rules to CLAUDE.md and orchestrator prompt` - group 5

## 10. Proposed PR

- **Title:** `[AI-Generated] CAL-2: Look up a caller's name by phone number (run CAL-2)` (prefix and pattern from `sdlc-config.json` `titlePrefix` and `titlePattern`)
- **Source / target:** `feature/CAL-2` -> `main`
- **Labels:** `ai-generated` (color `6f42c1`, description "Pull request prepared by the Claude Code agentic SDLC workflow"). The label may not exist on the repository; creating it is a repository change and needs the user's authorization.
- **Body sections:** (1) Jira issue and requirement summary (section 2), (2) Implementation summary (section 3), (3) Test evidence (section 4), (4) Code review findings and resolutions (section 6), (5) Known limitations and risks (section 7), then reviewer checklist (section 12), changelog (section 11), and the disclosure below.

### AI Generation Disclosure (body heading `AI Generation Disclosure`)

This PR was prepared by AI agents and has not been merged; human review is required. Agent output is not human authorship or human review. It was prepared by Claude Code, with the `pr-agent` as the responsible agent for PR preparation, following the `sdlc-orchestrator` workflow (Stages 1-7 each approved by the user).

Footer: 🤖 Generated with [Claude Code](https://claude.com/claude-code)

## 11. Changelog entry

The repository has no CHANGELOG file (none found); proposed entry for the PR body only, no version invented:

- Added: look up a caller's name by phone number (`POST /api/contacts/lookup`, Search section on the page). Spaces, dashes and `+91` are ignored; unknown and invalid numbers show the specified messages.
- Changed: default server port 8080 -> 6062; CSP adds `form-action 'none'`; API responses under `/api/` carry `Cache-Control: no-store`.
- Added: 7 Gherkin features and Playwright scenarios for CAL-2; 187 unit/integration tests and 46 e2e scenarios total.

## 12. Reviewer checklist

- [ ] Requirements and AC-1..AC-4 traced to code and tests (verification report section 4)
- [ ] Architecture: reuses `PhoneNumber` and `findNameByNumber`; no copied rules; lookup is read-only
- [ ] Correctness: validate before query; found / not found / invalid mapped correctly
- [ ] Security: POST only, number not in URL, CSP `form-action 'none'`, `no-store` on `/api/`, `textContent` only, no PII in logs; accepted risks CR2-001/008 understood
- [ ] Error handling: 400/413/415/503/500 fixed bodies; DB failure never shown as "not found"
- [ ] Tests: 187 unit/integration and 46 e2e results reviewed; new tests are in the PR; known timing risk CR2-010
- [ ] Documentation: README (port 6062, API, limitations) accurate
- [ ] Changelog entry acceptable (no changelog file exists)
- [ ] Generated-doc checks: Not Applicable (no generator)
- [ ] Dependency scan: Not Verified (CR2-007), accepted limitation
- [ ] Out-of-scope files (`CLAUDE.md`, orchestrator prompt) are not in this PR, or were reviewed deliberately
- [ ] PR title prefix and `ai-generated` label present; PR not merged by any agent

## 13. Proposed Stage 8 order (approve step by step; nothing below has been done)

1. User decides group 5 and the line-ending warning; fixes GitHub access (MCP token or `gh auth login`).
2. Commit groups 1-4 by explicit file name (re-scan staged diff first, confirm staged list equals section 8). Needs commit authorization.
3. `scripts\build.ps1` (runs `mvn -B clean package`, copies the jar to `dist/`, writes `dist\BUILD-INFO.json` with the committed HEAD). Needs approval; produces the deployable artefact.
4. Run the jar on `127.0.0.1:6062` (`scripts\run-local.ps1`), smoke test (save, lookup found, not found, invalid), then stop only the process I started. Note: an unrelated java process holds port 8080 (leave it alone).
5. Secret-scan the commits to be pushed, then push `feature/CAL-2` only (no force). Needs push authorization.
6. Create the label if missing, open the PR with the title and body above, verify head/base, title prefix and label by re-reading the PR. Needs PR authorization. Never merged by an agent.
7. After the PR exists: post code review findings as PR comments; Jira and Confluence updates only on separate explicit approval.

## 14. Decisions needed from the user

1. Group 5 (`CLAUDE.md`, orchestrator prompt): separate commit/PR (recommended) or leave out.
2. How to provide GitHub access (the GitHub MCP token header is rejected; `gh` not installed).
3. Authorization for each step in section 13, including creating the `ai-generated` label.
4. Whether the LF/CRLF warning needs a `.gitattributes` or `core.autocrlf` decision before committing.

## 15. Execution record (2026-12-19, after the commits)

- Commits (4, explicit file names, Co-Authored-By: Claude Code trailer): 7fb692b artifacts, 5627282 production code, 8b6aeb4 tests, dde1355 docs/scripts/config. `CLAUDE.md`, `.claude/agents/sdlc-orchestrator.md` and `.vscode/` were deliberately left out (group 5).
- Push: `feature/CAL-2` pushed with a normal push, no force; origin head dde1355 equals local HEAD after the push. Secret scan of the 4 commits: clean (pr-agent report).
- PR: https://github.com/sasikanthreddya/claude_codemie-capstone/pull/2 , title `[AI-Generated] CAL-2: Look up a caller's name by phone number (run CAL-2)`, label `ai-generated`, base main, not merged. Title, label, head and base verified by reading the PR back from GitHub.
- Build: `scripts\build.ps1` exit 0, BUILD SUCCESS, 187 tests 0 failures; `dist\caller-identifier-0.1.0.jar` and `dist\BUILD-INFO.json` (gitCommit dde1355). `dist\` is git-ignored, so the artefact is local only.
- Local run: the jar was started on 127.0.0.1:6062 and probed with fake data: page 200 (CSP form-action 'none'); save 201; lookup of the saved number 200 found; `+91 98765-43210` 200 found; unsaved number 200 not found; `abc` and empty 400; GET on the lookup route 405; `Cache-Control: no-store` on every API response. The process was stopped by PID; nothing listens on 6062; the app log contains no numbers or names. `scripts\run-local.ps1` itself was not run (the same jar was launched directly).
- Not done: Jira writes, Confluence publication, merge (humans only). Stage 8 itself still needs the user's typed approval.
