# Architecture: CAL-3 - Add a new number and name to the database

## Document Control
- Jira: CAL-3 "Story 2: Add a new number and name to the database" (Epic CAL-1 "Calleridentifier"; sibling story CAL-2 = look up caller name by number)
- Run ID / artifact directory: `CAL-3` / `.claude/AgentOutput/CAL-3/`
- Source requirements: `.claude/AgentOutput/CAL-3/requirements.md` (human-approved 2026-12-16; not modified by this stage)
- Stage: 2 - Architecture Design
- Branch inspected: `feature/CAL-3`
- Revision: 2 (2026-12-16). Revision 1 proposed Node.js + Express + file-based SQLite and was approved by the user ("approve", 2026-12-16). The user then directed a change of stack: "just use Spring Boot with inbuilt HTML UI and in-memory H2 DB". Under CLAUDE.md section 8 a requested change makes the current draft unapproved until the revised output is approved, so revision 1's approval does **not** carry over to this revision.
- **Approval Status: APPROVED (revision 2) by the user on 2026-12-16** (user message "yes approved p1-13"; P-14 was confirmed earlier via Q-5; see section 18). This document does not approve Stage 3 (Design Review) or later stages and authorizes no commit, push, PR, Jira write, or Confluence publication.

Legend: **Verified** = observed in this repository/environment during this stage; **User-directed** = stated by the user; **Proposed** = architect recommendation needing approval; **Assumption** = unverified belief; **Not Found** = no evidence available.

---

## 1. Architecture Overview and Objectives

Objective: let a user enter a phone number and a name in a UI form, press **Save**, and have the pair stored so that CAL-2 can later resolve the number to the name.

Objectives (derived from approved requirements):
1. A real UI form with a Save action (UI-level scope confirmed in requirements).
2. One shared definition of "normalised number" used for validation, storage, duplicate detection, and later CAL-2 lookup (FR-006, BR-001, FR-003).
3. Duplicate detection that is correct under concurrency, enforced by the database rather than application pre-checks (FR-004, BR-002, concurrent-save edge case).
4. Exact messages "Contact saved" and "This number already exists" (FR-002, FR-004, NFR-003).
5. Small, local-first, Windows-friendly, testable with Gherkin + Playwright (CLAUDE.md section 18).

Out of scope (per requirements): edit/delete, bulk import, the lookup flow (CAL-2). Per the user (Q-1), CAL-3 is built first and owns the shared normaliser and `findNameByNumber`; CAL-2 reuses them later.

---

## 2. Requirements and Constraints (summary of approved requirements)

| Item | Summary |
|---|---|
| FR-001 | Accept number + name via a UI |
| FR-002 | Valid number + non-empty name -> persist, show "Contact saved" |
| FR-003 | After save, searching the number returns the name (cross-ref CAL-2 AC1) |
| FR-004 | Normalised number already exists -> reject, show "This number already exists", never overwrite, regardless of submitted name |
| FR-005 | Invalid number or empty name -> message naming the field to fix; nothing persisted |
| FR-006 | Normalise before validate/duplicate-check/store: strip leading "+91", spaces, dashes |
| BR-001 | Contact identity = normalised number only |
| BR-002 | Duplicate rejection is name-independent; no update path |
| BR-003 | Valid number = exactly 10 numeric digits after normalisation; NO leading-digit (6-9) rule |
| BR-004 | Name valid iff non-empty (whitespace-only = empty); no length/character/case rules |
| BR-005 | Name uniqueness not enforced; two numbers may share a name |
| NFR-001 | Not Found (no performance/concurrency/scale targets) |
| NFR-002 | Not Found (no persistence/durability requirement); decided by user direction, see P-8 |
| NFR-003 | UI-level messages; two messages fixed verbatim; field-error wording flexible (P-3) |

Constraints from CLAUDE.md: stack choice needs human approval (section 18); Indian 10-digit numbers; no secrets in tracked files (section 16); later-stage deliverables: front end + back end, database scripts, README, Gherkin in `tests/features/CAL-3/`, Playwright in `tests/e2e/`, build script producing a deployable artefact, local deploy (section 18).

---

## 3. Existing System Context (Verified)

Inspection performed 2026-12-16 on branch `feature/CAL-3` (git status at start: modified `.claude/AgentOutput/CAL-3/requirements.md`, untracked `.claude/AgentOutput/CAL-3/workflow-session.json`; both pre-existing and untouched by this stage).

| Finding | Evidence |
|---|---|
| No application code exists | `git ls-files` outside `.claude/` returns only `.env.example`, `.gitignore`, `.mcp.json.example`, `CLAUDE.md` (27 tracked files total, rest under `.claude/`) |
| No `pom.xml`/Gradle build, no `src/`, no `tests/`, no DB scripts | Root listing: `.claude`, `.codemie` (empty), `.git`, `.env.example`, `.gitignore`, `.mcp.json.example`, `CLAUDE.md` |
| No README, no CI configuration (no `.github/`), no storage layer | Not Found |
| `.gitignore` covers secrets, `node_modules/`, `*.log`, `.codemie/AgentOutput/`, `chat.txt` | read. It has NO entries for `target/`, `dist/`, H2 file databases (`*.mv.db`, `*.trace.db`) or Playwright output - Stage 5 must add them |
| `.env.example` holds only `ATLASSIAN_BASIC_AUTH` and `GITHUB_PAT` placeholders (workflow tooling, not application config) | read |
| Workflow scaffolding only: `.claude/agents`, `skills`, `hooks`, `config/sdlc-config.json`, `settings.json` | Glob |
| JDK: OpenJDK Temurin 21.0.13 LTS; `JAVA_HOME` set | `java -version` |
| Build tool: Apache Maven 3.9.16 (Gradle not installed) | `mvn -v`; `gradle` command not found |
| Node v22.23.4 and npm available (observed; not needed by the proposed stack except as optional tooling); Python not available | `node --version`, `npm --version`, `python` shim only |
| Maven Central reachable; observed latest `spring-boot-starter-parent` 4.2.0 and `com.h2database:h2` 2.5.252 | `curl` of `maven-metadata.xml` (observation only; nothing downloaded/installed; exact pins deferred to Stage 4/5) |
| Playwright Java, Cucumber-JVM, browser downloads, `gh` CLI | Not verified (not attempted) |

