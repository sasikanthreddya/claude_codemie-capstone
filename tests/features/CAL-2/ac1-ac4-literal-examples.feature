@CAL-2 @AC-CAL2-1 @AC-CAL2-4
Feature: Look up a caller by phone number - the literal Jira examples (AC-1, AC-4)
  As a user
  I want to type a phone number and see the saved name
  So that I know who is calling

  The literal AC-1 example (9876543210 saved as "Ravi Kumar") and the literal AC-4 example
  (+91 98765-43210, which normalises to the same number) are used in exactly one scenario below. The
  e2e database is shared by every scenario and by both runners (CAL-2 and CAL-3) and the steps never
  delete rows, so each stored number belongs to one scenario only.

  Number registry for this file: 9876543210 (literal scenario), 9876500001 (trimmed name),
  0198765001 (first digit zero). Full registry: impl-plan.md section 5.

  Background:
    Given the Caller Identifier page is open

  @FR-001 @FR-002 @FR-005 @BR-001 @BR-004 @scenario-literal
  Scenario: The saved name is shown for the number as typed and for the +91 form
    Given a contact "9876543210" named "Ravi Kumar" was saved through the form
    When I search for the number "9876543210"
    Then I see the found name "Ravi Kumar"
    And the search field has the focus
    When I search for the number "+91 98765-43210"
    Then I see the found name "Ravi Kumar"
    And the search field has the focus

  @BR-005 @FR-002 @scenario-trimmed-name
  Scenario: The name is shown as it was stored, without the surrounding spaces typed when saving
    When I save the number "9876500001" with the name "  Asha  "
    Then I see the success message "Contact saved"
    When I search for the number "9876500001"
    Then I see the found name "Asha"

  @BR-003 @FR-002 @scenario-zero-start
  Scenario: A number whose first digit is 0 can be searched
    Given a contact "0198765001" named "Zero Start" was saved through the form
    When I search for the number "0198765001"
    Then I see the found name "Zero Start"
