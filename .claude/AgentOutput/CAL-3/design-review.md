# Design Review: CAL-3 — Add a new number and name to the database

## Document Control
- Jira: CAL-3 (Epic CAL-1; sibling story CAL-2)
- Stage: 3 — Design Review
- Inputs reviewed:
  - `.claude/AgentOutput/CAL-3/requirements.md` — approved 2026-12-16 ("approved")
  - `.claude/AgentOutput/CAL-3/architecture.md` — revision 2, approved 2026-12-16 ("yes approved p1-13"; P-14 via Q-5)
- Reviewer: design-review-agent, Stage 3, 2026-12-16
- **Approval Status: APPROVED (Stage 3) by the user on 2026-12-17.** Evidence: the earlier message "approved till now" (2026-12-16) was ambiguous, so on resume the user was asked to confirm and replied "1. Confirm Stage 3 approval." (2026-12-17). Scope: this design review only; no commit, push, PR, Jira or Confluence authorisation.
- This review did not modify `architecture.md`. No code, Jira, Confluence, or git actions were performed.

---

## 1. Method

Read `requirements.md` and `architecture.md` (revision 2) in full. Cross-checked every FR/BR/AC/NFR in requirements.md against architecture.md's own traceability matrix (section 16) and the component/data-flow/API/schema detail (sections 4–11), rather than re-deriving coverage from scratch, then looked specifically for: gaps the architecture's own traceability claims but does not actually support; inconsistencies between the UI/wireframes and the validation/message rules; security and error-handling completeness beyond what the architecture already self-flags; and whether the in-memory-H2 trade-off genuinely satisfies FR-002/FR-003/BR-001/BR-002 given its own caveats.

Per the task instructions, the already-acknowledged, explicitly-deferred assumptions A-1..A-7 and the Stage-5-verification items (H2 DDL syntax, `DuplicateKeyException` mapping, Spring Boot/Cucumber/Playwright version compatibility) are treated as accepted/deferred, not re-litigated as new blockers, unless a genuine additional gap was found underneath them.

---

## 2. Requirement Coverage Verification (PASSED)

Checked every requirement item against architecture.md section 16 and the supporting sections:

| Req | Verified mapped to | Verdict |
|---|---|---|
| FR-001 | C1 form + C3 `POST /api/contacts` (4.2, 8.6, 8.7, W1) | Pass |
| FR-002 | C4→C6 insert, exact string "Contact saved" in `Messages`, 201 body (8.6), W2 | Pass |
| FR-003 | C5 normalised storage + C6 `findNameByNumber`; evidenced in CAL-3 by a read-only DB check per user-confirmed Q-5/P-14, consistent with requirements.md's own statement that the search UI/flow is out of scope for CAL-3 | Pass — adequate for this story's scope |
| FR-004 | DB `UNIQUE (phone_number)` + `DuplicateKeyException`→409, insert-only repository (no UPDATE/MERGE) | Pass |
| FR-005 | C5 validators evaluated before any insert; C3 400 with per-field `errors`; C1 inline messages; W4/W5 | Pass |
| FR-006 | `PhoneNumber.normalize` order (8.3) applied before validate/duplicate-check/store | Pass |
| BR-001 | Identity = normalised number only, enforced by the UNIQUE index on the stored normalised column | Pass |
| BR-002 | Unconditional, name-independent: UNIQUE violation path does not inspect the submitted name at all; no update path exists in the codebase layout | Pass |
| BR-003 | `isValidNormalized` = `[0-9]{10}`, no leading-digit rule; table in 8.3 includes the `0123456789` case explicitly | Pass |
| BR-004 | `ContactName.validate` — null/empty/whitespace-only invalid, everything else valid, no length/char/case rule in app logic | Pass (see DR-3 below for the one tension already self-flagged by the architecture) |
| BR-005 | No UNIQUE/index on `name` | Pass |
| AC-CAL3-1/2/3 | Mapped 1:1 to the FR/BR rows above plus Gherkin scenarios 1–8 | Pass |
| NFR-001 | Explicitly Not Found in requirements; architecture states Not Applicable with a stated migration point (C6) | Pass (no target to violate) |
| NFR-002 | Not Found in requirements; architecture resolves it via explicit user direction (in-memory H2, P-8), labelled and risk-tracked (R-2) | Pass — see section 4 below for reviewer's independent check of this trade-off |
| NFR-003 | Two fixed strings used verbatim; field-wording left flexible in requirements and fixed by P-3 (approved) | Pass |
| Unresolved Q1 (field-message wording) | Resolved by P-3 (approved in revision 2) | Resolved |
| Unresolved Q2 (both-fields-invalid behaviour) | Resolved by P-4 (approved) | Resolved |
| Edge: concurrent save of same number | Resolved by DB-UNIQUE-as-sole-existence-check (P-5), with an integration test (scenario 9) | Pass |