Conclusion: greenfield. There are no existing conventions; those below are proposals. The installed JDK 21 + Maven 3.9 satisfy the user-directed Spring Boot stack without any new tool installation (Verified).

---

## 4. Proposed Architecture

### 4.1 Style
A single-process Spring Boot web application, packaged as one executable JAR, that serves its own static HTML UI and a small JSON API backed by an in-memory H2 database.

- **Presentation**: static HTML/CSS/vanilla JS bundled in the JAR (`src/main/resources/static/`) - the "inbuilt HTML UI". Same origin as the API; no separate front-end project, no bundler.
- **Application/Domain**: Spring MVC REST controller, a service, and pure domain classes (normalisation/validation) reusable by CAL-2.
- **Persistence**: embedded H2 in in-memory mode, accessed through Spring `JdbcClient` and explicit SQL.

Why not more: one form, one write operation, no authentication, no scale targets. An ORM, a template engine, a separate DB server, a front-end framework, or containers add cost without serving an approved requirement.

### 4.2 Component Diagram

```mermaid
flowchart LR
  User([User]) -->|"HTTP GET /"| UI

  subgraph Browser
    UI["C1 Save form UI<br/>static/index.html, app.js, styles.css"]
  end

  subgraph "Spring Boot application (single executable JAR)"
    Static["C2 Static resources + SecurityHeadersFilter + BodySizeLimitFilter"]
    Ctl["C3 ContactController<br/>POST /api/contacts"]
    Svc["C4 ContactService"]
    Dom["C5 Domain: PhoneNumber, ContactName, Messages<br/>(reused by CAL-2)"]
    Repo["C6 ContactRepository (JdbcClient)"]
    Ds["C7 DataSource + schema.sql (Spring Boot auto-config)"]
    Err["C8 GlobalExceptionHandler"]
    Cfg["C9 application.properties / env"]
  end

  DB[("H2 in-memory DB<br/>contacts table, UNIQUE phone_number")]

  UI -.->|"static assets"| Static
  UI -->|"fetch POST JSON"| Ctl
  Ctl --> Svc
  Svc --> Dom
  Svc --> Repo
  Repo --> Ds
  Ds --> DB
  Ctl --> Err
  Cfg --> Ds
  Cfg --> Static
  CAL2["CAL-2 lookup (future)"] -.->|"reuses C5 + C6.findNameByNumber"| Dom
  CAL2 -.-> Repo
```

### 4.3 Data-Flow Diagram (save)

```mermaid
sequenceDiagram
  actor U as User
  participant UI as C1 UI form
  participant C as C3 Controller
  participant S as C4 Service
  participant D as C5 Domain
  participant R as C6 Repository
  participant DB as H2 (in-memory)

  U->>UI: type number + name, click Save
  UI->>C: POST /api/contacts {number, name}
  C->>S: save(number, name)
  S->>D: normalise + validate number, validate name
  alt any field invalid
    D-->>S: errors {number?, name?}
    S-->>C: Invalid
    C-->>UI: 400 {errors}
    UI-->>U: inline field message(s); nothing written
  else both valid
    S->>R: insert(normalisedNumber, strippedName)
    R->>DB: INSERT (bound parameters)
    alt unique-key violation
      DB-->>R: error 23505 (DuplicateKeyException)
      R-->>S: DUPLICATE
      S-->>C: Duplicate
      C-->>UI: 409 {message: "This number already exists"}
      UI-->>U: duplicate message; stored row unchanged
    else inserted
      DB-->>R: ok (auto-commit)
      R-->>S: CREATED
      S-->>C: Saved
      C-->>UI: 201 {message: "Contact saved"}
      UI-->>U: "Contact saved"; form cleared
    end
  end
```

Concurrency note: there is no "SELECT then INSERT". The INSERT itself is the only existence check, so simultaneous saves of the same normalised number are decided by the database: one INSERT commits, the others get the unique-key violation and are reported as duplicates.

---

## 5. Component Responsibilities

| ID | Component (proposed class/file) | Responsibility | Inputs | Outputs | Depends on |
|---|---|---|---|---|---|
| C1 | Save form UI (`static/index.html`, `app.js`, `styles.css`) | Render the form (Phone number, Name, Save); submit JSON via `fetch`; render status/field messages with `textContent`; clear fields on success, retain on error. NO business validation (server is the single authority) | User input; API responses | HTTP request; DOM updates | C3 |
| C2 | Static serving + `SecurityHeadersFilter` + `BodySizeLimitFilter` | Serve `static/` (Spring Boot default); add CSP and related headers; reject request bodies over 16 KB with 413 | HTTP | static files / 413 | C9 |
| C3 | `ContactController` (`@RestController`) | `POST /api/contacts`; require JSON; call service; map result to HTTP status + body | HTTP POST | 201 / 400 / 409 / 413 / 415 / 500 / 503 | C4, C8 |
| C4 | `ContactService` | Orchestrate: validate -> insert -> classify outcome as a sealed result (`Saved`, `Invalid`, `Duplicate`). No SQL, no HTTP | raw number/name strings | result | C5, C6 |
| C5 | Domain: `PhoneNumber`, `ContactName`, `Messages` | Pure static functions: normalise/validate number; validate/strip name; all user-facing strings. Reusable by CAL-2 so save and lookup cannot diverge | raw values | normalised/validated values or errors | none |
| C6 | `ContactRepository` + `JdbcContactRepository` | Only place with SQL. `insert`, `findNameByNumber`; translate `DuplicateKeyException` to `DUPLICATE` | normalised number, name | `CREATED` / `DUPLICATE` / `Optional<String>`; other errors propagate | C7 |
| C7 | DataSource + `schema.sql` (Spring Boot auto-config) | In-memory H2 connection pool; run idempotent DDL at startup | `spring.datasource.*` | `JdbcClient`-usable DB | C9 |
| C8 | `GlobalExceptionHandler` (`@RestControllerAdvice`) | Map malformed JSON, unsupported media type, DB unavailable and unexpected errors to safe JSON; log without PII | exceptions | JSON error responses | none |
| C9 | `application.properties` | Non-secret config: port, bind address, datasource URL, init mode. Overridable by env vars (Spring relaxed binding). No secrets exist or are needed | env | settings | none |
| C10 | Build scripts (`pom.xml`, `scripts/build.ps1`, `scripts/run-local.ps1`) | Build and package the executable JAR; run locally | repo | `target/*.jar`, `dist/` | Maven, JDK |
| C11 | Tests (`src/test/java`, `tests/features/CAL-3`, `tests/e2e`) | See section 12 | - | results | all |

