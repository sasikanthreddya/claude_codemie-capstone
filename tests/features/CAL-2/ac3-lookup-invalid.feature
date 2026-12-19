@CAL-2 @AC-CAL2-3
Feature: Look up a caller by phone number - invalid number (AC-3)
  As a user
  I want a clear message when what I typed is not a valid phone number
  So that I can correct it

  The invalid text is shown beside the field and is different from the "not found" outcome. No contact
  is stored by any scenario here (the database is shared by every scenario and by both runners), so
  there are no stored numbers in this file. The browser sends the raw text; the server decides; the
  "no search runs" guarantee for the database is proved by the unit and API tests.

  Background:
    Given the Caller Identifier page is open

  @FR-004 @BR-002 @BR-006 @NFR-003 @NFR-005 @scenario-outline
  Scenario Outline: A number that is not a valid 10-digit number is rejected
    When I search for the number "<searched>"
    Then I see the search number error "Please enter a valid phone number"
    And the search field shows "<searched>"
    And the search field has the focus
    And the number of stored contacts is unchanged by the search

    Examples:
      | searched     |
      |              |
      | 98765abc10   |
      | 987654321    |
      | 98765432101  |
      | +91          |
      | 919876543210 |
      | +91 12345    |

  @FR-004 @BR-002 @scenario-whitespace
  Scenario: A field containing only spaces is rejected
    When I search for the number "   "
    Then I see the search number error "Please enter a valid phone number"
    And the number of stored contacts is unchanged by the search
