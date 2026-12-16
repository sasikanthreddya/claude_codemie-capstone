@CAL-3 @AC-CAL3-2
Feature: Reject a number that already exists (AC-CAL3-2)
  As a user
  I want a clear message when I try to save a number that is already stored
  So that an existing contact is never overwritten

  Duplicates are decided on the normalised number only (BR-001, BR-002), never on the name.

  Scenario 9 of the architecture (simultaneous saves of the same number produce exactly one
  success) is deliberately NOT a UI scenario. It is covered at integration level by
  ConcurrentSaveIntegrationTest (src/test/java/com/calleridentifier/web) with parallel HTTP requests.

  Background:
    Given the Add a contact form is open

  @FR-004 @FR-006 @BR-001 @scenario-2
  Scenario: A formatted number and the plain number are the same contact
    Given a contact "+91 98765-43231" named "Asha" was saved through the form
    When I save the number "9876543231" with the name "Asha"
    Then I see the duplicate message "This number already exists"
    And the database holds the name "Asha" for the number "9876543231"
    And the number of stored contacts is unchanged

  @FR-004 @BR-002 @scenario-3
  Scenario: Same number with a different name does not overwrite the stored name
    Given a contact "9876543241" named "Asha" was saved through the form
    When I save the number "9876543241" with the name "Someone Else"
    Then I see the duplicate message "This number already exists"
    And the form still shows the number "9876543241" and the name "Someone Else"
    And the database holds the name "Asha" for the number "9876543241"
    And the number of stored contacts is unchanged
