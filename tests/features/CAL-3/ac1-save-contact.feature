@CAL-3 @AC-CAL3-1
Feature: Save a new contact (AC-CAL3-1)
  As a user
  I want to save a phone number together with a name
  So that the number can be looked up later (CAL-2)

  FR-003 ("a subsequent search returns the name") is evidenced here by a read-only database check
  after the UI save, because CAL-3 adds no lookup screen (architecture P-14). Each scenario uses its
  own numbers so scenarios do not depend on each other.

  Background:
    Given the Add a contact form is open

  @FR-001 @FR-002 @FR-003 @FR-006 @scenario-1
  Scenario: Save a valid number and name
    When I save the number "+91 98765-43211" with the name "Asha"
    Then I see the success message "Contact saved"
    And the form fields are empty
    And the database holds the name "Asha" for the number "9876543211"

  @BR-003 @scenario-7
  Scenario Outline: A number starting with any digit 0-5 is accepted
    When I save the number "<number>" with the name "<name>"
    Then I see the success message "Contact saved"
    And the database holds the name "<name>" for the number "<number>"

    Examples:
      | number     | name     |
      | 0123456701 | Zero     |
      | 5123456702 | Five     |

  @BR-005 @scenario-8
  Scenario: Two different numbers may share one name
    Given a contact "9876543221" named "Shared Name" was saved through the form
    When I save the number "9876543222" with the name "Shared Name"
    Then I see the success message "Contact saved"
    And the database holds the name "Shared Name" for the number "9876543221"
    And the database holds the name "Shared Name" for the number "9876543222"
