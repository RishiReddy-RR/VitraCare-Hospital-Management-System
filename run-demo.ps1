$ErrorActionPreference = 'Stop'

$jarPath = Join-Path $PSScriptRoot 'target\hospital-management-system-1.0.0.jar'
if (-not (Test-Path -LiteralPath $jarPath)) {
    throw 'Packaged application not found. Run "mvn clean package" from the project directory first.'
}

$java = Get-Command java -ErrorAction Stop
$previousDemoMode = [Environment]::GetEnvironmentVariable('HMS_DEMO_MODE', 'Process')
[Environment]::SetEnvironmentVariable('HMS_DEMO_MODE', 'true', 'Process')
try {
    & $java.Source -jar $jarPath
    if ($LASTEXITCODE -ne 0) {
        throw "The application exited with code $LASTEXITCODE."
    }
}
finally {
    [Environment]::SetEnvironmentVariable('HMS_DEMO_MODE', $previousDemoMode, 'Process')
}
