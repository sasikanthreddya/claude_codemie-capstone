@CAL-3 @AC-CAL3-3
Feature: Reject invalid input with a message naming the field (AC-CAL3-3)
  As a user
  I want to be told which field to fix when the number or name is invalid
  So that nothing wrong is saved

  The wording of the field messages is flexible in the requirements (NFR-003); the approved wording
  is "Phone number: enter a valid 10-digit number" and "Name: enter a name" (architecture P-3).
  When both fields are invalid both messages are shown together (P-4).

  Background:
    Given the Add a contact form is open

  @FR-005 @BR-003 @scenario-4
  Scenario Outline: An invalid number shows the number message and nothing is saved
    When I save the number "<number>" with the name "Asha"
    Then I see the number error "Phone number: enter a valid 10-digit number"
    And I see no name error
    And the number of stored contacts is unchanged
    And the form still shows the number "<number>" and the name "Asha"

    Examples:
      | reason                      | number       |
      | letters                     | 98765abc10   |
      | 9 digits                    | 987654321    |
      | 11 digits                   | 98765432101  |
      | empty                       |              |
      | 91 prefix without plus sign | 919876543210 |

  @FR-005 @BR-004 @scenario-5
  Scenario: An empty name shows the name message and nothing is saved
    When I save the number "9876543251" with the name ""
    Then I see the name error "Name: enter a name"
    And I see no number error
    And the database has no contact for the number "9876543251"
    And the number of stored contacts is unchanged

  @FR-005 @BR-004 @scenario-5
  Scenario: A whitespace-only name is treated as empty and nothing is saved
    When I save the number "9876543252" with the name "   "
    Then I see the name error "Name: enter a name"
    And I see no number error
    And the database has no contact for the number "9876543252"
    And the number of stored contacts is unchanged

  @FR-005 @P-4 @scenario-6
  Scenario: Both fields invalid shows both messages
    When I save the number "" with the name "   "
    Then I see the number error "Phone number: enter a valid 10-digit number"
    And I see the name error "Name: enter a name"
    And the number of stored contacts is unchanged
