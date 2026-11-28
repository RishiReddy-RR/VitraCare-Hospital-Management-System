$ErrorActionPreference = 'Stop'

$jarPath = Join-Path $PSScriptRoot 'target\hospital-management-system-1.0.0.jar'
if (-not (Test-Path -LiteralPath $jarPath -PathType Leaf)) {
    throw 'Packaged application not found. Build it with "mvn clean package" from the project directory.'
}

$javaCommand = Get-Command java -CommandType Application -ErrorAction SilentlyContinue |
    Select-Object -First 1
$javaPath = if ($null -ne $javaCommand) { $javaCommand.Source } else { $null }
if ([string]::IsNullOrWhiteSpace($javaPath) -and -not [string]::IsNullOrWhiteSpace($env:JAVA_HOME)) {
    $javaHomePath = Join-Path $env:JAVA_HOME 'bin\java.exe'
    if (Test-Path -LiteralPath $javaHomePath -PathType Leaf) {
        $javaPath = $javaHomePath
    }
}
if ([string]::IsNullOrWhiteSpace($javaPath)) {
    throw 'Java 21 or later was not found. Install a JDK and add java.exe to PATH or set JAVA_HOME.'
}

$previousErrorActionPreference = $ErrorActionPreference
try {
    $ErrorActionPreference = 'Continue'
    $javaVersionOutput = & $javaPath -version 2>&1 | Out-String
    $javaVersionExitCode = $LASTEXITCODE
}
finally {
    $ErrorActionPreference = $previousErrorActionPreference
}
if ($javaVersionExitCode -ne 0 -or $javaVersionOutput -notmatch 'version\s+"(?<major>\d+)(?:\.(?<minor>\d+))?') {
    throw 'Could not determine the Java version. Install a working JDK 21 or later.'
}
$javaMajor = [int]$Matches['major']
if ($javaMajor -eq 1) {
    $javaMajor = [int]$Matches['minor']
}
if ($javaMajor -lt 21) {
    throw "Java 21 or later is required; found Java $javaMajor."
}

$configNames = @('HMS_DB_URL', 'HMS_DB_USER', 'HMS_DEMO_MODE', 'HMS_DB_SSL_MODE')
$previousConfig = @{}
foreach ($name in $configNames) {
    $previousConfig[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
}
$passwordAlreadyAvailable = -not [string]::IsNullOrWhiteSpace($env:HMS_DB_PASSWORD)
$previousPassword = if (-not $passwordAlreadyAvailable) {
    [Environment]::GetEnvironmentVariable('HMS_DB_PASSWORD', 'Process')
} else {
    $null
}
$passwordWasPrompted = $false

try {
    $env:HMS_DB_URL = 'jdbc:mysql://localhost:3306/hospital_management?allowPublicKeyRetrieval=true'
    $env:HMS_DB_USER = 'hms_app'
    $env:HMS_DEMO_MODE = 'false'
    # TLS is disabled only for this fixed localhost development connection.
    # Never use this setting for a remote database or production deployment.
    $env:HMS_DB_SSL_MODE = 'DISABLED'

    if (-not $passwordAlreadyAvailable) {
        $securePassword = Read-Host 'MySQL password for hms_app (input hidden)' -AsSecureString
        if ($securePassword.Length -eq 0) {
            throw 'The MySQL application password cannot be empty.'
        }

        $passwordPointer = [IntPtr]::Zero
        try {
            $passwordPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)
            $env:HMS_DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($passwordPointer)
            $passwordWasPrompted = $true
        }
        finally {
            if ($passwordPointer -ne [IntPtr]::Zero) {
                [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordPointer)
            }
            $securePassword.Dispose()
        }
    }

    Write-Host 'Starting Hospital Management System in MySQL mode...'
    & $javaPath -jar $jarPath
    $applicationExitCode = $LASTEXITCODE
    if ($applicationExitCode -ne 0) {
        throw "The application exited with code $applicationExitCode. Check the Java output and database configuration."
    }
}
finally {
    foreach ($name in $configNames) {
        [Environment]::SetEnvironmentVariable($name, $previousConfig[$name], 'Process')
    }
    if ($passwordWasPrompted) {
        [Environment]::SetEnvironmentVariable('HMS_DB_PASSWORD', $previousPassword, 'Process')
    }
}
