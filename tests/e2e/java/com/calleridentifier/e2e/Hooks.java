package com.calleridentifier.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import com.microsoft.playwright.Page;

import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;

/** Opens an isolated browser context per scenario and cleans up, keeping a screenshot on failure. */
public class Hooks {

    private static final Path SCREENSHOT_DIR = Paths.get("test-results", "e2e");

    private final PlaywrightHolder playwright;
    private final ScenarioContext context;

    public Hooks(PlaywrightHolder playwright, ScenarioContext context) {
        this.playwright = playwright;
        this.context = context;
    }

    @Before
    public void openBrowserContext() {
        context.browserContext = playwright.browser().newContext();
        context.page = context.browserContext.newPage();
        context.page.setDefaultTimeout(10_000);
        context.page.onConsoleMessage(message -> {
            // A 4xx response to the API call is expected in negative scenarios and is logged by the
            // browser itself; anything else (CSP violations, script errors) is a real problem.
            if ("error".equals(message.type()) && !message.text().startsWith("Failed to load resource")) {
                context.browserErrors.add(message.text());
            }
        });
        context.page.onPageError(error -> context.browserErrors.add(error));
    }

    @After
    public void closeBrowserContext(Scenario scenario) throws Exception {
        try {
            Page page = context.page;
            if (scenario.isFailed() && page != null && !page.isClosed()) {
                Files.createDirectories(SCREENSHOT_DIR);
                String safeName = scenario.getName().replaceAll("[^A-Za-z0-9._-]+", "_");
                Path file = SCREENSHOT_DIR.resolve(safeName + ".png");
                byte[] png = page.screenshot(new Page.ScreenshotOptions().setPath(file));
                scenario.attach(png, "image/png", "failure screenshot");
            }
        } finally {
            if (context.browserContext != null) {
                context.browserContext.close();
            }
        }
        assertThat(context.browserErrors).as("browser console / page errors").isEmpty();
    }
}
