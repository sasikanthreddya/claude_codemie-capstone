package com.calleridentifier.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.calleridentifier.repository.ContactRepository;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

/**
 * Drives the real form through Playwright using the stable {@code data-testid} hooks, and uses
 * read-only database checks (never writes) to evidence what was stored (architecture P-14).
 */
public class ContactSteps {

    private static final String SAVE_API_PATH = "/api/contacts";

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private ContactRepository repository;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private ScenarioContext context;

    private Page page() {
        return context.page();
    }

    private Locator byTestId(String id) {
        return page().getByTestId(id);
    }

    private long storedContactCount() {
        return jdbc.sql("SELECT COUNT(*) FROM contacts").query(Long.class).single();
    }

    // ---- Given ----------------------------------------------------------------------------------

    @Given("the Add a contact form is open")
    public void theFormIsOpen() {
        page().navigate("http://127.0.0.1:" + port + "/");
        assertThat(byTestId("save-button")).isVisible();
    }

    @Given("a contact {string} named {string} was saved through the form")
    public void aContactWasSavedThroughTheForm(String number, String name) {
        save(number, name);
        assertThat(byTestId("status-message")).hasText("Contact saved");
    }

    // ---- When -----------------------------------------------------------------------------------

    @When("I save the number {string} with the name {string}")
    public void iSaveTheNumberWithTheName(String number, String name) {
        save(number, name);
    }

    private void save(String number, String name) {
        byTestId("phone-input").fill(number);
        byTestId("name-input").fill(name);
        context.rowCountBeforeLastSave = storedContactCount();
        // Wait for the API round trip so database assertions that follow cannot race the request.
        page().waitForResponse(
                response -> response.url().endsWith(SAVE_API_PATH) && "POST".equals(response.request().method()),
                () -> byTestId("save-button").click());
    }

    // ---- Then / And: UI -------------------------------------------------------------------------

    @Then("I see the success message {string}")
    public void iSeeTheSuccessMessage(String message) {
        assertThat(byTestId("status-message")).hasText(message);
        assertThat(byTestId("duplicate-message")).isHidden();
        assertThat(byTestId("error-message")).isHidden();
    }

    @Then("I see the duplicate message {string}")
    public void iSeeTheDuplicateMessage(String message) {
        assertThat(byTestId("duplicate-message")).hasText(message);
        assertThat(byTestId("status-message")).isHidden();
        assertThat(byTestId("error-message")).isHidden();
    }

    @Then("I see the number error {string}")
    public void iSeeTheNumberError(String message) {
        assertThat(byTestId("number-error")).hasText(message);
        assertThat(byTestId("phone-input")).hasAttribute("aria-invalid", "true");
    }

    @Then("I see the name error {string}")
    public void iSeeTheNameError(String message) {
        assertThat(byTestId("name-error")).hasText(message);
        assertThat(byTestId("name-input")).hasAttribute("aria-invalid", "true");
    }

    @And("I see no number error")
    public void iSeeNoNumberError() {
        assertThat(byTestId("number-error")).isHidden();
    }

    @And("I see no name error")
    public void iSeeNoNameError() {
        assertThat(byTestId("name-error")).isHidden();
    }

    @And("the form fields are empty")
    public void theFormFieldsAreEmpty() {
        assertThat(byTestId("phone-input")).hasValue("");
        assertThat(byTestId("name-input")).hasValue("");
    }

    @And("the form still shows the number {string} and the name {string}")
    public void theFormStillShows(String number, String name) {
        assertThat(byTestId("phone-input")).hasValue(number);
        assertThat(byTestId("name-input")).hasValue(name);
    }

    // ---- And: read-only database checks (P-14) --------------------------------------------------

    @And("the database holds the name {string} for the number {string}")
    public void theDatabaseHoldsTheName(String name, String number) {
        assertThat(repository.findNameByNumber(number)).contains(name);
    }

    @And("the database has no contact for the number {string}")
    public void theDatabaseHasNoContactFor(String number) {
        assertThat(repository.findNameByNumber(number)).isEmpty();
    }

    @And("the number of stored contacts is unchanged")
    public void theNumberOfStoredContactsIsUnchanged() {
        assertThat(context.rowCountBeforeLastSave).as("a save must have happened first").isGreaterThanOrEqualTo(0);
        assertThat(storedContactCount()).isEqualTo(context.rowCountBeforeLastSave);
    }
}
