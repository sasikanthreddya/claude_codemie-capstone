<#
.SYNOPSIS
  Runs the Gherkin features (tests/features/CAL-3 and tests/features/CAL-2) through Cucumber-JVM + Playwright (Chromium).
.DESCRIPTION
  Uses the Maven profile `e2e`. The app starts inside the test JVM on a random port. On the first run
  Playwright for Java downloads Chromium (needs network access and disk space). Reports are written
  to target\cucumber-reports\ (cucumber.html/json for CAL-3, cucumber-cal2.html/json for CAL-2); failure screenshots go to test-results\e2e\.
  Set E2E_HEADLESS=false to watch the browser. Exits with Maven's exit code.
#>
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

# Windows PowerShell 5.1 would turn Maven/JVM stderr warnings into terminating errors under 'Stop',
# so keep the default 'Continue' and judge success by the exit code only.
& mvn -B -P e2e clean test
exit $LASTEXITCODE
