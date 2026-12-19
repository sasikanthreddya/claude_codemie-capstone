package com.calleridentifier.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.Route;

import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

/**
 * Steps for the CAL-2 Search section. Uses the stable {@code data-testid} hooks and keeps its own
 * per-scenario state (Cucumber creates one instance per scenario), so {@link ScenarioContext}, {@link Hooks}
 * and {@link ContactSteps} are not edited. Step texts are all distinct from {@link ContactSteps}.
 */
public class SearchSteps {

    private static final String LOOKUP_ROUTE = "**/api/contacts/lookup";
    private static final String LOOKUP_PATH = "/api/contacts/lookup";
    private static final String SAVE_PATH = "/api/contacts";
    private static final String[] SEARCH_REGIONS =
            {"search-result", "search-not-found", "search-invalid", "search-error"};
    private static final String[] SAVE_REGIONS = {"status-message", "duplicate-message", "error-message"};

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private ScenarioContext context;

    private long rowsBeforeSearch = -1;

    private final List<String[]> requests = new CopyOnWriteArrayList<>(); // {method, url, postData}
    private final List<Response> responses = new CopyOnWriteArrayList<>();
    private final List<String> dialogs = new CopyOnWriteArrayList<>();
    private final AtomicReference<Route> heldRoute = new AtomicReference<>();
    private boolean cspViolationSeen;
    private String urlBeforeNativeSubmit;

    private Page page() {
        return context.page();
    }

    private Locator byTestId(String id) {
        return page().getByTestId(id);
    }

    private long storedContactCount() {
        return jdbc.sql("SELECT COUNT(*) FROM contacts").query(Long.class).single();
    }

    private static boolean isLookupPost(Response response) {
        return response.url().endsWith(LOOKUP_PATH) && "POST".equals(response.request().method());
    }

    private void assertOnlySearchRegionVisible(String visible) {
        for (String region : SEARCH_REGIONS) {
            if (region.equals(visible)) {
                assertThat(byTestId(region)).isVisible();
            } else {
                assertThat(byTestId(region)).isHidden();
            }
        }
    }

    // ---- Given ----------------------------------------------------------------------------------

    @Given("the Caller Identifier page is open")
    public void thePageIsOpen() {
        page().navigate("http://127.0.0.1:" + port + "/");
        assertThat(byTestId("save-button")).isVisible();
        assertThat(byTestId("search-button")).isVisible();
    }

    @Given("the browser records its network traffic")
    public void theBrowserRecordsItsNetworkTraffic() {
        page().onRequest(request -> requests.add(new String[] {request.method(), request.url(), request.postData()}));
        page().onResponse(responses::add);
    }

    @Given("the browser records and dismisses any dialog")
    public void theBrowserRecordsAndDismissesAnyDialog() {
        page().onDialog(dialog -> {
            dialogs.add(dialog.message());
            dialog.dismiss();
        });
    }

    @Given("the lookup service answers every request with a 500 error")
    public void theLookupServiceAnswersWith500() {
        page().route(LOOKUP_ROUTE, route -> route.fulfill(new Route.FulfillOptions().setStatus(500)
                .setContentType("application/json")
                .setBody("{\"code\":\"INTERNAL_ERROR\",\"message\":\"Unexpected error. Please try again.\"}")));
    }

    @Given("the first lookup response is being held back")
    public void theFirstLookupResponseIsBeingHeldBack() {
        page().route(LOOKUP_ROUTE, route -> {
            if (!heldRoute.compareAndSet(null, route)) {
                route.resume();
            }
        });
    }

    // ---- When -----------------------------------------------------------------------------------

    @When("I search for the number {string}")
    public void iSearchForTheNumber(String number) {
        byTestId("search-input").fill(number);
        rowsBeforeSearch = storedContactCount();
        page().waitForResponse(SearchSteps::isLookupPost, () -> byTestId("search-button").click());
    }

    @When("I search for the number {string} by pressing Enter")
    public void iSearchForTheNumberByPressingEnter(String number) {
        byTestId("search-input").fill(number);
        rowsBeforeSearch = storedContactCount();
        page().waitForResponse(SearchSteps::isLookupPost, () -> byTestId("search-input").press("Enter"));
    }

