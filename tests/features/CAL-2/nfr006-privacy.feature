@CAL-2 @NFR-006 @CR-003 @CR-004
Feature: A searched number is never placed in the address, the URL of a request or a cacheable response
  As a user
  I want the numbers I search for to stay out of browser history and logs
  So that personal data is not leaked

  Number registry for this file: 9876500031.

  Background:
    Given the Caller Identifier page is open
    And the browser records its network traffic

  @NFR-006a @NFR-006c @scenario-url-and-headers
  Scenario: A search and a save send the number in the request body only and are not cacheable
    Given a contact "9876500031" named "Privacy Check" was saved through the form
    When I search for the number "9876500031"
    Then I see the found name "Privacy Check"
    And the page address has no query string and does not contain "9876500031"
    And no request URL contains the number "9876500031"
    And the lookup was a POST to "/api/contacts/lookup" with no query string and with the number "9876500031" in its body
    And the response to the lookup has the header "Cache-Control" with the value "no-store"
    And the response to the save has the header "Cache-Control" with the value "no-store"

  @NFR-006b @ASM-8 @scenario-native-submit-blocked
  Scenario: A native form submission that bypasses the page script is blocked by the browser
    When the search form is submitted natively, bypassing the page script
    Then the browser refused the submission under the form-action policy
    And no POST was sent to the page address
