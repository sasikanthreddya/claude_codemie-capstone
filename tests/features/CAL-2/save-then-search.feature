@CAL-2 @CAL-3 @AC-CAL3-1 @FR-003 @CR-001 @FR-007
Feature: Save a contact and then find it by searching (CAL-3 AC1 end to end, CR-001)
  As a user
  I want a contact I just saved to be found by the Search section
  So that I know saving and looking up use the same data

  CAL-3 FR-003 ("a subsequent search returns the name") was only evidenced at database level in
  CAL-3 because there was no search screen. This feature evidences it through the real UI. It does
  not edit any CAL-3 feature file. Whether CR-001 can be closed is a human decision.

  Number registry for this file: 9876500021.

  Background:
    Given the Caller Identifier page is open

  @scenario-save-then-search
  Scenario: A contact saved with a +91 number is found by its plain number
    When I save the number "+91 98765-00021" with the name "Meera Nair"
    Then I see the success message "Contact saved"
    When I search for the number "9876500021"
    Then I see the found name "Meera Nair"
    And I see the success message "Contact saved"