No requirement, acceptance criterion, business rule, or edge case from requirements.md is unmapped in architecture.md. No AC is contradicted by the proposed design.

---

## 3. Findings

### DR-1 — Low — Testability / UI design completeness
- **Category:** Maintainability / Testability
- **Evidence:** architecture.md §8.7 states success is shown in a `role="status"` region and the duplicate message in a `role="alert"` region, but the stable test-hook list in the same section names only one hook for this area, `status-message` (alongside `phone-input`, `name-input`, `save-button`, `number-error`, `name-error`). It does not state whether success and duplicate reuse the same DOM node (with role/content swapped) or are two separate elements, and does not give the duplicate region its own `data-testid`.
- **Impact:** Ambiguous for Stage 5 implementation and for the Playwright step definitions in §12 (scenario 1 vs. scenarios 2/3 would need to assert on different things). Low risk of Stage 5 rework/flakiness if resolved inconsistently between the HTML and the step definitions, but it is a one-line clarification, not a structural issue.
- **Recommendation:** Before or during Stage 5, clarify in the low-level design (or let the implementer decide and record it in implementation-notes.md) whether `status-message` is a single element whose `role`/text changes, or add a second `data-testid` (e.g. `duplicate-message`) for the alert region. Either resolution is acceptable.
- **Status:** Risk, not a blocker. Recommend tracking as an explicit Stage 5 implementation decision rather than leaving it implicit.

### DR-2 — Low — Error-handling completeness
- **Category:** Error handling
- **Evidence:** architecture.md §8.2 adds `CHECK` constraints (`ck_contacts_phone_number`, `ck_contacts_name`) as defence-in-depth, and §8.5/§8.6 explicitly map only the UNIQUE-violation exception (H2 23505 → `DuplicateKeyException` → 409). No sentence anywhere states what happens if a CHECK constraint were ever violated at the DB layer (a different SQLSTATE, e.g. 23513) despite app-level validation normally preventing that from ever being reached.
- **Impact:** Low — because `PhoneNumber`/`ContactName` validation mirrors the CHECK constraints exactly, this path should be unreachable in normal operation. If it were ever hit (e.g. a future code change bypasses C5), the generic `GlobalExceptionHandler` catch-all (§8.6, "Unexpected error" → 500) would handle it safely (no stack trace leak, per §10), just not as a named, intentional case.
- **Recommendation:** Add one sentence to §8.6 or §10 stating explicitly that any constraint-violation exception other than the unique-key one falls through to the generic 500 "Unexpected error" path, so this is a documented decision rather than an implicit fallback. No design change needed, just an explicit statement.
- **Status:** Risk, not a blocker. Low severity; can be addressed as a documentation addition at Stage 4/5 without re-approving the whole architecture.

### DR-3 — Informational — Restating an already-self-flagged tension (no new finding)
- **Category:** Requirement coverage
- **Evidence:** architecture.md §8.6/§14.1 (P-9) and §15 (R-4) already identify that the 16 KB request-body cap could, in an extreme edge case, reject a name that BR-004 says has "no length limit." Architecture.md §18 records that P-9 was included in the blanket "yes approved p1-13" approval.
- **Impact:** Reviewer agrees this is a reasonable, already-approved trade-off: no realistic UI-entered name approaches 16 KB, and an unbounded request body is itself a resource-abuse risk that a UI-level story should guard against.
- **Recommendation:** None — already decided and approved. Recorded here only so the design review explicitly confirms it was checked and is not being silently re-opened.
- **Status:** Accepted / deferred. Not a blocker, not newly raised.

---