CAL-2 seam: CAL-2 reuses C5 (`PhoneNumber.normalize`, `isValidNormalized`) and C6 (`findNameByNumber`). Its route/UI belong to CAL-2's own design. CAL-3 adds no lookup route or UI (Q-1, P-14).

---

## 6. Technology Choices and Rationale

| Concern | Choice | Status | Rationale | Alternatives considered |
|---|---|---|---|---|
| Framework / language | Spring Boot (Spring Web MVC), Java 21 | **User-directed** (Spring Boot); Java 21 matches the installed JDK (Verified) | Single executable JAR, embedded Tomcat, built-in static resources, built-in H2 support, one language end to end | Node/Express (rev. 1, superseded); Quarkus/Micronaut (not requested) |
| Boot version | Current stable line at implementation time; Maven Central showed 4.2.0 | Proposed | Exact version pinned in `pom.xml` via the Boot parent at Stage 4/5. Starter artifact names differ between Boot lines (e.g. `spring-boot-starter-web` vs `spring-boot-starter-webmvc`), so confirm at Stage 5 | A 3.x line if 4.x tooling (Cucumber/Playwright integration) proves problematic |
| Database | H2 (embedded), **in-memory** | **User-directed** | Zero install; real UNIQUE constraint gives race-safe duplicates; trivial test isolation (fresh DB per app start). URL proposed: `jdbc:h2:mem:callers;DB_CLOSE_DELAY=-1` (the DB must outlive individual pooled connections). Consequence: data is lost whenever the JVM stops (P-8) | File-mode H2 or SQLite (persistent; rejected by user direction); PostgreSQL/MySQL (server install, overkill) |
| Data access | Spring `JdbcClient` with explicit SQL (`spring-boot-starter-jdbc`) | Proposed | INSERT executes immediately, so the unique violation surfaces at the call site as `DuplicateKeyException` and can be mapped locally; no entity update/merge path exists, supporting BR-002 | Spring Data JPA (flush is deferred to commit, so the constraint error can surface outside the repository; adds ORM mapping for a one-table app) |
| UI | Static HTML + CSS + vanilla JS in `src/main/resources/static/`, calling the JSON API | Proposed interpretation of "inbuilt HTML UI" (Q-6) | Bundled in the same JAR; no template engine or front-end build; same origin (no CORS); stable test hooks for Playwright | Thymeleaf server-rendered form (also "inbuilt"; needs another starter and form-post/redirect state handling) |
| API style | JSON over HTTP, `POST /api/contacts` | Proposed | Explicit status codes, testable without a browser | HTML form POST + redirect |
| Boilerplate | Java records for DTOs; sealed interface for service result | Proposed | Concise and exhaustively checkable (`switch` pattern matching, Java 21) | Lombok (extra dependency/annotation processing) |
| Build | Maven 3.9 (installed, Verified), `spring-boot-maven-plugin` -> executable "fat" JAR | Proposed | No new tooling; Maven wrapper optional | Gradle (not installed) |
| Unit/integration tests | JUnit 5 + Spring Boot Test (`@SpringBootTest` random port, `JdbcClient` for read-only checks) | Proposed | Standard with Boot | - |
| Gherkin + E2E | Cucumber-JVM executing `tests/features/CAL-3/*.feature`, with step definitions using **Playwright for Java** (Chromium), run inside the Spring Boot test JVM | Proposed (P-10, Q-7) | The user confirmed (Q-5) that FR-003 is evidenced by a read-only DB check after the UI save. With an in-memory DB no other process can open it, so the test must run in the same JVM as the app. Cucumber makes the features executable | Node `@playwright/test` against the running JAR (DB check impossible without extra exposure such as an H2 TCP server - rejected); plain JUnit+Playwright mirroring features by tags (no Cucumber dependency, weaker traceability) |
| Packaging | Maven-built JAR copied to `dist/` + `BUILD-INFO.json` | Proposed | No Docker (Q-4 answered: no Docker) | Docker (rejected by user) |

Dependency footprint (proposed): runtime - Spring Boot web + JDBC starters, `com.h2database:h2`. Test - Spring Boot test starter, Cucumber-JVM (`cucumber-java`, JUnit Platform engine, Spring integration), `com.microsoft.playwright:playwright`. No version of Cucumber or Playwright for Java was verified; pins happen at Stage 4/5. Dependency safety review is a Stage 6 area per `sdlc-config.json`.

H2 console is NOT enabled (it is off by default and will be explicitly disabled in `application.properties`); no Spring Security, Actuator, DevTools or JPA are included.

---

## 7. High-Level Design

### 7.1 Layers and boundaries
- **Trust boundary 1 (browser <-> server)**: everything in the request body is untrusted. Validation is always repeated server-side.
- **Trust boundary 2 (server <-> database)**: only bound-parameter statements; schema CHECKs are a last-line defence.
- **No external integrations at runtime.** Jira, Confluence and GitHub are workflow tooling only - Not Applicable to the application.

### 7.2 Key design decisions
1. Normalisation happens once, server-side, in one pure function; the **stored** value is the normalised 10-digit string. Because the UNIQUE constraint is on that stored value, FR-006/BR-001/FR-004 hold by construction, and CAL-2 lookup (normalise -> equality on the same column) matches exactly.
2. Duplicate = database unique-key violation, not an application pre-check.
3. Save is insert-only. No `UPDATE`, `MERGE` or upsert exists anywhere in the code, so an existing name cannot be overwritten (BR-002, FR-004).
4. UI has no validation logic (DRY, one authority); the form uses `novalidate` so server messages are what the user and tests see.
5. Storage is volatile by user direction (P-8); the datasource URL is configuration, so a persistent H2 file URL could be selected later without code changes (not adopted now).

---

## 8. Low-Level Design

