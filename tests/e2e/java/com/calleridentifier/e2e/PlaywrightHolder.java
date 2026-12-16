package com.calleridentifier.e2e;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Playwright;

/**
 * One Playwright driver and one headless Chromium per test JVM (started lazily by Spring, closed on
 * context shutdown). Each scenario gets its own isolated browser context from {@link Hooks}.
 * Set the environment variable {@code E2E_HEADLESS=false} to watch the browser.
 */
public class PlaywrightHolder implements AutoCloseable {

    private final Playwright playwright;
    private final Browser browser;

    public PlaywrightHolder() {
        this.playwright = Playwright.create();
        boolean headless = !"false".equalsIgnoreCase(System.getenv("E2E_HEADLESS"));
        this.browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(headless));
    }

    public Browser browser() {
        return browser;
    }

    @Override
    public void close() {
        browser.close();
        playwright.close();
    }
}