    @When("I start a search for the number {string} without waiting for the answer")
    public void iStartASearchWithoutWaiting(String number) {
        byTestId("search-input").fill(number);
        byTestId("search-button").click();
        assertThat(byTestId("search-button")).isDisabled();
        for (int i = 0; i < 100 && heldRoute.get() == null; i++) {
            page().waitForTimeout(50);
        }
        assertThat(heldRoute.get()).as("the lookup request was intercepted and held").isNotNull();
    }

    @When("the held lookup response is released")
    public void theHeldLookupResponseIsReleased() {
        Route route = heldRoute.get();
        page().unroute(LOOKUP_ROUTE);
        page().waitForResponse(SearchSteps::isLookupPost, route::resume);
        // The button is re-enabled only after the page script has finished handling that response.
        assertThat(byTestId("search-button")).isEnabled();
    }

    @When("I type {string} at the end of the search field")
    public void iTypeAtTheEndOfTheSearchField(String text) {
        byTestId("search-input").pressSequentially(text);
    }

    @When("the search form is submitted natively, bypassing the page script")
    public void theSearchFormIsSubmittedNatively() {
        urlBeforeNativeSubmit = page().url();
        page().evaluate("() => HTMLFormElement.prototype.submit.call(document.getElementById('search-form'))");
        for (int i = 0; i < 100 && !cspViolationSeen; i++) {
            // The browser reports the blocked submission as a console error; it is expected here, so it is
            // moved out of the list that Hooks treats as a failure.
            if (context.browserErrors.removeIf(message -> message.contains("form-action"))) {
                cspViolationSeen = true;
            } else {
                page().waitForTimeout(50);
            }
        }
    }

    // ---- Then: search outcome regions -----------------------------------------------------------

    @Then("I see the found name {string}")
    public void iSeeTheFoundName(String name) {
        assertThat(byTestId("search-result")).hasText(name);
        assertOnlySearchRegionVisible("search-result");
    }

    @Then("I see the not-found message {string}")
    public void iSeeTheNotFoundMessage(String message) {
        assertThat(byTestId("search-not-found")).hasText(message);
        assertOnlySearchRegionVisible("search-not-found");
    }

    @Then("I see the search number error {string}")
    public void iSeeTheSearchNumberError(String message) {
        assertThat(byTestId("search-invalid")).hasText(message);
        assertOnlySearchRegionVisible("search-invalid");
        assertThat(byTestId("search-input")).hasAttribute("aria-invalid", "true");
        assertThat(byTestId("search-input")).hasAttribute("aria-describedby", "search-invalid");
    }

    @Then("I see the search failure message {string}")
    public void iSeeTheSearchFailureMessage(String message) {
        assertThat(byTestId("search-error")).hasText(message);
        assertOnlySearchRegionVisible("search-error");
    }

    @And("no search result region is shown")
    public void noSearchResultRegionIsShown() {
        assertOnlySearchRegionVisible("none");
    }

    @And("the search field is not marked invalid")
    public void theSearchFieldIsNotMarkedInvalid() {
        assertThat(byTestId("search-input")).not().hasAttribute("aria-invalid", "true");
        assertThat(byTestId("search-input")).not().hasAttribute("aria-describedby", "search-invalid");
    }

    @And("the search field shows {string}")
    public void theSearchFieldShows(String value) {
        assertThat(byTestId("search-input")).hasValue(value);
    }

    @And("the search field has the focus")
    public void theSearchFieldHasTheFocus() {
        assertThat(byTestId("search-input")).isFocused();
    }

    @And("the number of stored contacts is unchanged by the search")
    public void theNumberOfStoredContactsIsUnchangedBySearch() {
        assertThat(rowsBeforeSearch).as("a search must have happened first").isGreaterThanOrEqualTo(0);
        assertThat(storedContactCount()).isEqualTo(rowsBeforeSearch);
    }

    @And("the Save form regions show nothing")
    public void theSaveFormRegionsShowNothing() {
        for (String region : SAVE_REGIONS) {
            assertThat(byTestId(region)).isHidden();
        }
    }

    // ---- Then: accessibility and markup ---------------------------------------------------------

