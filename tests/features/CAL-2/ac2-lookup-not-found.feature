@CAL-2 @AC-CAL2-2
Feature: Look up a caller by phone number - number not found (AC-2)
  As a user
  I want a clear message when no name is saved for a valid number
  So that I do not mistake "unknown" for an error

  Every scenario starts with a read-only check that the number is not stored (guard), because the
  e2e database is shared by every scenario and by both runners. Numbers come from the never-stored
  block 9876500090-9876500099, except the near-miss neighbour 9876500002 which is saved on purpose.

  Number registry for this file: 9876500090, 9876500091, 9876500092 (searched, never stored);
  9876500002 (stored as the neighbour of the near miss).

  Background:
    Given the Caller Identifier page is open

  @FR-003 @NFR-003 @scenario-unknown
  Scenario: A valid number with no saved contact says that no name was found
    Given the database has no contact for the number "9876500090"
    When I search for the number "9876500090"
    Then I see the not-found message "No name found for this number"
    And the search field shows "9876500090"
    And the search field has the focus
    And the number of stored contacts is unchanged by the search

  @FR-003 @FR-005 @scenario-unknown-formatted
  Scenario: A formatted valid number with no saved contact says that no name was found
    Given the database has no contact for the number "9876500091"
    When I search for the number "+91 98765-00091"
    Then I see the not-found message "No name found for this number"
    And the number of stored contacts is unchanged by the search

  @FR-003 @BR-004 @scenario-near-miss
  Scenario: A number that differs from a saved number by one digit does not match it
    Given a contact "9876500002" named "Neighbour" was saved through the form
    And the database has no contact for the number "9876500092"
    When I search for the number "9876500092"
    Then I see the not-found message "No name found for this number"
