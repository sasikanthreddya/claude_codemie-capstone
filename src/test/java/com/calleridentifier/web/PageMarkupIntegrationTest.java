package com.calleridentifier.web;

import static com.calleridentifier.web.ApiTestSupport.get;
import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Secondary, cheap string checks on the served page and script (DR-004). The Playwright DOM assertions in the
 * CAL-2 Gherkin features are the primary evidence for the browser behaviour.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PageMarkupIntegrationTest {

    @Value("${local.server.port}")
    int port;

    private String page() throws Exception {
        HttpResponse<String> r = get(port, "/");
        assertThat(r.statusCode()).isEqualTo(200);
        return r.body();
    }

    /** Returns the opening tag that contains the given id, tolerant of attribute order and line breaks. */
    private String tagWithId(String html, String id) {
        Matcher m = Pattern.compile("<[a-zA-Z0-9]+\\b[^>]*\\bid=\"" + Pattern.quote(id) + "\"[^>]*>", Pattern.DOTALL)
                .matcher(html);
        assertThat(m.find()).as("tag with id " + id).isTrue();
        return m.group();
    }

    @Test
    void searchSectionAndScriptsArePresent() throws Exception {
        String html = page();
        assertThat(html).contains("data-testid=\"search-input\"").contains("data-testid=\"search-button\"")
                .contains("src=\"search.js\"").contains("src=\"app.js\"");
        assertThat(html).contains("Phone number to look up").contains("Look up a caller");
    }

    @Test
    void cal3HooksAreStillPresent() throws Exception {
        String html = page();
        assertThat(html).contains("data-testid=\"save-button\"").contains("data-testid=\"phone-input\"")
                .contains("data-testid=\"name-input\"").contains("data-testid=\"status-message\"")
                .contains("data-testid=\"duplicate-message\"").contains("data-testid=\"error-message\"");
        assertThat(html).contains("id=\"contact-form\"").contains("id=\"phone\"").contains("id=\"name\"");
    }

    @Test
    void bothFormsPostAndTheSearchInputHasNoNameAttribute() throws Exception {
        String html = page();
        assertThat(tagWithId(html, "contact-form")).contains("method=\"post\"");
        assertThat(tagWithId(html, "search-form")).contains("method=\"post\"");
        assertThat(tagWithId(html, "search-phone")).doesNotContain("name=");
    }

    @Test
    void searchIdsAreDistinctFromSaveIds() throws Exception {
        String html = page();
        for (String id : new String[] {"search-form", "search-phone", "search", "search-invalid", "search-result",
                "search-not-found", "search-error"}) {
            // The leading space excludes data-testid="..." which ends in the same characters.
            assertThat(html.split(" id=\"" + Pattern.quote(id) + "\"", -1).length - 1).as("id " + id).isEqualTo(1);
        }
    }

    @Test
    void regionRolesMatchTheDesign() throws Exception {
        String html = page();
        assertThat(tagWithId(html, "search-result")).contains("role=\"status\"");
        assertThat(tagWithId(html, "search-not-found")).contains("role=\"status\"");
        assertThat(tagWithId(html, "search-invalid")).contains("role=\"alert\"");
        assertThat(tagWithId(html, "search-error")).contains("role=\"alert\"");
    }

    @Test
    void pageHasNoInlineStyleAndNoInlineScriptBody() throws Exception {
        String html = page();
        assertThat(html).doesNotContain(" style=");
        Matcher m = Pattern.compile("<script\\b[^>]*>(.*?)</script>", Pattern.DOTALL).matcher(html);
        int scripts = 0;
        while (m.find()) {
            scripts++;
            assertThat(m.group(1).trim()).as("inline script body").isEmpty();
        }
        assertThat(scripts).isEqualTo(2);
    }

    @Test
    void searchScriptIsServedAndAvoidsUnsafeDomApis() throws Exception {
        HttpResponse<String> r = get(port, "/search.js");

        assertThat(r.statusCode()).isEqualTo(200);
        assertThat(r.headers().firstValue("Content-Type").orElse("")).containsAnyOf("javascript", "ecmascript");
        assertThat(r.body()).doesNotContain("innerHTML").doesNotContain("insertAdjacentHTML")
                .doesNotContain("document.write").doesNotContain("eval(").doesNotContain("setAttribute('style'")
                .doesNotContain("setAttribute(\"style\"").doesNotContain(".style.");
        assertThat(r.body()).contains("textContent").contains("/api/contacts/lookup");
    }
}