## 4. Specific check: does in-memory H2 adequately satisfy FR-002/FR-003 and BR-001/BR-002?

- **FR-002/FR-003 (save then search):** Within a single running JVM instance, the save path (insert on the UNIQUE normalised column) and the read path (`findNameByNumber` equality on the same column) are both verified mechanically by the architecture (§4.3, §8.5, §16) and are not affected by the storage being in-memory — in-memory H2 still enforces the UNIQUE constraint and still answers reads consistently with writes within the same process lifetime. The "save then search" requirement is about intra-session behaviour, which the design satisfies regardless of persistence. Requirements.md itself states no durability/restart requirement (NFR-002 explicitly "Not Found"), so the in-memory choice does not contradict any stated requirement — it is a legitimate, approved (P-8) design decision, already risk-tracked (R-2) with a clear migration point (datasource URL only, no code change) if persistence is later required. This reviewer finds no gap here beyond what architecture.md already discloses.
- **BR-001/BR-002 (uniqueness / no overwrite):** Enforced by a real DB-level UNIQUE constraint plus an insert-only repository with no UPDATE/MERGE/upsert anywhere in the proposed code (§5, §7.2, §8.5). This is correct under concurrency (decided by the database, not an app-level check-then-act race) and correct for the "same number, different name" case (BR-002's explicit unconditional-duplicate rule), independent of whether the DB is in-memory or on disk. No gap found.

Conclusion: the in-memory H2 choice is adequately justified for this story's explicitly-scoped requirements. The one real consequence (data loss on restart, R-2) is already disclosed, labelled as user-directed and accepted, and does not conflict with any stated FR/BR/AC — it only affects a scenario (CAL-2 lookup after a restart) that is explicitly out of scope for CAL-3 and is CAL-2's concern to handle in its own run.

---

## 5. Validation and UI consistency (BR-003/BR-004 and the UI-level requirement)

Checked that the validation rules are consistent end-to-end across requirements → domain logic → schema → UI → wireframes:
- BR-003 (10-digit numeric, no leading-digit rule) is implemented identically in `PhoneNumber.isValidNormalized` (§8.3) and the schema CHECK (§8.2), and the wireframe/test table explicitly includes the `0123456789` case (valid) to prove no leading-digit rule leaked in. Consistent.
- BR-004 (non-empty name, whitespace-only = empty, no other rule) is implemented identically in `ContactName.validate` (§8.3) and the schema CHECK (`CHAR_LENGTH(name) > 0`). Consistent. The one disclosed edge case (non-breaking space not treated as whitespace, R-10/A-7) is already flagged by the architecture, not newly found here.
- The UI-level requirement (confirmed in requirements.md as a hard scope decision) is reflected throughout: a real HTML form with a Save button (W1), `novalidate` plus server-only validation authority (§7.2 decision 4), and wireframes for every AC path (W2 success, W3 duplicate, W4 single field error, W5 both-fields error). Consistent with FR-001 and NFR-003.

No inconsistency found between the low-level design/wireframes and the validation rules.

---

## 6. Security, Integrations, Maintainability — reviewed, no new findings

- **Security (§10):** parameterised SQL only, `textContent`-only rendering, explicit CSP, no secrets required, no PII in logs, localhost-only bind by default, no auth — all consistent with a single-local-user scope (A-1) that requirements.md does not contradict. No new gap found beyond what §10/§15 (R-5) already discloses.
- **Integrations:** the only cross-story integration point is CAL-2's planned reuse of C5 (`PhoneNumber`, normalisation) and C6 (`findNameByNumber`), explicitly called out (§5 "CAL-2 seam", R-3). This is a reasonable, low-risk seam since CAL-2 is out of scope for this story and reuse is well-isolated to two small, pure/read-only components.
- **Maintainability:** clear layering (controller/service/domain/repository), no ORM overhead for a one-table app, sealed result types, single `Messages` class to avoid string drift — reviewed and reasonable for the stated scope. No concerns found.

---

## 7. Risks and assumptions already disclosed by architecture.md — reviewed, accepted/deferred, not re-opened as blockers

The following items from architecture.md §14.4 and §15 were reviewed and are judged reasonable to accept/defer as the architecture already proposes; this review does not add conditions beyond what is already stated:

| ID | Item | Reviewer disposition |
|---|---|---|
| R-1 / A-3 / A-4 | Cucumber-JVM / Playwright-for-Java / Boot-version compatibility, Chromium download | Accepted — genuinely unverifiable without running Stage 5; architecture already has a stated fallback (plain JUnit+Playwright) |
| R-2 / P-8 | In-memory data loss on restart | Accepted — user-directed, does not contradict any stated requirement (see section 4 above) |
| R-3 | Save/lookup normalisation drift risk between CAL-2/CAL-3 | Accepted — mitigated structurally by a single shared `PhoneNumber` class owned by CAL-3 |
| R-4 / P-9 | 16 KB cap vs. "no length limit" | Accepted — already approved (see DR-3) |
| R-5 / A-1 | No authentication | Accepted — single local user, explicitly scoped |
| R-6 | JSON type coercion for non-string `number` | Deferred to Stage 5 test, intended behaviour (reject) already specified |
| R-7 | `.gitignore` gaps (`target/`, `dist/`, H2 files, Playwright output) | Deferred to Stage 5, already an explicit action item in the architecture |
| R-8 | H2 lock-timeout → 503 instead of 409 under extreme concurrency | Accepted — rare, already covered by the planned parallel-request test |
| R-9 | Spring Boot 4.x line newness | Accepted — fallback to 3.x already stated |
| R-10 / A-7 | `Character.isWhitespace` NBSP edge case; H2 DDL/`DuplicateKeyException` mapping unverified | Accepted/deferred to Stage 5 verification, exactly as architecture.md already states |
| A-2, A-5, A-6 | Chromium-only coverage sufficient; emoji/non-Latin names valid and rendered verbatim; "PR-committed stage" = Stage 8 | Accepted/deferred, consistent with requirements (BR-004 places no restriction on name content) |

---

## 8. Unverified Areas (explicitly distinguished from passed review)

This review was a document/requirements-consistency review, not a code or runtime verification. The following remain genuinely unverified and are correctly deferred to Stage 5 per architecture.md itself (not newly identified here):
- H2 DDL syntax in §8.2 (`REGEXP_LIKE`, `GENERATED BY DEFAULT AS IDENTITY`) actually running without error.
- H2's unique-violation (23505) actually being translated to Spring's `DuplicateKeyException` by the chosen Spring Boot/JDBC version.
- Compatibility and resolvability from Maven Central of the chosen Spring Boot line with Cucumber-JVM and Playwright for Java.
- Actual Chromium download/availability in the execution environment.
- Actual behaviour of Jackson JSON binding for non-string `number`/`name` values (R-6).

These are correctly scoped to Stage 5 (Implementation) and Stage 7 (Verification) and are not design defects.

---

## 9. Overall Verdict

- **Blockers found: none.** Every FR, BR, AC, and NFR in the approved requirements.md is mapped to a concrete component, data flow, or schema element in the approved architecture.md, and no contradiction between the two documents was found.
- **True blockers:** None identified in this review. (There is no unblocking condition to state because no blocker was raised.)
- **Risks explicitly accepted/deferred (not blockers):** R-1 through R-10, A-1 through A-7, and P-9/DR-3, as itemised in section 7 above — all already disclosed by architecture.md and judged reasonable by this review without new conditions.
- **New findings raised by this review (both Low severity, both risks, not blockers):**
  - DR-1 (Low): UI test-hook ambiguity between the success and duplicate message regions — recommend an explicit one-line decision at Stage 4/5.
  - DR-2 (Low): Missing explicit statement of the fallback behaviour for a non-UNIQUE constraint violation — recommend a one-sentence documentation addition at Stage 4/5.
- **Requirement coverage:** Passed in full (section 2).
- **Design-change recommendations for the human to consider:** None material. DR-1 and DR-2 are documentation/clarification items that can be resolved inside Stage 5 implementation notes without amending `architecture.md`; this reviewer does not recommend editing `architecture.md` for either.

**This design-review.md is a DRAFT and has not been approved.** Per CLAUDE.md section 3 and this agent's own constraints, Stage 4 (Implementation Planning) must not begin until the user explicitly approves this document (or an updated version of it, if the user asks for changes to DR-1/DR-2 or anything else above).