### 8.1 Proposed repository layout (Stage 5 will create; nothing exists today)
```
pom.xml
src/main/java/com/calleridentifier/                (base package name proposed)
  CallerIdentifierApplication.java                 # @SpringBootApplication
  web/ContactController.java
  web/GlobalExceptionHandler.java
  web/dto/SaveContactRequest.java                  # record(number, name)
  web/dto/SaveContactResponse.java                 # record(message, contact)
  web/dto/ErrorResponse.java                       # record(code, message, errors)
  web/filter/SecurityHeadersFilter.java
  web/filter/BodySizeLimitFilter.java
  service/ContactService.java
  service/SaveResult.java                          # sealed interface: Saved | Invalid | Duplicate
  domain/PhoneNumber.java
  domain/ContactName.java
  domain/Messages.java
  repository/ContactRepository.java                # interface
  repository/JdbcContactRepository.java
src/main/resources/
  application.properties
  schema.sql                                       # DDL (the "database script")
  static/index.html, app.js, styles.css
src/test/java/...                                  # JUnit unit/integration tests
tests/features/CAL-3/*.feature                     # Gherkin
tests/e2e/java/...                                 # Cucumber steps + Playwright (added as an extra test source root, Q-7)
scripts/build.ps1, scripts/run-local.ps1, scripts/test-e2e.ps1
README.md
```
`.gitignore` additions needed: `target/`, `dist/`, `*.mv.db`, `*.trace.db`, Playwright output directories.

### 8.2 Database schema (`schema.sql`, H2 syntax)
```sql
CREATE TABLE IF NOT EXISTS contacts (
  id           BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
  phone_number VARCHAR(10) NOT NULL,
  name         VARCHAR     NOT NULL,
  created_at   TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
  CONSTRAINT uq_contacts_phone_number UNIQUE (phone_number),
  CONSTRAINT ck_contacts_phone_number CHECK (REGEXP_LIKE(phone_number, '^[0-9]{10}$')),
  CONSTRAINT ck_contacts_name         CHECK (CHAR_LENGTH(name) > 0)
);
```
Notes:
- `phone_number` stores the **normalised** 10-digit string only. The UNIQUE constraint creates the index CAL-2 will use for equality lookup.
- `name` is unbounded by the schema (H2 default VARCHAR maximum); the effective bound is the 16 KB request cap (P-9). No UNIQUE/index on `name` (BR-005).
- CHECK constraints deliberately duplicate application validation (defence in depth) and encode only BR-003/BR-004 (no leading-digit rule). H2 syntax details (`REGEXP_LIKE`, `GENERATED BY DEFAULT AS IDENTITY`) are to be verified by running the script in Stage 5; they were not executed in this stage.
- `created_at` is audit-only, not a requirement (P-13).
- Applied at startup (`spring.sql.init.mode=always`); because the DB is in-memory it starts empty on every run, so no migration tool (Flyway/Liquibase) is proposed.

### 8.3 Normalisation and validation algorithm (C5)

`PhoneNumber.normalize(String raw)`:
1. If `raw == null` -> return `""`.
2. Remove every character for which `Character.isWhitespace(c)` is true and every ASCII hyphen-minus (`-`).
3. If the result starts with `+91`, remove that prefix **once**.
4. Return the result.

`PhoneNumber.isValidNormalized(String n)` -> `n.matches("[0-9]{10}")` (ASCII digits, exactly 10, any first digit - BR-003).

Order is significant and must be identical in CAL-2: separators first, then the prefix, then the digit test.

| Input | Normalised | Valid? | Why |
|---|---|---|---|
| `9876543210` | `9876543210` | yes | |
| `+91 98765-43210` | `9876543210` | yes | same contact as above (FR-006) |
| `+919876543210` | `9876543210` | yes | |
| `  98765 43210  ` | `9876543210` | yes | |
| `0123456789` | `0123456789` | yes | no leading-digit rule (BR-003) |
| `98765abc10` | `98765abc10` | no | non-numeric |
| `98765` | `98765` | no | wrong length |
| `98765432101` | same | no | 11 digits |
| `919876543210` | same | no | only a literal leading `+91` is stripped; 12 digits |
| `+91` | `` | no | empty after strip |
| `+91+919876543210` | `+919876543210` | no | prefix stripped once only |
| null / empty | `` | no | empty |

`ContactName.validate(String raw)`: `null` -> invalid; `stripped = raw.strip()` (Unicode whitespace per `Character.isWhitespace`; note that non-breaking space is not "whitespace" under that definition); `stripped.isEmpty()` -> invalid; else valid with value `stripped` (stripping is P-6). No other rule (BR-004), no case folding, no Unicode normalisation.

Both fields are always evaluated so both errors are reported together (P-4).

### 8.4 Service (C4)
```
SaveResult save(String number, String name):
  n = PhoneNumber.normalize(number); numberOk = PhoneNumber.isValidNormalized(n)
  nameResult = ContactName.validate(name)
  if (!numberOk || !nameResult.valid)  return Invalid(errors for the failing fields)   // nothing written
  if (repository.insert(n, nameResult.value) == DUPLICATE)  return Duplicate()          // row untouched
  return Saved(contact(n, nameResult.value))
```
`SaveResult` is a sealed interface of records; the controller maps it with an exhaustive `switch`.

