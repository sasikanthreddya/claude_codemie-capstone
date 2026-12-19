<#
.SYNOPSIS
  Runs the packaged Caller Identifier JAR from dist/ on this machine.
.DESCRIPTION
  Default address is 127.0.0.1:6062 (loopback only; the app has no authentication). Override the port
  with -Port or the SERVER_PORT environment variable. Data is held in memory and is lost when the
  process stops. Run scripts\build.ps1 first.
#>
param(
    [string]$Port
)
$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
$jar = Get-ChildItem -LiteralPath (Join-Path $root 'dist') -Filter 'caller-identifier-*.jar' -ErrorAction SilentlyContinue |
    Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (-not $jar) {
    throw 'No JAR found in dist\. Run scripts\build.ps1 first.'
}

if ($Port) { $env:SERVER_PORT = $Port }
# The fallback must match server.port in src/main/resources/application.properties (it can drift).
$shownPort = if ($env:SERVER_PORT) { $env:SERVER_PORT } else { '6062' }
Write-Host "Starting $($jar.Name) on http://127.0.0.1:$shownPort/ (Ctrl+C to stop; data is lost on exit)"

$ErrorActionPreference = 'Continue'   # JVM warnings on stderr must not abort the run
& java -jar $jar.FullName
exit $LASTEXITCODE
