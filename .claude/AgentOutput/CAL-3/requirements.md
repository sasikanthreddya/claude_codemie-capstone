# Requirements: CAL-3 — Add a new number and name to the database

## Jira Reference
- Key: CAL-3, Title: "Story 2: Add a new number and name to the database", Source: Atlassian Jira (site sasikanthreddy215.atlassian.net, project CAL), Status: To Do
- Parent Epic: CAL-1 "Calleridentifier"
- Related sibling story: CAL-2 "Story 1: Look up a caller's name by phone number" (read for consistency; CAL-2 and CAL-3 are two halves of one feature — save vs. lookup)
- Comments reviewed: none exist on CAL-3, CAL-2, or CAL-1.
- Human clarification received on 2026-12-16 resolving all material open questions from the Stage 1 draft except message wording (see Unresolved Questions).

## Business Objective and Scope
Objective: let a user persist a (phone number, name) pair so a later search (CAL-2) can resolve the number to a name.
In scope: save/create operation (UI-level), input validation, duplicate detection, success/error feedback.
Out of scope (for this story): editing or deleting an existing contact, bulk import, the search/lookup flow itself (CAL-2), storage technology choice (Stage 2).
Confirmed: this is a UI-level feature (a form/UI with a "Save" action), not an API-only or CLI-only requirement. Stage 2 architecture should design accordingly.

## Functional Requirements
- FR-001: The system shall accept a phone number and a name as input for a save action, via a UI. (Source: CAL-3 description, AC1; UI-level confirmed by human clarification)
- FR-002: On a valid number + non-empty name, the system shall persist the pair and display "Contact saved" (exact string, from Jira AC1). (Source: AC-CAL3-1)
- FR-003: After a successful save, searching for that number shall return the saved name. (Source: AC-CAL3-1; cross-referenced to CAL-2 AC1 lookup behavior)
- FR-004: If the normalized number already exists in the database, the system shall reject the save, display "This number already exists" (exact string, from Jira AC2), and must not overwrite the existing name — regardless of whether the newly submitted name matches or differs from the stored name. (Source: AC-CAL3-2; scope confirmed by human clarification, see BR-002)
- FR-005: If the number is invalid or the name is empty, the system shall display a message indicating which field to fix, and must not persist anything. (Source: AC-CAL3-3)
- FR-006 (Confirmed): Before validation/duplicate-check/storage, the number shall be normalized by stripping a leading "+91", spaces, and dashes — the same normalization rule as CAL-2 AC4 — so a number saved as "+91 98765-43210" and one saved as "9876543210" are treated as the same contact. Confirmed by human clarification on 2026-12-16 (previously a draft assumption).

## Non-Functional Requirements
- NFR-001: Not Found — no performance, concurrency, availability, or scale targets stated in CAL-1/CAL-2/CAL-3.
- NFR-002: Not Found — no explicit data-persistence/durability requirement stated (e.g., survive restart); Stage 2 architecture will need to decide this since the repo currently has no storage layer.
- NFR-003: Message channel is UI-level (confirmed). Exact wording for "Contact saved" and "This number already exists" is fixed (quoted verbatim in Jira AC1/AC2). Exact wording for the two field-specific invalid-save messages in AC-CAL3-3 remains flexible/Not Found — left as a minor, non-blocking open item for Stage 2/5 (see Unresolved Questions).

## Acceptance Criteria (traceable to Jira)
- AC-CAL3-1: Given a valid number and a non-empty name, when the user chooses "Save", then the system shows "Contact saved" AND a subsequent search for that number returns the name. (verbatim from Jira AC1)
- AC-CAL3-2: Given the number already exists, when the user tries to save it again, then the system shows "This number already exists" AND the existing name is not overwritten. (verbatim from Jira AC2)
- AC-CAL3-3: Given the number is invalid OR the name is empty, when the user chooses "Save", then the system shows a message indicating which field to fix, AND nothing is saved. (verbatim from Jira AC3)

