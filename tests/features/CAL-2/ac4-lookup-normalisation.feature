@CAL-2 @AC-CAL2-4
Feature: Look up a caller by phone number - spaces, dashes and +91 are ignored (AC-4)
  As a user
  I want to find a contact however I type the number
  So that formatting does not matter

  Each Examples row saves its own number through the real Save form, then searches for it in a
  different format. The database is shared by every scenario and by both runners, so no number is
  used by two rows.

  Number registry for this file (one stored number per row): 9876500011, 9876500012, 9876500013,
  9876500014, 9876500015, 9876500016 (saved as "+91 98765-00016"), 9198765432 (a number that itself
  starts with 91, so only one +91 prefix may be removed).

  Background:
    Given the Caller Identifier page is open

  @FR-005 @BR-001 @BR-003 @scenario-outline
  Scenario Outline: The same stored contact is found whatever the formatting
    Given a contact "<stored>" named "<name>" was saved through the form
    When I search for the number "<searched>"
    Then I see the found name "<name>"

    Examples:
      | stored          | searched        | name                  |
      | 9876500011      | 9876500011      | Plain Number          |
      | 9876500012      | 98765 00012     | Spaces In Search      |
      | 9876500013      | 98765-00013     | Dashes In Search      |
      | 9876500014      | +919876500014   | Plus 91 In Search     |
      | 9876500015      | +91 98765-00015 | Plus 91 Spaces Dashes |
      | +91 98765-00016 | 9876500016      | Saved Formatted       |
      | 9198765432      | +91 9198765432  | Prefix Removed Once   |
