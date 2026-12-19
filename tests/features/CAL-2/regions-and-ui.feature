@CAL-2 @NFR-005
Feature: Search section behaviour - regions, keyboard, failures, accessibility and stale results
  As a user
  I want the Search section to behave predictably next to the Save form
  So that I never see an outdated or misleading result

  Every stored number belongs to one scenario (the e2e database is shared by every scenario and by
  both runners). Number registry for this file: 9876500041 (Enter key), 9876500042 (HTML name),
  9876500043 (accessibility), 9876500044 (stale: saved after a not-found search), 9876500045 and
  9876500046 (stale: found, then another number saved), 9876500047 (edit clears), 9876500049 (saved
  while a search is in flight). Searched but never stored: 9876500093, 9876500097.

  Background:
    Given the Caller Identifier page is open

  @FR-001 @scenario-enter-key
  Scenario: Pressing Enter in the search field runs the search
    Given a contact "9876500041" named "Enter Key" was saved through the form
    When I search for the number "9876500041" by pressing Enter
    Then I see the found name "Enter Key"
    And the search field has the focus

  @NFR-004 @scenario-failure
  Scenario: A server failure is reported as a failure, never as "not found"
    Given the lookup service answers every request with a 500 error
    And the database has no contact for the number "9876500093"
    When I search for the number "9876500093"
    Then I see the search failure message "Something went wrong. Please try again."
    And the search field shows "9876500093"
    And the search field has the focus

  @NFR-004 @scenario-xss
  Scenario: A saved name that looks like HTML is shown as text
    Given the browser records and dismisses any dialog
    And a contact "9876500042" named "<img src=x onerror=alert(1)>" was saved through the form
    When I search for the number "9876500042"
    Then I see the found name "<img src=x onerror=alert(1)>"
    And the found name contains no image element
    And no dialog was shown

  @NFR-005 @scenario-accessibility
  Scenario: The Search section is labelled and its states are exposed to assistive technology
    Then the search field is labelled "Phone number to look up"
    And the search field has no name attribute
    And both forms use the POST method
    And the found and not-found regions are status regions and the invalid and failure regions are alerts
    When I search for the number "98765abc10"
    Then I see the search number error "Please enter a valid phone number"
    And the search field has the focus
    Given a contact "9876500043" named "A11y Name" was saved through the form
    When I search for the number "9876500043"
    Then I see the found name "A11y Name"
    And the search field is not marked invalid
    And the search field has the focus

  @FR-007 @DR-008 @scenario-stale-not-found
  Scenario: A "not found" result is cleared when the same number is saved afterwards
    Given the database has no contact for the number "9876500044"
    When I search for the number "9876500044"
    Then I see the not-found message "No name found for this number"
    When I save the number "9876500044" with the name "Saved Late"
    Then I see the success message "Contact saved"
    And no search result region is shown

  @FR-007 @DR-008 @scenario-stale-found
  Scenario: A found result is cleared when another contact is saved
    Given a contact "9876500045" named "First Stale" was saved through the form
    When I search for the number "9876500045"
    Then I see the found name "First Stale"
    When I save the number "9876500046" with the name "Second Stale"
    Then I see the success message "Contact saved"
    And no search result region is shown

  @DR-008 @scenario-edit-clears
  Scenario: Editing the number clears the previous result
    Given a contact "9876500047" named "Edit Clears" was saved through the form
    When I search for the number "9876500047"
    Then I see the found name "Edit Clears"
    When I type "1" at the end of the search field
    Then no search result region is shown

  @DR-008 @scenario-in-flight
  Scenario: A search answer that arrives after a Save is ignored
    Given the database has no contact for the number "9876500097"
    And the first lookup response is being held back
    When I start a search for the number "9876500097" without waiting for the answer
    And I save the number "9876500049" with the name "Saved While Held"
    Then I see the success message "Contact saved"
    When the held lookup response is released
    Then no search result region is shown
    And I see the success message "Contact saved"
