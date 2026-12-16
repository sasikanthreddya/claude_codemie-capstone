<#
.SYNOPSIS
  Builds the Caller Identifier executable JAR and copies it to dist/ with BUILD-INFO.json.
.DESCRIPTION
  Runs `mvn -B clean package` (unit and integration tests included; the browser-based e2e suite is
  separate, see scripts/test-e2e.ps1), then copies target/caller-identifier-<version>.jar to dist/ and
  writes dist/BUILD-INFO.json (version, git commit, UTC build time). No secrets are read or written.
  Requires JDK 21 and Maven on PATH. Exits non-zero on any failure.
#>
$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

[xml]$pom = Get-Content -LiteralPath (Join-Path $root 'pom.xml')
$artifactId = $pom.project.artifactId
$version = $pom.project.version
if (-not $artifactId -or -not $version) {
    throw 'Could not read artifactId/version from pom.xml'
}

Write-Host "Building $artifactId $version ..."
# Windows PowerShell 5.1 turns any stderr output of a native command into a terminating error under
# 'Stop' (Maven/JVM print harmless warnings to stderr), so judge success by the exit code only.
$ErrorActionPreference = 'Continue'
& mvn -B clean package
$mvnExit = $LASTEXITCODE
$ErrorActionPreference = 'Stop'
if ($mvnExit -ne 0) {
    throw "mvn clean package failed with exit code $mvnExit"
}

$jarName = "$artifactId-$version.jar"
$jar = Join-Path $root "target\$jarName"
if (-not (Test-Path -LiteralPath $jar)) {
    throw "Expected build output not found: $jar"
}

$dist = Join-Path $root 'dist'
New-Item -ItemType Directory -Force -Path $dist | Out-Null
Copy-Item -LiteralPath $jar -Destination (Join-Path $dist $jarName) -Force

$commit = 'unknown'
try {
    $sha = (& git rev-parse HEAD 2>$null)
    if ($LASTEXITCODE -eq 0 -and $sha) { $commit = $sha.Trim() }
} catch { }

$info = [ordered]@{
    name         = $artifactId
    version      = $version
    artifact     = $jarName
    gitCommit    = $commit
    builtAtUtc   = (Get-Date).ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ssZ')
}
$info | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $dist 'BUILD-INFO.json') -Encoding utf8

Write-Host "Done: dist\$jarName and dist\BUILD-INFO.json"
