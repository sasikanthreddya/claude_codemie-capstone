package com.calleridentifier.e2e;

import java.util.ArrayList;
import java.util.List;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;

/** Per-scenario state shared between hooks and step classes (Cucumber "cucumber-glue" scope). */
public class ScenarioContext {

    BrowserContext browserContext;
    Page page;

    /** Number of rows in the database immediately before the most recent Save click. */
    long rowCountBeforeLastSave = -1;

    /** Unexpected browser console errors / uncaught page errors (CSP violations show up here). */
    final List<String> browserErrors = new ArrayList<>();

    public Page page() {
        return page;
    }
}
