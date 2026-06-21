# Run Backend for University Library Management System
# Usage: powershell -ExecutionPolicy Bypass -File run-backend.ps1
#   Or double-click run-backend.cmd (which calls this script)

$ErrorActionPreference = "Continue"

# Load .env file
$envFile = Join-Path $PSScriptRoot ".env"
if (Test-Path $envFile) {
    Write-Host "[INFO] Loading .env from $envFile"
    Get-Content $envFile | ForEach-Object {
        $line = $_.Trim()
        if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
            $key, $value = $line.Split("=", 2)
            [Environment]::SetEnvironmentVariable($key, $value, "Process")
            Write-Host "  $key = $($value.Substring(0, [Math]::Min(20, $value.Length)))..."
        }
    }
} else {
    Write-Host "[WARN] .env file not found at $envFile"
}

# Auto-detect JAVA_HOME
if (-not $env:JAVA_HOME) {
    $jdks = @(
        "$env:USERPROFILE\.jdks\ms-21.0.9",
        "$env:USERPROFILE\.jdks\ms-17.0.16"
    )
    foreach ($jdk in $jdks) {
        if (Test-Path $jdk) {
            $env:JAVA_HOME = $jdk
            Write-Host "[INFO] Auto-detected JAVA_HOME=$jdk"
            break
        }
    }
}

# Add Java to PATH
if ($env:JAVA_HOME) {
    $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
}

# Check Java
Write-Host "[INFO] JAVA_HOME=$env:JAVA_HOME"
try {
    $javaOutput = cmd /c "java -version 2>&1"
    Write-Host "[INFO] $($javaOutput -split '\n')[0]"
} catch {
    Write-Host "[ERROR] Java not found. Please install JDK 17+."
    Read-Host "Press Enter to exit"
    exit 1
}

# Check required vars
$missing = @()
foreach ($var in @("DB_USERNAME", "DB_PASSWORD", "JWT_SECRET")) {
    $val = [Environment]::GetEnvironmentVariable($var, "Process")
    if (-not $val) {
        $missing += $var
    }
}
if ($missing.Count -gt 0) {
    Write-Host "[ERROR] Missing required environment variables: $($missing -join ', ')"
    Write-Host "Create a .env file next to this script with:"
    Write-Host "  DB_USERNAME=root"
    Write-Host "  DB_PASSWORD=your_mysql_password"
    Write-Host "  JWT_SECRET=at-least-32-random-characters"
    Read-Host "Press Enter to exit"
    exit 1
}

Write-Host "[INFO] Starting Spring Boot..."
Write-Host "[INFO] DB_URL=$env:DB_URL"
Write-Host "[INFO] DB_USERNAME=$env:DB_USERNAME"

Set-Location $PSScriptRoot
& .\mvnw.cmd spring-boot:run
if ($LASTEXITCODE -ne 0) {
    Write-Host "[ERROR] Backend exited with code $LASTEXITCODE"
    Read-Host "Press Enter to exit"
}