    @Then("the search field is labelled {string}")
    public void theSearchFieldIsLabelled(String label) {
        assertThat(page().getByLabel(label, new Page.GetByLabelOptions().setExact(true)))
                .hasAttribute("data-testid", "search-input");
    }

    @And("the search field has no name attribute")
    public void theSearchFieldHasNoNameAttribute() {
        Object hasName = byTestId("search-input").evaluate("el => el.hasAttribute('name')");
        assertThat(hasName).isEqualTo(Boolean.FALSE);
    }

    @And("both forms use the POST method")
    public void bothFormsUseThePostMethod() {
        assertThat(page().locator("#contact-form")).hasAttribute("method", "post");
        assertThat(page().locator("#search-form")).hasAttribute("method", "post");
    }

    @And("the found and not-found regions are status regions and the invalid and failure regions are alerts")
    public void theRegionRolesAreCorrect() {
        assertThat(byTestId("search-result")).hasAttribute("role", "status");
        assertThat(byTestId("search-not-found")).hasAttribute("role", "status");
        assertThat(byTestId("search-invalid")).hasAttribute("role", "alert");
        assertThat(byTestId("search-error")).hasAttribute("role", "alert");
    }

    // ---- Then: XSS ------------------------------------------------------------------------------

    @And("the found name contains no image element")
    public void theFoundNameContainsNoImageElement() {
        assertThat(page().locator("[data-testid=search-result] img")).hasCount(0);
        assertThat(page().locator("img")).hasCount(0);
    }

    @And("no dialog was shown")
    public void noDialogWasShown() {
        // Give a would-be onerror handler time to fire before asserting.
        page().waitForTimeout(300);
        assertThat(dialogs).isEmpty();
    }

    // ---- Then: privacy (NFR-006) ----------------------------------------------------------------

    @Then("the page address has no query string and does not contain {string}")
    public void thePageAddressHasNoQueryString(String number) {
        String url = page().url();
        assertThat(url).doesNotContain("?").doesNotContain("#").doesNotContain(number);
    }

    @And("no request URL contains the number {string}")
    public void noRequestUrlContainsTheNumber(String number) {
        assertThat(requests).isNotEmpty();
        for (String[] request : requests) {
            assertThat(request[1]).as("URL of " + request[0]).doesNotContain(number);
        }
    }

    @And("the lookup was a POST to {string} with no query string and with the number {string} in its body")
    public void theLookupWasAPostWithTheNumberInTheBody(String path, String number) {
        List<String[]> lookups = requests.stream().filter(r -> r[1].endsWith(path)).toList();
        assertThat(lookups).as("requests to " + path).hasSize(1);
        String[] lookup = lookups.get(0);
        assertThat(lookup[0]).isEqualTo("POST");
        assertThat(lookup[1]).doesNotContain("?");
        assertThat(lookup[2]).contains(number);
    }

    @And("the response to the lookup has the header {string} with the value {string}")
    public void theLookupResponseHasHeader(String header, String value) {
        assertThat(lastResponse(LOOKUP_PATH).headers().get(header.toLowerCase())).isEqualTo(value);
    }

    @And("the response to the save has the header {string} with the value {string}")
    public void theSaveResponseHasHeader(String header, String value) {
        assertThat(lastResponse(SAVE_PATH).headers().get(header.toLowerCase())).isEqualTo(value);
    }

    private Response lastResponse(String path) {
        Predicate<Response> match = r -> r.url().endsWith(path) && "POST".equals(r.request().method());
        List<Response> matching = responses.stream().filter(match).toList();
        assertThat(matching).as("responses recorded for POST " + path).isNotEmpty();
        return matching.get(matching.size() - 1);
    }

    @Then("the browser refused the submission under the form-action policy")
    public void theBrowserRefusedTheSubmission() {
        assertThat(cspViolationSeen).as("a form-action CSP violation was reported by the browser").isTrue();
        assertThat(page().url()).isEqualTo(urlBeforeNativeSubmit);
    }

    @And("no POST was sent to the page address")
    public void noPostWasSentToThePageAddress() {
        String pageUrl = "http://127.0.0.1:" + port + "/";
        for (String[] request : requests) {
            assertThat("POST".equals(request[0]) && request[1].equals(pageUrl))
                    .as("a native POST to the page address").isFalse();
        }
    }
}
