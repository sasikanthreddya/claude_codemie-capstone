# Caller Identifier

A small web application for saving a phone number together with a name and looking the name up again by
number. This repository implements **CAL-3: add a new number and name** and **CAL-2: look up a caller's name
by phone number** (Jira epic CAL-1).

- Back end: Spring Boot (Spring Web MVC) on Java 21, Maven, in-memory H2 database accessed with `JdbcClient`.
- Front end: one static HTML page with plain JavaScript, bundled in the same JAR (no separate front-end build).
  The page has two sections: **Add a contact** (CAL-3) and **Look up a caller** (CAL-2).
- Two API routes: `POST /api/contacts` (save) and `POST /api/contacts/lookup` (look up). There is no GET route
  for either, on purpose: a phone number is personal data and must never appear in a URL.

> **Warning: all data is lost when the application stops.** The database is in-memory H2 by design
> (user-directed decision recorded in the architecture). Every restart starts with an empty table. A lookup
> that answers "No name found for this number" can therefore mean either "never saved" or "lost on restart".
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

`mvn -B clean verify` covers the domain rules, the schema, the repository, the services, the HTTP API for save
and lookup (including parallel saves of the same number, error paths and the security headers) and the served
page markup. `scripts\test-e2e.ps1` runs the features in `tests/features/CAL-3/` (runner `RunCucumberE2ETest`)
and `tests/features/CAL-2/` (runner `RunCucumberCal2E2ETest`) against the real application and page; after
every UI save it also does a read-only database check of what was stored. Both runners share one in-memory
database and the steps never delete rows, so each stored number is used by one scenario only (the number
registry is in the feature descriptions). Reports go to `target\cucumber-reports\` (HTML and JSON:
`cucumber.*` for CAL-3, `cucumber-cal2.*` for CAL-2); screenshots of failed scenarios go to
`test-results\e2e\`. Both directories are git-ignored. Set the environment variable `E2E_HEADLESS=false` to
watch the browser.

## Build

```powershell
scripts\build.ps1
```

Runs `mvn -B clean package` (unit and integration tests included), then copies the executable JAR to
`dist\caller-identifier-<version>.jar` and writes `dist\BUILD-INFO.json` (version, git commit, UTC build
time). The JAR contains no secrets, `.env*` files, tests or workflow artifacts. `dist\` is git-ignored.

## Run locally

```powershell
scripts\run-local.ps1            # http://127.0.0.1:6062/
scripts\run-local.ps1 -Port 9090 # or set the SERVER_PORT environment variable
```

Open the printed address in a browser. To add a contact, enter a phone number and a name under **Add a
contact**, then press **Save**. To find a name, enter a phone number under **Look up a caller** and press
**Search** (or Enter).

## Configuration

Defaults are in `src/main/resources/application.properties` and can be overridden with environment
variables (Spring relaxed binding). There are no secrets and none are needed.

| Setting | Default | Override |
|---|---|---|
| Listen address | `127.0.0.1` | `SERVER_ADDRESS` |
| Port | `6062` | `SERVER_PORT` |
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
- Look up uses the same number rule as save, so `9876543210`, `98765 43210`, `98765-43210`, `+919876543210` and
  `+91 98765-43210` all find the same contact. There are three outcomes, each in its own place on the page:
  the saved name (as stored, that is trimmed); "No name found for this number" for a valid number nobody saved;
  and "Please enter a valid phone number" for an invalid one (empty, letters, wrong length, `+91` alone,
  `919876543210`). An invalid number is rejected before the database is queried. A lookup never changes data.
  A failure of the server is shown as "Something went wrong. Please try again.", never as "No name found".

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

`POST /api/contacts/lookup` with `Content-Type: application/json` and body `{"number": "..."}` (the raw text as
typed; the server normalises it).

| Status | Meaning | Body |
|---|---|---|
| 200 | Found | `{"found":true,"name":"Ravi Kumar"}` |
| 200 | Valid number, nobody saved | `{"found":false,"message":"No name found for this number"}` |
| 400 | Invalid number (also a missing, `null` or non-string `number`) or malformed JSON | `{"code":"VALIDATION_ERROR","message":"Please enter a valid phone number"}` or `{"code":"BAD_REQUEST",...}` |
| 413, 415 | Body larger than 16 KB; content type is not JSON | as for save |
| 503, 500 | Database busy or unavailable; anything unexpected | as for save; never reported as "not found" |

`GET` on the lookup path is not a route (it returns 404 or 405 and never a name). All responses to requests whose
decoded path (percent-encoding and `;` path parameters removed) is under `/api/` carry `Cache-Control: no-store`;
`/api` and case variants such as `/API/...` return 404 without it and carry no personal data. The
Content-Security-Policy includes `form-action 'none'`, because both forms are submitted by script, never natively.

## Known limitations

- Data is not persisted (see the warning above), so a lookup after a restart finds nothing until contacts are
  added again; "No name found for this number" cannot tell that apart from "never saved".
- The lookup can tell whether a number is stored, so anyone who can reach the server could try numbers one
  after another. There is no authentication, no rate limit and no Host-header check (accepted for now, design
  review DR-001): this is acceptable only while the server listens on `127.0.0.1` on a machine you control and
  holds no real personal data. Revisit it if the bind address changes, the machine is shared, or real personal
  data is stored.
- Request bodies are limited to 16 KB, so an absurdly long name is rejected with 413 even though the
  requirements set no length limit (documented trade-off DR-3).
- A non-breaking space (U+00A0) is not treated as whitespace: it is not stripped from numbers (so such a number
  is invalid, in a search too: pasting a number that contains one gives "Please enter a valid phone number") and
  a name made only of non-breaking spaces counts as non-empty. The same holds for an en dash (U+2013) in place of
  a hyphen.
- Troubleshooting: a database constraint failure that is *not* a duplicate (for example a CHECK failure) is
  never reported as "This number already exists". It returns a generic 500 `INTERNAL_ERROR`; the server log
  shows only the exception class names. The API validation mirrors the CHECK constraints, so this should be
  unreachable through the API (DR-2).

## How save and lookup stay consistent

Lookup reuses `com.calleridentifier.domain.PhoneNumber` (`normalize`, `isValidNormalized`) and
`ContactRepository.findNameByNumber`, so that save and lookup can never normalise numbers differently.

## Project layout

```
pom.xml                         Maven build (Spring Boot 4.2.0, Java 21)
src/main/java/...               domain, service, repository (the only SQL), web (controllers, filters, handler)
src/main/resources/schema.sql   database script (table, UNIQUE and CHECK constraints)
src/main/resources/static/      the UI (index.html, app.js for Save, search.js for Look up, styles.css)
src/test/java/...               unit and integration tests (JUnit 6)
tests/features/CAL-3/           Gherkin feature files for saving
tests/features/CAL-2/           Gherkin feature files for looking up
tests/e2e/java/...              Cucumber step definitions and Playwright code (extra test source root)
scripts/                        build.ps1, run-local.ps1, test-e2e.ps1
.claude/AgentOutput/CAL-3/      workflow artifacts for CAL-3 (requirements, architecture, design review, plan, notes)
.claude/AgentOutput/CAL-2/      workflow artifacts for CAL-2
```

## Documentation

The requirements, architecture, design review and implementation plan for each story are kept as Markdown in
`.claude/AgentOutput/<run id>/` (`CAL-3`, `CAL-2`). Publishing the FRD, architecture, design and wireframes to
Confluence for CAL-2 has not been done; it needs a separate explicit approval.