### 8.5 Repository (C6)
- `insert(number, name)`: `jdbcClient.sql("INSERT INTO contacts (phone_number, name) VALUES (:n, :name)").param(...).update()`. Return `CREATED`. Catch `org.springframework.dao.DuplicateKeyException` (Spring's translation of H2 error 23505) and return `DUPLICATE`. Any other exception propagates to C8. Auto-commit, single statement, so it is atomic. The mapping is checked by an integration test (exception translation is a framework behaviour to be confirmed in Stage 5, not verified here).
- `findNameByNumber(number)`: `SELECT name FROM contacts WHERE phone_number = :n` -> `Optional<String>`. Read-only; used by CAL-2 later and by CAL-3 tests (FR-003, P-14).
- No update/delete methods.

### 8.6 API contract (C3)

`POST /api/contacts`
- Request: `Content-Type: application/json`; body `{ "number": string, "name": string }`. Body limit 16 KB (P-9).

| Situation | Status | Response body |
|---|---|---|
| Saved | 201 | `{ "message": "Contact saved", "contact": { "number": "9876543210", "name": "Asha" } }` |
| Normalised number already exists (any name) | 409 | `{ "code": "DUPLICATE_NUMBER", "message": "This number already exists" }` |
| Number and/or name invalid | 400 | `{ "code": "VALIDATION_ERROR", "message": "Please correct the highlighted field(s)", "errors": { "number": "Phone number: enter a valid 10-digit number", "name": "Name: enter a name" } }` (only failing fields present) |
| Body is not valid JSON | 400 | `{ "code": "BAD_REQUEST", "message": "Request body must be valid JSON" }` |
| Content-Type not JSON | 415 | `{ "code": "UNSUPPORTED_MEDIA_TYPE", "message": "Content-Type must be application/json" }` |
| Body over limit | 413 | `{ "code": "PAYLOAD_TOO_LARGE", "message": "Request is too large" }` |
| DB unavailable/lock timeout | 503 | `{ "code": "SERVICE_BUSY", "message": "The service is busy. Please try again." }` |
| Unexpected error | 500 | `{ "code": "INTERNAL_ERROR", "message": "Unexpected error. Please try again." }` |

The exact strings "Contact saved" and "This number already exists" live once in `Messages` and are used verbatim (FR-002, FR-004). Missing `number`/`name` properties, JSON `null`, or a non-object body yield 400 `VALIDATION_ERROR` (or `BAD_REQUEST` for an unparseable body), never 500. Required behaviour for a non-string value (e.g. numeric JSON for `number`): it must not cause a 500; whether Jackson coerces or the request is rejected as a validation error is a Stage 5 detail to be pinned by a test - the preferred behaviour is to reject as `VALIDATION_ERROR` (no silent coercion).

`GET /` serves the UI (Spring Boot welcome page from `static/index.html`). No other routes in CAL-3 (no lookup route; P-14). The 16 KB limit is enforced by `BodySizeLimitFilter` (Content-Length check plus a counting stream wrapper for chunked bodies) because Spring Boot has no default size limit for JSON request bodies.

### 8.7 UI behaviour (C1)
- Fields: "Phone number" (`type="text"`, `inputmode="tel"`, `autocomplete="off"`) and "Name" (`type="text"`); button **Save**. Form has `novalidate`; no client-side format logic.
- On Save: disable the button during the request, `fetch POST`, then:
  - 201 -> show success in a `role="status"` region, clear both fields, focus Phone number.
  - 409 -> show the duplicate message in a `role="alert"` region; keep entered values.
  - 400 `VALIDATION_ERROR` -> show each `errors.*` text under its field (`aria-describedby`, `aria-invalid="true"`); keep values; focus the first invalid field.
  - network/5xx/other -> generic error message; keep values.
- Server-provided text is inserted with `textContent`, never `innerHTML`. Prior messages are cleared at each submission.
- Stable test hooks: `data-testid` attributes (`phone-input`, `name-input`, `save-button`, `status-message`, `number-error`, `name-error`).

---

## 9. Wireframes (ASCII)

**W1 - Save form (initial)**
```
+--------------------------------------------------+
|  Caller Identifier                               |
|  Add a contact                                   |
|                                                  |
|  Phone number                                    |
|  [ e.g. 98765 43210 or +91 9876543210         ]  |
|                                                  |
|  Name                                            |
|  [                                            ]  |
|                                                  |
|  [ Save ]                                        |
|                                                  |
|  (status area - empty)                           |
+--------------------------------------------------+
```

**W2 - Success**
```
+--------------------------------------------------+
|  Phone number                                    |
|  [                                            ]  |
|  Name                                            |
|  [                                            ]  |
|  [ Save ]                                        |
|                                                  |
|  (OK)  Contact saved                             |
+--------------------------------------------------+
```

**W3 - Duplicate**
```
+--------------------------------------------------+
|  Phone number                                    |
|  [ 98765-43210                                ]  |
|  Name                                            |
|  [ Someone Else                               ]  |
|  [ Save ]                                        |
|                                                  |
|  (!)  This number already exists                 |
+--------------------------------------------------+
   (entered values retained; stored name unchanged)
```

**W4 - Field error (invalid number)**
```
+--------------------------------------------------+
|  Phone number                                    |
|  [ 98765abc10                                 ]  |
|  ! Phone number: enter a valid 10-digit number   |
|  Name                                            |
|  [ Asha                                       ]  |
|  [ Save ]                                        |
+--------------------------------------------------+
```

**W5 - Field errors (both invalid, P-4)**
```
+--------------------------------------------------+
|  Phone number                                    |
|  [                                            ]  |
|  ! Phone number: enter a valid 10-digit number   |
|  Name                                            |
|  [    (whitespace only)                       ]  |
|  ! Name: enter a name                            |
|  [ Save ]                                        |
+--------------------------------------------------+
```
(Empty name only: only the Name error is shown.)

---

## 10. Security and Error Handling

| Concern | Design |
|---|---|
| Untrusted input | Server normalises and validates every request; the client is not trusted. Missing/non-string values are invalid, never silently accepted |
| SQL injection | Only `JdbcClient` named/positional bound parameters in C6; no string-built SQL; schema CHECKs as backstop |
| XSS | UI renders all text with `textContent`; API returns JSON only; CSP `default-src 'self'; script-src 'self'; style-src 'self'; object-src 'none'; base-uri 'none'; frame-ancestors 'none'` (no inline script/style: UI uses external files); `X-Content-Type-Options: nosniff`; `Referrer-Policy: no-referrer`, all added by `SecurityHeadersFilter` without Spring Security |
| CSRF | No authentication, cookies or sessions exist. The controller `consumes` only `application/json`; cross-site pages cannot send that without a CORS preflight and no CORS headers are served. Server binds to `127.0.0.1` by default (P-11) |
| Authentication/authorisation | Not Applicable - none in requirements (A-1: single local user). Spring Security is deliberately not included; recorded as a risk if ever exposed beyond localhost |
| Secrets | None required; no datasource credentials beyond H2's default embedded user (no password set is a Spring Boot embedded-DB default; the DB is in-process and unreachable from the network because no H2 TCP/web console is enabled). No secret in code, build output or artefact; `.env*` stays git-ignored (CLAUDE.md section 16) |
| Personal data | Phone numbers and names are personal data. They exist only in process memory; logs record method, path, status and error code only - never request bodies, numbers or names (JDBC/SQL parameter logging stays off) |
| Error disclosure | Stack traces and DB messages never reach the client (`server.error.include-stacktrace=never`, fixed bodies from C8); unexpected errors are logged server-side |
| Resource abuse | 16 KB body cap; single prepared statement per request |
| Partial writes | A single-statement auto-committed INSERT is atomic; validation failures never reach the INSERT |
| Failure scenarios | Port in use/bad config -> process fails fast at startup with a clear log; DB lock timeout or pool exhaustion -> 503; JVM stop -> all data lost (accepted, P-8); browser offline -> UI shows a generic error and keeps values |

---

## 11. Non-Functional Decisions

- **NFR-002 persistence (User-directed, P-8)**: the user selected an **in-memory H2** database. Saved contacts therefore live only as long as the JVM process: they are lost on application restart, crash, or redeploy. There is no backup or recovery. This is an explicit, accepted limitation, and it affects CAL-2 (a lookup after restart finds nothing until contacts are re-added). If persistence is wanted later, the minimum change is the datasource URL (for example an H2 file URL) - no code change - which is not adopted now. The requirements do not state a durability need (NFR-002 Not Found), so this does not contradict them.
- **Concurrency (P-5)**: duplicates are decided by the UNIQUE constraint. For simultaneous saves of the same normalised number, exactly one succeeds (201) and every other gets 409 "This number already exists", even if names differ; the first committed name wins and is never overwritten. H2 serialises conflicting inserts on the unique key; a loser may briefly wait for the winner's auto-commit. If H2's lock timeout is exceeded (unlikely with single-statement transactions) the request returns 503, not a false duplicate. This is verified by a parallel-request test, not assumed.
- **Scalability/performance (NFR-001 Not Found)**: sized for a single local user. Lookups and inserts are index-backed; data volume is bounded by JVM heap (a further reason this is not a production-scale design). The repository interface (C6) is the migration point to a server database.
- **Maintainability**: pure domain classes, one SQL class, one `Messages` class, constructor injection throughout.
- **Availability**: single process, local; no HA requirement. Not Applicable.
- **Observability**: default Spring Boot console logging of startup and errors; no request-body logging; no metrics/tracing.

---

## 12. Testing Approach (Stage 5-7 outline)

| Level | Tooling | Location | Content |
|---|---|---|---|
| Unit | JUnit 5 | `src/test/java` | normalisation/validation table (8.3); name validation |
| Repository/API integration | `@SpringBootTest` (random port) + HTTP client + `JdbcClient` for read-only checks | `src/test/java` | status codes/bodies (8.6); insert/duplicate/no-overwrite; `DuplicateKeyException` mapping; **parallel same-number POSTs** (e.g. 10 threads -> exactly one 201, rest 409, one row); non-string/missing JSON values never give 500 |
| Gherkin | `.feature` files | `tests/features/CAL-3/` | scenarios below, tagged with FR/BR/AC IDs |
| E2E | Cucumber-JVM + Playwright for Java (Chromium), started with the app in one JVM | `tests/e2e/java` (extra test source root), run by `scripts/test-e2e.ps1` / a Maven profile | Gherkin scenarios executed through the real form; after each UI save the step reads the DB read-only (via `findNameByNumber`/`JdbcClient`) to assert the stored name (P-14, confirmed Q-5). Tests use unique numbers; each run starts with an empty in-memory DB |

Gherkin scenario set (each tagged):
1. Save a valid number and name shows "Contact saved"; a read-only DB check then finds that name for the normalised number [AC-CAL3-1, FR-001..003]
2. Save a formatted number (`+91 98765-43210`) then the plain form (`9876543210`) shows "This number already exists" [AC-CAL3-2, FR-004, FR-006, BR-001]
3. Same number, different name shows "This number already exists" and the stored name is unchanged [BR-002, FR-004]
4. Scenario Outline - invalid number (letters, 9 digits, 11 digits, empty, `919876543210`) shows the number message and nothing is saved [AC-CAL3-3, FR-005, BR-003]
5. Empty name and whitespace-only name show the name message and nothing is saved [AC-CAL3-3, BR-004]
6. Both fields invalid shows both field messages [P-4]
7. Number starting with 0-5 is accepted [BR-003]
8. Two different numbers may share one name [BR-005]
9. Simultaneous saves of the same number produce exactly one success (integration level) [concurrency edge case]

(The earlier "survives restart" scenario from revision 1 is removed: with the user-directed in-memory DB, non-persistence is the accepted behaviour.)

Playwright browser download and Cucumber/Playwright-for-Java compatibility with the chosen Boot line are unverified (A-4, R-1). Test results and reports are produced in Stage 7 and linked from Jira/Confluence only after approval of those writes.

---

## 13. Build and Deploy Outline (for Stages 4, 5 and 8)

Proposed commands: `mvn -B clean verify` (unit/integration), `scripts/test-e2e.ps1` (Gherkin/Playwright), `scripts/build.ps1`, `scripts/run-local.ps1`.

**Build (`scripts/build.ps1`)**
1. Run `mvn -B clean package` (JUnit tests included; Playwright e2e in a separate profile because it needs browsers).
2. `spring-boot-maven-plugin` produces the executable JAR `target/caller-identifier-<version>.jar`.
3. Copy the JAR to `dist/` and write `dist/BUILD-INFO.json` (version, git commit SHA, UTC build time; no secrets).

The artefact is a single JAR that runs on any machine with Java 21; it contains no data, `.env*`, `tests/` or `.claude/`.

**Local deployment (Stage 8)**: `scripts/run-local.ps1` runs `java -jar dist\caller-identifier-<version>.jar` (default `127.0.0.1:8080`, port overridable by `SERVER_PORT`); smoke check: `GET /` returns 200 and a `POST /api/contacts` round trip returns 201. Stage 8 must report what actually ran. No Docker, container or cloud deployment (Q-4 answered). CI: Not Found (none exists; out of scope unless requested).

**Documentation**: README in the repo (prerequisites JDK 21 + Maven, run, test, build, configuration, the in-memory data-loss warning). This Markdown copy stays in `.claude/AgentOutput/CAL-3/`. Per the user (Q-3) publication to Confluence happens at the PR-committed stage (Stage 8) and needs explicit approval then.

---

## 14. Decisions and Open Items

### 14.1 Decisions
All decisions P-1 to P-13 below were approved by the user on 2026-12-16 ("yes approved p1-13"); P-14 was confirmed by the user via Q-5. The per-row "Proposed - needs approval" labels record how each item was originally presented and are superseded by this approval.

| ID | Decision | Status |
|---|---|---|
| P-1 | Stack: Spring Boot (Spring Web MVC) on Java 21, Maven, executable JAR, with a static HTML/JS UI bundled in the JAR | **User-directed** (Spring Boot, inbuilt HTML UI); static-HTML interpretation confirmed by the user (Q-6); Java 21 / Maven are Proposed - needs approval |
| P-2 | Database: H2, in-memory, accessed with `JdbcClient` and explicit SQL; UNIQUE on normalised `phone_number` | **User-directed** (H2 in-memory); access method Proposed - needs approval |
| P-3 | Field-error wording: number -> "Phone number: enter a valid 10-digit number"; name -> "Name: enter a name" | Proposed - needs approval |
| P-4 | Both fields invalid: report both messages together, each under its field, number first | Proposed - needs approval |
| P-5 | Concurrent saves of the same normalised number: decided by the DB UNIQUE constraint; first commit wins, others receive 409 "This number already exists" | Proposed - needs approval |
| P-6 | Store the name stripped of leading/trailing whitespace; no other transformation | Proposed - confirm acceptable under BR-004 |
| P-7 | UI clears fields and focuses Phone number on success; retains values on duplicate/validation errors | Proposed - needs approval |
| P-8 | NFR-002: **no persistence** - in-memory H2, data lost on any restart; no backup. Datasource URL stays configurable | **User-directed**; consequence for CAL-2 recorded above - needs approval of the document |
| P-9 | Request body limit 16 KB (oversize -> 413) via `BodySizeLimitFilter` | Proposed - conflicts in spirit with BR-004 "no length limit" (an absurdly long name is rejected); confirm or choose another cap |
| P-10 | Tests: JUnit 5 + Spring Boot Test; Gherkin executed by Cucumber-JVM with Playwright for Java steps in the same JVM as the app | Placement confirmed by the user (Q-7); tooling choice still needs document-level approval |
| P-11 | Bind to `127.0.0.1` by default; no authentication, no Spring Security | Proposed - needs approval |
| P-12 | Separator stripping: `Character.isWhitespace` characters + ASCII hyphen only (en/em dashes not stripped); CAL-2 AC-4 deliberately not analysed now (Q-2 answer) | Proposed - needs approval |
| P-13 | Schema extras: `id`, `created_at` columns (not required) | Proposed - drop if unwanted |
| P-14 | FR-003 evidence in CAL-3: a read-only DB check after the UI save; CAL-3 adds no lookup route or UI | Confirmed by the user (Q-5); document-level approval still pending |

### 14.2 Answers already received from the user (carried over; these are not approval of the document)
- **Q-1 ("CAL-3")**: CAL-3 is built first and owns the shared normaliser (C5) and `findNameByNumber` (C6); CAL-2 reuses them later.
- **Q-2 ("don't bother CAL-2 AC4 now, just focus CAL-3")**: normalisation scope follows CAL-3 FR-006 exactly; CAL-2 AC-4 alignment is deferred to CAL-2's own run.
- **Q-3 ("Once PR committed stage")**: Confluence publication is deferred to the PR-committed stage (assumed Stage 8, A-6) and needs explicit approval then.
- **Q-4 ("no docker")**: local deployment = run the packaged application on this Windows machine; no Docker.
- **Q-5 ("read-only DB check after the UI save ... confirm")**: FR-003 is evidenced by a read-only DB check after the UI save (P-14).
- **Stack change**: "just use Spring Boot with inbuilt HTML UI and in-memory H2 DB" - applied as P-1/P-2/P-8 in this revision.

### 14.3 Questions
- **Q-6 (answered: "yes")**: The user confirmed that "inbuilt HTML UI" means a static HTML/JS page bundled in the Spring Boot JAR that calls the JSON API, not server-rendered Thymeleaf templates. Closed. (Confirms the UI interpretation in P-1 only; not approval of the document.)
- **Q-7 (answered: "yes")**: The user confirmed the test placement: Playwright-for-Java + Cucumber-JVM step code under `tests/e2e/java` (added as a Maven test source root) so the e2e run shares the app's JVM and can do the read-only DB check against the in-memory H2. Closed. (Confirms this placement in P-10 only; not approval of the document.)

No unresolved questions remain from Q-1 to Q-7 (A-6 is an assumption to confirm at Stage 8). The Proposed items in 14.1 were approved by the user (section 18).

### 14.4 Assumptions (unverified)
- A-1 Single local user; no authentication needed.
- A-2 Chromium-only Playwright coverage is sufficient.
- A-3 The chosen Spring Boot line, Cucumber-JVM and Playwright for Java are mutually compatible and resolvable from Maven Central (not verified).
- A-4 Playwright for Java can download Chromium in the target environment (not verified).
- A-5 Names containing emoji, non-Latin scripts or HTML-looking text are valid (BR-004) and are stored and rendered verbatim as text.
- A-6 "Once PR committed stage" (Q-3 answer) means Stage 8; to be confirmed then.
- A-7 H2 DDL syntax in 8.2 and the mapping of an H2 unique violation to `DuplicateKeyException` work as described (framework behaviour, to be confirmed by tests in Stage 5).

---

## 15. Risks and Trade-offs

| ID | Risk / trade-off | Impact | Mitigation / status |
|---|---|---|---|
| R-1 | Cucumber-JVM / Playwright-for-Java / Boot version incompatibility, or browser download blocked | Delays Stage 5/7 | Pin versions early; fall back to plain JUnit 5 + Playwright with tag-mirrored features (P-10 alternative) |
| R-2 | **All data is lost on every restart** (in-memory H2); CAL-2 lookups after restart return nothing; demos need re-entry | Functional surprise | User-directed and accepted; README warning; datasource URL configurable if persistence is later wanted |
| R-3 | Save/lookup normalisation drift between CAL-2 and CAL-3 | Wrong lookups, FR-003 break | Single shared `PhoneNumber` class owned by CAL-3; CAL-2 must reuse it |
| R-4 | 16 KB cap vs "no length limit" (BR-004) | Edge-case rejection of enormous names | P-9 decision |
| R-5 | No authentication; if bound beyond localhost anyone could add contacts | Integrity/privacy | Default `127.0.0.1`; README warning; accepted for local scope (A-1) |
| R-6 | JSON type coercion by the mapper could accept a numeric `number` or mis-bind | Minor validation drift | Test in Stage 5; reject as `VALIDATION_ERROR` |
| R-7 | `.gitignore` lacks `target/`, `dist/`, H2 files, Playwright output | Accidental commit of build output | Add in Stage 5 before first build |
| R-8 | H2 lock timeout under extreme concurrency returns 503 rather than 409 | Rare misleading status | Single-statement transactions keep waits tiny; covered by the parallel-request test |
| R-9 | Boot 4.x line is new relative to common documentation/tutorials; starter names differ between lines | Rework | Pin and verify at Stage 5; 3.x fallback |
| R-10 | `Character.isWhitespace` does not treat non-breaking space as whitespace, so a name made only of NBSP is "non-empty" and `+91` numbers containing NBSP are invalid | Edge-case surprise | Documented; can be widened if requested (P-12) |
| T-1 | Server-only validation means a network round trip per error | Negligible locally | Accepted for a single source of truth |
| T-2 | `JdbcClient` means hand-written SQL instead of JPA convenience | Small code volume; gains explicit duplicate handling | Accepted |
| T-3 | Tests share the app JVM (needed for in-memory DB checks) so e2e is less "black box" than an external runner | Slightly weaker isolation | Accepted; UI interaction still goes through a real browser |

---

## 16. Requirements-to-Components Traceability

| Requirement | Satisfied by | Verification (planned) |
|---|---|---|
| FR-001 Accept number + name via UI | C1 form, C3 `POST /api/contacts` | E2E 1; wireframe W1 |
| FR-002 Persist valid pair, show "Contact saved" | C4, C6 `insert`, C7/H2, `Messages`, C1 status region | API test 201 body; E2E 1 |
| FR-003 Saved number searchable | C5 normalised storage + C6 `findNameByNumber` (seam for CAL-2, owned by CAL-3) | E2E 1 followed by read-only DB check (P-14, Q-5); repository test |
| FR-004 Duplicate rejected, message, no overwrite | DB UNIQUE `uq_contacts_phone_number`, C6 `DuplicateKeyException` mapping, C3 409, insert-only repository | API test 409; E2E 2, 3; stored-row-unchanged assertion |
| FR-005 Field message, nothing persisted | C5 validators, C4 `Invalid` before insert, C3 400 `errors`, C1 inline messages | Unit table; E2E 4, 5, 6; row-count assertion |
| FR-006 Normalise before validate/check/store | C5 `PhoneNumber.normalize`, called by C4 before C6; stored value normalised | Unit table 8.3; E2E 2 |
| BR-001 Identity = normalised number | DB UNIQUE on normalised `phone_number` | E2E 2 |
| BR-002 Name-independent duplicate, no update path | Insert-only C6 (no UPDATE/MERGE), UNIQUE | E2E 3 |
| BR-003 10-digit numeric, no leading-digit rule | `isValidNormalized` `[0-9]{10}`, schema CHECK | Unit table; E2E 4, 7 |
| BR-004 Name non-empty only | `ContactName.validate`, schema `CHAR_LENGTH(name) > 0` | Unit; E2E 5 |
| BR-005 Name not unique | No index/constraint on `name` | E2E 8 |
| AC-CAL3-1 | FR-001/002/003 rows | Scenario 1 |
| AC-CAL3-2 | FR-004/BR-002 rows | Scenarios 2, 3 |
| AC-CAL3-3 | FR-005/BR-003/BR-004 rows | Scenarios 4-6 |
| NFR-001 (Not Found) | Section 11: no targets; index-backed access; migration point C6 | Not Applicable |
| NFR-002 (Not Found -> user-directed) | C7 in-memory H2: explicitly non-persistent (P-8) | Documented limitation; no persistence test |
| NFR-003 UI messages; fixed strings; flexible field wording | `Messages`, C1; P-3 wording | Exact-string assertions in E2E |
| Edge: both fields invalid | C4 evaluates both fields; P-4 | Scenario 6 |
| Edge: whitespace-only name | `ContactName.validate` strip | Scenario 5 |
| Edge: number starting 0-5 | BR-003 pattern | Scenario 7 |
| Edge: concurrent same-number saves | DB UNIQUE + P-5 | Scenario 9 (integration) |
| Dependency: CAL-2 reuses stored/normalised format | C5, C6 `findNameByNumber`, owned by CAL-3 (Q-1) | Unit/repository tests |

All FR (001-006), BR (001-005), AC (CAL3-1..3) and NFR (001-003) items in the approved requirements are mapped.

---

## 17. Dependencies and Integration Points

- Runtime: JDK 21, Spring Boot (web + JDBC starters), H2 (in-memory, embedded).
- Build: Maven 3.9, `spring-boot-maven-plugin`.
- Test: JUnit 5, Spring Boot Test, Cucumber-JVM, Playwright for Java + Chromium.
- Cross-story: CAL-2 (shared C5/C6 seam).
- External systems at runtime: none. Jira/Confluence/GitHub are workflow tooling; MCP credentials stay in git-ignored files/environment and never enter the application or artefacts.

---

## 18. Approval Status and Unresolved Decisions

**Approval Status: APPROVED (revision 2) by the user on 2026-12-16.**

Approval evidence: user message "yes approved p1-13", received on 2026-12-16 after the revised draft and the explicit list of pending items (P-1 to P-13, with P-14 already confirmed via Q-5, and Q-6/Q-7 answered "yes") were presented. Recorded as relayed in the workflow context; the orchestrator should copy this evidence into `workflow-session.json` (not modified by this agent).

Scope: approves this document (revision 2) including decisions P-1 to P-14 as the Stage 2 architecture, subject to Stage 3 design review. Not covered: Stage 3 and later stages, any commit/push/PR, any Jira write, and Confluence publication (deferred to Stage 8, needs its own approval). A-6 remains to be confirmed at Stage 8. Items flagged for Stage 5 verification (H2 DDL, `DuplicateKeyException` mapping, Boot/Cucumber/Playwright compatibility) stay open as assumptions A-3, A-4, A-7.

History: revision 1 (Node.js/Express/SQLite file) was approved by the user on 2026-12-16 (message "approve"). The user then directed the Spring Boot / inbuilt HTML UI / in-memory H2 stack, superseding revision 1; revision 2 is the approved architecture.

(Superseded draft text retained for the audit trail) Human decisions that were required: approve or amend this revision, in particular P-1/P-2 (stack and data-access approach), P-8 (in-memory data loss consequence), P-3/P-4 (wording, both-fields behaviour), P-5 (concurrency), P-9 (16 KB cap), P-10 (test tooling). Q-6 and Q-7 were answered "yes" by the user and are recorded in section 14.3; those answers are not approval of this revision. Stage 3 (Design Review) must not begin until the user explicitly approves this document.