## Business and Validation Rules
- BR-001 (Confirmed): A contact is uniquely identified by its normalized phone number only (per FR-006's normalization rule: strip "+91", spaces, dashes, then compare). Confirmed by human clarification — previously a draft assumption.
- BR-002 (Confirmed, revised): Duplicate-rejection applies unconditionally based on normalized-number match alone, independent of the submitted name. This includes the distinct case of resubmitting the same normalized number with a DIFFERENT name from the one on record: this is still treated as a duplicate under AC-CAL3-2 — reject the save, show "This number already exists", and do not overwrite the existing name. A plain resubmission of the same number with the same name follows the identical outcome. No update/edit path exists in this story.
- BR-003 (Confirmed): "Invalid number" for Save uses the SAME basic validation rule as CAL-2 (AC3): after normalization (strip "+91", spaces, dashes), the result must be a valid 10-digit numeric string. Empty, non-numeric characters (e.g., letters), or wrong length after normalization make it invalid. There is NO additional Indian-mobile leading-digit (6-9) constraint — any 10-digit numeric string after normalization is valid regardless of its first digit. Confirmed by human clarification — previously an open question.
- BR-004 (Confirmed): "Empty name" means a name field that is null, zero-length, or otherwise empty (already covered by AC-CAL3-3). Beyond non-emptiness there are NO further rules: no length limit, no character restriction, no case-sensitivity requirement. Any non-empty string is a valid name. Confirmed by human clarification — previously an open question/assumption.
- BR-005 (Confirmed): Name uniqueness is scoped to the normalized phone number only, never to name. Two different contacts (different numbers) may legitimately share the identical name. Confirmed by human clarification — previously open question #6.

## Error Scenarios and Edge Cases
- Empty/missing number and/or empty/missing name submitted together — which field-specific message wins, or are both reported? Still Not Found (not covered by the human clarification); treat as part of the remaining minor open item on exact message wording/behavior (Stage 2/5 to finalize).
- Number valid but already exists, resubmitted with a different name — confirmed handled per BR-002: rejected as a duplicate, existing name preserved, regardless of the new name's value.
- Name containing only whitespace — confirmed treated as empty under AC-CAL3-3 (BR-004's "non-empty" requirement); any string with visible characters is otherwise unrestricted (no length/character/case rules).
- Number normalized to 10 digits but starting with any digit (including 0-5) — confirmed VALID as long as it is exactly 10 numeric digits after normalization; no leading-digit constraint (BR-003).
- Concurrent save of the same number from two sessions (race condition) — Not Found; stack-dependent, defer to Stage 2/5.

## Dependencies and Constraints
- Depends on CAL-2's search function reusing the same stored/normalized number format, so AC-CAL3-1's "searching for that number returns the name" holds true end-to-end.
- No existing application code or storage layer exists in this repository yet (confirmed by repository inspection per CLAUDE.md section 18); Stage 2 must choose the stack/DB (e.g., SQLite) — this requirements document is written to be implementation/stack-agnostic beyond the confirmed UI-level scope.
- Confirmed UI-level feature: Stage 2 should design a UI (framework/channel such as web/desktop/mobile is still Stage 2's decision; only the UI-vs-API/CLI question is resolved here).

## Assumptions
None remaining as open assumptions. All items that were draft-stage assumptions (save-time normalization mirroring CAL-2 AC4, baseline "invalid number"/"empty name" interpretations, UI-level scope, name-uniqueness scope) have been confirmed by explicit human clarification on 2026-12-16 and are now stated as Confirmed requirements/rules above (FR-006, BR-001, BR-003, BR-004, BR-005, and the UI-level scope note).

## Unresolved Questions (non-blocking; may be finalized at Stage 2/5)
1. Exact wording/format for the two field-specific invalid-save messages in AC-CAL3-3 ("which field to fix") is not fixed by Jira text and was not answered by the human clarification — wording is flexible and can be finalized during implementation. The two success/duplicate messages ("Contact saved", "This number already exists") ARE fixed and must be used verbatim.
2. Behavior when BOTH number and name are invalid/empty in the same submission (single combined message vs. per-field messages) is not specified — left to Stage 2/5 design, consistent with the flexible wording in item 1.

All other open questions from the Stage 1 draft have been resolved by human clarification and incorporated above as Confirmed.

## Requirements Traceability Matrix
| Req ID | Jira AC | Description |
|---|---|---|
| FR-001, FR-002 | AC-CAL3-1 | Valid save → confirmation message |
| FR-003 | AC-CAL3-1 | Saved number becomes searchable (cross-ref CAL-2 AC1) |
| FR-004, BR-002, BR-005 | AC-CAL3-2 | Duplicate number rejected unconditionally (name-independent), no overwrite |
| FR-005, BR-003, BR-004 | AC-CAL3-3 | Invalid number (10-digit numeric after normalization, no prefix rule) or empty name rejected with field-specific message |
| FR-006, BR-001 | (Confirmed, cross-ref CAL-2 AC-4) | Normalization before compare/store |

## Approval Status
APPROVED by the user on 2026-12-16 (user message: "approved", in response to the orchestrator's Stage 1 approval request for this artifact). This approval covers the content of this requirements.md only. It does not approve Stage 2 (Architecture Design), which requires a separate explicit go-ahead, and it does not authorize any commit, push or PR action. Remaining non-blocking open items (field-error wording, both-fields-invalid behaviour, concurrent saves) are deferred to Stage 2/5.
