# Architecture: CAL-2 - Look up a caller's name by phone number

## Document Control
- Jira: CAL-2 "Story 1: Look up a caller's name by phone number" (Epic CAL-1 "Calleridentifier"; sibling story CAL-3 = add a number and name, Done and merged via PR #1)
- Run ID / artifact directory: `CAL-2` / `.claude/AgentOutput/CAL-2/`
- Source requirements: `.claude/AgentOutput/CAL-2/requirements.md` (revision 2, human-approved 2026-12-17; not modified by this stage)
- Extends: `.claude/AgentOutput/CAL-3/architecture.md` (approved revision 2, merged). That document's decisions P-1..P-14 stay in force unless this document says otherwise.
- Stage: 2 - Architecture Design (agent: architecture-agent)
- Branch inspected: `feature/CAL-2` (git status at start: `M src/main/resources/application.properties`, `?? .claude/AgentOutput/CAL-2/`)
- Revision: 1 (2026-12-17)
- **Approval Status: APPROVED (Stage 2) by the user on 2026-12-17.** Evidence: the user's own typed message "approved", sent after this draft and its open questions OQ-1..OQ-10 were presented. The user did not answer OQ-1..OQ-10 individually, so the approval is read as approval of the document as drafted: the draft defaults stand (Search below Save, bare name, CSP `form-action 'none'`, POST with 200-for-unknown, new CAL-2 e2e runner, one edited CAL-3 header assertion). The optional proposals P-17 (Host-header allow-list) and P-18 (in-memory footnote) are NOT included unless the user asks for them. OQ-8 (README/script 8080 text and what to do with the uncommitted `server.port=6062` change), OQ-9 (comment-only edits to approved CAL-3 files) and OQ-10 (Confluence timing) remain decisions for the human at Stage 4 and later. Scope: this document only. It does not approve Stage 3 (Design Review) or any later stage, and does not authorise any commit, push, PR, Jira write, Confluence publication, or edit of approved CAL-3 code.

Legend: **Verified** = observed in this repository during this stage; **User-directed** = stated by the human (answers Q-1..Q-8 in `requirements.md`, plus the Stage 2 instructions relayed by the orchestrator); **Proposed** = architect recommendation, needs approval; **Assumption** = unverified belief; **Not Found** = no evidence available.

Numbering: `P-n` architecture proposals/decisions of this document (all "Proposed - needs approval" unless marked User-directed); `OQ-n` open questions for the human; `ASM-n` assumptions; `RK-n` risks. These are distinct from the `Q-n`, `A-n`, `R-n` identifiers of `requirements.md` and from CAL-3's `P-n`/`R-n` (CAL-3 identifiers are always written "CAL-3 P-8" etc.).

---

## 1. Architecture Overview and Objectives

Objective: let a user type a phone number into a Search section on the existing page, press **Search**, and see the saved name, "No name found for this number", or "Please enter a valid phone number" - using exactly the same normalisation, validity rule and stored column as the Save feature (CAL-3), without ever placing the number in a URL, and while closing CAL-3's open CR-001 evidence gap end to end.

Objectives (derived from approved requirements):
1. A Search section and a read-only lookup route (FR-001, FR-002, FR-003, FR-008).
2. One shared definition of "normalised number" and "valid number" (FR-005, FR-006, BR-001..BR-003) - reuse `PhoneNumber` and `ContactRepository.findNameByNumber` unchanged.
3. Invalid input is rejected on the server before any database query (FR-004, BR-006, User-directed Q-4).
4. Three outcomes with three distinct, verbatim-correct presentations that cannot be confused with each other or with Save results (NFR-003, NFR-005).
5. The CR-003/CR-004 hardening applied once, in shared infrastructure, for both Save and Search (NFR-006, User-directed Q-8) - with the blast radius on approved CAL-3 code stated explicitly (section 14).
6. Testable end to end (Gherkin + Playwright), including a save-then-search scenario that re-verifies CAL-3 AC1 / CR-001 (FR-007, User-directed Q-5).

Out of scope (requirements): edit/delete, bulk import, partial/fuzzy search, search by name, listing contacts, telephony integration, authentication, persistence (in-memory H2 stays, User-directed Q-3), any Jira write (User-directed Q-6).

---

## 2. Requirements and Constraints (summary of approved requirements)

| Item | Summary |
|---|---|
| FR-001 | User can enter a number and trigger "Search" |
| FR-002 | Existing number: show the saved name (AC-1) |
| FR-003 | Valid but unknown number: show exactly "No name found for this number" (AC-2) |
| FR-004 | Empty / letters / wrong length: show exactly "Please enter a valid phone number"; no database lookup (AC-3) |
| FR-005 | Spaces, dashes and a `+91` prefix ignored; "+91 98765-43210" matches 9876543210 (AC-4) |
| FR-006 | Lookup uses the shared `PhoneNumber.normalize` / `isValidNormalized` and the same stored column |
| FR-007 | After a UI save, a UI search for the same number returns the name (closes the evidence gap CR-001) |
| FR-008 | Lookup is read-only |
| NFR-001 / NFR-002 | Not Found (no performance / persistence targets); data is in memory only (User-directed Q-3) |
| NFR-003 | Two fixed messages, verbatim; success output is the name itself |
| NFR-004 | Privacy: no numbers/names in logs, no stack traces/SQL leaked, `textContent` rendering, loopback-only, no authentication |
| NFR-005 | Accessibility: labelled input, result in a status region, consistent with the Save form |
| NFR-006 | Hardening: number never in URL/history/logs via a submit; CSP `form-action`; `Cache-Control: no-store` on API responses carrying personal data (User-directed Q-8) |
| UI placement | Search section on the existing single page; no new page, no routing (User-directed Q-1) |
| BR-001..BR-006 | Identity by normalised number; 10 ASCII digits, any first digit; normalisation order; at most one name per number; stored names are trimmed; invalid and not-found are different outcomes |
| AC-1..AC-4 | Verbatim from Jira (see `requirements.md`) |

Constraints from `CLAUDE.md`: no secrets in tracked files (sections 12, 16); Indian 10-digit numbers; capstone deliverables for later stages (Gherkin in `tests/features/CAL-2/`, Playwright in `tests/e2e/`, README stays in the repo, design documents also published to Confluence only after approval).

---

## 3. Existing System Context (Verified)

Inspection performed 2026-12-17 on branch `feature/CAL-2`. Read-only commands only; no build, test or application start was run in this stage.

| Finding | Evidence |
|---|---|
| Stack as approved for CAL-3: Spring Boot 4.2.0 parent, Java 21, Maven, `spring-boot-starter-webmvc`, `spring-boot-starter-jdbc`, H2 (runtime), Cucumber 8.1.0, Playwright 1.66.0 for Java, `build-helper-maven-plugin` adds `tests/e2e/java` as a test source root; default surefire excludes `**/e2e/**`, profile `e2e` includes `**/e2e/**/*E2ETest.java` | `pom.xml` |
| Shared normaliser: `PhoneNumber.normalize` (strips `Character.isWhitespace` chars and ASCII `-`, then one leading `+91`; `null` -> `""`) and `isValidNormalized` (exactly 10 ASCII digits, any first digit) | `PhoneNumber.java` |
| `ContactRepository.findNameByNumber(String): Optional<String>` implemented as `SELECT name FROM contacts WHERE phone_number = :number` with a bound parameter; no production caller yet; interface has no update/delete | `ContactRepository.java`, `JdbcContactRepository.java` |
| `ContactController` maps only `POST /api/contacts` (`consumes = application/json`), reads fields as `Object` and treats non-strings as null; class comment states there is deliberately no lookup route (CAL-3 P-14) | `ContactController.java`, `SaveContactRequest.java` |
| `ContactService.save` is the only service method; result type `SaveResult` is a sealed interface of records | `ContactService.java`, `SaveResult.java` |
| `Messages` holds all user-facing strings: `CONTACT_SAVED`, `DUPLICATE_NUMBER`, `INVALID_NUMBER` ("Phone number: enter a valid 10-digit number"), `INVALID_NAME`, `VALIDATION_SUMMARY`, `BAD_REQUEST`, `UNSUPPORTED_MEDIA_TYPE`, `PAYLOAD_TOO_LARGE`, `SERVICE_BUSY`, `INTERNAL_ERROR`. No lookup strings exist | `Messages.java` |
| `SecurityHeadersFilter` (`@Order(HIGHEST_PRECEDENCE)`, sets the header before the chain runs) sets CSP `default-src 'self'; script-src 'self'; style-src 'self'; object-src 'none'; base-uri 'none'; frame-ancestors 'none'`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer`. No `form-action`, no `Cache-Control` | `SecurityHeadersFilter.java` |
| `BodySizeLimitFilter` (`@Order(HIGHEST_PRECEDENCE + 1)`): 16 KB cap; rejects by declared Content-Length, and reads chunked bodies for methods in `Set.of("POST","PUT","PATCH")`. The check is by HTTP method, not by path, so any new POST route is covered automatically. GET requests are not body-checked | `BodySizeLimitFilter.java` |
| `GlobalExceptionHandler` maps malformed JSON -> 400 `BAD_REQUEST`, unsupported media type -> 415, DB busy -> 503, anything else -> 500, all with fixed bodies; logs only exception class names, never request data | `GlobalExceptionHandler.java` |
| UI: `index.html` has one form `#contact-form` with `novalidate` and **no `method` attribute**, inputs with `name` attributes, `data-testid` hooks `phone-input`, `name-input`, `save-button`, `number-error`, `name-error`, and three result regions `status-message` (role=status), `duplicate-message` (role=alert), `error-message` (role=alert). Title "Caller Identifier - Add a contact"; `<h2>Add a contact</h2>`. One script `app.js` (IIFE, `fetch` POST, `textContent` only), one stylesheet. No inline script or style | `index.html`, `app.js`, `styles.css` |
| Config: `server.address=127.0.0.1`, `server.port=6062` (**uncommitted change**; committed value was 8080, per `git diff`), in-memory H2 `jdbc:h2:mem:callers;DB_CLOSE_DELAY=-1`, `spring.mvc.log-request-details=false`, stack traces/messages never included | `application.properties`, `git diff` |
| Tests: 10 unit/integration test classes under `src/test/java`; CAL-3 reported 95 tests passing and 14 e2e scenarios passing (**CAL-3's recorded results; not re-run on this branch in this stage - Not Verified here**). The only assertion on the security headers is `ContactApiIntegrationTest.securityHeadersArePresentOnStaticAndApiResponses` (line ~263: `assertThat(firstValue("Content-Security-Policy")).contains(<exact CSP string>)`, an exact-equality check on the header value) | `ContactApiIntegrationTest.java`, CAL-3 `verification-report.md` |
| `ContactApiIntegrationTest.noLookupRouteExists` asserts `GET /api/contacts` is 404/405 and `GET /api/contacts/9876543210` is 404 | `ContactApiIntegrationTest.java` |
| `ApiTestSupport` is package-private and hard-codes the path `/api/contacts` for `post(...)`; `get(port, path)` takes a path | `ApiTestSupport.java` |
| e2e: `RunCucumberE2ETest` selects only `tests/features/CAL-3` and writes reports to `target/cucumber-reports/cucumber.{html,json}`; steps use `getByTestId`; `Hooks` fails any scenario that logs a browser console error other than "Failed to load resource" (so a CSP violation fails a scenario); `E2eSpringConfiguration` starts the app on a random port with `@SpringBootTest(RANDOM_PORT)` so e2e and integration tests do not use 6062 or 8080. The SQL DB is shared across scenarios (CAL-3 CR-006); CAL-3 features use numbers 0123456701, 5123456702, 9876543211, 9876543221/22, 9876543231, 9876543241, 9876543251/52 | `tests/e2e/java/**`, `tests/features/CAL-3/*.feature` |
| Scripts: `scripts/build.ps1` (`mvn -B clean package`, copy JAR to `dist/`, write `BUILD-INFO.json`), `scripts/run-local.ps1`, `scripts/test-e2e.ps1` (`mvn -B -P e2e clean test`) | `scripts/*.ps1` |
| Hard-coded 8080 (the only occurrences; grep over the repository excluding `.claude/AgentOutput`, `.git`, `target`): `README.md:53`, `README.md:67`, `scripts/run-local.ps1:5`, `scripts/run-local.ps1:22` (the "shown port" fallback). No test or feature file hard-codes a port | grep |
| Tools: JDK 21 and Maven 3.9 present at CAL-3 time (re-check not repeated here); `gh` CLI not installed; GitHub MCP used instead | `workflow-session.json`, CAL-3 architecture |
| Not Found: CI configuration, a request/access-log configuration beyond the properties above, any existing Confluence page for CAL-2 | repository listing |

Conclusion: the seams CAL-3 left (`PhoneNumber`, `findNameByNumber`, `Messages`, the filters, the `textContent` UI pattern, the `data-testid` convention, the DR-1 multi-region result pattern) are all present and suitable. CAL-2 is additive except for the hardening edits (section 14).

---

## 4. Proposed Architecture

### 4.1 Style
Unchanged from CAL-3: one Spring Boot process serving a static HTML/JS UI and a JSON API over in-memory H2. CAL-2 adds one read-only API route, one service, one DTO set, one UI section and one script. No new dependency, no new table, no new infrastructure (P-1..P-5; no change to `pom.xml`, `schema.sql`, `application.properties` expected - ASM-1).

### 4.2 Component diagram

```mermaid
flowchart LR
  User([User]) -->|"HTTP GET /"| UI

  subgraph Browser
    UI["C1 Save form UI (existing)<br/>index.html + app.js"]
    UI2["C12 Search section UI (new)<br/>index.html section + search.js"]
  end

  subgraph "Spring Boot application (single executable JAR)"
    Static["C2 Static resources + SecurityHeadersFilter (CHANGED) + BodySizeLimitFilter (unchanged)"]
    Ctl["C3 ContactController (unchanged)<br/>POST /api/contacts"]
    LCtl["C13 LookupController (new)<br/>POST /api/contacts/lookup"]
    Svc["C4 ContactService (unchanged)"]
    LSvc["C14 LookupService (new)"]
    Dom["C5 Domain: PhoneNumber, ContactName (unchanged)<br/>Messages (+2 constants)"]
    Repo["C6 ContactRepository / JdbcContactRepository (unchanged)<br/>insert, findNameByNumber"]
    Ds["C7 DataSource + schema.sql (unchanged)"]
    Err["C8 GlobalExceptionHandler (unchanged)"]
  end

  DB[("H2 in-memory DB<br/>contacts, UNIQUE phone_number")]

  UI -.->|"static assets"| Static
  UI2 -.->|"static assets"| Static
  UI -->|"fetch POST JSON"| Ctl
  UI2 -->|"fetch POST JSON (number in body, never in URL)"| LCtl
  Ctl --> Svc
  LCtl --> LSvc
  Svc --> Dom
  LSvc --> Dom
  Svc --> Repo
  LSvc --> Repo
  Repo --> Ds
  Ds --> DB
  Ctl --> Err
  LCtl --> Err
```

### 4.3 Data-flow diagram (lookup)

```mermaid
sequenceDiagram
  actor U as User
  participant UI as C12 Search UI (search.js)
  participant F as C2 Filters
  participant C as C13 LookupController
  participant S as C14 LookupService
  participant D as C5 PhoneNumber
  participant R as C6 Repository
  participant DB as H2 (in-memory)

  U->>UI: type number, click Search (or press Enter)
  UI->>F: POST /api/contacts/lookup {"number": raw text}
  F->>F: SecurityHeadersFilter sets CSP + no-store; BodySizeLimitFilter checks 16 KB
  F->>C: request
  C->>S: lookup(number or null)
  S->>D: normalize(number), isValidNormalized
  alt invalid (empty, letters, wrong length, null, non-string)
    S-->>C: Invalid  (NO call to the repository)
    C-->>UI: 400 {code VALIDATION_ERROR, message "Please enter a valid phone number"}
    UI-->>U: invalid message under the input; no result shown
  else valid
    S->>R: findNameByNumber(normalised)
    R->>DB: SELECT name WHERE phone_number = ? (bound parameter, read-only)
    alt row exists
      DB-->>R: name
      R-->>S: Optional(name)
      S-->>C: Found(name)
      C-->>UI: 200 {found true, name}
      UI-->>U: the saved name (textContent)
    else no row
      DB-->>R: empty
      S-->>C: NotFound
      C-->>UI: 200 {found false, message "No name found for this number"}
      UI-->>U: "No name found for this number"
    end
  end
```

---

## 5. Component Responsibilities

| ID | Component | Status | Responsibility | Depends on |
|---|---|---|---|---|
| C1 | Save form UI: `index.html` form + `app.js` | **Existing, markup edited** (form `method` attribute; page restructured around it), `app.js` unchanged | As in CAL-3 | C3 |
| C2 | `SecurityHeadersFilter`, `BodySizeLimitFilter` | `SecurityHeadersFilter` **edited** (CSP + `Cache-Control`); `BodySizeLimitFilter` unchanged | Headers on every response; 16 KB cap on every POST | - |
| C3 | `ContactController` (`POST /api/contacts`) | Unchanged (optional comment-only edit, OQ-9) | Save | C4 |
| C4 | `ContactService`, `SaveResult` | Unchanged | Save orchestration | C5, C6 |
| C5 | `PhoneNumber`, `ContactName` unchanged; `Messages` **additive edit** (2 constants) | Shared domain | Normalise/validate; user-facing strings | - |
| C6 | `ContactRepository`, `JdbcContactRepository` | Unchanged (`findNameByNumber` gets its first production caller) | Only SQL | C7 |
| C7 | DataSource + `schema.sql` | Unchanged | In-memory H2 | - |
| C8 | `GlobalExceptionHandler` | Unchanged; its mappings (400/413/415/503/500) apply to the new route automatically | Safe error bodies, no PII in logs | - |
| C12 | **New** Search section: `<section>` + `<form id="search-form">` in `index.html`, new `static/search.js`, additive CSS | New | Render the section; `fetch` POST the raw input; render the four possible regions with `textContent`; no validation logic (server is the single authority, as in CAL-3 design decision 4) | C13 |
| C13 | **New** `LookupController`: `POST /api/contacts/lookup`, DTOs `LookupRequest(Object number)` and `LookupResponse(boolean found, String name, String message)` (`NON_NULL`) | New | Parse, null/non-string -> invalid, call `LookupService`, map the sealed result with an exhaustive `switch` | C14, C8 |
| C14 | **New** `LookupService` + sealed `LookupResult` (`Found(name)`, `NotFound`, `Invalid`) in package `service` | New | normalise -> validate -> query only when valid; no SQL, no HTTP | C5, C6 |
| C10/C11 | Build scripts, tests | Tests: new files plus one edited assertion; scripts: see section 12 | See sections 11, 12 | - |

---

## 6. API Contract and the POST-vs-GET Decision

### 6.1 Evaluation: should lookup be GET or POST?

The number is personal data (NFR-004) and CR-003/NFR-006 require that a search submit never place it in the URL, browser history or access logs.

| Criterion | `GET /api/contacts/{number}` or `GET /api/contacts/lookup?number=...` | `POST /api/contacts/lookup` with JSON body |
|---|---|---|
| Number in URL, history, server/proxy access logs, `Referer`-style leakage | **Yes, by construction.** Contradicts NFR-006(a) and CR-003, unless the UI used POST anyway, in which case the GET route would be an unused extra attack surface | **No.** The number travels in the request body only |
| Fit with the approved posture | The CAL-3 `noLookupRouteExists` test expects `GET /api/contacts/{number}` to be 404; a path-variable GET route would make that existing test fail and force an edit of an approved test | The path `/api/contacts/lookup` accepts POST only. The existing test's two assertions (GET `/api/contacts` is 404/405; GET `/api/contacts/9876543210` is 404) still hold - to be confirmed by re-running it (Not Verified yet) |
| Size limit | GET has no body; length is bounded only by the container's header limit (Assumption: Tomcat default ~8 KB). `BodySizeLimitFilter` does not apply | POST is covered by the existing 16 KB filter with no change (Verified: it keys on method, not path) |
| CSRF / cross-site reads | A GET is a "simple" cross-origin request; the response is unreadable cross-origin without CORS headers (none are served), but the request itself is sent | `consumes = application/json` forces a CORS preflight, which fails (no CORS headers are served), as for CAL-3 save. Same posture as CAL-3 |
| Caching | Cacheable by default semantics unless `no-store` | Responses to POST are not cached by default; `no-store` is added anyway (P-11) |
| REST purity | Idiomatic for a safe read | A read performed with POST is a recognised trade-off when the query contains sensitive data; the route name `lookup` makes the intent explicit, and the handler is read-only (FR-008) |
| Idempotency / safety | Safe and idempotent | Also idempotent and side-effect free in implementation; only the verb does not advertise it |
| Browser behaviour on a non-JS submit | A `<form>` defaults to GET -> the number would go into the URL (this is exactly CR-003) | With `method="post"` a native submit would also not carry the number in the URL (P-9) |

**Decision (P-1, Proposed - needs approval): `POST /api/contacts/lookup`, JSON body `{"number": "<raw user text>"}`.** Reason: it is the only option that satisfies NFR-006(a) and keeps the number out of URLs and logs; its only cost is verb purity, which is outweighed by the privacy requirement. The GET alternative is rejected, not merely deferred.

### 6.2 Request and responses

`POST /api/contacts/lookup`
- Request: `Content-Type: application/json`; body `{ "number": string }`. The `number` is the raw text; the server normalises. The 16 KB limit applies (existing filter).
- No other query or path parameters. The lookup is read-only: it issues exactly one `SELECT` or none.

| Situation | Status | Response body | Notes |
|---|---|---|---|
| Valid number, row exists | **200** | `{ "found": true, "name": "Ravi Kumar" }` | The name as stored (trimmed, BR-005). The normalised number is deliberately not echoed (A-4: output is the name itself; also less personal data in the response) |
| Valid number, no row | **200** | `{ "found": false, "message": "No name found for this number" }` | Text from `Messages.LOOKUP_NOT_FOUND` (P-4) |
| Invalid number (empty, whitespace-only, letters, wrong length, `+91` alone, NBSP/en dash cases, `919876543210`) | **400** | `{ "code": "VALIDATION_ERROR", "message": "Please enter a valid phone number" }` | Text from `Messages.LOOKUP_INVALID_NUMBER`. **No repository call** (Q-4). Missing property, JSON `null`, non-string value, or empty body are all "invalid" here too (FR-004; requirement edge case) |
| Body not parseable JSON | 400 | `{ "code": "BAD_REQUEST", "message": "Request body must be valid JSON" }` | Existing `GlobalExceptionHandler` |
| Content-Type not JSON / missing | 415 | `{ "code": "UNSUPPORTED_MEDIA_TYPE", ... }` | Existing |
| Body over 16 KB | 413 | `{ "code": "PAYLOAD_TOO_LARGE", ... }` | Existing filter |
| DB unavailable / lock or query timeout | 503 | `{ "code": "SERVICE_BUSY", ... }` | Existing handler. Never reported as "not found" |
| Unexpected error | 500 | `{ "code": "INTERNAL_ERROR", ... }` | Existing handler |
| Any other method on `/api/contacts/lookup` | 405 (framework) | Spring default body | The route cannot be reached by GET, so a number can never be sent to it through a URL (to be pinned by a test) |

All `/api/**` responses carry `Cache-Control: no-store` (P-11) and the existing security headers.

### 6.3 How "valid but unknown" and "invalid" are distinguished (P-2, Proposed)
- **Different status class and different payload**: invalid is `400` with `code: VALIDATION_ERROR` and the "Please enter a valid phone number" message; unknown is `200` with `found: false` and the "No name found for this number" message. They can never be confused by a client, and the UI renders them in different regions (section 8.4).
- **Why 200 and not 404 for "unknown":** (a) in this API a 404 already means "no such route" (Spring's own 404 for unknown paths), so overloading it would make a mistyped URL indistinguishable from a legitimate "no contact"; (b) "no contact for this number" is a normal, successful answer to a lookup, not an error of the request; (c) browsers log a console error for every 4xx fetch ("Failed to load resource"), which would add noise to the Playwright console-error guard in `Hooks` for a non-error outcome; (d) both 200 variants have the same shape family, which does not make enumeration (RK-3) any harder or easier than 404 would. Alternative considered: 404 for unknown - rejected for (a)-(c); can be revisited at design review.
- The 400 body reuses CAL-3's `VALIDATION_ERROR` code and `ErrorResponse` record without an `errors` map, because the whole request has exactly one field and the UI needs only the message.

---

## 7. Technology Choices

No new technology, no new dependency, no version change (P-3, ASM-1). Everything reused from CAL-3: Spring Web MVC, `JdbcClient` via the existing repository, Jackson `ObjectMapper` (Boot 4 `tools.jackson`), static HTML/vanilla JS, JUnit 5, Spring Boot Test, Cucumber-JVM 8.1.0, Playwright for Java 1.66.0. Mockito (via `spring-boot-starter-test`) remains available for unit tests; new unit tests use hand-written stubs like `ContactServiceTest.StubRepository`.

Rationale for no template engine, no ORM, no JS framework: same as CAL-3 (one extra form, one extra read-only operation).

---

## 8. High-Level and Low-Level Design

### 8.1 Layout of changes (Stage 5 will create; nothing below exists yet)

```
src/main/java/com/calleridentifier/
  domain/Messages.java                        # EDIT (additive): LOOKUP_NOT_FOUND, LOOKUP_INVALID_NUMBER
  service/LookupService.java                  # NEW
  service/LookupResult.java                   # NEW sealed interface: Found | NotFound | Invalid
  web/LookupController.java                   # NEW  POST /api/contacts/lookup
  web/dto/LookupRequest.java                  # NEW  record(Object number)
  web/dto/LookupResponse.java                 # NEW  record(boolean found, String name, String message), NON_NULL
  web/filter/SecurityHeadersFilter.java       # EDIT (hardening): CSP form-action, Cache-Control: no-store for /api/**
src/main/resources/static/
  index.html                                  # EDIT: form method, Search section, script tag, headings/title
  search.js                                   # NEW
  styles.css                                  # EDIT (additive): section spacing, nothing existing changed
src/test/java/com/calleridentifier/
  service/LookupServiceTest.java              # NEW
  domain/LookupMessagesTest.java              # NEW
  web/LookupApiIntegrationTest.java           # NEW
  web/PageMarkupIntegrationTest.java          # NEW (static page markup and hardening headers)
  web/ContactApiIntegrationTest.java          # EDIT (one test: the header assertion)
tests/features/CAL-2/*.feature                # NEW
tests/e2e/java/com/calleridentifier/e2e/
  SearchSteps.java                            # NEW
  RunCucumberCal2E2ETest.java                 # NEW (own runner, own report file names)
README.md                                     # EDIT (section 12.3)
```
Names are proposals; Stage 4 may adjust. No change to `pom.xml`, `schema.sql`, `application.properties`, `PhoneNumber`, `ContactName`, `ContactRepository`, `JdbcContactRepository`, `ContactService`, `SaveResult`, `BodySizeLimitFilter`, `GlobalExceptionHandler`, `app.js`.

### 8.2 Domain and service (P-3, P-4, P-5)

`Messages` (additive, two new constants; existing constants and `MessagesTest` unchanged - User-directed Q-2):
- `LOOKUP_NOT_FOUND = "No name found for this number"`
- `LOOKUP_INVALID_NUMBER = "Please enter a valid phone number"`

`LookupService.lookup(String number)`:
```
n = PhoneNumber.normalize(number)                     // null -> ""
if (!PhoneNumber.isValidNormalized(n)) return Invalid // repository is NOT called (Q-4)
return repository.findNameByNumber(n)
        .map(Found::new).orElse(NotFound)             // the only query, read-only
```
- Reuses `PhoneNumber` and `findNameByNumber` exactly as they are, so save and lookup cannot diverge (FR-006, CAL-3 R-3). Normalisation order stays: separators, then `+91` once, then the digit test (BR-003). Unicode edge cases are inherited unchanged (User-directed Q-7): NBSP and en/em dash are not stripped, non-ASCII digits are invalid, `919876543210` is invalid.
- **Alternative considered:** add `lookup(...)` to `ContactService` (cohesion; one service). Rejected for now because a new class leaves `ContactService`, `ContactServiceTest` and `ContactController` byte-for-byte unchanged, which keeps the blast radius on approved code smaller (User-directed Q-8 emphasis). Design review may prefer the cohesive option; the cost would be one additive edit.
- No logging of the number or name anywhere in the new classes (NFR-004).

`LookupController` (`@RestController`, `@PostMapping("/api/contacts/lookup", consumes = application/json)`):
- `@RequestBody(required = false) LookupRequest request`; `number = request != null && request.number() instanceof String s ? s : null` (same tolerance pattern as CAL-3, so a JSON number/array/object/null becomes invalid, never coerced, never 500).
- Maps `Found` -> 200 `LookupResponse(true, name, null)`; `NotFound` -> 200 `LookupResponse(false, null, Messages.LOOKUP_NOT_FOUND)`; `Invalid` -> 400 `ErrorResponse.of("VALIDATION_ERROR", Messages.LOOKUP_INVALID_NUMBER)`.
- Response `Content-Type: application/json`.

### 8.3 Shared infrastructure hardening (P-9, P-10, P-11) - applies to Save and Search alike (User-directed Q-8)

| Item | Change | Where |
|---|---|---|
| (a) Form `method` (CR-003, NFR-006a) | Both `<form>` elements get `method="post"`. The search input additionally has **no `name` attribute**, so even a native submit would serialise nothing. All real submissions are JS `fetch` POSTs with the number in the JSON body | `index.html` |
| (b) CSP `form-action` (CR-004, NFR-006b) | Append `form-action 'none'` to the policy. The existing prefix is kept byte-for-byte. Rationale: neither form ever needs a native browser submission (both are intercepted with `preventDefault` and use `fetch`), so `'none'` blocks a native submit entirely, which is stronger than the `'self'` suggested in CR-004. Alternative: `'self'` (CR-004's wording; would let a failed-JS native POST reach `/` and fail with 405). Either satisfies NFR-006(b) - OQ-3 | `SecurityHeadersFilter` |
| (c) `Cache-Control: no-store` (CR-004, NFR-006c) | Set for responses whose request URI starts with `/api/`, in the same filter, before the chain runs (so 413/415/400/404 under `/api/` carry it too, as those responses are produced after this filter). Static assets are not changed | `SecurityHeadersFilter` |
| Order and cost | Same filter, same order; one string constant and one `if`. No second filter, no per-controller logic, so the new lookup route and the existing save route cannot diverge | - |

Proposed resulting CSP: `default-src 'self'; script-src 'self'; style-src 'self'; object-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'none'`.

Because the CAL-3 header assertion compares the whole CSP header value for equality (Verified in code; AssertJ `Optional.contains` semantics assumed, not executed), changing the policy requires editing that one CAL-3 test assertion (section 14). **Alternative considered and rejected:** emit a second `Content-Security-Policy: form-action 'none'` header (multiple CSP headers are all enforced) so that the existing `firstValue(...)` assertion would still pass unchanged. Rejected because two CSP headers are an unusual, confusing configuration for maintainers and hide the change from the test; one visible assertion edit is the cleaner trade. OQ-3 lets the human choose.

### 8.4 UI design (C12)

Page structure (Proposed, P-6): one page, one card, `h1` "Caller Identifier", two `<section>` blocks, each with its own `h2`, its own `<form>` and its own result regions directly beneath the form. The CAL-3 Save section keeps every existing element, `id` and `data-testid` unchanged.

Position of the Search section relative to Save is OQ-1; this draft places it **below** the Save form (CAL-3 DOM and tab order unchanged, wireframes W1-W5 stay valid for that section).

Search section markup (Proposed):
- `<section aria-labelledby="search-heading">`, `<h2 id="search-heading">Look up a caller</h2>`
- `<form id="search-form" method="post" novalidate>` (Enter in the input submits the form; the Save form is a separate form, so Enter in one never triggers the other)
- `<label for="search-phone">Phone number to look up</label>` (distinct accessible name from the Save form's "Phone number")
- `<input id="search-phone" type="text" inputmode="tel" autocomplete="off" placeholder="e.g. 98765 43210 or +91 9876543210" data-testid="search-input">` - **no `name` attribute**
- `<button id="search" type="submit" data-testid="search-button">Search</button>`
- Result regions (all `hidden` until used; only one visible at a time; all cleared at each submit - the DR-1 pattern extended):

| Region | `id` / `data-testid` | Role | Visible text | Style class |
|---|---|---|---|---|
| Found | `search-result` | `status` | exactly the saved name, nothing else (A-4; OQ-2 asks whether a label is wanted) | `message message-success` |
| Not found | `search-not-found` | `status` | "No name found for this number" (server text) | `message message-warning` |
| Invalid | `search-invalid` (sits under the input, linked by `aria-describedby`; input gets `aria-invalid="true"`) | `alert` | "Please enter a valid phone number" (server text) | `field-error` |
| Failure | `search-error` | `alert` | "Something went wrong. Please try again." (client constant, same text as Save's generic error) | `message message-error` |

All ids and test ids carry a `search-` prefix and none of them reuse a Save id (`status-message`, `duplicate-message`, `error-message`, `number-error`, `name-error`, `phone-input`, `name-input`, `save-button`), so a test can assert exactly which feature produced which message.

`search.js` behaviour (Proposed; new file, so `app.js` is not edited - the small show/hide helpers are duplicated (~10 lines) as the price of not touching approved code; a shared module is a larger edit to approved code and is not proposed):
1. On `submit`: `preventDefault`, hide all four search regions, clear `aria-invalid`, disable the button (prevents double submit and out-of-order responses).
2. `fetch('/api/contacts/lookup', {method: 'POST', headers: {'Content-Type': 'application/json'}, body: JSON.stringify({number: input.value})})` - the raw text, no client-side validation (the server is the single authority; the request does reach the server for invalid input and is rejected before any query, which is the Q-4 reading of "no search runs").
3. Response handling: `200` with `found === true` -> `search-result.textContent = data.name`; `200` with `found === false` -> `search-not-found.textContent = data.message`; `400` with `data.code === 'VALIDATION_ERROR'` -> `search-invalid.textContent = data.message`, set `aria-invalid`/`aria-describedby`, focus the input; anything else (other status, non-JSON, network error) -> `search-error`.
4. The typed value is kept in every outcome (the user can correct it); focus stays on the input on invalid.
5. Re-enable the button at the end.
6. **Stale-result guard (P-8):** `search.js` also adds one capturing `submit` listener on `#contact-form` that hides the search regions, so a "No name found" shown before a Save of that very number is not left on screen after "Contact saved". Saving does not alter `app.js`. Search submits do not touch Save's regions.
7. Server text goes into `textContent` only; no `innerHTML`, no inline script or style (CSP-compatible, NFR-004). A stored name such as `<img src=x onerror=alert(1)>` is shown as text.

Edge cosmetics: because a found region displays the bare name, a saved name that equals one of the message texts would look the same as that message; the success versus warning styling and the distinct test ids still separate them (accepted, ASM-6).

### 8.5 Wireframes (ASCII)

**S1 - Page with Search section (initial state)** (Save section shown as in CAL-3 W1, unchanged)
```
+--------------------------------------------------+
|  Caller Identifier                               |
|                                                  |
|  Add a contact                                   |
|  Phone number                                    |
|  [ e.g. 98765 43210 or +91 9876543210         ]  |
|  Name                                            |
|  [                                            ]  |
|  [ Save ]                                        |
|  (save status area - empty)                      |
|  ------------------------------------------------|
|  Look up a caller                                |
|  Phone number to look up                         |
|  [ e.g. 98765 43210 or +91 9876543210         ]  |
|  [ Search ]                                      |
|  (search result area - empty)                    |
+--------------------------------------------------+
```

**S2 - Found** (AC-1: 9876543210 saved as "Ravi Kumar"; searched as `+91 98765-43210` per AC-4)
```
|  Look up a caller                                |
|  Phone number to look up                         |
|  [ +91 98765-43210                            ]  |
|  [ Search ]                                      |
|                                                  |
|  (OK) Ravi Kumar          <- region: search-result, role=status, success colour
```

**S3 - Not found** (AC-2)
```
|  Look up a caller                                |
|  Phone number to look up                         |
|  [ 9876543299                                 ]  |
|  [ Search ]                                      |
|                                                  |
|  (i)  No name found for this number              |
|       <- region: search-not-found, role=status, warning colour
```

**S4 - Invalid number** (AC-3; empty, letters or wrong length)
```
|  Look up a caller                                |
|  Phone number to look up                         |
|  [ 98765abc10                                 ]  |  <- aria-invalid, focus here
|  ! Please enter a valid phone number             |  <- search-invalid, role=alert
|  [ Search ]                                      |
|  (no result region shown; no database lookup)    |
```

**S5 - Failure** (network error, 5xx, 413, 415, non-JSON)
```
|  [ 9876543210                                 ]  |
|  [ Search ]                                      |
|  (!)  Something went wrong. Please try again.    |
|       <- region: search-error, role=alert
```
The glyphs in parentheses are annotation only (colour is not the sole signal because every state also carries distinct text). Whether to add visible icons or a "Saved name:" label is a human choice (OQ-2).

### 8.6 Accessibility (NFR-005)
- Every input has a `<label for>`; the Search input's label text differs from the Save input's. Each form is its own landmark-free group under an `h2`, so the heading outline is `h1` > `h2` (Add a contact) and `h2` (Look up a caller).
- Found and not-found results use `role="status"` (polite); invalid and failure use `role="alert"` (assertive). Invalid also sets `aria-invalid` and `aria-describedby` and moves focus to the input, as the Save form does.
- Keyboard: Enter submits the Search form; tab order follows document order; existing `:focus-visible` outlines apply to the new input and button (the CSS selectors are element-level - Verified).
- Colour contrast of the reused palette was not measured here (Not Verified); no new colours are introduced.
- Known limitation carried from CAL-3's pattern: regions are toggled with `hidden`, and screen-reader announcement of a region that becomes visible and populated at once varies by reader (Not Verified).

---

## 9. Security and Error Handling

| Concern | Design |
|---|---|
| Untrusted input | Server normalises and validates every lookup request; the client does no validation. Missing/non-string `number` is invalid, never 500 |
| SQL injection | Reuses the existing bound-parameter query; no string-built SQL |
| XSS | `textContent` only; names are returned as JSON strings; CSP unchanged except for `form-action`; no inline script/style (the new code is an external `search.js`, allowed by `script-src 'self'`) |
| **Personal data in URLs, history, logs (CR-003, NFR-006a)** | Route is POST-only with the number in the body (P-1); both forms `method="post"`; the search input has no `name`; CSP `form-action 'none'` blocks a native submit. `GlobalExceptionHandler` already logs only class names. The new classes log nothing. Spring request-detail logging is off (`spring.mvc.log-request-details=false`, Verified). A Tomcat access log is not enabled by any property in the repository (Assumption ASM-4: Boot's default is off; and even if it were on, no number is in the URL) |
| **Caching (CR-004, NFR-006c)** | `Cache-Control: no-store` on all `/api/**` responses, in the shared filter, so the 200 lookup, the 201/409 save and the error bodies are all covered by one rule |
| **Enumeration (CR-005)** | Unchanged in nature, higher in impact: the feature must tell found from not-found, so a local client can probe the 10^10 number space. Mitigations that are in place or proposed: exact-match only (no list, prefix, partial or name search route), loopback-only bind (Verified in `application.properties`), 16 KB cap, no authentication/rate limit by User-approved A-6 (see OQ-4). No attempt is made to hide the difference between found and not found because the requirements demand it |
| **New confidentiality exposure (RK-2)** | CAL-3's lack of Host-header validation (CR-005) allowed a DNS-rebinding page to *write* contacts. With a lookup route the same page could also *read* names for numbers it guesses. Loopback binding does not prevent this (the browser is local). Proposed optional mitigation: a small Host-header allow-list filter (P-17, OQ-4). Not included in the base scope because it adds a new component outside the stated stories; the human decides |
| CSRF | A cross-site page cannot send `application/json` without a preflight, which fails because no CORS headers are served. Same posture as CAL-3 save (Verified for headers; the preflight outcome is standard browser behaviour, not executed here) |
| Error disclosure | Fixed bodies from the existing handler; no stack traces, SQL or database messages; DB busy -> 503 never "not found" |
| Resource abuse | 16 KB body cap applies to the new POST; single indexed `SELECT` per valid request (the UNIQUE index on `phone_number`, Verified in CAL-3 schema) |
| Read-only guarantee (FR-008) | `LookupService` depends only on `findNameByNumber`; the repository interface has no update/delete, so a lookup cannot mutate data |
| Secrets | None used, stored or logged. Nothing in this document contains a secret |
| Failure scenarios | JVM restart -> all data lost; a lookup then returns "No name found for this number", which therefore **can mean "never saved" or "lost on restart"** (User-directed Q-3, RK-1); port already in use -> startup failure (see 12.2); DB lock timeout -> 503; browser offline -> `search-error` |

---

## 10. Non-Functional Decisions

- **Persistence (NFR-002, User-directed Q-3):** CAL-3 decision P-8 stands: in-memory H2, data lost on every restart, crash or redeploy; no backup. The datasource URL stays configurable (no code change needed if persistence is ever wanted). For CAL-2 this is a user-visible consequence: the lookup can only find contacts saved since the process started. The limitation is restated in the README (section 12.3) and in the Confluence copy; a small on-page footnote is proposed as P-18 (OQ-5).
- **Performance / scale (NFR-001, Not Found):** one indexed equality lookup per valid request; bounded by JVM heap; not a production-scale design. Not Applicable beyond that.
- **Concurrency:** a search racing a save returns either "not found" (before commit) or the name (after commit); both are acceptable (requirements edge case). The lookup holds no lock beyond a single auto-committed `SELECT`. No dedicated concurrency test is proposed for lookup because the guarantee comes from the database (explicit, not tested).
- **Maintainability:** one `Messages` class, one SQL class, shared `PhoneNumber`, constructor injection; new code in new files.
- **Observability:** unchanged; no request-body logging.
- **Availability / HA:** Not Applicable (single local process).

---

## 11. Testing Approach (Stage 5-7 outline)

New tests live in new files wherever possible. The only edit to an existing test is the one header assertion (section 14).

| Level | Tooling / location | Content |
|---|---|---|
| Unit | `LookupServiceTest` (JUnit 5, hand-written stub repository recording calls) | found (stored `9876543210`, searched `+91 98765-43210`, `98765 43210`, `98765-43210`, `+919876543210`, `  9876543210  `); not found; **invalid inputs never call the repository** (empty, whitespace-only, letters, 9 and 11 digits, `919876543210`, `+91`, `+91+919876543210`, `null`, NBSP-containing, en-dash, Arabic-Indic digits) - the evidence for AC-3 "no search runs" (Q-4); `+91 9198765432` strips the prefix once and finds `9198765432`; a number starting 0-5 is searchable; lookup leaves the stub rows unchanged (FR-008); trimmed stored name returned (BR-005) |
| Unit | `LookupMessagesTest` | the two new strings are verbatim; `MessagesTest` is not edited |
| API integration | `LookupApiIntegrationTest` (`@SpringBootTest` RANDOM_PORT, real HTTP, `DELETE FROM contacts` in `@BeforeEach` per CAL-3 CR-006 practice) | 200 found with exact body; 200 not found with exact body; AC-4 variants against one saved row; invalid table -> 400 `VALIDATION_ERROR` with the exact message and no `errors`/`name` property; missing/null/non-string/array/object `number`, `{}`, `null`, empty body -> 400; unparseable JSON -> 400 `BAD_REQUEST`; wrong or missing Content-Type -> 415; body over 16 KB (Content-Length and chunked) -> 413; **GET `/api/contacts/lookup` and `GET /api/contacts/lookup?number=9876543210` never return a name** (405/404) - evidence for P-1; row count and stored name unchanged after lookups (FR-008); a stored HTML-looking name comes back verbatim as a JSON string; unknown extra JSON properties do not cause a 500 (ASM-3); `Cache-Control: no-store`, CSP including `form-action`, `nosniff`, `no-referrer` present on 200, 400, 413, 415 responses; log capture (`OutputCaptureExtension`) shows neither the searched number nor the name (ASM-5) |
| Page/markup integration | `PageMarkupIntegrationTest` | `GET /` contains `data-testid="search-input"` and `data-testid="search-button"`; both `<form>` elements declare `method="post"`; the search input has no `name` attribute; CAL-3 hooks (`save-button`, `phone-input`, `name-input`) still present; `search.js` and `app.js` referenced; no inline `<script>` bodies |
| Gherkin (Stage 7) | `tests/features/CAL-2/*.feature`, tagged by AC/FR/NFR/CR | files proposed: `ac1-lookup-found`, `ac2-lookup-not-found`, `ac3-lookup-invalid` (outline: empty, letters, wrong length), `ac4-lookup-normalisation` (outline: plain, spaces, dashes, `+91`, `+91 98765-43210`), `save-then-search` (see below), `nfr006-privacy` (see below), `regions` (found result is not shown in a Save region; saving the number after a "not found" search clears the stale search result) |
| **Save-then-search (User-directed Q-5)** | `save-then-search.feature` | Through the real Save form save `+91 98765-43210` as a name, see "Contact saved" in the Save region; then through the Search section search `9876543210` and see that name in `search-result` only, with the Save regions unchanged. Tagged `@CAL-3 @AC-CAL3-1 @FR-003 @CR-001 @FR-007`. It re-verifies CAL-3 AC1 end to end and gives the human the evidence to decide whether to close CR-001 (closing is a human decision). The existing CAL-3 feature files are not touched |
| **Privacy scenario (NFR-006)** | `nfr006-privacy.feature` + `SearchSteps` | After a search, `page.url()` has no query string and does not contain the number; the observed request is `POST /api/contacts/lookup` with no query string; the response header `Cache-Control` is `no-store`; the same is asserted for a Save |
| E2E tooling | New `SearchSteps.java` (steps prefixed to avoid clashes with `ContactSteps`; reuse `a contact {string} named {string} was saved through the form`), new runner `RunCucumberCal2E2ETest` selecting `tests/features/CAL-2` with its own report names (for example `cucumber-cal2.html/json`), picked up by the existing `e2e` profile pattern `**/e2e/**/*E2ETest.java` | Alternative: edit `RunCucumberE2ETest` to select both directories (an edit of an approved test file, and the two reports would share one file name). The new-runner option avoids both (P-12, OQ-7). Each CAL-2 scenario uses its own numbers from a range disjoint from CAL-3's, for example 9876500001-9876500099, because the e2e DB is shared across scenarios |
| Data-loss behaviour | Not tested (non-persistence is the accepted behaviour, as in CAL-3) | README/Confluence statement only |
| **Regression of approved CAL-3 code (P-13)** | Full `mvn -B clean verify` (CAL-3's recorded baseline: 95 tests; Not Verified on this branch) and full `scripts\test-e2e.ps1` (baseline: 14 scenarios; Not Verified on this branch) | Run **before** any code change in Stage 5 to establish the pre-change result on this branch with port 6062 in the working tree, and **after** all changes, with both results reported separately (passed / failed / not run). Any CAL-3 test failing after the hardening is a regression to be fixed before Stage 6 |

Stage 7 evidence (reports under `target/cucumber-reports/`, test counts, screenshots on failure) is stored with the verification report; linking it from Jira/Confluence needs separate approval (and Jira writes are on hold, User-directed Q-6).

---

## 12. Build, Deploy, Port and README Impact

### 12.1 Build and deploy
- `pom.xml`, `scripts/build.ps1`: no change expected (ASM-1). `mvn -B clean package` still runs unit/integration tests; the JAR gains `search.js` and the new classes only.
- Deployable artefact: unchanged (`dist\caller-identifier-0.1.0.jar` + `BUILD-INFO.json`). CAL-3's CR-009 (BUILD-INFO records HEAD even for a dirty tree) is carried, not in CAL-2 scope; note that the working tree currently contains the uncommitted port change, which would be packaged into any JAR built before it is committed or reverted.
- Local deployment (Stage 8): `scripts\run-local.ps1`, then a smoke check against the actual configured port (see 12.2): `GET /` returns 200; `POST /api/contacts` then `POST /api/contacts/lookup` round trip returns the saved name. Stage 8 must report what actually ran. No Docker, no cloud, no CI (Not Found).

### 12.2 Port 6062 - what assumes 8080 and needs review (no file edited by this stage)
`src/main/resources/application.properties` has an uncommitted, intentional `server.port=6062` (User-directed; this stage does not edit it). Treat 6062 as the configured port for this run (User-directed).

| Location | What it says | Needs review |
|---|---|---|
| `README.md:53` | `scripts\run-local.ps1            # http://127.0.0.1:8080/` | Yes: stale if 6062 is the intended default |
| `README.md:67` | Configuration table: Port default `8080` | Yes |
| `scripts/run-local.ps1:5` | Doc comment "Default address is 127.0.0.1:8080" | Yes |
| `scripts/run-local.ps1:22` | `$shownPort = ... else { '8080' }` - prints a start-up URL with 8080 even though the properties file says 6062 (the script only exports `SERVER_PORT` when `-Port` is given), so the printed URL would be wrong | Yes: misleading output |
| `.claude/AgentOutput/CAL-3/*.md` | Historical documents mention 8080 | No (historical, not edited) |
| Tests / features / e2e / `pom.xml` / `build.ps1` / `test-e2e.ps1` | No port is hard-coded; integration and e2e tests use random ports | No (Verified by grep) |
| Stage 8 smoke test and CAL-2 documents | Must use 6062 (or the actual configured port) | Yes, at Stage 8 |

Whether the README/script defaults are changed in CAL-2, and whether the `application.properties` change is committed in this branch (it is currently an uncommitted working-tree change outside any agent's authority), is OQ-8. Until it is committed, a clean checkout of the branch would default to 8080.

### 12.3 README impact (Stage 5; line numbers refer to the current file)
- Lines 3-5: intro says the repository "currently implements CAL-3"; extend to CAL-2.
- Line 9: "There is no lookup route or screen yet (that is CAL-2)" -> describe the Search section and `POST /api/contacts/lookup`.
- Lines 11-12: keep the in-memory warning; add that "No name found for this number" can mean the contact was lost on restart (User-directed Q-3).
- Lines 26-38: test table and feature directories mention CAL-3 only; add `tests/features/CAL-2/` and the new runner/report names.
- Lines 53, 67: ports (12.2).
- Line 57: usage text covers Save only; add Search.
- Lines 73-82: add lookup behaviour (normalisation shared, three outcomes, trimmed stored name).
- Lines 84-96: add the lookup API table (200 found, 200 not found, 400, 413, 415, 503, 500) and a note that `/api/**` responses are `no-store`.
- Lines 98-109: reword "a CAL-2 lookup after a restart finds nothing" as a current limitation; add the NBSP/en-dash Search consequence; add enumeration/Host-header note per the outcome of OQ-4.
- Lines 111-114 ("For CAL-2"): obsolete; replace.
- Lines 116-128: project layout add `search.js`, `tests/features/CAL-2/`, `.claude/AgentOutput/CAL-2/`.
- Lines 130-134: documentation paragraph (CAL-2 Markdown and Confluence status, only what is actually done).

---

## 13. Documentation and Confluence Plan (P-16)
- The Markdown copy of this document and of the later design artefacts stays in `.claude/AgentOutput/CAL-2/` (committed with the branch, no secrets).
- Confluence: publication of architecture, HLD/LLD and wireframes to the space "Software Development" is proposed **only after explicit human approval of a specific write**. This stage performs **no Confluence action** (none was read or written). Proposed content: this architecture (sections 1-10), the wireframes S1-S5, the traceability table, and the hardening blast-radius table; page titles to be agreed with the human; no Jira links are added because Jira changes are on hold (User-directed Q-6). Timing (after Stage 3 approval, or at Stage 8 as CAL-3 did) is OQ-10.
- README stays in the repository (section 12.3).

---

## 14. Impact on Approved CAL-3 Code (blast radius)

User-directed (Q-8): apply CR-003/CR-004 in shared infrastructure for Save and Search. Editing approved CAL-3 files is therefore planned, and this table lists every approved CAL-3 file that changes, so the human can approve, narrow or reject it. "Behaviour change" is what a Save user or CAL-3 test could observe.

### 14.1 Approved CAL-3 production files that change

| File | Change | Why | Behaviour change for Save / existing features |
|---|---|---|---|
| `src/main/java/com/calleridentifier/web/filter/SecurityHeadersFilter.java` | Add `form-action 'none'` to the CSP constant (P-10); set `Cache-Control: no-store` when the request URI starts with `/api/` (P-11) | NFR-006(b), (c); one shared place so Save and Search stay consistent | Every response now has the longer CSP; every `/api/**` response (including Save 201/409/400 and error bodies) gains `Cache-Control: no-store`. No functional change to Save |
| `src/main/resources/static/index.html` | `method="post"` on the existing `#contact-form` (P-9, CR-003); title and heading structure adjusted to host two sections; new Search section; new `<script src="search.js">` | NFR-006(a), UI placement (Q-1) | The Save form's ids, `data-testid`s, labels, `novalidate`, `app.js` are unchanged; page title text changes from "Caller Identifier - Add a contact" (to "Caller Identifier"; no test asserts the title - Verified by grep). If JS fails, a native submit is now POST (and CSP-blocked) instead of GET with the number in the URL |
| `src/main/java/com/calleridentifier/domain/Messages.java` | Add two constants (P-4) | Shared "one Messages class" convention; Q-2 keeps `INVALID_NUMBER` untouched | None (additive) |
| `src/main/resources/static/styles.css` | Additive rules for section spacing (nothing existing changed) | Visual separation of two sections | None to existing elements (Proposed; may need zero changes if inline spacing is avoided - decided at Stage 4) |
| `src/main/java/com/calleridentifier/web/ContactController.java` | **Optional, comment-only** (OQ-9): class Javadoc says "The only API route in CAL-3 ... There is deliberately no lookup route (P-14)", which becomes misleading once a sibling controller exists | Documentation accuracy | None (comment) |
| `README.md` | See 12.3 | Documentation | None |

### 14.2 Approved CAL-3 production files that do NOT change
`PhoneNumber`, `ContactName`, `ContactRepository`, `JdbcContactRepository`, `ContactService`, `SaveResult`, `SaveContactRequest/Response`, `ErrorResponse`, `GlobalExceptionHandler`, `BodySizeLimitFilter`, `CallerIdentifierApplication`, `schema.sql`, `app.js`, `application.properties` (not edited, per instruction), `pom.xml`, `scripts/*.ps1` (modulo OQ-8).

### 14.3 Approved CAL-3 tests that change or are at risk

| File / test | Status | Reason |
|---|---|---|
| `ContactApiIntegrationTest.securityHeadersArePresentOnStaticAndApiResponses` (assertion at ~lines 263-265) | **Must be edited** | Compares the full CSP header value; must include `form-action 'none'`. Also gains `Cache-Control: no-store` assertions for the `/api/**` responses it already exercises (the static `/` response is not expected to have it) |
| `ContactApiIntegrationTest.noLookupRouteExists` | Expected to pass unchanged (to be confirmed); **stale name and comment** ("CAL-3 adds no lookup route") | Its assertions (GET `/api/contacts` is 404/405; GET `/api/contacts/9876543210` is 404) are not affected by a POST-only `/api/contacts/lookup`. Renaming is optional and would be an edit of an approved test (OQ-9) |
| `ContactApiIntegrationTest.rootServesTheUi` | Expected to pass unchanged | Asserts `data-testid="save-button"` is in `/`, which is kept |
| All other `ContactApiIntegrationTest`, `ConcurrentSaveIntegrationTest`, `GlobalExceptionHandlerTest`, `MessagesTest`, `PhoneNumberTest`, `ContactNameTest`, `ContactServiceTest`, `JdbcContactRepositoryTest`, `SchemaTest`, `ContextLoadsTest` | Not edited; must be **re-run** | Shared filters and static files changed |
| `tests/features/CAL-3/*.feature`, `ContactSteps`, `Hooks`, `ScenarioContext`, `E2eSpringConfiguration`, `PlaywrightHolder`, `RunCucumberE2ETest` | Not edited; must be **re-run** (all 14 baseline scenarios) | The page markup changed. They use `getByTestId` only (Verified) and `Hooks` fails on any browser console error, so a CSP violation caused by the new CSP or by new markup would surface as a failing CAL-3 scenario - this is a feature of the safeguard, not a risk of the design |
| `ApiTestSupport` | Not edited | Its `post(...)` is hard-wired to `/api/contacts`; the new test class builds its own lookup requests with `ApiTestSupport.CLIENT` and `get(...)` or its own small helper |

### 14.4 Mandatory regression gates (P-13)
1. Before any Stage 5 edit: run `mvn -B clean verify` and `scripts\test-e2e.ps1` on this branch to record the baseline (expected, from CAL-3's report: 95 tests / 14 scenarios; Not Verified here).
2. After the edits: run **both again in full** (all CAL-3 tests and features plus the new CAL-2 tests and features) and report passed, failed, skipped and not-run separately. The Stage 7 report must state explicitly that the approved CAL-3 suite was re-run after the hardening and its result.
3. A failing CAL-3 test is never "fixed" by weakening it; except the one assertion above, which is updated to the new, intended header policy and is called out in the Stage 5 notes and code review.

If the human narrows the scope of the hardening (OQ-3, or "Search only"), this table shrinks accordingly; "Search only" would fork behaviour between the two forms and is **not recommended** (it contradicts the Q-8 direction to avoid separate logic).

---

## 15. Decisions (all Proposed - needs approval unless marked User-directed)

| ID | Decision | Status |
|---|---|---|
| P-1 | Lookup is `POST /api/contacts/lookup` with a JSON body; no GET route exists (section 6.1) | Proposed - needs approval |
| P-2 | Responses: 200 `{found:true,name}`; 200 `{found:false,message}`; 400 `VALIDATION_ERROR` with "Please enter a valid phone number"; other statuses via existing handlers; 200 (not 404) for unknown | Proposed - needs approval |
| P-3 | New classes `LookupController`, `LookupService`, `LookupResult`, `LookupRequest`, `LookupResponse`; `ContactController`/`ContactService` not edited; no new dependency | Proposed - needs approval |
| P-4 | `Messages.LOOKUP_NOT_FOUND` and `LOOKUP_INVALID_NUMBER` added; `INVALID_NUMBER` and its tests unchanged | Proposed - needs approval; the two-message approach is **User-directed** (Q-2) |
| P-5 | Service reuses `PhoneNumber.normalize`/`isValidNormalized` and `findNameByNumber` as is; the repository is called only for valid numbers | Proposed - needs approval; reject-before-query is **User-directed** (Q-4); shared rules **User-directed** (Q-7: Unicode behaviour unchanged) |
| P-6 | Search section on the existing page, own `<form id="search-form">`, below Save, own `search.js`, `app.js` unchanged | Placement on the same page is **User-directed** (Q-1); below/above, file split and title change are Proposed - needs approval (OQ-1) |
| P-7 | Four distinct search regions with `search-` prefixed ids/test ids and roles (section 8.4); found shows the bare name | Proposed - needs approval (OQ-2) |
| P-8 | Submitting Save hides the search regions (stale-result guard) via a listener in `search.js`; Search submits do not touch Save regions | Proposed - needs approval |
| P-9 | Hardening (a): `method="post"` on both forms; search input has no `name` | Proposed - needs approval; hardening for both forms is **User-directed** (Q-8) |
| P-10 | Hardening (b): CSP gains `form-action 'none'` (alternative `'self'`) | Proposed - needs approval (OQ-3); hardening scope **User-directed** (Q-8) |
| P-11 | Hardening (c): `Cache-Control: no-store` for `/api/**` in the shared `SecurityHeadersFilter` | Proposed - needs approval; hardening scope **User-directed** (Q-8) |
| P-12 | Tests: new files only, plus one edited CAL-3 assertion; new e2e runner `RunCucumberCal2E2ETest`; CAL-2 numbers in a range disjoint from CAL-3 | Proposed - needs approval (OQ-7) |
| P-13 | Full CAL-3 regression re-run, baseline before and full after (section 14.4) | Proposed - needs approval; the re-run is **User-directed** (Q-8) |
| P-14 | Port 6062 taken as the configured port; `application.properties` not edited; docs/scripts that assume 8080 listed for later review | Port is **User-directed**; the review list is Proposed (OQ-8) |
| P-15 | README updates as listed in 12.3 | Proposed - needs approval |
| P-16 | Confluence publication (space "Software Development") only after explicit approval; Markdown copy kept | Proposed - needs approval (OQ-10) |
| P-17 | **Optional:** Host-header allow-list filter (new component) to reduce DNS-rebinding read access to names | Proposed - needs approval (optional; OQ-4). Not part of the base scope |
| P-18 | **Optional:** a static footnote near Search: contacts are kept in memory only and are cleared when the application restarts | Proposed - needs approval (optional; OQ-5) |
| (fixed) | In-memory H2 stays (CAL-3 P-8) | **User-directed** (Q-3) |
| (fixed) | No Jira change of any kind | **User-directed** (Q-6) |
| (fixed) | Gherkin save-then-search scenario in `tests/features/CAL-2/`; CAL-3 features untouched | **User-directed** (Q-5) |

---

## 16. Open Questions for the Human (not decided by this document)

- **OQ-1 Position:** Should the Search section be placed below Save (this draft; keeps CAL-3 DOM, tab order and wireframes) or above Save (arguably the primary action of a caller-identifier)?
- **OQ-2 Found display:** Show the bare saved name only (this draft, matches ASM A-4 "no extra decoration"), or add a visible label such as "Saved name: Ravi Kumar"? A-4 from the requirements was not covered by a question and still needs your confirmation or correction.
- **OQ-3 CSP `form-action`:** `'none'` (this draft: blocks any native form submission) or `'self'` (CR-004's suggestion)? And do you accept updating the one CAL-3 header assertion, rather than emitting a second CSP header to avoid touching it?
- **OQ-4 Lookup raises the severity of CR-005:** confirm A-6 (loopback-only, no authentication, no rate limit) still stands for a route that now exposes saved names, and decide whether to add the optional Host-header allow-list (P-17, a new component and tests) or accept the DNS-rebinding read risk (RK-2).
- **OQ-5 Data-loss notice in the UI:** Add the small on-page footnote (P-18) in addition to the README statement, or README/Confluence only?
- **OQ-6 POST for lookup:** Do you accept `POST /api/contacts/lookup` (P-1) and "200 for not found" (P-2) as proposed?
- **OQ-7 E2E runner:** New runner for CAL-2 features with separate report files (this draft), or extend the existing CAL-3 runner (edits an approved test file; one shared report)?
- **OQ-8 Port and uncommitted change:** Is correcting the 8080 text/defaults in `README.md` and `scripts/run-local.ps1` in scope for CAL-2? And what should happen to the uncommitted `server.port=6062` change before the PR (commit it, revert it, or leave it out of the PR)? A JAR built from this tree already contains 6062.
- **OQ-9 Comment-only edits:** May `ContactController`'s class comment ("no lookup route") and the `noLookupRouteExists` test name/comment be updated, or must approved CAL-3 files stay byte-identical except where functionally required?
- **OQ-10 Confluence timing:** Publish the design documents after Stage 3 approval, or at Stage 8 as for CAL-3? No page will be created without your explicit approval of that write.

---

## 17. Assumptions (unverified)

- ASM-1 No change is needed in `pom.xml`, `schema.sql`, `application.properties` or the build/run scripts for the lookup itself.
- ASM-2 The CAL-3 baseline (95 tests, 14 scenarios) still passes on this branch with the current working tree; not re-run in this stage.
- ASM-3 Spring Boot's Jackson configuration tolerates unknown JSON properties (so `{"number":"...","x":1}` does not 500); to be pinned by a test.
- ASM-4 No Tomcat access log is enabled (Boot default is off; no property in the repository turns it on).
- ASM-5 Spring Boot's `OutputCaptureExtension` captures the application's console logging well enough to assert that numbers/names are not logged.
- ASM-6 A saved name that equals one of the message texts is an acceptable, vanishingly rare edge case given the distinct region styling and test ids.
- ASM-7 `GET /api/contacts/lookup` is answered 405 or 404 by the framework and never reaches a handler that reads a number; to be pinned by a test.
- ASM-8 A native form submission with `method="post"` and CSP `form-action 'none'` is blocked by Chromium without sending the field values; behaviour stated from the CSP specification, not executed here.
- ASM-9 Playwright, Cucumber and the browser download keep working as they did for CAL-3 (R-1/A-4 of CAL-3).

---

## 18. Risks and Trade-offs

| ID | Risk / trade-off | Impact | Mitigation / status |
|---|---|---|---|
| RK-1 | In-memory data: "No name found for this number" can mean "lost on restart" and cannot be told apart from "never saved" | False negatives after any restart | User-directed and accepted (Q-3); README, Confluence copy and (optional) footnote P-18 |
| RK-2 | A lookup route with no Host validation lets a DNS-rebinding page read names (confidentiality), beyond CAL-3's write-only exposure | Personal data disclosure to a malicious web page in the user's browser | Optional P-17; otherwise explicit risk acceptance (OQ-4) |
| RK-3 | Enumeration of the number space by any local client (CR-005) | Name disclosure by guessing | Exact-match only; loopback-only; acceptable only under that posture (A-6) |
| RK-4 | Editing approved CAL-3 code (filter, page, one test assertion) can regress Save | Regression of merged behaviour | Section 14; mandatory full CAL-3 re-run (P-13); edits kept to one filter, one markup attribute and one assertion |
| RK-5 | Two different invalid-number messages on one page | Wording inconsistency | User-directed and accepted (Q-2) |
| RK-6 | `form-action 'none'` or `method="post"` change non-JS behaviour: with JS disabled neither form works | Users without JavaScript get no feedback (they already got none useful in CAL-3) | Accepted; optional `<noscript>` text is not proposed |
| RK-7 | Duplicated show/hide helpers in `search.js` vs `app.js` | Minor DRY cost | Accepted to keep `app.js` untouched; reviewable at Stage 3/6 |
| RK-8 | POST used for a read | Verb purity, no HTTP caching | Accepted for privacy (P-1); `no-store` set anyway |
| RK-9 | NBSP / en-dash pasted numbers are rejected as invalid on search too | Surprise for pasted formatted numbers | User-directed and accepted (Q-7) |
| RK-10 | Dependency vulnerability scan never run (CR-002) | Unknown vulnerable dependencies | Not CAL-2 specific; carried; human may assign |
| RK-11 | Shared e2e DB across scenarios and shared test contexts (CAL-3 CR-006) | Cross-test interference | Disjoint number range for CAL-2; `DELETE FROM contacts` in `@BeforeEach` for new integration tests |
| RK-12 | Working tree contains an uncommitted port change that would be built into the JAR | Artefact/commit mismatch (CR-009) | OQ-8 |
| RK-13 | Screen-reader announcement of `hidden`-toggled status regions not verified | Accessibility gap | Same pattern as CAL-3; Stage 7 manual note |

---

## 19. Requirements-to-Components Traceability

| Requirement | Satisfied by | Verification (planned) |
|---|---|---|
| FR-001 Enter number, "Search" action | C12 Search form/input/button, C13 `POST /api/contacts/lookup` | E2E ac1-ac4; wireframe S1; markup test |
| FR-002 / AC-1 / BR-004 Show saved name (one name per number) | C14 `Found`, C6 `findNameByNumber` (UNIQUE column), C13 200 `found:true`, C12 `search-result` | Unit; API 200 body; E2E ac1; wireframe S2 |
| FR-003 / AC-2 "No name found for this number" | C14 `NotFound`, `Messages.LOOKUP_NOT_FOUND`, C13 200 `found:false`, C12 `search-not-found` | Unit; API; E2E ac2; wireframe S3 |
| FR-004 / AC-3 / BR-002 / BR-006 Invalid -> "Please enter a valid phone number", no lookup | C14 `Invalid` before any repository call (Q-4), `Messages.LOOKUP_INVALID_NUMBER`, C13 400 `VALIDATION_ERROR`, C12 `search-invalid` | Unit (stub repository records zero calls); API invalid table; E2E ac3; wireframe S4 |
| FR-005 / AC-4 / BR-001 / BR-003 Normalisation | C5 `PhoneNumber.normalize` reused unchanged | Unit table; API variants; E2E ac4 |
| FR-006 Shared rule and column | C14 reuses C5 and C6; no new SQL; no schema change | Unit; API round trip |
| FR-007 / CAL-3 AC1 / CR-001 Save then search through the UI | C1 + C12 + C3 + C13 via the same `contacts` row | E2E `save-then-search.feature` (Q-5) |
| FR-008 Read-only | C14 depends only on `findNameByNumber`; repository has no mutation API | API row-count/name unchanged test |
| BR-005 Trimmed stored name returned | CAL-3 `ContactName` strip at save; lookup returns stored value | API/E2E: save `"  Asha "`, search, expect `Asha` |
| NFR-001 (Not Found) | Section 10 | Not Applicable |
| NFR-002 In-memory data (Q-3) | C7 unchanged | Documentation only (README, Confluence, optional footnote P-18) |
| NFR-003 Verbatim messages; success = the name | `Messages` constants; `search-result` shows the bare name | `LookupMessagesTest`; exact-text assertions in API and E2E |
| NFR-004 Privacy/security | Sections 8.3, 9: POST body, no PII logging, `textContent`, safe errors, loopback | Log-capture test; API; E2E; code review (Stage 6) |
| NFR-005 Accessibility | Section 8.4/8.6 (labels, `role=status/alert`, `aria-invalid`, focus) | Markup test; E2E attribute assertions; manual note |
| NFR-006(a) number never in URL | P-1 POST route, P-9 `method="post"`, no `name` on search input | GET-route test; E2E URL/no-query test; markup test |
| NFR-006(b) CSP `form-action` | P-10 in `SecurityHeadersFilter` | Updated header test; `PageMarkupIntegrationTest` |
| NFR-006(c) `no-store` | P-11 in `SecurityHeadersFilter` | API header assertions on 200/201/400/409/413/415; E2E response-header check |
| UI placement (Q-1) | P-6 same page, no routing | Markup test; E2E |
| AC-1 | FR-002 row | E2E ac1 |
| AC-2 | FR-003 row | E2E ac2 |
| AC-3 | FR-004 row | E2E ac3, unit |
| AC-4 | FR-005 row | E2E ac4 |
| Inherited: CR-001 | FR-007 row | `save-then-search.feature`; human decides closure |
| Inherited: CR-003 | P-9 | Markup test |
| Inherited: CR-004 | P-10, P-11 | Header tests |
| Inherited: CR-005 | Section 9; OQ-4; P-17 optional | Risk RK-2/RK-3 |
| Inherited: CR-010 | BR-005 row | Test above |
| Inherited: CR-015b | `findNameByNumber` gains its caller in C14 | Unit/API |
| Inherited: CR-002 | RK-10 (carried, not addressed) | - |
| Constraint: no regression of approved CAL-3 | Section 14, P-13 | Full CAL-3 suite re-run before and after |

All FR-001..FR-008, NFR-001..NFR-006, the UI-placement requirement, BR-001..BR-006 and AC-1..AC-4 of the approved `requirements.md` are mapped.

---

## 20. Dependencies and Integration Points

- Runtime: unchanged (JDK 21, Spring Boot 4.2.0 web + JDBC, H2).
- Build/test: unchanged (Maven, JUnit, Cucumber-JVM, Playwright for Java + Chromium).
- Cross-story: depends on CAL-3's `PhoneNumber`, `ContactRepository.findNameByNumber`, filters and UI conventions.
- External systems at runtime: none. Jira (read only; no writes by user direction), Confluence (no action yet) and GitHub are workflow tooling, Not Applicable to the application.

---

## 21. Approval Status and What Was Not Verified

**Approval Status: APPROVED (Stage 2) on 2026-12-17 by the user's typed message "approved"; see the Document Control section for how it was read (draft defaults stand; optional P-17 and P-18 not included; OQ-8, OQ-9, OQ-10 still open).** Approval of Stage 2 does not approve Stage 3 or later stages and would not authorise any commit, push, PR, Jira write, Confluence publication, or edit of approved CAL-3 code (those edits are made only in Stage 5 after the plan is approved).

Not verified in this stage: that the application builds and the baseline tests (95 / 14) currently pass on this branch (nothing was built or run); the exact AssertJ behaviour of the existing header assertion; that `GET /api/contacts/lookup` returns 405 and `noLookupRouteExists` still passes; that Boot's Jackson ignores unknown properties; Tomcat access-log default; Chromium behaviour under `form-action 'none'`; colour contrast; screen-reader behaviour; Playwright/Cucumber availability and browser download on this machine; the Jira issue-link state of CAL-2 (inherited from requirements). Nothing was written to Jira, Confluence or Git.
