# Caller Identifier

A small web application for saving a phone number together with a name, so that a later lookup (Jira story
CAL-2) can resolve the number to that name. This repository currently implements **CAL-3: add a new number
and name** (Jira epic CAL-1).

- Back end: Spring Boot (Spring Web MVC) on Java 21, Maven, in-memory H2 database accessed with `JdbcClient`.
- Front end: one static HTML page with plain JavaScript, bundled in the same JAR (no separate front-end build).
- One API route: `POST /api/contacts`. There is no lookup route or screen yet (that is CAL-2).

> **Warning: all data is lost when the application stops.** The database is in-memory H2 by design
> (user-directed decision recorded in the architecture). Every restart starts with an empty table.
>
> **Warning: there is no authentication.** The server therefore listens on `127.0.0.1` only by default.
> Do not expose it to a network without adding authentication first.

## Prerequisites

- JDK 21 (developed and tested with Temurin 21.0.13)
- Apache Maven 3.9 (tested with 3.9.16)
- Windows PowerShell for the helper scripts in `scripts/` (the Maven commands work on any OS)
- For the browser tests only: network access on the first run, because Playwright for Java downloads Chromium

No Docker, no database server and no Node.js are needed.

## Run the tests

| What | Command |
|---|---|
| Unit and integration tests (no browser) | `mvn -B clean verify` |
| Gherkin scenarios through a real browser (Cucumber-JVM + Playwright, Chromium) | `scripts\test-e2e.ps1` |

`mvn -B clean verify` covers the domain rules, the schema, the repository, the service, the HTTP API
(including parallel saves of the same number) and the security headers. `scripts\test-e2e.ps1` runs the
features in `tests/features/CAL-3/` against the real application and form; after every UI save it also does
a read-only database check of what was stored. Reports go to `target\cucumber-reports\` (HTML and JSON);
screenshots of failed scenarios go to `test-results\e2e\`. Both directories are git-ignored.
Set the environment variable `E2E_HEADLESS=false` to watch the browser.

## Build

```powershell
scripts\build.ps1
```

Runs `mvn -B clean package` (unit and integration tests included), then copies the executable JAR to
`dist\caller-identifier-<version>.jar` and writes `dist\BUILD-INFO.json` (version, git commit, UTC build
time). The JAR contains no secrets, `.env*` files, tests or workflow artifacts. `dist\` is git-ignored.

## Run locally

```powershell
scripts\run-local.ps1            # http://127.0.0.1:8080/
scripts\run-local.ps1 -Port 9090 # or set the SERVER_PORT environment variable
```

Open the printed address in a browser. Enter a phone number and a name, then press **Save**.

## Configuration

Defaults are in `src/main/resources/application.properties` and can be overridden with environment
variables (Spring relaxed binding). There are no secrets and none are needed.

| Setting | Default | Override |
|---|---|---|
| Listen address | `127.0.0.1` | `SERVER_ADDRESS` |
| Port | `8080` | `SERVER_PORT` |
| Database URL | `jdbc:h2:mem:callers;DB_CLOSE_DELAY=-1` | `SPRING_DATASOURCE_URL` (for example an H2 file URL if persistence is ever wanted) |

The H2 console is disabled. Stack traces and database messages are never sent to clients, and the application
does not log request bodies, phone numbers or names.

## Behaviour

- A number is normalised first: whitespace and `-` are removed, then one leading `+91` is stripped. It is valid
  when exactly 10 digits remain (any first digit). `+91 98765-43210` and `9876543210` are the same contact.
- A name is valid when it is not empty after trimming; there are no other rules.
- A number that already exists is rejected with "This number already exists", whatever name is submitted; the
  stored name is never overwritten. This is enforced by a database UNIQUE constraint, so it also holds when two
  saves arrive at the same moment.
- Success shows "Contact saved". An invalid number or empty name shows a message naming the field
  ("Phone number: enter a valid 10-digit number", "Name: enter a name"); both are shown if both are wrong.

## API

`POST /api/contacts` with `Content-Type: application/json` and body `{"number": "...", "name": "..."}`.

| Status | Meaning | Body |
|---|---|---|
| 201 | Saved | `{"message":"Contact saved","contact":{"number":"9876543210","name":"Asha"}}` |
| 400 | Invalid field(s) or malformed JSON | `{"code":"VALIDATION_ERROR","message":"...","errors":{"number":"...","name":"..."}}` or `{"code":"BAD_REQUEST",...}` |
| 409 | Number already exists | `{"code":"DUPLICATE_NUMBER","message":"This number already exists"}` |
| 413 | Body larger than 16 KB | `{"code":"PAYLOAD_TOO_LARGE",...}` |
| 415 | Content type is not JSON | `{"code":"UNSUPPORTED_MEDIA_TYPE",...}` |
| 503 | Database busy or unavailable | `{"code":"SERVICE_BUSY",...}` |
| 500 | Anything unexpected | `{"code":"INTERNAL_ERROR",...}` |

## Known limitations

- Data is not persisted (see the warning above), so a CAL-2 lookup after a restart finds nothing until contacts
  are added again.
- Request bodies are limited to 16 KB, so an absurdly long name is rejected with 413 even though the
  requirements set no length limit (documented trade-off DR-3).
- A non-breaking space (U+00A0) is not treated as whitespace: it is not stripped from numbers (so such a number
  is invalid) and a name made only of non-breaking spaces counts as non-empty.
- Troubleshooting: a database constraint failure that is *not* a duplicate (for example a CHECK failure) is
  never reported as "This number already exists". It returns a generic 500 `INTERNAL_ERROR`; the server log
  shows only the exception class names. The API validation mirrors the CHECK constraints, so this should be
  unreachable through the API (DR-2).

## For CAL-2

Lookup must reuse `com.calleridentifier.domain.PhoneNumber` (`normalize`, `isValidNormalized`) and
`ContactRepository.findNameByNumber`, so that save and lookup can never normalise numbers differently.

## Project layout

```
pom.xml                         Maven build (Spring Boot 4.2.0, Java 21)
src/main/java/...               domain, service, repository (the only SQL), web (controller, filters, handler)
src/main/resources/schema.sql   database script (table, UNIQUE and CHECK constraints)
src/main/resources/static/      the UI (index.html, app.js, styles.css)
src/test/java/...               unit and integration tests (JUnit 6)
tests/features/CAL-3/           Gherkin feature files
tests/e2e/java/...              Cucumber step definitions and Playwright code (extra test source root)
scripts/                        build.ps1, run-local.ps1, test-e2e.ps1
.claude/AgentOutput/CAL-3/      workflow artifacts (requirements, architecture, design review, plan, notes)
```

## Documentation

The requirements, architecture, design review and implementation plan for CAL-3 are kept as Markdown in
`.claude/AgentOutput/CAL-3/`. Publishing the FRD, architecture, design and wireframes to Confluence has not
been done; it needs a separate explicit approval.
