package com.calleridentifier.e2e;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;
import static io.cucumber.junit.platform.engine.Constants.PLUGIN_PROPERTY_NAME;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectDirectories;
import org.junit.platform.suite.api.Suite;

/**
 * Runs the Gherkin features in tests/features/CAL-2 (look up a caller's name) through Cucumber-JVM, Playwright
 * and the real application. Separate from {@link RunCucumberE2ETest} (CAL-3) so each story has its own report
 * files. Not part of the default {@code mvn verify}; run with {@code scripts/test-e2e.ps1} (Maven profile
 * {@code e2e}). Reports go to target/cucumber-reports/cucumber-cal2.*.
 */
@Suite
@IncludeEngines("cucumber")
@SelectDirectories("tests/features/CAL-2")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "com.calleridentifier.e2e")
@ConfigurationParameter(key = PLUGIN_PROPERTY_NAME,
        value = "pretty, html:target/cucumber-reports/cucumber-cal2.html, json:target/cucumber-reports/cucumber-cal2.json")
public class RunCucumberCal2E2ETest {
}
